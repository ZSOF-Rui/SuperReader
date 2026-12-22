package com.superreader.windows;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 开发版专用的手机读卡客户端：只发起只读 /scan 长轮询，接收脱敏诊断文本。
 * 不发送 APDU，也不提供任何写卡路径。
 */
public final class PhoneBridgeClient {

    public static final class Result {
        private final boolean ok;
        private final String title;
        private final String text;
        private final String reason;

        private Result(boolean ok, String title, String text, String reason) {
            this.ok = ok;
            this.title = title;
            this.text = text;
            this.reason = reason;
        }

        public boolean ok() {
            return ok;
        }

        public String title() {
            return title;
        }

        public String text() {
            return text;
        }

        public String reason() {
            return reason;
        }
    }

    private PhoneBridgeClient() {
    }

    public static Result scan(String host, int port, String token, int timeoutSeconds) throws IOException {
        String cleanHost = normalizeHost(host);
        if (cleanHost.isBlank()) throw new IllegalArgumentException("请填写手机地址，例如 192.168.43.1");
        if (port < 1 || port > 65535) throw new IllegalArgumentException("端口应在 1–65535 之间");
        if (token == null || !token.trim().toUpperCase().matches("[A-Z2-9]{8}")) {
            throw new IllegalArgumentException("配对码应为手机页面显示的 8 位字符");
        }
        int wait = Math.max(5, Math.min(55, timeoutSeconds));
        String url = "http://" + cleanHost + ":" + port + "/scan?timeout=" + wait;
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(8_000);
        connection.setReadTimeout((wait + 12) * 1_000);
        connection.setRequestProperty("X-SuperReader-Token", token.trim().toUpperCase());
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("User-Agent", "SuperReaderWindows/" + PcscService.VERSION);
        connection.setUseCaches(false);

        int code = connection.getResponseCode();
        String body = readBody(code >= 400 ? connection.getErrorStream() : connection.getInputStream());
        try {
            if (code == 401) {
                return new Result(false, "", "", "配对码不正确，请对照手机页面重新输入");
            }
            if (code == 403) {
                return new Result(false, "", "", "手机只接受同一局域网内的请求");
            }
            if (code == 409) {
                return new Result(false, "", "", "手机正在处理另一个读卡请求，请稍后重试");
            }
            if (code == 503) {
                return new Result(false, "", "", "手机桥接已停止，请回到手机页面重新开启");
            }
            if (code != 200) {
                return new Result(false, "", "", "手机返回 HTTP " + code);
            }
            Map<String, String> json = parseObject(body);
            if (!"true".equals(json.get("ok"))) {
                String reason = json.getOrDefault("reason", "");
                return new Result(false, "", "", switch (reason) {
                    case "timeout" -> "等待超时：手机没有读到卡片，请确认卡片已贴好";
                    case "stopped" -> "手机桥接已停止";
                    case "read-failed" -> "手机读卡失败，请重新贴卡";
                    case "busy" -> "手机正在处理另一个读卡请求";
                    default -> "手机返回：" + (reason.isBlank() ? "未知结果" : reason);
                });
            }
            return new Result(
                true,
                json.getOrDefault("title", "未命名卡片"),
                json.getOrDefault("text", ""),
                ""
            );
        } finally {
            connection.disconnect();
        }
    }

    public static String normalizeHost(String raw) {
        if (raw == null) return "";
        String value = raw.trim();
        if (value.startsWith("http://")) value = value.substring(7);
        if (value.startsWith("https://")) value = value.substring(8);
        int slash = value.indexOf('/');
        if (slash >= 0) value = value.substring(0, slash);
        int colon = value.indexOf(':');
        if (colon > 0 && value.indexOf(']') < 0) value = value.substring(0, colon);
        return value.trim();
    }

    public static int parsePort(String raw, int fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            int value = Integer.parseInt(raw.trim());
            return value > 0 && value <= 65535 ? value : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String readBody(InputStream input) throws IOException {
        if (input == null) return "";
        try (InputStream stream = input; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = stream.read(buffer)) >= 0) {
                output.write(buffer, 0, read);
                if (output.size() > 2_000_000) break;
            }
            return output.toString(StandardCharsets.UTF_8);
        }
    }

    static Map<String, String> parseObject(String json) {
        Map<String, String> values = new LinkedHashMap<>();
        int[] index = {0};
        skipSpace(json, index);
        if (index[0] >= json.length() || json.charAt(index[0]) != '{') return values;
        index[0]++;
        while (index[0] < json.length()) {
            skipSpace(json, index);
            if (index[0] >= json.length()) break;
            if (json.charAt(index[0]) == '}') {
                index[0]++;
                break;
            }
            if (json.charAt(index[0]) == ',') {
                index[0]++;
                continue;
            }
            String key = readString(json, index);
            skipSpace(json, index);
            if (index[0] >= json.length() || json.charAt(index[0]) != ':') break;
            index[0]++;
            skipSpace(json, index);
            String value;
            if (index[0] < json.length() && json.charAt(index[0]) == '"') {
                value = readString(json, index);
            } else {
                int start = index[0];
                while (index[0] < json.length()) {
                    char c = json.charAt(index[0]);
                    if (c == ',' || c == '}') break;
                    index[0]++;
                }
                value = json.substring(start, index[0]).trim();
            }
            values.put(key, value);
        }
        return values;
    }

    private static String readString(String json, int[] index) {
        if (index[0] >= json.length() || json.charAt(index[0]) != '"') return "";
        index[0]++;
        StringBuilder text = new StringBuilder();
        while (index[0] < json.length()) {
            char c = json.charAt(index[0]++);
            if (c == '"') break;
            if (c != '\\') {
                text.append(c);
                continue;
            }
            if (index[0] >= json.length()) break;
            char escape = json.charAt(index[0]++);
            switch (escape) {
                case '"', '\\', '/' -> text.append(escape);
                case 'b' -> text.append('\b');
                case 'f' -> text.append('\f');
                case 'n' -> text.append('\n');
                case 'r' -> text.append('\r');
                case 't' -> text.append('\t');
                case 'u' -> {
                    if (index[0] + 4 <= json.length()) {
                        try {
                            text.append((char) Integer.parseInt(json.substring(index[0], index[0] + 4), 16));
                        } catch (NumberFormatException ignored) {
                        }
                        index[0] += 4;
                    }
                }
                default -> text.append(escape);
            }
        }
        return text.toString();
    }

    private static void skipSpace(String json, int[] index) {
        while (index[0] < json.length() && Character.isWhitespace(json.charAt(index[0]))) {
            index[0]++;
        }
    }
}
