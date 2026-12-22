import Combine
import CoreNFC
import Foundation

final class PassportNfcReader: NSObject, ObservableObject {
    enum State: Equatable {
        case idle
        case scanning
        case reading
        case success(PassportSummary)
        case failure(String)
    }

    @Published private(set) var state: State = .idle

    private var session: NFCTagReaderSession?

    var isBusy: Bool {
        switch state {
        case .scanning, .reading: return true
        default: return false
        }
    }

    func start() {
        guard NFCTagReaderSession.readingAvailable else {
            publish(.failure("这台 iPhone 不支持 NFC，或系统版本过低。需要 iPhone 8 及以后机型与 iOS 16 及以上。"))
            return
        }

        let session = NFCTagReaderSession(pollingOption: [.iso14443], delegate: self, queue: .main)
        session.alertMessage = "把电子护照封面贴在 iPhone 顶部。"
        self.session = session
        publish(.scanning)
        session.begin()
    }

    private func publish(_ next: State) {
        if Thread.isMainThread {
            state = next
        } else {
            DispatchQueue.main.async { [weak self] in
                self?.state = next
            }
        }
    }

    private func finish(_ session: NFCTagReaderSession, _ next: State, alert: String) {
        publish(next)
        session.alertMessage = alert
        session.invalidate()
        self.session = nil
    }

    private func fail(_ session: NFCTagReaderSession, _ message: String) {
        publish(.failure(message))
        session.invalidate(errorMessage: message)
        self.session = nil
    }

    private func read(tag: NFCISO7816Tag, session: NFCTagReaderSession) async {
        do {
            guard let aid = Hex.data("A0000002471001") else { throw ReaderError.badCommand }
            let selectAid = NFCISO7816APDU(
                instructionClass: 0x00,
                instructionCode: 0xA4,
                p1Parameter: 0x04,
                p2Parameter: 0x00,
                data: aid,
                expectedResponseLength: 256
            )
            let aidResponse = try await send(selectAid, to: tag)
            guard aidResponse.isSuccess else {
                throw ReaderError.status(aidResponse.sw1, aidResponse.sw2, "选择护照应用")
            }

            let selectEfCom = NFCISO7816APDU(
                instructionClass: 0x00,
                instructionCode: 0xA4,
                p1Parameter: 0x02,
                p2Parameter: 0x0C,
                data: Data([0x01, 0x1E]),
                expectedResponseLength: -1
            )
            let efResponse = try await send(selectEfCom, to: tag)
            guard efResponse.isSuccess else {
                throw ReaderError.status(efResponse.sw1, efResponse.sw2, "选择 EF.COM")
            }

            let efCom = try await readBinary(tag: tag)
            guard let summary = PassportEfCom.parse(efCom) else { throw ReaderError.unsupportedFile }
            finish(session, .success(summary), alert: "读取完成。")
        } catch {
            fail(session, friendlyMessage(error))
        }
    }

    private func readBinary(tag: NFCISO7816Tag) async throws -> Data {
        func readCommand(le: Int) -> NFCISO7816APDU {
            NFCISO7816APDU(
                instructionClass: 0x00,
                instructionCode: 0xB0,
                p1Parameter: 0x00,
                p2Parameter: 0x00,
                data: Data(),
                expectedResponseLength: le
            )
        }

        var response = try await send(readCommand(le: 256), to: tag)
        if response.sw1 == 0x6C {
            response = try await send(readCommand(le: responseLength(response.sw2)), to: tag)
        }

        var payload = response.data
        if response.sw1 == 0x61 {
            let getResponse = NFCISO7816APDU(
                instructionClass: 0x00,
                instructionCode: 0xC0,
                p1Parameter: 0x00,
                p2Parameter: 0x00,
                data: Data(),
                expectedResponseLength: responseLength(response.sw2)
            )
            let more = try await send(getResponse, to: tag)
            payload.append(more.data)
            response = more
        }

        guard response.isSuccess else {
            throw ReaderError.status(response.sw1, response.sw2, "读取 EF.COM")
        }
        return payload
    }

    private func responseLength(_ sw2: UInt8) -> Int {
        sw2 == 0 ? 256 : Int(sw2)
    }

    private func send(_ apdu: NFCISO7816APDU, to tag: NFCISO7816Tag) async throws -> ApduResponse {
        try await withCheckedThrowingContinuation { continuation in
            tag.sendCommand(apdu: apdu) { data, sw1, sw2, error in
                if let error {
                    continuation.resume(throwing: error)
                } else {
                    continuation.resume(returning: ApduResponse(data: data, sw1: sw1, sw2: sw2))
                }
            }
        }
    }

    private func friendlyMessage(_ error: Error) -> String {
        if let readerError = error as? ReaderError, let message = readerError.errorDescription {
            return message
        }
        if let nfcError = error as? NFCReaderError {
            switch nfcError.code {
            case .readerSessionInvalidationErrorUserCanceled:
                return "已取消扫描。"
            case .readerSessionInvalidationErrorSessionTimeout:
                return "扫描超时，请把证件贴近后重试。"
            case .readerSessionInvalidationErrorSystemIsBusy:
                return "NFC 正被其他 App 使用，请稍后重试。"
            case .readerSessionInvalidationErrorSessionTerminatedUnexpectedly:
                return "NFC 会话意外结束，请重试。"
            case .readerSessionInvalidationErrorFirstNDEFTagRead:
                return "请使用电子护照，不要使用普通 NDEF 标签。"
            default:
                break
            }
        }
        return error.localizedDescription
    }
}

extension PassportNfcReader: NFCTagReaderSessionDelegate {
    func tagReaderSessionDidBecomeActive(_ session: NFCTagReaderSession) {}

    func tagReaderSession(_ session: NFCTagReaderSession, didInvalidateWithError error: Error) {
        self.session = nil
        if case .success = state { return }
        if case .failure = state { return }

        if let nfcError = error as? NFCReaderError,
           nfcError.code == .readerSessionInvalidationErrorUserCanceled {
            publish(.idle)
            return
        }
        publish(.failure("NFC 会话结束：\(error.localizedDescription)"))
    }

    func tagReaderSession(_ session: NFCTagReaderSession, didDetect tags: [NFCTag]) {
        guard tags.count == 1 else {
            session.invalidate(errorMessage: "一次只放一张证件。")
            return
        }
        guard case let .iso7816(tag) = tags[0] else {
            session.invalidate(errorMessage: "这张卡不是 ISO 7816 证件。")
            return
        }

        session.connect(to: tags[0]) { [weak self] error in
            guard let self else { return }
            if let error {
                self.fail(session, "连接证件失败：\(error.localizedDescription)")
                return
            }
            self.publish(.reading)
            Task { await self.read(tag: tag, session: session) }
        }
    }
}

private struct ApduResponse {
    let data: Data
    let sw1: UInt8
    let sw2: UInt8

    var isSuccess: Bool { sw1 == 0x90 && sw2 == 0x00 }
}

private enum ReaderError: LocalizedError {
    case badCommand
    case status(UInt8, UInt8, String)
    case unsupportedFile

    var errorDescription: String? {
        switch self {
        case .badCommand:
            return "内部 APDU 构造失败。"
        case let .status(sw1, sw2, step):
            let code = String(format: "%02X%02X", sw1, sw2)
            switch code {
            case "6A81":
                return "\(step)失败：证件不支持此功能（\(code)）。"
            case "6A82":
                return "\(step)失败：没有找到电子护照应用（\(code)）。请确认是带芯片的电子护照。"
            case "6982":
                return "\(step)失败：证件要求安全认证（\(code)）。本版未实现 BAC/PACE。"
            case "6985":
                return "\(step)失败：证件当前状态不允许读取（\(code)）。"
            case "6A86":
                return "\(step)失败：证件不接受该参数（\(code)）。"
            default:
                return "\(step)失败：证件返回 \(code)。"
            }
        case .unsupportedFile:
            return "EF.COM 内容无法解析，这张卡可能不是 ICAO 9303 电子护照。"
        }
    }
}
