package com.superreader.windows;

import javax.smartcardio.CardException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.UIManager;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

public final class SuperReaderWindows {
    private static final String TITLE = "卡阅";
    private static final String EDITION = PcscService.DEV ? "开发版" : "预览版";
    private static final String WINDOW_TITLE = TITLE + " Windows · 只读读卡器"
        + (PcscService.DEV ? "（开发版）" : "");
    private static final Color BG = new Color(0xF3, 0xF5, 0xF2);
    private static final Color CARD = Color.WHITE;
    private static final Color LINE = new Color(0xDC, 0xE3, 0xDE);
    private static final Color TEXT = new Color(0x16, 0x21, 0x1E);
    private static final Color MUTED = new Color(0x5D, 0x6B, 0x66);
    private static final Color ACCENT = new Color(0x0B, 0x6B, 0x5D);
    private static final Color ACCENT_DEEP = new Color(0x06, 0x48, 0x3F);
    private static final Color ACCENT_SOFT = new Color(0xD9, 0xEF, 0xE9);
    private static final Color AMBER = new Color(0xB4, 0x53, 0x09);
    private static final Color AMBER_SOFT = new Color(0xFD, 0xF0, 0xDC);
    private static final Color INSET = new Color(0xF4, 0xF7, 0xF4);
    private static final Color OK = new Color(0x0B, 0x6B, 0x5D);
    private static final Font UI = new Font("Microsoft YaHei UI", Font.PLAIN, 13);
    private static final Font UI_BOLD = new Font("Microsoft YaHei UI", Font.BOLD, 13);
    private static final Font MONO = new Font("Consolas", Font.PLAIN, 12);

    public static void main(String[] args) {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));
        int exit = runCli(args);
        if (exit >= 0) System.exit(exit);
        startGui();
    }

    private static int runCli(String[] args) {
        if (has(args, "--help") || has(args, "-h")) {
            printHelp();
            return 0;
        }
        if (has(args, "--version")) {
            System.out.println(TITLE + " " + PcscService.VERSION + "（只读）");
            return 0;
        }
        if (has(args, "--selftest")) {
            return runSelfTest();
        }
        if (has(args, "--list-terminals")) {
            return listTerminalsCli();
        }
        if (has(args, "--read")) {
            return readCli(argumentOf(args, "--read"), has(args, "--verbose"));
        }
        return -1;
    }

    private static void printHelp() {
        System.out.println(TITLE + " " + PcscService.VERSION);
        System.out.println();
        System.out.println("用法：");
        System.out.println("  SuperReaderWindows                 打开图形界面");
        System.out.println("  SuperReaderWindows --list-terminals 列出 PC/SC 读卡器");
        System.out.println("  SuperReaderWindows --read [读卡器名或序号] [--verbose]");
        System.out.println("  SuperReaderWindows --selftest      解析与只读限制自检，不访问硬件");
        System.out.println("  SuperReaderWindows --version");
        System.out.println();
        System.out.println("说明：仅读取芯片公开信息；不写卡。预览版不联网；开发版可手动开启局域网手机读卡桥接。");
    }

    private static int listTerminalsCli() {
        try {
            List<PcscService.TerminalInfo> terminals = PcscService.terminals();
            System.out.println("PC/SC 读卡器：" + terminals.size() + " 台");
            for (int i = 0; i < terminals.size(); i++) {
                PcscService.TerminalInfo terminal = terminals.get(i);
                System.out.println("[" + i + "] " + terminal.name() + (terminal.cardPresent() ? "  ·  卡片在位" : "  ·  无卡"));
            }
            if (terminals.isEmpty()) {
                System.out.println("未发现读卡器。请接好 USB 读卡器并确认驱动已安装。");
            }
            return 0;
        } catch (CardException | RuntimeException error) {
            System.err.println("枚举读卡器失败：" + friendly(error));
            return 2;
        }
    }

    private static int readCli(String target, boolean verbose) {
        try {
            String terminalName = resolveTerminal(target);
            try (PcscService.Session session = PcscService.connect(terminalName)) {
                System.out.println("读卡器：" + session.terminalName());
                System.out.println("ATR：" + session.atr());
                System.out.println("协议：" + session.protocol());
                PcscService.ReadResult result = session.readCard();
                System.out.println("应用：" + result.applications().size() + " 个");
                for (EmvCard.AppEntry app : result.applications()) {
                    System.out.println("  - " + (app.label() == null ? "未命名应用" : app.label()) + "  AID " + app.aid());
                }
                for (EmvCard.Summary summary : result.summaries()) {
                    System.out.println();
                    for (String line : EmvCard.displayLines(summary)) {
                        System.out.println(line);
                    }
                }
                if (!result.warnings().isEmpty()) {
                    System.out.println();
                    for (String warning : result.warnings()) {
                        System.out.println("提示：" + warning);
                    }
                }
                if (verbose) {
                    System.out.println();
                    System.out.println("APDU 记录：");
                    for (PcscService.Exchange exchange : result.exchanges()) {
                        System.out.println("  > " + exchange.command());
                        System.out.println("  < " + exchange.response() + "  SW=" + exchange.status()
                            + (exchange.note() == null ? "" : "  [" + exchange.note() + "]"));
                    }
                }
                return result.summaries().isEmpty() ? 3 : 0;
            }
        } catch (CardException | RuntimeException error) {
            System.err.println("读卡失败：" + friendly(error));
            return 2;
        }
    }

    private static String resolveTerminal(String target) throws CardException {
        if (target == null || target.isBlank()) return null;
        List<PcscService.TerminalInfo> terminals = PcscService.terminals();
        try {
            int index = Integer.parseInt(target);
            if (index < 0 || index >= terminals.size()) throw new CardException("读卡器序号超出范围：" + index);
            return terminals.get(index).name();
        } catch (NumberFormatException ignored) {
            return target;
        }
    }

    private static int runSelfTest() {
        List<String> failures = new ArrayList<>();
        int[] checks = {0};

        expect(checks, failures, "Hex 往返", Hex.string(Hex.bytes("00 A4 04 00")).equals("00A40400"));
        expect(checks, failures, "Hex 拒绝奇数长度", throwsIllegal(() -> Hex.bytes("ABC")));

        byte[] ppse = Hex.bytes("6F23840E325041592E5359532E4444463031A511610F4F07A0000000031010500456495341");
        List<EmvCard.AppEntry> visa = EmvCard.parseDirectory(ppse);
        expect(checks, failures, "PPSE 解析 1 个应用", visa.size() == 1);
        expect(checks, failures, "PPSE AID", visa.size() == 1 && visa.get(0).aid().equals("A0000000031010"));
        expect(checks, failures, "PPSE 标签", visa.size() == 1 && "VISA".equals(visa.get(0).label()));

        List<EmvCard.AppEntry> mastercard = EmvCard.parseDirectory(
            Hex.bytes("6F21840E325041592E5359532E4444463031A50F610D4F07A000000004101050024D43")
        );
        expect(checks, failures, "PPSE 双标解析", mastercard.size() == 1 && mastercard.get(0).aid().equals("A0000000041010"));

        expect(checks, failures, "SELECT AID APDU",
            Hex.string(Tlv.selectAid("A0000000031010")).equals("00A4040007A000000003101000"));
        expect(checks, failures, "GPO APDU",
            Hex.string(EmvCard.gpoCommand(new byte[]{0x36, 0x00, 0x00, 0x00}, true)).equals("80A800000683043600000000"));
        expect(checks, failures, "GPO 无 Le APDU",
            Hex.string(EmvCard.gpoCommand(new byte[]{0x36, 0x00, 0x00, 0x00}, false)).equals("80A8000006830436000000"));

        List<EmvCard.AflEntry> afl = EmvCard.parseAfl(Hex.bytes("08010100"));
        expect(checks, failures, "AFL 解析", afl.size() == 1 && afl.get(0).sfi() == 1
            && afl.get(0).start() == 1 && afl.get(0).end() == 1);

        List<Tlv.Node> fci = Tlv.parse(Hex.bytes("6F178407A0000000031010A50C5004564953419F38039F6604"));
        List<Tlv.Node> record = Tlv.parse(Hex.bytes(
            "70325A0847617312345678905F24033012315F25032401015F280201569F0702FF00" +
                "5F2A0201565F3401019F7906000000010000"
        ));
        EmvCard.Summary summary = EmvCard.summarize(
            "A0000000031010", "VISA", fci, List.of(record), Hex.bytes("770A82021980940408010100"), new ArrayList<>()
        );
        expect(checks, failures, "卡号解析", "4761731234567890".equals(summary.pan()));
        expect(checks, failures, "卡号掩码", "476173 **** 7890".equals(summary.maskedPan()));
        expect(checks, failures, "有效期解析", "2030-12-31".equals(summary.expiry()));
        expect(checks, failures, "KID/币种", "CNY".equals(summary.currency()));
        expect(checks, failures, "电子现金余额", "100.00 CNY".equals(summary.balanceText()));
        expect(checks, failures, "AFL 透传", "08010100".equals(summary.afl()));
        expect(checks, failures, "记录计数", summary.records() == 1);

        expect(checks, failures, "SELECT 只读放行", PcscService.isReadOnlyIns(0xA4));
        expect(checks, failures, "READ BINARY 只读放行", PcscService.isReadOnlyIns(0xB0));
        expect(checks, failures, "READ RECORD 只读放行", PcscService.isReadOnlyIns(0xB2));
        expect(checks, failures, "GET DATA 只读放行", PcscService.isReadOnlyIns(0xCA));
        expect(checks, failures, "UPDATE BINARY 被拒绝", !PcscService.isReadOnlyIns(0xD6));
        expect(checks, failures, "ERASE BINARY 被拒绝", !PcscService.isReadOnlyIns(0x0E));
        expect(checks, failures, "PUT DATA 被拒绝", !PcscService.isReadOnlyIns(0xDA));
        expect(checks, failures, "桥接地址归一化",
            "192.168.43.1".equals(PhoneBridgeClient.normalizeHost("http://192.168.43.1:8848/")));
        var bridgeJson = PhoneBridgeClient.parseObject(
            "{\"ok\":true,\"title\":\"交通卡\",\"text\":\"a\\nb\",\"scannedAt\":123}");
        expect(checks, failures, "桥接 JSON 解析",
            "true".equals(bridgeJson.get("ok"))
                && "交通卡".equals(bridgeJson.get("title"))
                && "a\nb".equals(bridgeJson.get("text")));

        if (failures.isEmpty()) {
            System.out.println("SELFTEST OK · " + checks[0] + " 项检查通过");
            return 0;
        }
        System.out.println("SELFTEST FAILED · " + failures.size() + "/" + checks[0] + " 项失败");
        for (String failure : failures) System.out.println("  - " + failure);
        return 1;
    }

    private static void expect(int[] checks, List<String> failures, String name, boolean condition) {
        checks[0]++;
        if (!condition) failures.add(name);
    }

    private static boolean throwsIllegal(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }

    private static void startGui() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            UIManager.put("Label.font", UI);
            UIManager.put("Button.font", UI);
            UIManager.put("ComboBox.font", UI);
            UIManager.put("TextField.font", UI);
            UIManager.put("TextArea.font", UI);
            UIManager.put("List.font", UI);
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new ReaderWindow().show());
    }

    private static boolean has(String[] args, String flag) {
        for (String arg : args) if (flag.equals(arg)) return true;
        return false;
    }

    private static String argumentOf(String[] args, String flag) {
        for (int i = 0; i < args.length; i++) {
            if (!flag.equals(args[i])) continue;
            if (i + 1 < args.length && !args[i + 1].startsWith("--")) return args[i + 1];
            return null;
        }
        return null;
    }

    private static String friendly(Throwable error) {
        String message = error.getMessage();
        if (message == null || message.isBlank()) return error.getClass().getSimpleName();
        return message;
    }

    private static final class ReaderWindow {
        private final JFrame frame = new JFrame(WINDOW_TITLE);
        private final DefaultComboBoxModel<PcscService.TerminalInfo> terminalModel = new DefaultComboBoxModel<>();
        private final JComboBox<PcscService.TerminalInfo> terminalBox = new JComboBox<>(terminalModel);
        private final DefaultListModel<EmvCard.AppEntry> appModel = new DefaultListModel<>();
        private final JList<EmvCard.AppEntry> appList = new JList<>(appModel);
        private final JTextArea summaryArea = new JTextArea();
        private final JTextArea logArea = new JTextArea();
        private final JTextField apduField = new JTextField("00A404000E325041592E5359532E444446303100");
        private final JLabel atrLabel = new JLabel("ATR：-");
        private final JLabel protocolLabel = new JLabel("协议：-");
        private final JLabel statusLabel = new JLabel("就绪");
        private final JLabel readerHint = new JLabel("需要 PC/SC 读卡器");
        private final JButton refreshButton = new PillButton("刷新", false);
        private final JButton connectButton = new PillButton("连接", true);
        private final JButton readButton = new PillButton("读取卡片", true);
        private final JButton sendButton = new PillButton("发送 APDU", true);
        private final Timer presenceTimer;
        private JSplitPane mainSplit;
        private JSplitPane rightSplit;
        private PcscService.Session session;
        private PcscService.ReadResult lastResult;

        ReaderWindow() {
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setMinimumSize(new Dimension(840, 580));
            java.awt.Rectangle usable = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            int width = Math.min(920, Math.max(840, usable.width - 160));
            int height = Math.min(680, Math.max(580, usable.height - 120));
            frame.setBounds(
                usable.x + (usable.width - width) / 2,
                usable.y + (usable.height - height) / 2,
                width,
                height
            );
            frame.setContentPane(buildContent());
            frame.setIconImage(buildIcon());
            appList.addListSelectionListener(event -> {
                if (!event.getValueIsAdjusting()) renderSummary();
            });
            presenceTimer = new Timer(1200, event -> checkPresence());
            presenceTimer.start();
            refreshTerminals();
        }

        void show() {
            frame.setVisible(true);
            SwingUtilities.invokeLater(() -> {
                if (mainSplit != null) mainSplit.setDividerLocation(0.30);
                if (rightSplit != null) rightSplit.setDividerLocation(0.55);
            });
        }

        private JPanel buildContent() {
            JPanel root = new JPanel(new BorderLayout());
            root.setBackground(BG);
            root.add(buildHeader(), BorderLayout.NORTH);
            mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildLeft(), buildRight());
            mainSplit.setBorder(BorderFactory.createEmptyBorder(0, 16, 12, 16));
            mainSplit.setDividerSize(12);
            mainSplit.setResizeWeight(0.28);
            mainSplit.setContinuousLayout(true);
            mainSplit.setBackground(BG);
            root.add(mainSplit, BorderLayout.CENTER);
            root.add(buildFooter(), BorderLayout.SOUTH);
            return root;
        }

        private JPanel buildHeader() {
            JPanel header = new JPanel(new BorderLayout(14, 0)) {
                @Override
                protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setPaint(new GradientPaint(0, 0, new Color(0xF7, 0xFA, 0xF6), getWidth(), 0, ACCENT_SOFT));
                    g.fillRect(0, 0, getWidth(), getHeight());
                    g.dispose();
                    super.paintComponent(graphics);
                }
            };
            header.setOpaque(false);
            header.setBorder(BorderFactory.createEmptyBorder(16, 22, 14, 22));

            JPanel identity = new JPanel(new BorderLayout(12, 0));
            identity.setOpaque(false);
            JLabel mark = new JLabel(brandMark(42));
            mark.setVerticalAlignment(JLabel.CENTER);
            identity.add(mark, BorderLayout.WEST);
            JPanel titleBox = new JPanel();
            titleBox.setOpaque(false);
            titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
            JLabel title = new JLabel("卡阅");
            title.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 24));
            title.setForeground(TEXT);
            JLabel subtitle = new JLabel("Windows " + EDITION + " " + PcscService.VERSION
                + " · 把卡放到读卡器上，读取芯片公开信息");
            subtitle.setFont(new Font("Microsoft YaHei UI", Font.PLAIN, 12));
            subtitle.setForeground(MUTED);
            titleBox.add(title);
            titleBox.add(Box.createVerticalStrut(3));
            titleBox.add(subtitle);
            identity.add(titleBox, BorderLayout.CENTER);
            header.add(identity, BorderLayout.WEST);

            JPanel badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
            badges.setOpaque(false);
            if (PcscService.DEV) {
                JButton bridgeButton = new PillButton("手机读卡", true);
                styleButton(bridgeButton, true);
                bridgeButton.addActionListener(event -> showBridgeDialog());
                badges.add(bridgeButton);
                badges.add(badge("开发版", AMBER, AMBER_SOFT));
            }
            badges.add(badge("只读 · 不写卡", OK, ACCENT_SOFT));
            badges.add(badge(
                PcscService.DEV ? "局域网桥接" : "不联网",
                new Color(0x4A, 0x58, 0x4E),
                new Color(0xED, 0xF1, 0xEE)
            ));
            header.add(badges, BorderLayout.EAST);
            return header;
        }

        private JLabel badge(String text, Color foreground, Color background) {
            JLabel label = new JLabel("  " + text + "  ");
            label.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 11));
            label.setForeground(foreground);
            label.setOpaque(true);
            label.setBackground(background);
            label.setBorder(BorderFactory.createLineBorder(background));
            return label;
        }

        private JPanel buildLeft() {
            JPanel left = new JPanel();
            left.setOpaque(false);
            left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
            left.add(readerCard());
            left.add(Box.createVerticalStrut(12));
            JPanel apps = card("卡片应用");
            appList.setFont(UI);
            appList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            appList.setCellRenderer(new AppRenderer());
            appList.setBackground(CARD);
            appList.setSelectionBackground(ACCENT_SOFT);
            appList.setSelectionForeground(TEXT);
            JScrollPane scroll = new JScrollPane(appList);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.getViewport().setBackground(CARD);
            apps.add(scroll, BorderLayout.CENTER);
            left.add(apps);
            left.setMinimumSize(new Dimension(230, 0));
            left.setPreferredSize(new Dimension(270, 560));
            return left;
        }

        private JPanel readerCard() {
            JPanel panel = card("读卡器");
            JPanel body = new JPanel();
            body.setOpaque(false);
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

            terminalBox.setFont(UI);
            terminalBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            terminalBox.setPreferredSize(new Dimension(280, 36));
            terminalBox.setRenderer(new TerminalRenderer());
            body.add(terminalBox);
            body.add(Box.createVerticalStrut(8));

            JPanel actions = new JPanel(new GridLayout(1, 2, 8, 0));
            actions.setOpaque(false);
            styleButton(refreshButton, false);
            styleButton(connectButton, true);
            refreshButton.addActionListener(this::onRefresh);
            connectButton.addActionListener(this::onConnect);
            actions.add(refreshButton);
            actions.add(connectButton);
            actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            body.add(actions);
            body.add(Box.createVerticalStrut(12));

            atrLabel.setFont(UI);
            atrLabel.setForeground(MUTED);
            protocolLabel.setFont(UI);
            protocolLabel.setForeground(MUTED);
            body.add(atrLabel);
            body.add(Box.createVerticalStrut(4));
            body.add(protocolLabel);
            body.add(Box.createVerticalStrut(10));

            readerHint.setFont(new Font("Microsoft YaHei UI", Font.PLAIN, 11));
            readerHint.setForeground(new Color(0x8A, 0x93, 0xA3));
            readerHint.setAlignmentX(Component.LEFT_ALIGNMENT);
            body.add(readerHint);
            panel.add(body, BorderLayout.CENTER);
            panel.setAlignmentX(Component.LEFT_ALIGNMENT);
            panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 268));
            return panel;
        }

        private JPanel buildRight() {
            rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, summaryCard(), consoleCard());
            rightSplit.setBorder(BorderFactory.createEmptyBorder());
            rightSplit.setDividerSize(12);
            rightSplit.setResizeWeight(0.55);
            rightSplit.setContinuousLayout(true);
            rightSplit.setOpaque(false);
            JPanel wrapper = new JPanel(new BorderLayout());
            wrapper.setOpaque(false);
            wrapper.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
            wrapper.add(rightSplit, BorderLayout.CENTER);
            wrapper.setMinimumSize(new Dimension(320, 0));
            return wrapper;
        }

        private JPanel summaryCard() {
            styleButton(readButton, true);
            readButton.setEnabled(false);
            readButton.addActionListener(this::onRead);
            JPanel panel = card("卡面信息", readButton);
            summaryArea.setEditable(false);
            summaryArea.setLineWrap(true);
            summaryArea.setWrapStyleWord(true);
            summaryArea.setFont(UI);
            summaryArea.setForeground(TEXT);
            summaryArea.setBackground(CARD);
            summaryArea.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 6));
            summaryArea.setText("连接读卡器并放上卡片后，点击「读取卡片」。\n\n"
                + "本版本读取 EMV/PBOC 支付应用的公开数据：应用列表、卡号（默认掩码）、有效期、"
                + "电子现金余额与记录数量。不会发起支付，也不会写卡。");
            JScrollPane scroll = new JScrollPane(summaryArea);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.getViewport().setBackground(CARD);
            panel.add(scroll, BorderLayout.CENTER);
            return panel;
        }

        private JPanel consoleCard() {
            JPanel quick = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            quick.setOpaque(false);
            JButton ppseButton = new PillButton("填入 PPSE", false);
            JButton clearButton = new PillButton("清空日志", false);
            styleButton(ppseButton, false);
            styleButton(clearButton, false);
            ppseButton.addActionListener(event -> apduField.setText("00A404000E325041592E5359532E444446303100"));
            clearButton.addActionListener(event -> logArea.setText(""));
            quick.add(ppseButton);
            quick.add(clearButton);
            JPanel panel = card("只读 APDU 控制台", quick);

            JPanel body = new JPanel(new BorderLayout(8, 8));
            body.setOpaque(false);
            JPanel inputRow = new JPanel(new BorderLayout(8, 0));
            inputRow.setOpaque(false);
            apduField.setFont(MONO);
            apduField.setToolTipText("仅允许 SELECT / READ BINARY / READ RECORD / GET RESPONSE / GET DATA / GPO");
            styleButton(sendButton, true);
            sendButton.setEnabled(false);
            sendButton.addActionListener(this::onSendApdu);
            inputRow.add(apduField, BorderLayout.CENTER);
            inputRow.add(sendButton, BorderLayout.EAST);
            body.add(inputRow, BorderLayout.NORTH);

            logArea.setEditable(false);
            logArea.setFont(new Font("Microsoft YaHei UI", Font.PLAIN, 12));
            logArea.setLineWrap(true);
            logArea.setWrapStyleWord(true);
            logArea.setBackground(INSET);
            logArea.setForeground(new Color(0x2B, 0x3A, 0x35));
            logArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            logArea.setText("只读限制：只允许 SELECT(A4)、READ BINARY(B0)、READ RECORD(B2)、"
                + "GET RESPONSE(C0)、GET DATA(CA)、GPO(A8)。\n");
            JScrollPane scroll = new JScrollPane(logArea);
            scroll.setBorder(BorderFactory.createLineBorder(LINE));
            scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.getViewport().setBackground(logArea.getBackground());
            body.add(scroll, BorderLayout.CENTER);
            panel.add(body, BorderLayout.CENTER);
            return panel;
        }

        private JPanel buildFooter() {
            JPanel footer = new JPanel(new BorderLayout());
            footer.setOpaque(false);
            footer.setBorder(BorderFactory.createEmptyBorder(0, 22, 10, 22));
            statusLabel.setFont(new Font("Microsoft YaHei UI", Font.PLAIN, 12));
            statusLabel.setForeground(MUTED);
            footer.add(statusLabel, BorderLayout.WEST);
            JLabel scope = new JLabel("桌面版 · EMV/PBOC 公开数据"
                + (PcscService.DEV ? " · 手机桥接（只读）" : ""));
            scope.setFont(new Font("Microsoft YaHei UI", Font.PLAIN, 11));
            scope.setForeground(new Color(0x98, 0xA1, 0xB0));
            footer.add(scope, BorderLayout.EAST);
            return footer;
        }

        private JPanel card(String title) {
            return card(title, null);
        }

        private JPanel card(String title, Component action) {
            JPanel panel = new JPanel(new BorderLayout(0, 10)) {
                @Override
                protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(CARD);
                    g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                    g.setColor(LINE);
                    g.setStroke(new BasicStroke(1f));
                    g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                    g.dispose();
                }
            };
            panel.setOpaque(false);
            panel.setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));
            JLabel label = new JLabel(title);
            label.setFont(UI_BOLD);
            label.setForeground(TEXT);
            JPanel header = new JPanel(new BorderLayout());
            header.setOpaque(false);
            header.add(label, BorderLayout.WEST);
            if (action != null) {
                JPanel actionBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
                actionBox.setOpaque(false);
                actionBox.add(action);
                header.add(actionBox, BorderLayout.EAST);
            }
            panel.add(header, BorderLayout.NORTH);
            return panel;
        }

        private void styleButton(JButton button, boolean primary) {
            if (button instanceof PillButton pill) pill.setPrimary(primary);
            button.setFont(UI_BOLD);
            button.setForeground(primary ? Color.WHITE : TEXT);
            button.setFocusPainted(false);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        private void onRefresh(ActionEvent event) {
            if (session != null) disconnect("已断开读卡器");
            refreshTerminals();
        }

        private void refreshTerminals() {
            setStatus("正在枚举 PC/SC 读卡器…");
            refreshButton.setEnabled(false);
            new SwingWorker<List<PcscService.TerminalInfo>, Void>() {
                @Override
                protected List<PcscService.TerminalInfo> doInBackground() throws Exception {
                    return PcscService.terminals();
                }

                @Override
                protected void done() {
                    refreshButton.setEnabled(true);
                    try {
                        List<PcscService.TerminalInfo> terminals = get();
                        terminalModel.removeAllElements();
                        for (PcscService.TerminalInfo terminal : terminals) terminalModel.addElement(terminal);
                        for (int i = 0; i < terminals.size(); i++) {
                            if (terminals.get(i).cardPresent()) {
                                terminalBox.setSelectedIndex(i);
                                break;
                            }
                        }
                        connectButton.setEnabled(!terminals.isEmpty());
                        if (terminals.isEmpty()) {
                            setStatus("未发现 PC/SC 读卡器，请插好读卡器后点「刷新」");
                            readerHint.setText("未发现读卡器，请刷新");
                        } else {
                            setStatus("发现 " + terminals.size() + " 台读卡器，选择后点「连接」");
                            readerHint.setText("需要 PC/SC 读卡器");
                        }
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                    } catch (ExecutionException error) {
                        setStatus("枚举读卡器失败：" + friendly(error.getCause()));
                        readerHint.setText("PC/SC 服务不可用，请检查驱动");
                    }
                }
            }.execute();
        }

        private void onConnect(ActionEvent event) {
            if (session != null) {
                disconnect("已断开读卡器");
                return;
            }
            PcscService.TerminalInfo terminal = (PcscService.TerminalInfo) terminalBox.getSelectedItem();
            if (terminal == null) {
                setStatus("没有可用的读卡器");
                return;
            }
            setStatus("正在连接 " + terminal.name() + "…");
            connectButton.setEnabled(false);
            readButton.setEnabled(false);
            new SwingWorker<PcscService.Session, Void>() {
                @Override
                protected PcscService.Session doInBackground() throws Exception {
                    return PcscService.connect(terminal.name());
                }

                @Override
                protected void done() {
                    connectButton.setEnabled(true);
                    try {
                        session = get();
                        connectButton.setText("断开");
                        readButton.setEnabled(true);
                        sendButton.setEnabled(true);
                        atrLabel.setText("ATR：" + session.atr());
                        protocolLabel.setText("协议：" + session.protocol());
                        summaryArea.setText("已连接。点击「读取卡片」读取公开数据。");
                        setStatus("已连接 · " + session.terminalName());
                        appendLog("已连接 " + session.terminalName() + " · ATR " + session.atr());
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                    } catch (ExecutionException error) {
                        String message = friendly(error.getCause());
                        setStatus("连接失败：" + message);
                        summaryArea.setText("连接失败：" + message + "\n\n请确认卡片已放好，或尝试重新插拔读卡器。");
                    }
                }
            }.execute();
        }

        private void disconnect(String reason) {
            if (session != null) {
                session.close();
                session = null;
            }
            connectButton.setText("连接");
            readButton.setEnabled(false);
            sendButton.setEnabled(false);
            atrLabel.setText("ATR：-");
            protocolLabel.setText("协议：-");
            appModel.clear();
            lastResult = null;
            setStatus(reason);
        }

        private void onRead(ActionEvent event) {
            if (session == null) return;
            readButton.setEnabled(false);
            setStatus("正在读取，请保持卡片在位…");
            PcscService.Session current = session;
            new SwingWorker<PcscService.ReadResult, Void>() {
                @Override
                protected PcscService.ReadResult doInBackground() throws Exception {
                    return current.readCard();
                }

                @Override
                protected void done() {
                    readButton.setEnabled(session != null);
                    try {
                        PcscService.ReadResult result = get();
                        lastResult = result;
                        appModel.clear();
                        for (EmvCard.AppEntry app : result.applications()) appModel.addElement(app);
                        appendLog("读取完成 · 应用 " + result.applications().size()
                            + " 个 · 成功读取 " + result.summaries().size() + " 个");
                        for (String warning : result.warnings()) appendLog("提示：" + warning);
                        if (!appModel.isEmpty()) {
                            appList.setSelectedIndex(0);
                        } else {
                            renderSummary();
                        }
                        setStatus(result.summaries().isEmpty()
                            ? "读取完成：没有可展示的支付应用"
                            : "读取完成 · " + result.summaries().size() + " 个应用可查看");
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                        setStatus("读取被中断");
                    } catch (ExecutionException error) {
                        String message = friendly(error.getCause());
                        setStatus("读取失败：" + message);
                        summaryArea.setText("读取失败：" + message);
                    }
                }
            }.execute();
        }

        private void renderSummary() {
            if (lastResult == null) return;
            EmvCard.AppEntry selected = appList.getSelectedValue();
            if (selected == null) {
                summaryArea.setText("未选择应用。");
                return;
            }
            EmvCard.Summary summary = null;
            for (EmvCard.Summary candidate : lastResult.summaries()) {
                if (candidate.aid().equalsIgnoreCase(selected.aid())) {
                    summary = candidate;
                    break;
                }
            }
            if (summary == null) {
                StringBuilder text = new StringBuilder();
                text.append("应用：").append(selected.label() == null ? "未命名应用" : selected.label()).append('\n');
                text.append("AID：").append(selected.aid()).append("\n\n");
                text.append("该应用未能读取公开数据。\n");
                for (String warning : lastResult.warnings()) text.append("· ").append(warning).append('\n');
                summaryArea.setText(text.toString());
                summaryArea.setCaretPosition(0);
                return;
            }
            StringBuilder text = new StringBuilder();
            for (String line : EmvCard.displayLines(summary)) {
                text.append(line).append('\n');
            }
            text.append('\n').append("说明：只读取芯片公开信息；不会发起支付，也不会写卡。");
            summaryArea.setText(text.toString());
            summaryArea.setCaretPosition(0);
        }

        private void onSendApdu(ActionEvent event) {
            if (session == null) return;
            String raw = apduField.getText().trim();
            if (raw.isEmpty()) return;
            byte[] command;
            try {
                command = Hex.bytes(raw);
            } catch (IllegalArgumentException error) {
                appendLog("APDU 格式错误：" + error.getMessage());
                return;
            }
            sendButton.setEnabled(false);
            PcscService.Session current = session;
            new SwingWorker<PcscService.ApduResult, Void>() {
                @Override
                protected PcscService.ApduResult doInBackground() throws Exception {
                    return current.transmit(command, "手动 APDU");
                }

                @Override
                protected void done() {
                    sendButton.setEnabled(session != null);
                    try {
                        PcscService.ApduResult result = get();
                        appendLog("> " + Hex.string(command));
                        String data = Hex.string(result.data());
                        if (data.length() > 2000) {
                            data = data.substring(0, 2000) + "…（共 " + result.data().length + " 字节）";
                        }
                        appendLog("< " + (data.isEmpty() ? "（无数据）" : data)
                            + "  SW=" + result.status() + (result.ok() ? " 成功" : ""));
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                    } catch (ExecutionException error) {
                        appendLog("< 失败：" + friendly(error.getCause()));
                    }
                }
            }.execute();
        }

        private void checkPresence() {
            if (session == null) return;
            if (!session.isCardPresent()) {
                disconnect("卡片已离开读卡器，请放回后重新连接");
                summaryArea.setText("卡片已离开读卡器。\n\n请把卡放回读卡器，点击「连接」重新开始读取。");
            }
        }

        private void showBridgeDialog() {
            if (!PcscService.DEV) return;
            JDialog dialog = new JDialog(frame, "手机读卡（开发版）", true);
            dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

            JPanel root = new JPanel(new BorderLayout(0, 12));
            root.setBackground(BG);
            root.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

            JPanel head = new JPanel(new BorderLayout(10, 0));
            head.setOpaque(false);
            JLabel mark = new JLabel(brandMark(38));
            head.add(mark, BorderLayout.WEST);
            JPanel headText = new JPanel();
            headText.setOpaque(false);
            headText.setLayout(new BoxLayout(headText, BoxLayout.Y_AXIS));
            JLabel title = new JLabel("用手机当读卡器");
            title.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 18));
            title.setForeground(TEXT);
            JLabel subtitle = new JLabel("手机打开「设置 → 手机读卡桥接」并保持前台，然后填写这里的信息");
            subtitle.setFont(new Font("Microsoft YaHei UI", Font.PLAIN, 12));
            subtitle.setForeground(MUTED);
            headText.add(title);
            headText.add(Box.createVerticalStrut(3));
            headText.add(subtitle);
            head.add(headText, BorderLayout.CENTER);
            root.add(head, BorderLayout.NORTH);

            JPanel body = new JPanel(new BorderLayout(0, 10));
            body.setOpaque(false);

            JPanel fields = new JPanel(new GridLayout(3, 2, 10, 8));
            fields.setOpaque(false);
            JTextField hostField = new JTextField();
            hostField.setToolTipText("手机页面显示的地址，例如 192.168.43.1");
            JTextField portField = new JTextField("8848");
            JTextField tokenField = new JTextField();
            tokenField.setToolTipText("手机页面显示的 8 位配对码");
            fields.add(fieldLabel("手机地址"));
            fields.add(hostField);
            fields.add(fieldLabel("端口"));
            fields.add(portField);
            fields.add(fieldLabel("配对码"));
            fields.add(tokenField);
            body.add(fields, BorderLayout.NORTH);

            JTextArea resultArea = new JTextArea();
            resultArea.setEditable(false);
            resultArea.setLineWrap(true);
            resultArea.setWrapStyleWord(true);
            resultArea.setFont(UI);
            resultArea.setBackground(CARD);
            resultArea.setForeground(TEXT);
            resultArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            resultArea.setText("尚未读取。\n\n"
                + "用法：手机开启桥接后，把页面上的地址和配对码填到上面，点「等待手机贴卡」，"
                + "再把卡片贴近手机背面。手机会读取并回传脱敏诊断文本。\n\n"
                + "边界：电脑只能接收文本，不能发送 APDU 或指定读哪个应用；手机离开桥接页、"
                + "锁屏或切到后台都会停止监听。");
            JScrollPane scroll = new JScrollPane(resultArea);
            scroll.setBorder(BorderFactory.createLineBorder(LINE));
            scroll.getViewport().setBackground(CARD);
            body.add(scroll, BorderLayout.CENTER);

            JLabel status = new JLabel("填写手机页面上的连接信息");
            status.setFont(new Font("Microsoft YaHei UI", Font.PLAIN, 12));
            status.setForeground(MUTED);
            body.add(status, BorderLayout.SOUTH);
            root.add(body, BorderLayout.CENTER);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            actions.setOpaque(false);
            JButton scanButton = new PillButton("等待手机贴卡", true);
            JButton copyButton = new PillButton("复制结果", false);
            JButton closeButton = new PillButton("关闭", false);
            styleButton(scanButton, true);
            styleButton(copyButton, false);
            styleButton(closeButton, false);
            copyButton.setEnabled(false);
            copyButton.addActionListener(event -> {
                String text = resultArea.getText();
                if (!text.isBlank()) {
                    java.awt.datatransfer.StringSelection selection =
                        new java.awt.datatransfer.StringSelection(text);
                    java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, selection);
                    copyButton.setText("已复制");
                }
            });
            closeButton.addActionListener(event -> dialog.dispose());
            scanButton.addActionListener(event -> {
                String host = hostField.getText();
                int port = PhoneBridgeClient.parsePort(portField.getText(), 8848);
                String token = tokenField.getText().trim();
                if (host.isBlank() || token.isBlank()) {
                    status.setText("请填写手机地址与配对码");
                    status.setForeground(AMBER);
                    return;
                }
                scanButton.setEnabled(false);
                copyButton.setEnabled(false);
                hostField.setEnabled(false);
                portField.setEnabled(false);
                tokenField.setEnabled(false);
                status.setForeground(MUTED);
                status.setText("正在连接手机并等待贴卡（最长 30 秒）…");
                resultArea.setText("等待手机读卡…\n\n请保持手机停留在桥接页面，把卡片贴近手机背面。");
                new SwingWorker<PhoneBridgeClient.Result, Void>() {
                    @Override
                    protected PhoneBridgeClient.Result doInBackground() throws Exception {
                        return PhoneBridgeClient.scan(host, port, token, 30);
                    }

                    @Override
                    protected void done() {
                        scanButton.setEnabled(true);
                        hostField.setEnabled(true);
                        portField.setEnabled(true);
                        tokenField.setEnabled(true);
                        try {
                            PhoneBridgeClient.Result result = get();
                            if (result.ok()) {
                                status.setForeground(OK);
                                status.setText("读取完成 · " + result.title());
                                resultArea.setText(result.text());
                                resultArea.setCaretPosition(0);
                                summaryArea.setText(result.text());
                                summaryArea.setCaretPosition(0);
                                setStatus("手机读卡完成 · " + result.title());
                                appendLog("手机读卡完成 · " + result.title());
                                copyButton.setEnabled(true);
                            } else {
                                status.setForeground(AMBER);
                                status.setText(result.reason());
                                resultArea.setText(result.reason() + "\n\n请确认手机桥接仍在运行，且电脑与手机在同一局域网。");
                            }
                        } catch (InterruptedException error) {
                            Thread.currentThread().interrupt();
                            status.setText("等待被中断");
                        } catch (ExecutionException error) {
                            String message = friendly(error.getCause());
                            status.setForeground(AMBER);
                            status.setText("连接失败：" + message);
                            resultArea.setText("连接失败：" + message
                                + "\n\n请确认地址、端口与配对码，并检查 Windows 防火墙是否允许本程序访问局域网。");
                        }
                    }
                }.execute();
            });
            actions.add(copyButton);
            actions.add(closeButton);
            actions.add(scanButton);
            root.add(actions, BorderLayout.SOUTH);

            dialog.setContentPane(root);
            dialog.setSize(620, 560);
            dialog.setMinimumSize(new Dimension(520, 480));
            dialog.setLocationRelativeTo(frame);
            dialog.setVisible(true);
        }

        private JLabel fieldLabel(String text) {
            JLabel label = new JLabel(text);
            label.setFont(UI);
            label.setForeground(MUTED);
            return label;
        }

        private void appendLog(String line) {
            logArea.append(line + "\n");
            if (logArea.getDocument().getLength() > 120_000) {
                try {
                    logArea.getDocument().remove(0, 20_000);
                } catch (Exception ignored) {
                }
            }
            logArea.setCaretPosition(logArea.getDocument().getLength());
        }

        private void setStatus(String text) {
            statusLabel.setText(text);
        }

        private BufferedImage buildIcon() {
            BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(ACCENT_DEEP);
            g.fillRoundRect(0, 0, 64, 64, 18, 18);
            g.setColor(new Color(0xD9, 0xEF, 0xE9));
            g.fillRoundRect(47, 12, 6, 15, 3, 3);
            g.setColor(new Color(0xD7, 0xA6, 0x48));
            g.fillRoundRect(47, 31, 6, 8, 3, 3);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 36));
            String text = "阅";
            int width = g.getFontMetrics().stringWidth(text);
            g.drawString(text, (54 - width) / 2, 45);
            g.dispose();
            return image;
        }

        private ImageIcon brandMark(int size) {
            BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(ACCENT_DEEP);
            g.fillRoundRect(0, 0, size, size, Math.round(size * 0.31f), Math.round(size * 0.31f));
            g.setColor(Color.WHITE);
            g.setFont(new Font("Microsoft YaHei UI", Font.BOLD, Math.round(size * 0.52f)));
            String text = "阅";
            int width = g.getFontMetrics().stringWidth(text);
            g.drawString(text, (size - width) / 2, Math.round(size * 0.69f));
            g.dispose();
            return new ImageIcon(image);
        }

        private final class TerminalRenderer extends DefaultListCellRenderer {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof PcscService.TerminalInfo terminal) {
                    label.setText(terminal.name() + (terminal.cardPresent() ? "  ·  有卡" : ""));
                }
                return label;
            }
        }

        private final class AppRenderer extends DefaultListCellRenderer {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof EmvCard.AppEntry app) {
                    String name = app.label() == null ? "未命名应用" : app.label();
                    label.setText("<html><div style='padding:4px 2px'><b>" + escape(name)
                        + "</b><br><span style='color:#5D6B66;font-size:10px'>" + app.aid() + "</span></div></html>");
                    label.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
                }
                return label;
            }

            private String escape(String text) {
                return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
            }
        }
    }

    private static final class PillButton extends JButton {
        private boolean primary;
        private boolean hover;

        PillButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
            setFont(UI_BOLD);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent event) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    hover = false;
                    repaint();
                }
            });
        }

        void setPrimary(boolean primary) {
            this.primary = primary;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            size.height = Math.max(35, size.height);
            return size;
        }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            boolean pressed = getModel().isArmed() && getModel().isPressed();
            Color fill;
            Color border;
            Color ink;
            if (primary) {
                if (!isEnabled()) {
                    fill = new Color(0xE9, 0xF0, 0xEC);
                    border = LINE;
                    ink = new Color(0x8A, 0x99, 0x93);
                } else {
                    fill = hover || pressed ? ACCENT_DEEP : ACCENT;
                    border = fill;
                    ink = Color.WHITE;
                }
            } else {
                if (!isEnabled()) {
                    fill = INSET;
                    border = LINE;
                    ink = new Color(0x9A, 0xA6, 0xA0);
                } else {
                    fill = hover || pressed ? ACCENT_SOFT : CARD;
                    border = hover || pressed ? ACCENT : LINE;
                    ink = TEXT;
                }
            }
            g.setColor(fill);
            g.fillRoundRect(0, 0, width, height, 11, 11);
            g.setColor(border);
            g.drawRoundRect(0, 0, width - 1, height - 1, 11, 11);
            if (hasFocus()) {
                g.setColor(ACCENT_SOFT);
                g.drawRoundRect(2, 2, width - 5, height - 5, 9, 9);
            }
            g.setFont(getFont());
            g.setColor(ink);
            FontMetrics metrics = g.getFontMetrics();
            String text = getText();
            int x = (width - metrics.stringWidth(text)) / 2;
            int y = (height - metrics.getHeight()) / 2 + metrics.getAscent();
            g.drawString(text, x, y);
            g.dispose();
        }
    }
}
