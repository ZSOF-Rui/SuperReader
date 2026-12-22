import Foundation

struct PassportSummary: Equatable {
    let ldsVersion: String?
    let unicodeVersion: String?
    let dataGroups: [Int]
    let rawHex: String

    var dataGroupText: String {
        guard !dataGroups.isEmpty else { return "未声明" }
        return dataGroups.map { "DG\($0)" }.joined(separator: "、")
    }
}

enum PassportEfCom {
    static func parse(_ data: Data) -> PassportSummary? {
        guard let nodes = try? Tlv.parse(data), !nodes.isEmpty else { return nil }

        let lds = Tlv.find(0x5F01, in: nodes)?.value
        let unicode = Tlv.find(0x5F36, in: nodes)?.value
        let groupList = Tlv.find(0x5C, in: nodes)?.value
        guard lds != nil || unicode != nil || groupList != nil else { return nil }

        return PassportSummary(
            ldsVersion: version(lds),
            unicodeVersion: version(unicode),
            dataGroups: decodeDataGroups(groupList),
            rawHex: Hex.string(data)
        )
    }

    static func version(_ data: Data?) -> String? {
        guard let data, data.count == 4 || data.count == 6,
              let text = String(data: data, encoding: .ascii),
              text.allSatisfy(\.isNumber) else { return nil }

        let characters = Array(text)
        var parts: [String] = []
        var index = 0
        while index < characters.count {
            let end = index + 1
            let part = String(characters[index...end])
            guard let number = Int(part) else { return nil }
            parts.append(String(number))
            index += 2
        }
        return parts.joined(separator: ".")
    }

    static func decodeDataGroups(_ data: Data?) -> [Int] {
        guard let data else { return [] }
        var groups: [Int] = []
        for (byteIndex, byte) in data.enumerated() {
            for bit in 0..<8 {
                let mask = UInt8(0x80) >> bit
                if byte & mask != 0 {
                    groups.append(byteIndex * 8 + bit + 1)
                }
            }
        }
        return groups
    }
}
