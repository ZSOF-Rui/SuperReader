package com.superreader.windows;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class EmvCard {
    public static final String PPSE_AID = "325041592E5359532E4444463031";

    private static final SecureRandom RANDOM = new SecureRandom();

    private EmvCard() {
    }

    public record AppEntry(String aid, String label, Integer priority) {
    }

    public record AflEntry(int sfi, int start, int end) {
    }

    public record Summary(
        String aid,
        String label,
        String network,
        String pan,
        String expiry,
        String effective,
        String holder,
        String country,
        String currency,
        Long balanceMinor,
        String aip,
        String afl,
        int records,
        List<String> warnings
    ) {
        public String maskedPan() {
            return Hex.maskNumber(pan);
        }

        public String balanceText() {
            if (balanceMinor == null) return null;
            String sign = balanceMinor < 0 ? "-" : "";
            long absolute = Math.abs(balanceMinor);
            return String.format(Locale.ROOT, "%s%.2f %s", sign, absolute / 100.0, currency);
        }
    }

    public static List<AppEntry> parseDirectory(byte[] fci) {
        List<Tlv.Node> roots;
        try {
            roots = Tlv.parse(fci);
        } catch (RuntimeException error) {
            return List.of();
        }
        List<AppEntry> apps = new ArrayList<>();
        for (Tlv.Node node : Tlv.walk(roots)) {
            if (node.tag != 0x61) continue;
            byte[] aid = Tlv.first(node.children, 0x4F);
            if (aid == null || aid.length < 5 || aid.length > 16) continue;
            byte[] label = Tlv.first(node.children, 0x50);
            byte[] priority = Tlv.first(node.children, 0x87);
            apps.add(new AppEntry(
                Hex.string(aid),
                label == null ? null : nonBlank(Hex.ascii(label)),
                priority == null || priority.length == 0 ? null : priority[0] & 0xFF
            ));
        }
        if (apps.isEmpty()) {
            List<byte[]> aids = new ArrayList<>();
            for (Tlv.Node node : Tlv.walk(roots)) {
                if (node.tag == 0x4F && node.value.length >= 5 && node.value.length <= 16) {
                    aids.add(node.value);
                }
            }
            for (byte[] aid : aids) {
                apps.add(new AppEntry(Hex.string(aid), null, null));
            }
        }
        List<AppEntry> filtered = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (AppEntry app : apps) {
            String upper = app.aid().toUpperCase(Locale.ROOT);
            if (upper.equals(PPSE_AID)) continue;
            if (!isPaymentAid(upper)) continue;
            if (seen.contains(upper)) continue;
            seen.add(upper);
            filtered.add(app);
        }
        filtered.sort((left, right) -> Integer.compare(
            left.priority() == null ? 99 : left.priority(),
            right.priority() == null ? 99 : right.priority()
        ));
        return filtered;
    }

    private static boolean isPaymentAid(String aid) {
        return aid.startsWith("A000000003")
            || aid.startsWith("A000000004")
            || aid.startsWith("A000000025")
            || aid.startsWith("A000000065")
            || aid.startsWith("A000000152")
            || aid.startsWith("A000000333");
    }

    public static List<AppEntry> knownPaymentApps() {
        return List.of(
            new AppEntry("A000000333010101", "银联借记（探测）", 1),
            new AppEntry("A000000333010102", "银联信用（探测）", 2),
            new AppEntry("A000000333010106", "银联（探测）", 3),
            new AppEntry("A0000000031010", "Visa（探测）", 4),
            new AppEntry("A0000000041010", "Mastercard（探测）", 5),
            new AppEntry("A00000002501", "American Express（探测）", 6),
            new AppEntry("A0000000651010", "JCB（探测）", 7),
            new AppEntry("A0000001523010", "Discover（探测）", 8)
        );
    }

    public static byte[] buildPdolData(byte[] pdol, byte[] fciVersion) {
        List<Tlv.DolEntry> entries = Tlv.parseDol(pdol);
        int total = 0;
        for (Tlv.DolEntry entry : entries) total += entry.length;
        if (total <= 0 || total > 255) return new byte[0];
        byte[] out = new byte[total];
        int offset = 0;
        for (Tlv.DolEntry entry : entries) {
            byte[] value = valueFor(entry.tag, fciVersion);
            System.arraycopy(value, 0, out, offset, Math.min(entry.length, value.length));
            offset += entry.length;
        }
        return out;
    }

    private static byte[] valueFor(int tag, byte[] fciVersion) {
        return switch (tag) {
            case 0x9F66 -> new byte[]{0x36, 0x00, 0x00, 0x00};
            case 0x9F1A, 0x5F2A -> new byte[]{0x01, 0x56};
            case 0x9F35 -> new byte[]{0x22};
            case 0x9F33 -> new byte[]{(byte) 0xE0, (byte) 0xF8, (byte) 0xC8};
            case 0x9F40 -> new byte[]{(byte) 0xF0, 0x00, (byte) 0xF0, (byte) 0xA0, 0x01};
            case 0x9F37 -> {
                byte[] random = new byte[4];
                RANDOM.nextBytes(random);
                yield random;
            }
            case 0x9F09 -> fciVersion != null && fciVersion.length == 2 ? fciVersion : new byte[2];
            case 0x9F34 -> new byte[]{0x42, 0x03, 0x00};
            case 0x9F36 -> new byte[]{0x00, 0x01};
            case 0x9F7A -> new byte[]{0x00};
            default -> new byte[0];
        };
    }

    public static byte[] gpoCommand(byte[] pdolData, boolean withLe) {
        int length = pdolData.length + 2;
        byte[] command = new byte[withLe ? length + 6 : length + 5];
        command[0] = (byte) 0x80;
        command[1] = (byte) 0xA8;
        command[2] = 0x00;
        command[3] = 0x00;
        command[4] = (byte) length;
        command[5] = (byte) 0x83;
        command[6] = (byte) pdolData.length;
        System.arraycopy(pdolData, 0, command, 7, pdolData.length);
        if (withLe) command[command.length - 1] = 0x00;
        return command;
    }

    public static List<AflEntry> parseAfl(byte[] afl) {
        List<AflEntry> out = new ArrayList<>();
        if (afl == null || afl.length < 4) return out;
        int index = 0;
        while (index + 4 <= afl.length) {
            int sfi = (afl[index] & 0xFF) >>> 3 & 0x1F;
            int start = afl[index + 1] & 0xFF;
            int end = afl[index + 2] & 0xFF;
            if (sfi >= 1 && sfi <= 30 && start >= 1 && start <= end) {
                out.add(new AflEntry(sfi, start, end));
            }
            index += 4;
        }
        return out;
    }

    public static boolean hasCardData(List<Tlv.Node> nodes) {
        Map<Integer, byte[]> values = Tlv.values(nodes);
        return values.containsKey(0x5A) || values.containsKey(0x57)
            || values.containsKey(0x5F24) || values.containsKey(0x9F79);
    }

    public static Summary summarize(
        String aid,
        String fallbackLabel,
        List<Tlv.Node> fciNodes,
        List<List<Tlv.Node>> records,
        byte[] gpoData,
        List<String> warnings
    ) {
        Map<Integer, byte[]> tags = new LinkedHashMap<>();
        collect(fciNodes, tags);
        List<Tlv.Node> gpoNodes = gpoData == null ? List.of() : safeParse(gpoData);
        collect(gpoNodes, tags);
        for (List<Tlv.Node> record : records) collect(record, tags);

        String fciLabel = asciiTag(fciNodes, 0x50);
        String label = fciLabel != null ? fciLabel : fallbackLabel;
        String network = networkOf(aid, label);

        String track2 = tags.containsKey(0x57) ? decodeTrack2(tags.get(0x57)) : null;
        String pan = decodePan(tags.get(0x5A));
        if (pan == null && track2 != null) {
            String head = track2.split("[D=]", 2)[0];
            if (head.matches("\\d{12,19}")) pan = head;
        }
        String expiry = decodeExpiry(tags.get(0x5F24));
        if (expiry == null && track2 != null) expiry = expiryFromTrack2(track2);
        String effective = decodeExpiry(tags.get(0x5F25));
        String holder = asciiTagFromMap(tags, 0x5F20);
        String country = countryName(numericCode(bcdOrAscii(tags.get(0x5F28))));

        String currencyCode = numericCode(bcdOrAscii(tags.get(0x5F2A)));
        if (currencyCode == null) currencyCode = numericCode(bcdOrAscii(tags.get(0x9F42)));
        if (currencyCode == null) currencyCode = numericCode(bcdOrAscii(tags.get(0x9F51)));
        String currency = currencyIso(currencyCode);
        int exponent = defaultExponent(currency);
        if (tags.containsKey(0x9F44) && tags.get(0x9F44).length > 0) {
            exponent = tags.get(0x9F44)[0];
        }
        Long balance = decodeBalance(tags.get(0x9F79), exponent);

        byte[] aipBytes = Tlv.first(gpoNodes, 0x82);
        if (aipBytes == null) aipBytes = Tlv.first(fciNodes, 0x82);
        byte[] aflBytes = Tlv.first(gpoNodes, 0x94);
        if (aflBytes == null && Tlv.first(gpoNodes, 0x80) != null) {
            byte[] template = Tlv.first(gpoNodes, 0x80);
            if (template != null && template.length > 2) {
                if (aipBytes == null) aipBytes = new byte[]{template[0], template[1]};
                aflBytes = new byte[template.length - 2];
                System.arraycopy(template, 2, aflBytes, 0, aflBytes.length);
            }
        }

        int recordCount = 0;
        for (List<Tlv.Node> record : records) {
            if (!record.isEmpty()) recordCount++;
        }
        return new Summary(
            aid,
            label == null ? network : label,
            network,
            pan,
            expiry,
            effective,
            holder,
            country,
            currency,
            balance,
            aipBytes == null ? null : Hex.string(aipBytes),
            aflBytes == null ? null : Hex.string(aflBytes),
            recordCount,
            warnings
        );
    }

    public static List<String> displayLines(Summary summary) {
        List<String> lines = new ArrayList<>();
        lines.add("应用：" + summary.label());
        lines.add("卡组织：" + summary.network());
        lines.add("AID：" + summary.aid());
        lines.add("卡号：" + (summary.pan() == null ? "芯片未公开" : summary.maskedPan()));
        if (summary.expiry() != null) lines.add("有效期：" + summary.expiry());
        if (summary.effective() != null) lines.add("应用生效：" + summary.effective());
        if (summary.holder() != null) lines.add("持卡人：" + summary.holder());
        if (summary.country() != null) lines.add("发卡国家：" + summary.country());
        lines.add("应用货币：" + summary.currency());
        if (summary.balanceText() != null) lines.add("电子现金余额：" + summary.balanceText());
        if (summary.aip() != null) lines.add("AIP：" + summary.aip());
        if (summary.afl() != null) lines.add("AFL：" + summary.afl());
        lines.add("读取记录：" + summary.records() + " 条");
        for (String warning : summary.warnings()) lines.add("提示：" + warning);
        return lines;
    }

    private static void collect(List<Tlv.Node> nodes, Map<Integer, byte[]> target) {
        for (Tlv.Node node : Tlv.walk(nodes)) {
            if (node.children.isEmpty()) target.putIfAbsent(node.tag, node.value);
        }
    }

    private static List<Tlv.Node> safeParse(byte[] data) {
        try {
            return Tlv.parse(data);
        } catch (RuntimeException error) {
            return List.of();
        }
    }

    private static String asciiTag(List<Tlv.Node> nodes, int tag) {
        byte[] value = Tlv.first(nodes, tag);
        return value == null ? null : nonBlank(Hex.ascii(value));
    }

    private static String asciiTagFromMap(Map<Integer, byte[]> tags, int tag) {
        byte[] value = tags.get(tag);
        return value == null ? null : nonBlank(Hex.ascii(value));
    }

    private static String decodePan(byte[] data) {
        if (data == null) return null;
        String digits = Hex.bcd(data);
        return digits.matches("\\d{12,19}") ? digits : null;
    }

    // Track 2 equal separators use the D nibble. Decode nibble-by-nibble so
    // the separator survives instead of becoming '?' like plain BCD decoding.
    private static String decodeTrack2(byte[] data) {
        if (data == null) return null;
        StringBuilder out = new StringBuilder(data.length * 2);
        for (byte b : data) {
            int hi = (b >> 4) & 0x0F;
            int lo = b & 0x0F;
            appendTrackNibble(out, hi);
            appendTrackNibble(out, lo);
        }
        return out.toString();
    }

    private static void appendTrackNibble(StringBuilder out, int nibble) {
        if (nibble <= 9) {
            out.append((char) ('0' + nibble));
        } else if (nibble == 0x0D || nibble == 0x0E) {
            out.append('D');
        }
        // 0xF marks the end of the track data and is dropped.
    }

    public static String decodeExpiry(byte[] data) {
        if (data == null || data.length < 3) return null;
        String raw = Hex.bcd(data).substring(0, 6);
        if (!raw.matches("\\d{6}")) return null;
        try {
            LocalDate date = LocalDate.of(2000 + Integer.parseInt(raw.substring(0, 2)),
                Integer.parseInt(raw.substring(2, 4)), 1);
            LocalDate end = date.plusMonths(1).minusDays(1);
            return end.toString();
        } catch (RuntimeException error) {
            return null;
        }
    }

    private static String expiryFromTrack2(String track2) {
        int separator = Math.max(track2.indexOf('D'), track2.indexOf('='));
        if (separator < 0 || track2.length() < separator + 5) return null;
        String raw = track2.substring(separator + 1, separator + 5);
        if (!raw.matches("\\d{4}")) return null;
        try {
            LocalDate date = LocalDate.of(2000 + Integer.parseInt(raw.substring(0, 2)),
                Integer.parseInt(raw.substring(2, 4)), 1);
            return date.plusMonths(1).minusDays(1).toString();
        } catch (DateTimeParseException | NumberFormatException error) {
            return null;
        } catch (RuntimeException error) {
            return null;
        }
    }

    private static String bcdOrAscii(byte[] data) {
        if (data == null) return null;
        String bcd = Hex.bcd(data).replace("?", "");
        return nonBlank(bcd.isEmpty() ? Hex.ascii(data) : bcd);
    }

    private static String numericCode(String value) {
        if (value == null) return null;
        String digits = value.replaceAll("\\D", "");
        while (digits.length() > 3 && digits.startsWith("0")) digits = digits.substring(1);
        return digits.length() == 3 ? digits : null;
    }

    // PBOC cards commonly encode 9F79 as 6-byte BCD, while EMV uses binary.
    // Follow the same 6/4/8-byte interpretation as the Android reader.
    private static Long decodeBalance(byte[] data, int exponent) {
        if (data == null) return null;
        long raw;
        if (data.length == 6) {
            String bcd = Hex.bcd(data);
            if (!bcd.matches("\\d{12}")) return null;
            raw = Long.parseLong(bcd);
        } else if (data.length == 4) {
            raw = binaryLong(data, 0);
        } else if (data.length == 8) {
            raw = binaryLong(data, 4);
        } else {
            return null;
        }
        int power = 2 - Math.max(0, Math.min(exponent, 3));
        long scaled = raw;
        if (power >= 0) {
            for (int i = 0; i < power; i++) scaled *= 10;
            return scaled;
        }
        long divider = 1;
        for (int i = 0; i < -power; i++) divider *= 10;
        return scaled / divider;
    }

    private static long binaryLong(byte[] data, int offset) {
        long value = 0;
        for (int i = offset; i < offset + 4; i++) {
            value = (value << 8) | (data[i] & 0xFFL);
        }
        return value;
    }

    private static String networkOf(String aid, String label) {
        String upper = aid.toUpperCase(Locale.ROOT);
        if (upper.startsWith("A000000333")) return "中国银联";
        if (upper.startsWith("A000000003")) return "Visa";
        if (upper.startsWith("A000000004")) return "Mastercard";
        if (upper.startsWith("A000000025")) return "American Express";
        if (upper.startsWith("A000000065")) return "JCB";
        if (upper.startsWith("A000000152")) return "Discover";
        if (label != null && label.toLowerCase(Locale.ROOT).contains("unionpay")) return "中国银联";
        return "其他支付应用";
    }

    public static String currencyIso(String numeric) {
        if (numeric == null) return "CNY";
        return switch (numeric) {
            case "156" -> "CNY";
            case "344" -> "HKD";
            case "446" -> "MOP";
            case "840" -> "USD";
            case "978" -> "EUR";
            case "392" -> "JPY";
            case "702" -> "SGD";
            case "764" -> "THB";
            case "458" -> "MYR";
            case "643" -> "RUB";
            case "826" -> "GBP";
            case "036" -> "AUD";
            case "124" -> "CAD";
            case "756" -> "CHF";
            case "410" -> "KRW";
            case "158" -> "TWD";
            default -> numeric;
        };
    }

    private static int defaultExponent(String currency) {
        return switch (currency) {
            case "JPY", "KRW" -> 0;
            default -> 2;
        };
    }

    private static String countryName(String numeric) {
        if (numeric == null) return null;
        return switch (numeric) {
            case "156" -> "中国";
            case "344" -> "中国香港";
            case "446" -> "中国澳门";
            case "158" -> "中国台湾";
            case "392" -> "日本";
            case "410" -> "韩国";
            case "702" -> "新加坡";
            case "764" -> "泰国";
            case "840" -> "美国";
            case "826" -> "英国";
            default -> numeric;
        };
    }

    private static String nonBlank(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
