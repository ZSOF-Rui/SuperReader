package com.superreader.windows;

import javax.smartcardio.Card;
import javax.smartcardio.CardChannel;
import javax.smartcardio.CardException;
import javax.smartcardio.CardTerminal;
import javax.smartcardio.CommandAPDU;
import javax.smartcardio.ResponseAPDU;
import javax.smartcardio.TerminalFactory;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class PcscService {
    public static final boolean DEV = Boolean.getBoolean("superreader.dev");
    public static final String VERSION = DEV ? "1.1.0-dev1" : "1.1.0-preview2";

    // Desktop build is a read-only reader. Only ISO 7816 read/select instructions
    // are accepted, so a stray diagnostic APDU cannot turn into a write command.
    private static final Set<Integer> READ_ONLY_INS = Set.of(
        0xA4, // SELECT
        0xB0, // READ BINARY
        0xB2, // READ RECORD
        0xC0, // GET RESPONSE
        0xCA, // GET DATA
        0xA8  // GET PROCESSING OPTIONS
    );

    private PcscService() {
    }

    public record TerminalInfo(String name, boolean cardPresent) {
    }

    public record Exchange(String command, String response, int sw, String note) {
        public String status() {
            return String.format(Locale.ROOT, "%04X", sw);
        }
    }

    public record ApduResult(byte[] data, int sw) {
        public boolean ok() {
            return sw == 0x9000;
        }

        public String status() {
            return String.format(Locale.ROOT, "%04X", sw);
        }
    }

    public record ReadResult(
        String atr,
        String protocol,
        List<EmvCard.AppEntry> applications,
        List<EmvCard.Summary> summaries,
        List<String> warnings,
        List<Exchange> exchanges
    ) {
    }

    public static boolean isReadOnlyIns(int ins) {
        return READ_ONLY_INS.contains(ins);
    }

    public static List<TerminalInfo> terminals() throws CardException {
        List<TerminalInfo> out = new ArrayList<>();
        for (CardTerminal terminal : TerminalFactory.getDefault().terminals().list()) {
            boolean present;
            try {
                present = terminal.isCardPresent();
            } catch (CardException error) {
                present = false;
            }
            out.add(new TerminalInfo(terminal.getName(), present));
        }
        return out;
    }

    public static Session connect(String terminalName) throws CardException {
        List<CardTerminal> terminals = TerminalFactory.getDefault().terminals().list();
        CardTerminal selected = null;
        for (CardTerminal terminal : terminals) {
            if (terminalName == null || terminal.getName().equals(terminalName)) {
                selected = terminal;
                if (terminalName != null) break;
                if (terminal.isCardPresent()) break;
            }
        }
        if (selected == null) {
            throw new CardException("未找到读卡器：" + (terminalName == null ? "（无可用设备）" : terminalName));
        }
        if (!selected.isCardPresent()) {
            selected.waitForCardPresent(1500);
        }
        if (!selected.isCardPresent()) {
            throw new CardException("读卡器上没有卡片，请把卡放到感应区或插入卡槽");
        }
        Card card = selected.connect("*");
        return new Session(selected, card);
    }

    public static final class Session implements AutoCloseable {
        private final CardTerminal terminal;
        private final Card card;
        private final CardChannel channel;
        private final List<Exchange> exchanges = new ArrayList<>();
        private final String atr;
        private final String protocol;

        Session(CardTerminal terminal, Card card) {
            this.terminal = terminal;
            this.card = card;
            this.channel = card.getBasicChannel();
            this.atr = Hex.string(card.getATR().getBytes());
            this.protocol = card.getProtocol();
        }

        public String atr() {
            return atr;
        }

        public String protocol() {
            return protocol;
        }

        public String terminalName() {
            return terminal.getName();
        }

        public List<Exchange> exchanges() {
            return List.copyOf(exchanges);
        }

        public boolean isCardPresent() {
            try {
                return terminal.isCardPresent();
            } catch (CardException error) {
                return false;
            }
        }

        public ApduResult transmit(byte[] apdu, String note) throws CardException {
            validate(apdu);
            byte[] current = apdu;
            byte[] collected = new byte[0];
            int finalSw = 0x6F00;
            boolean retriedLe = false;
            int getResponseCount = 0;

            while (true) {
                ResponseAPDU response;
                try {
                    response = channel.transmit(new CommandAPDU(current));
                } catch (IllegalArgumentException error) {
                    throw new CardException("APDU 格式无效：" + error.getMessage(), error);
                }
                byte[] body = response.getData();
                collected = concat(collected, body);
                finalSw = response.getSW();
                int sw1 = finalSw >>> 8;
                int sw2 = finalSw & 0xFF;

                if (sw1 == 0x6C && !retriedLe && current.length >= 5) {
                    retriedLe = true;
                    collected = truncate(collected, body.length);
                    current = withLe(current, sw2);
                    continue;
                }
                if (sw1 == 0x61 && getResponseCount < 8) {
                    getResponseCount++;
                    current = new byte[]{0x00, (byte) 0xC0, 0x00, 0x00, (byte) sw2};
                    continue;
                }
                break;
            }

            String label = note;
            if (getResponseCount > 0) label = (label == null ? "" : label + " / ") + "GET RESPONSE";
            exchanges.add(new Exchange(Hex.string(apdu), Hex.string(collected) + String.format(Locale.ROOT, "%04X", finalSw), finalSw, label));
            if (exchanges.size() > 240) exchanges.remove(0);
            return new ApduResult(collected, finalSw);
        }

        public ApduResult selectAid(String aid, String note) throws CardException {
            return transmit(Tlv.selectAid(aid), note);
        }

        public ReadResult readCard() throws CardException {
            List<String> warnings = new ArrayList<>();
            List<EmvCard.AppEntry> applications = new ArrayList<>();
            List<EmvCard.Summary> summaries = new ArrayList<>();

            ApduResult ppse = selectAid(EmvCard.PPSE_AID, "选择 PPSE 2PAY.SYS.DDF01");
            if (ppse.ok()) {
                applications.addAll(EmvCard.parseDirectory(ppse.data()));
            }
            if (applications.isEmpty()) {
                warnings.add("PPSE 无响应或没有支付应用；正在尝试常见支付 AID（顺序探测，只读）");
                Set<String> seen = new LinkedHashSet<>();
                for (EmvCard.AppEntry candidate : EmvCard.knownPaymentApps()) {
                    if (!seen.add(candidate.aid())) continue;
                    ApduResult selected = selectAid(candidate.aid(), "探测 " + candidate.label());
                    if (selected.ok()) {
                        applications.add(candidate);
                    }
                }
            }
            if (applications.isEmpty()) {
                warnings.add("未发现可选择的支付应用。该卡可能是纯交通卡、证件或需要专用协议的卡片。");
                return new ReadResult(atr, protocol, applications, summaries, warnings, exchanges());
            }

            int limit = Math.min(applications.size(), 6);
            for (int i = 0; i < limit; i++) {
                EmvCard.AppEntry app = applications.get(i);
                try {
                    EmvCard.Summary summary = readApplication(app, warnings);
                    if (summary != null) summaries.add(summary);
                } catch (CardException error) {
                    warnings.add("读取应用 " + app.aid() + " 失败：" + friendly(error));
                    if (!isCardPresent()) {
                        warnings.add("卡片已离开读卡器，已保留已读取的数据。");
                        break;
                    }
                }
            }
            return new ReadResult(atr, protocol, applications, summaries, warnings, exchanges());
        }

        private EmvCard.Summary readApplication(EmvCard.AppEntry app, List<String> warnings) throws CardException {
            ApduResult select = selectAid(app.aid(), "选择支付应用 " + app.aid());
            if (!select.ok()) {
                warnings.add("应用 " + app.aid() + " 选择失败：SW " + select.status());
                return null;
            }
            List<Tlv.Node> fci;
            try {
                fci = Tlv.parse(select.data());
            } catch (RuntimeException error) {
                fci = List.of();
                warnings.add("应用 " + app.aid() + " 的 FCI 无法解析");
            }
            byte[] pdol = Tlv.first(fci, 0x9F38);
            byte[] fciVersion = Tlv.first(fci, 0x9F09);
            byte[] gpoData = null;
            if (pdol != null && pdol.length > 0) {
                byte[] pdolData = EmvCard.buildPdolData(pdol, fciVersion);
                ApduResult gpo = transmit(EmvCard.gpoCommand(pdolData, true), "GPO 初始化交易");
                if (!gpo.ok()) {
                    byte[] withoutLe = EmvCard.gpoCommand(pdolData, false);
                    gpo = transmit(withoutLe, "GPO（不带 Le）重试");
                }
                if (gpo.ok()) {
                    gpoData = gpo.data();
                } else {
                    warnings.add("GPO 未成功（SW " + gpo.status() + "），仍尝试读取记录");
                }
            } else {
                ApduResult gpo = transmit(EmvCard.gpoCommand(new byte[0], true), "GPO（空 PDOL）");
                if (gpo.ok()) gpoData = gpo.data();
            }

            List<Tlv.Node> gpoNodes = gpoData == null ? List.of() : safeParse(gpoData);
            byte[] afl = Tlv.first(gpoNodes, 0x94);
            if (afl == null) {
                byte[] template80 = Tlv.first(gpoNodes, 0x80);
                if (template80 != null && template80.length > 2) {
                    afl = new byte[template80.length - 2];
                    System.arraycopy(template80, 2, afl, 0, afl.length);
                }
            }

            List<List<Tlv.Node>> records = readRecords(afl);
            if (records.isEmpty() || records.stream().noneMatch(EmvCard::hasCardData)) {
                records.addAll(probeRecords());
            }
            return EmvCard.summarize(app.aid(), app.label(), fci, records, gpoData, warnings);
        }

        private List<List<Tlv.Node>> readRecords(byte[] afl) throws CardException {
            List<List<Tlv.Node>> records = new ArrayList<>();
            List<EmvCard.AflEntry> entries = EmvCard.parseAfl(afl);
            int count = 0;
            for (EmvCard.AflEntry entry : entries) {
                for (int record = entry.start(); record <= entry.end(); record++) {
                    if (count >= 24) return records;
                    ApduResult response = transmit(Tlv.readRecord(entry.sfi(), record), "读记录 SFI " + entry.sfi() + " #" + record);
                    if (!response.ok()) break;
                    records.add(safeParse(response.data()));
                    count++;
                }
            }
            return records;
        }

        private List<List<Tlv.Node>> probeRecords() throws CardException {
            List<List<Tlv.Node>> found = new ArrayList<>();
            int attempts = 0;
            for (int sfi = 1; sfi <= 10 && attempts < 20; sfi++) {
                for (int record = 1; record <= 4 && attempts < 20; record++) {
                    attempts++;
                    ApduResult response = transmit(Tlv.readRecord(sfi, record), "探测记录 SFI " + sfi + " #" + record);
                    if (!response.ok()) break;
                    List<Tlv.Node> nodes = safeParse(response.data());
                    if (EmvCard.hasCardData(nodes)) {
                        found.add(nodes);
                        return found;
                    }
                }
            }
            return found;
        }

        @Override
        public void close() {
            try {
                card.disconnect(false);
            } catch (CardException ignored) {
                // Reader may already be gone.
            }
        }

        private static void validate(byte[] apdu) {
            if (apdu == null || apdu.length < 4) throw new IllegalArgumentException("APDU 至少需要 4 字节");
            if (apdu.length > 261) throw new IllegalArgumentException("仅支持短 APDU（不超过 261 字节）");
            int ins = apdu[1] & 0xFF;
            if (!isReadOnlyIns(ins)) {
                throw new IllegalArgumentException(String.format(
                    Locale.ROOT,
                    "只读限制：INS %02X 被拒绝。桌面版只允许 SELECT(A4)、READ BINARY(B0)、READ RECORD(B2)、GET RESPONSE(C0)、GET DATA(CA) 与 GPO(A8)。",
                    ins
                ));
            }
        }

        private static byte[] withLe(byte[] apdu, int le) {
            byte[] out = apdu.clone();
            out[out.length - 1] = (byte) le;
            return out;
        }

        private static byte[] concat(byte[] left, byte[] right) {
            byte[] out = new byte[left.length + right.length];
            System.arraycopy(left, 0, out, 0, left.length);
            System.arraycopy(right, 0, out, left.length, right.length);
            return out;
        }

        private static byte[] truncate(byte[] data, int removeTail) {
            if (removeTail <= 0) return data;
            byte[] out = new byte[Math.max(0, data.length - removeTail)];
            System.arraycopy(data, 0, out, 0, out.length);
            return out;
        }

        private static List<Tlv.Node> safeParse(byte[] data) {
            try {
                return Tlv.parse(data);
            } catch (RuntimeException error) {
                return List.of();
            }
        }

        private static String friendly(CardException error) {
            String message = error.getMessage();
            return message == null || message.isBlank() ? "读卡器通信失败" : message;
        }
    }
}
