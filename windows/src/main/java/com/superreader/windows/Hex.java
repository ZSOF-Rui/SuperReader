package com.superreader.windows;

import java.util.Locale;

public final class Hex {
    private static final char[] DIGITS = "0123456789ABCDEF".toCharArray();

    private Hex() {
    }

    public static byte[] bytes(String hex) {
        if (hex == null) return new byte[0];
        String clean = hex.replaceAll("[^0-9A-Fa-f]", "");
        if (clean.length() % 2 != 0) {
            throw new IllegalArgumentException("十六进制长度必须为偶数");
        }
        byte[] out = new byte[clean.length() / 2];
        for (int i = 0; i < out.length; i++) {
            int hi = Character.digit(clean.charAt(i * 2), 16);
            int lo = Character.digit(clean.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) throw new IllegalArgumentException("包含非十六进制字符");
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }

    public static String string(byte[] data) {
        if (data == null) return "";
        StringBuilder out = new StringBuilder(data.length * 2);
        for (byte b : data) {
            out.append(DIGITS[(b >> 4) & 0x0F]).append(DIGITS[b & 0x0F]);
        }
        return out.toString();
    }

    public static String ascii(byte[] data) {
        if (data == null) return "";
        StringBuilder out = new StringBuilder(data.length);
        for (byte b : data) {
            int value = b & 0xFF;
            out.append(value >= 0x20 && value < 0x7F ? (char) value : ' ');
        }
        return out.toString().trim();
    }

    public static String bcd(byte[] data) {
        if (data == null) return "";
        StringBuilder out = new StringBuilder(data.length * 2);
        for (byte b : data) {
            int hi = (b >> 4) & 0x0F;
            int lo = b & 0x0F;
            out.append(hi <= 9 ? (char) ('0' + hi) : '?');
            out.append(lo <= 9 ? (char) ('0' + lo) : '?');
        }
        return out.toString();
    }

    public static String tag(int tag) {
        if (tag <= 0xFF) return String.format(Locale.ROOT, "%02X", tag);
        if (tag <= 0xFFFF) return String.format(Locale.ROOT, "%04X", tag);
        if (tag <= 0xFFFFFF) return String.format(Locale.ROOT, "%06X", tag);
        return String.format(Locale.ROOT, "%08X", tag);
    }

    public static String maskNumber(String pan) {
        if (pan == null) return "芯片未公开";
        if (pan.length() < 10) return "****";
        return pan.substring(0, 6) + " **** " + pan.substring(pan.length() - 4);
    }
}
