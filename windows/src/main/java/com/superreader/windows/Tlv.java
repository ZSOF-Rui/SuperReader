package com.superreader.windows;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Tlv {
    private Tlv() {
    }

    public static final class Node {
        public final int tag;
        public final byte[] value;
        public final List<Node> children;

        Node(int tag, byte[] value, List<Node> children) {
            this.tag = tag;
            this.value = value;
            this.children = children;
        }

        public boolean isConstructed() {
            return !children.isEmpty() || (tag & 0x20) != 0;
        }
    }

    public static final class DolEntry {
        public final int tag;
        public final int length;
        public final int offset;

        DolEntry(int tag, int length, int offset) {
            this.tag = tag;
            this.length = length;
            this.offset = offset;
        }
    }

    public static List<Node> parse(byte[] data) {
        List<Node> out = new ArrayList<>();
        int[] cursor = {0};
        while (cursor[0] < data.length) {
            Node node = parseOne(data, cursor, 0);
            if (node == null) break;
            out.add(node);
        }
        return out;
    }

    private static Node parseOne(byte[] data, int[] cursor, int depth) {
        if (depth > 8) return null;
        int start = cursor[0];
        if (start + 2 > data.length) return null;
        int index = start;
        int first = data[index++] & 0xFF;
        int tag = first;
        if ((first & 0x1F) == 0x1F) {
            int count = 1;
            while (index < data.length && count < 4) {
                int b = data[index++] & 0xFF;
                tag = (tag << 8) | b;
                count++;
                if ((b & 0x80) == 0) break;
            }
        }
        if (index >= data.length) return null;
        int lengthByte = data[index++] & 0xFF;
        int length;
        if (lengthByte < 0x80) {
            length = lengthByte;
        } else {
            int count = lengthByte & 0x7F;
            if (count == 0 || count > 3 || index + count > data.length) return null;
            length = 0;
            for (int i = 0; i < count; i++) {
                length = (length << 8) | (data[index++] & 0xFF);
            }
        }
        if (length < 0 || index + length > data.length) return null;
        byte[] value = new byte[length];
        System.arraycopy(data, index, value, 0, length);
        int end = index + length;
        List<Node> children = ((first & 0x20) != 0 && length > 0)
            ? parse(value)
            : new ArrayList<>();
        cursor[0] = end;
        return new Node(tag, value, children);
    }

    public static List<Node> walk(List<Node> nodes) {
        List<Node> out = new ArrayList<>();
        for (Node node : nodes) {
            out.add(node);
            if (!node.children.isEmpty()) out.addAll(walk(node.children));
        }
        return out;
    }

    public static byte[] first(List<Node> nodes, int tag) {
        for (Node node : walk(nodes)) {
            if (node.tag == tag) return node.value;
        }
        return null;
    }

    public static Map<Integer, byte[]> values(List<Node> nodes) {
        Map<Integer, byte[]> out = new LinkedHashMap<>();
        for (Node node : walk(nodes)) {
            if (node.children.isEmpty()) out.putIfAbsent(node.tag, node.value);
        }
        return out;
    }

    public static List<DolEntry> parseDol(byte[] data) {
        List<DolEntry> out = new ArrayList<>();
        int index = 0;
        int offset = 0;
        while (index < data.length) {
            int first = data[index++] & 0xFF;
            int tag = first;
            if ((first & 0x1F) == 0x1F) {
                while (index < data.length) {
                    int b = data[index++] & 0xFF;
                    tag = (tag << 8) | b;
                    if ((b & 0x80) == 0) break;
                }
            }
            if (index >= data.length) return List.of();
            int length = data[index++] & 0xFF;
            if (length > 0x7F) return List.of();
            out.add(new DolEntry(tag, length, offset));
            offset += length;
        }
        return out;
    }

    public static byte[] selectAid(String aidHex) {
        byte[] aid = Hex.bytes(aidHex);
        if (aid.length == 0 || aid.length > 16) throw new IllegalArgumentException("AID 长度必须在 1–16 字节之间");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(0x00);
        out.write(0xA4);
        out.write(0x04);
        out.write(0x00);
        out.write(aid.length);
        out.writeBytes(aid);
        out.write(0x00);
        return out.toByteArray();
    }

    public static byte[] readRecord(int sfi, int record) {
        if (sfi < 1 || sfi > 30) throw new IllegalArgumentException("SFI 必须在 1–30 之间");
        if (record < 1 || record > 255) throw new IllegalArgumentException("记录号必须在 1–255 之间");
        return new byte[]{
            0x00, (byte) 0xB2, (byte) record,
            (byte) (((sfi & 0x1F) << 3) | 0x04), 0x00
        };
    }

    public static byte[] getData(int tag) {
        return new byte[]{
            (byte) 0x80, (byte) 0xCA,
            (byte) ((tag >> 8) & 0xFF), (byte) (tag & 0xFF), 0x00
        };
    }
}
