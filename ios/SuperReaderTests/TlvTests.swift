import XCTest
@testable import SuperReader

final class TlvTests: XCTestCase {
    private let efComHex = "5F0104303130375F36063034303030305C02C006"

    func testParsesEfComDirectory() throws {
        let data = try XCTUnwrap(Hex.data(efComHex))
        let summary = PassportEfCom.parse(data)

        XCTAssertEqual(summary?.ldsVersion, "1.7")
        XCTAssertEqual(summary?.unicodeVersion, "4.0.0")
        XCTAssertEqual(summary?.dataGroups, [1, 2, 14, 15])
        XCTAssertEqual(summary?.dataGroupText, "DG1、DG2、DG14、DG15")
    }

    func testParsesNestedConstructedTag() throws {
        let data = try XCTUnwrap(Hex.data("6F0B5F0104303130375C02C006"))
        let nodes = try Tlv.parse(data)

        XCTAssertEqual(nodes.count, 1)
        XCTAssertEqual(nodes[0].tag, 0x6F)
        XCTAssertEqual(nodes[0].children.count, 2)
        XCTAssertEqual(Tlv.find(0x5F01, in: nodes)?.value, Hex.data("30313037"))
    }

    func testRejectsTruncatedValue() throws {
        let data = try XCTUnwrap(Hex.data("5F0104FF"))
        XCTAssertThrowsError(try Tlv.parse(data))
    }

    func testRejectsInvalidHex() {
        XCTAssertNil(Hex.data("5G"))
        XCTAssertNil(Hex.data("ABC"))
    }

    func testDataGroupBitmap() {
        XCTAssertEqual(PassportEfCom.decodeDataGroups(Hex.data("8001")), [1, 16])
        XCTAssertEqual(PassportEfCom.decodeDataGroups(Hex.data("C006")), [1, 2, 14, 15])
    }

    func testVersionRejectsNonNumeric() {
        XCTAssertNil(PassportEfCom.version(Hex.data("31312E37")))
        XCTAssertNil(PassportEfCom.version(Hex.data("3031")))
    }
}
