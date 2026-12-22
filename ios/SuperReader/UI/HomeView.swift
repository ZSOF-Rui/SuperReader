import SwiftUI

struct HomeView: View {
    @StateObject private var reader = PassportNfcReader()

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                header
                nfcCard
                if case let .success(summary) = reader.state {
                    resultCard(summary)
                }
                scopeCard
                footer
            }
            .padding(.horizontal, 20)
            .padding(.top, 18)
            .padding(.bottom, 28)
            .frame(maxWidth: 720)
            .frame(maxWidth: .infinity)
        }
        .background(Palette.background.ignoresSafeArea())
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                Text("卡阅")
                    .font(.system(size: 32, weight: .bold))
                    .foregroundStyle(Palette.text)
                Spacer(minLength: 8)
                Badge(text: "只读 · 不写卡")
                Badge(text: "不联网")
            }
            Text("iOS 预览 1.0.0 · 读取电子护照的公开目录")
                .font(.system(size: 14))
                .foregroundStyle(Palette.secondary)
        }
    }

    private var nfcCard: some View {
        Card(title: "NFC 读取") {
            VStack(alignment: .leading, spacing: 14) {
                HStack(spacing: 12) {
                    Image(systemName: "wave.3.right")
                        .font(.system(size: 22, weight: .semibold))
                        .foregroundStyle(.white)
                        .frame(width: 44, height: 44)
                        .background(Palette.primary)
                        .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                    VStack(alignment: .leading, spacing: 3) {
                        Text(stateTitle)
                            .font(.system(size: 16, weight: .semibold))
                            .foregroundStyle(Palette.text)
                        Text(stateDetail)
                            .font(.system(size: 13))
                            .foregroundStyle(Palette.secondary)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }

                if reader.isBusy {
                    ProgressView()
                        .tint(Palette.primary)
                }

                Button {
                    reader.start()
                } label: {
                    Text(reader.isBusy ? "正在读取…" : "开始扫描")
                        .font(.system(size: 16, weight: .semibold))
                        .frame(maxWidth: .infinity)
                        .frame(height: 50)
                        .background(Palette.primary)
                        .foregroundStyle(.white)
                        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
                .buttonStyle(.plain)
                .disabled(reader.isBusy)
                .opacity(reader.isBusy ? 0.55 : 1)

                if case let .failure(message) = reader.state {
                    Text(message)
                        .font(.system(size: 13))
                        .foregroundStyle(Palette.danger)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
        }
    }

    private func resultCard(_ summary: PassportSummary) -> some View {
        Card(title: "证件目录") {
            VStack(alignment: .leading, spacing: 12) {
                InfoRow(label: "LDS 版本", value: summary.ldsVersion ?? "未声明")
                Divider().overlay(Palette.border)
                InfoRow(label: "Unicode 版本", value: summary.unicodeVersion ?? "未声明")
                Divider().overlay(Palette.border)
                InfoRow(label: "数据组", value: summary.dataGroupText)

                VStack(alignment: .leading, spacing: 6) {
                    Text("EF.COM 原始数据")
                        .font(.system(size: 12, weight: .medium))
                        .foregroundStyle(Palette.secondary)
                    Text(summary.rawHex)
                        .font(.system(size: 12, design: .monospaced))
                        .foregroundStyle(Palette.text)
                        .textSelection(.enabled)
                        .fixedSize(horizontal: false, vertical: true)
                        .padding(10)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(Palette.background)
                        .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                }

                Text("仅读取公开目录。未进行 BAC/PACE 认证，未读取姓名、证号、照片等个人资料。")
                    .font(.system(size: 12))
                    .foregroundStyle(Palette.secondary)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }

    private var scopeCard: some View {
        Card(title: "本版范围") {
            VStack(alignment: .leading, spacing: 10) {
                ScopeLine(symbol: "checkmark.circle.fill", tint: Palette.success, text: "电子护照 / ICAO 9303 证件的公开目录")
                ScopeLine(symbol: "xmark.circle.fill", tint: Palette.danger, text: "银行卡、交通卡：Apple 不允许 App 选择支付类 AID")
                ScopeLine(symbol: "xmark.circle.fill", tint: Palette.danger, text: "MIFARE Classic：iPhone 不开放此协议")
                ScopeLine(symbol: "info.circle.fill", tint: Palette.secondary, text: "需要 iPhone 8 或更新机型、iOS 16 及以上、实体证件")
            }
        }
    }

    private var footer: some View {
        Text("卡阅 · Android / Windows / iOS 同一只读原则：不写卡、不联网、不上传。")
            .font(.system(size: 12))
            .foregroundStyle(Palette.secondary)
            .padding(.top, 4)
    }

    private var stateTitle: String {
        switch reader.state {
        case .idle: return "等待扫描"
        case .scanning: return "请贴近证件"
        case .reading: return "正在读取"
        case .success: return "读取完成"
        case .failure: return "读取失败"
        }
    }

    private var stateDetail: String {
        switch reader.state {
        case .idle:
            return "把电子护照封面贴在 iPhone 顶部，然后开始扫描。"
        case .scanning:
            return "保持证件不动，直到系统提示完成。"
        case .reading:
            return "正在读取 EF.COM 中的公开目录信息。"
        case .success:
            return "已读取证件的数据组清单。"
        case .failure:
            return "请取下证件后重试；仍失败可换一张电子护照。"
        }
    }
}

private enum Palette {
    static let background = Color(red: 0.957, green: 0.969, blue: 0.984)
    static let primary = Color(red: 0.145, green: 0.388, blue: 0.922)
    static let text = Color(red: 0.059, green: 0.090, blue: 0.165)
    static let secondary = Color(red: 0.392, green: 0.455, blue: 0.545)
    static let border = Color(red: 0.886, green: 0.910, blue: 0.941)
    static let success = Color(red: 0.086, green: 0.639, blue: 0.290)
    static let danger = Color(red: 0.863, green: 0.149, blue: 0.149)
}

private struct Card<Content: View>: View {
    let title: String
    let content: Content

    init(title: String, @ViewBuilder content: () -> Content) {
        self.title = title
        self.content = content()
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(title)
                .font(.system(size: 17, weight: .semibold))
                .foregroundStyle(Palette.text)
            content
        }
        .padding(18)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color.white)
        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
                .stroke(Palette.border, lineWidth: 1)
        )
    }
}

private struct Badge: View {
    let text: String

    var body: some View {
        Text(text)
            .font(.system(size: 11, weight: .medium))
            .foregroundStyle(Palette.primary)
            .padding(.horizontal, 8)
            .padding(.vertical, 4)
            .background(Palette.primary.opacity(0.08))
            .clipShape(Capsule())
    }
}

private struct InfoRow: View {
    let label: String
    let value: String

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Text(label)
                .font(.system(size: 13))
                .foregroundStyle(Palette.secondary)
                .frame(width: 88, alignment: .leading)
            Text(value)
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(Palette.text)
                .frame(maxWidth: .infinity, alignment: .leading)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}

private struct ScopeLine: View {
    let symbol: String
    let tint: Color
    let text: String

    var body: some View {
        HStack(alignment: .top, spacing: 10) {
            Image(systemName: symbol)
                .font(.system(size: 15, weight: .semibold))
                .foregroundStyle(tint)
                .frame(width: 20, height: 20)
            Text(text)
                .font(.system(size: 13))
                .foregroundStyle(Palette.text)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}
