import Foundation

struct TlvNode: Equatable {
    let tag: UInt32
    let value: Data
    let children: [TlvNode]
}

enum TlvError: Error, Equatable {
    case truncated
    case unsupportedLength
    case tooManyTagBytes
}

enum Tlv {
    static func parse(_ data: Data) throws -> [TlvNode] {
        var parser = Parser(data: data)
        return try parser.parseAll()
    }

    static func find(_ tag: UInt32, in nodes: [TlvNode]) -> TlvNode? {
        for node in nodes {
            if node.tag == tag { return node }
            if let match = find(tag, in: node.children) { return match }
        }
        return nil
    }

    private struct Parser {
        let bytes: [UInt8]
        var index = 0

        init(data: Data) {
            bytes = Array(data)
        }

        mutating func parseAll() throws -> [TlvNode] {
            var nodes: [TlvNode] = []
            while index < bytes.count {
                nodes.append(try parseOne())
            }
            return nodes
        }

        mutating func parseOne() throws -> TlvNode {
            let (tag, firstByte) = try readTag()
            let length = try readLength()
            guard index + length <= bytes.count else { throw TlvError.truncated }
            let value = Data(bytes[index..<(index + length)])
            index += length

            var children: [TlvNode] = []
            if (firstByte & 0x20) != 0, !value.isEmpty {
                var childParser = Parser(data: value)
                children = (try? childParser.parseAll()) ?? []
            }
            return TlvNode(tag: tag, value: value, children: children)
        }

        mutating func readTag() throws -> (UInt32, UInt8) {
            guard index < bytes.count else { throw TlvError.truncated }
            let firstByte = bytes[index]
            index += 1
            var tag = UInt32(firstByte)

            if (firstByte & 0x1F) == 0x1F {
                var count = 1
                while true {
                    guard index < bytes.count else { throw TlvError.truncated }
                    let next = bytes[index]
                    index += 1
                    tag = (tag << 8) | UInt32(next)
                    count += 1
                    if (next & 0x80) == 0 { break }
                    if count >= 4 { throw TlvError.tooManyTagBytes }
                }
            }
            return (tag, firstByte)
        }

        mutating func readLength() throws -> Int {
            guard index < bytes.count else { throw TlvError.truncated }
            let firstByte = bytes[index]
            index += 1

            if (firstByte & 0x80) == 0 { return Int(firstByte) }

            let count = Int(firstByte & 0x7F)
            guard count >= 1, count <= 4 else { throw TlvError.unsupportedLength }
            guard index + count <= bytes.count else { throw TlvError.truncated }

            var length = 0
            for _ in 0..<count {
                length = (length << 8) | Int(bytes[index])
                index += 1
            }
            return length
        }
    }
}

enum Hex {
    static func string(_ data: Data) -> String {
        data.map { String(format: "%02X", $0) }.joined(separator: " ")
    }

    static func data(_ string: String) -> Data? {
        let cleaned = string
            .replacingOccurrences(of: " ", with: "")
            .replacingOccurrences(of: "\n", with: "")
        guard cleaned.count % 2 == 0 else { return nil }

        var result = Data(capacity: cleaned.count / 2)
        var index = cleaned.startIndex
        while index < cleaned.endIndex {
            let next = cleaned.index(index, offsetBy: 2)
            guard let byte = UInt8(cleaned[index..<next], radix: 16) else { return nil }
            result.append(byte)
            index = next
        }
        return result
    }
}
