package com.superreader.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.superreader.app.BuildConfig
import com.superreader.app.ui.components.AccordionPanel
import com.superreader.app.ui.components.Panel
import com.superreader.app.ui.components.SectionHeader
import com.superreader.app.ui.components.SimpleTopBar
import com.superreader.app.ui.theme.Amber
import com.superreader.app.ui.theme.Ink
import com.superreader.app.ui.theme.InkSecondary
import com.superreader.app.ui.theme.Mist
import com.superreader.app.ui.theme.Pine

@Composable
fun SupportScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        SimpleTopBar(title = "支持与隐私", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Panel {
                    SectionHeader(title = "支持的标准")
                    Spacer(Modifier.height(10.dp))
                    StandardRow("交通联合 T-Union", "JT/T 978 系列《城市公共交通IC卡技术规范》")
                    StandardRow("城市一卡通 CityUnion", "GB/T 31778-2015《数字城市一卡通互联互通 通用技术要求》")
                    StandardRow("银联 PBOC", "JR/T 0025《中国金融集成电路(IC)卡规范》")
                    StandardRow("EMV 银行卡", "EMV Book 1–4 / EMV 非接触支付规范")
                    if (BuildConfig.EXPERIMENTAL) {
                        StandardRow("八达通 Octopus（实验）", "FeliCa / JIS X 6319-4 · System Code 8008")
                        StandardRow("澳门通 Macau Pass（实验）", "PBOC 电子钱包 · AID B0C4C3C5CDA8C7AEB0FC")
                        StandardRow("悠游卡 EasyCard（实验）", "MIFARE Classic 1K · 公开默认 Key A")
                        StandardRow("T-money（实验）", "KS X 6924 · AID D4100000030001")
                        StandardRow("Suica / PASMO / ICOCA（实验）", "FeliCa / JIS X 6319-4 · System Code 0003 · 卡种代号区分")
                        StandardRow("EZ-Link / NETS FlashPay（实验）", "CEPAS 1.0 · ISO 7816 文件 4000")
                        StandardRow("地方交通卡（实验）", "岭南通、深圳通、天府通、苏州通、北京一卡通 · 私有 DF 名称选择")
                        StandardRow("Calypso 交通卡（实验）", "Calypso / ISO 7816-4 公开文件 · Navigo / Opus / Mobib 等")
                        StandardRow("全球 DESFire 交通卡（实验）", "MIFARE DESFire · 公开应用 ID 枚举 · Opal / Clipper / Myki / PRESTO 等")
                        StandardRow("全球 FeliCa 交通卡（实验）", "FeliCa · Request System Code · Edy / KMT / MRTJ 等")
                        StandardRow("全球 MIFARE Classic 交通卡（实验）", "MIFARE Classic · 仅公开 / 出厂默认密钥 · Oyster / TAP / Nextfare 等")
                        StandardRow("全球 Ultralight 交通卡（实验）", "MIFARE Ultralight · 页面签名 · HSL / MRT / Ventra / Compass 等")
                        StandardRow("清华校园卡 / 二代身份证（实验）", "CityUnion 扩展 / 仅 GUID 与管理号；未读取个人资料")
                        StandardRow("双接口 CPU 卡 / MIFARE 兼容区（实验）", "ISO-DEP + MIFARE Classic · 只读公开扇区")
                    }
                    StandardRow("门禁 / 校园 / 会员卡（仅公开数据）", "ISO/IEC 14443 · 只读 UID / NDEF / 公开扇区，不读取受保护扇区")
                    StandardRow("底层通信", "ISO/IEC 14443、ISO/IEC 7816-4、EMV 标签与 BER-TLV")
                }
            }

            item {
                Panel {
                    SectionHeader(title = "能读到什么")
                    Spacer(Modifier.height(10.dp))
                    Bullet("交通联合：发卡机构标识、城市与省份、应用有效期、应用类型、电子钱包余额、最近交易/行程（视卡内文件与权限而定）。")
                    Bullet("城市一卡通：发卡城市、应用与卡片信息、余额、本地/异地/充值交易（视卡片公开的文件而定）。")
                    Bullet("银联 / EMV：卡号（默认脱敏）、有效期、应用标签、国家与货币、AIP/AFL 等公开数据；支持时读取电子现金余额与日志。")
                    if (BuildConfig.EXPERIMENTAL) {
                        Bullet("八达通（实验）：FeliCa 只读余额，交易记录尚未接入；余额默认按新版偏移 HK$5.00 换算，原始值低于 HK$5.00 时回退旧版 HK$3.50 并提示；旧卡未更新时仍可能低 HK$15.00。")
                        Bullet("澳门通（实验）：PBOC 电子钱包余额与 SFI 0x18 交易记录，余额按 MOP 0.1 单位换算并扣除 MOP 10.00 备用金；当前只覆盖 PBOC/ISO-DEP 版澳门通，MIFARE 版尚未支持。")
                        Bullet("悠游卡（实验）：MIFARE Classic 余额、加值记录与扇区 3–5 交易记录；仅尝试公开默认密钥，不做密钥破解。")
                        Bullet("T-money（实验）：KS X 6924 应用余额（90 4C）与 SFI 4 交易记录，含发卡中心、卡类型与持卡人类别；金额按韩元计。")
                        Bullet("日本交通 IC（实验）：FeliCa 属性服务 0x008B 余额与历史服务 0x090F 最多 20 条记录；按卡种代号把 ICOCA（3）与 Suica / PASMO（2）分开展示，代号 2 无法进一步区分 Suica、PASMO、PiTaPa 与 TOICA；金额按相邻余额差计算，站名只显示卡内线路/站码。")
                        Bullet("EZ-Link / NETS FlashPay（实验）：CEPAS 文件 4000 钱包与 Purse 3 交易记录；余额为有符号 24 位，站点与商户只显示卡内文本。")
                        Bullet("地方交通卡（实验）：按读卡识途公开的私有 DF 名称识别岭南通、深圳通、天府通、苏州通与北京一卡通，读取 FCI、发卡信息（SFI 0x15）、80 5C 电子钱包余额与 SFI 0x18/0x1A 交易记录；苏州通 SUXIN 可无 PIN 读取基础信息与余额，本应用从不发送 PIN VERIFY。")
                        Bullet("Calypso（实验）：读取 1TIC.ICA / 3MTR.ICA 的票务环境、ICC、合约与事件日志原文，识别 Navigo、Tisséo、Opus、Mobib 等网络；未解析票价与余额。")
                        Bullet("全球交通卡（实验）：按 Metrodroid 公开的 DESFire 应用 ID、FeliCa 系统码、MIFARE Classic 扇区魔数与 Ultralight 页面签名识别卡种；第一阶段显示卡名与公开原文，余额与交易解析分批补齐。")
                        Bullet("全球 MIFARE Classic（实验）：仅尝试 MAD、NDEF、出厂 FFFFFF 与全零四种公开/默认密钥，读取能打开的扇区；不暴力破解，读不到的扇区会如实标注。")
                        Bullet("清华校园卡 / 二代身份证（实验）：校园卡按 CityUnion 扩展读取姓名、学号、余额与交易；二代身份证只读取芯片 GUID 与管理号，不读取姓名、住址或照片。")
                        Bullet("双接口 CPU 卡（实验）：同一张卡同时提供 ISO-DEP 与 MIFARE Classic 接口时，在 ISO-DEP 应用全部不可访问后回退读取 MIFARE 兼容区的公开扇区、厂商块与 MAD；CPU 应用、余额、消费与门禁权限需发卡方密钥。")
                    }
                    Bullet("门禁 / 校园 / 会员卡：只显示 UID、射频技术、公开扇区与 NDEF 原文，不解析业务含义；MIFARE Classic / DESFire 的受保护扇区需要发卡方密钥，本应用不做密钥破解、写卡或克隆。")
                    Bullet(
                        if (BuildConfig.LAB) {
                            "除实验室版的“写入恢复测试”外，所有读取均为只读命令；实验室版也不发起消费、圈存或密钥破解。"
                        } else {
                            "所有读取均为只读命令；不发起消费、圈存、写卡或密钥破解。"
                        }
                    )
                }
            }

            item {
                AccordionPanel(
                    title = "读不到什么",
                    subtitle = "银行卡、证件与受保护字段 · 点击展开",
                    initiallyExpanded = false
                ) {
                    Bullet(
                        "银行账户余额、可用额度、完整账单、发卡行名称、持卡人姓名、身份证号、CVV、PIN 均不在 NFC 芯片的公开数据中。发卡行与卡种可通过内置 BIN 库离线推断，仅供参考。",
                        bulletColor = Amber
                    )
                    Bullet(
                        "芯片通常也不保存“制卡时间”，只能读到应用生效日期；本应用会如实标注“芯片未公开”。",
                        bulletColor = Amber
                    )
                    Bullet(
                        "交通联合身份文件（SFI 0x16）涉及个人身份信息，本应用不会读取。",
                        bulletColor = Amber
                    )
                    Bullet(
                        "所有站点与线路名称来自本地数据，未收录的站点会直接显示卡内原始编码；数据可能滞后。",
                        bulletColor = Amber
                    )
                    Bullet(
                        "门禁、校园卡与会员卡的余额、姓名、门禁权限等业务数据通常保存在受密钥保护的扇区或 CPU 应用中，公开数据里没有；本应用只显示 UID / NDEF / 公开扇区，不破解密钥，也不猜测业务含义。",
                        bulletColor = Amber
                    )
                    if (BuildConfig.EXPERIMENTAL) {
                        Bullet(
                            "八达通、澳门通、悠游卡、T-money、日本交通 IC（Suica / PASMO / ICOCA）、EZ-Link / NETS FlashPay 与地方交通卡为实验功能，尚未完成真卡验收；悠游卡若已更换密钥，或八达通/澳门通卡内文件受保护，可能只能读到部分信息。地方交通卡按私有 DF 名称识别，字段与交易布局可能因发卡批次不同而偏差，未收录的站点会显示卡内编码。",
                            bulletColor = Amber
                        )
                        Bullet(
                            "全球交通卡目录来自 Metrodroid 公开识别字段，全部未完成真卡验收；部分卡种依赖发卡方密钥，公开库中没有这些密钥，因此只能显示识别结果、应用/文件列表或公开块原文，余额与交易可能读不到。本应用不内置专有密钥、不暴力破解；用户可以导入自己的 MIFARE 密钥，只存本机。",
                            bulletColor = Amber
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "隐私与数据", subtitle = "联网、权限与本机保存")
            }

            item {
                Panel {
                    SectionHeader(title = "联网与权限")
                    Spacer(Modifier.height(10.dp))
                    Bullet(
                        if (BuildConfig.EDITION == "lab") {
                            "实验室版启动时与手动检查更新会读取版本清单（按预览通道比较），不启用读卡桥接，也不上传卡片数据；MIFARE 尾块与写入恢复测试只在本机进行，报告含原始尾块，请勿公开分享。"
                        } else if (BuildConfig.EDITION == "dev" || BuildConfig.EDITION == "preview") {
                            "应用声明 INTERNET：启动时与手动点“检查更新”时通过 HTTPS 读取官网、GitHub 与镜像站的版本清单；本版另为“手机读卡桥接”在局域网监听，只返回脱敏诊断文本，不接收或转发 APDU。均不上传卡片数据。"
                        } else {
                            "应用声明 INTERNET：启动时与手动点“检查更新”时通过 HTTPS 读取官网、GitHub 与镜像站的版本清单，不上传卡片数据。"
                        }
                    )
                    Bullet(
                        if (BuildConfig.LAB) {
                            "默认不写卡；写入测试只针对出厂默认密钥打开的全零块，先备份后恢复。不克隆、不模拟卡片，不内置专有密钥，不上传卡片密钥。"
                        } else {
                            "不写卡、不克隆、不模拟卡片；不内置专有密钥，用户导入的本机密钥只保存在应用目录，不上传。"
                        }
                    )
                    Bullet("无账号、无广告、无统计 SDK。")
                }
            }

            item {
                Panel {
                    SectionHeader(title = "本机保存")
                    Spacer(Modifier.height(10.dp))
                    Bullet("银行卡号默认脱敏，完整卡号只在当前结果页临时显示。")
                    Bullet("自动保存的历史只保留脱敏卡号与读取摘要，最多 30 条；关闭“自动保存读卡历史”后，新读卡不会写入历史。")
                    Bullet("手动保存到“我的卡包”的卡片会保留完整读取数据，用于再次查看；可逐张删除。")
                    Bullet("历史与卡包都只在本机应用目录，卸载即清除。")
                    Bullet("用户主动导入的 MIFARE 密钥只保存在本机应用目录，设置页掩码显示，不写进读卡报告与诊断导出，卸载即清除。")
                    Bullet("BIN 查询在本机完成，只把卡号前 6–10 位与内置库比对，不发送任何卡号。")
                }
            }

            item {
                Panel {
                    SectionHeader(title = "数据来源与致谢")
                    Spacer(Modifier.height(10.dp))
                    CreditRow("读卡识途 Trip Reader", "城市、卡种与站点数据，CC BY 4.0")
                    CreditRow("bankcard 3.1.9", "中国银行卡 BIN 数据，MIT License，离线打包")
                    CreditRow("card-bin-db 1.0.2", "外币卡、港澳台与全球号段（预览版/开发版），MIT License，离线打包")
                    CreditRow("banks-db 0.23.0", "港澳台银行名称与号段，CC BY 4.0")
                    CreditRow("card_bin 公开整理", "卡产品名、卡等级与号段事实参考，仓库未声明许可证")
                    CreditRow("公开借记卡整理", "国内外币借记卡号段、产品名与等级事实参考，页面未声明许可证")
                    CreditRow("发卡行公开公告", "中国银行、工商银行、建设银行、招商银行号段")
                    CreditRow("TU-Reader", "交通联合协议实现参考，MIT License")
                    CreditRow("jp2-android / OpenJPEG", "证件照 JPEG 2000 解码，Apache License 2.0")
                    CreditRow("NFC Wiki", "公开的卡片协议整理，wiki.nfc.im")
                    CreditRow("Material Symbols", "交通工具与方向图标，Apache License 2.0")
                    CreditRow("国家 / 行业标准", "GB/T 31778-2015、JT/T 978、JR/T 0025、EMV、ISO/IEC 7816-4")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "站点与城市数据、BIN 号段均已离线打包，仅用于名称解析。预览版与开发版另含全球公开号段；BIN 数据可能滞后于银行最新发卡，卡面仍是最终依据；数据贡献者不对准确性负责。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist
                    )
                }
            }

            item {
                Text(
                    text = "请只读取本人持有或已获得明确授权的卡片。应用不提供任何破解、绕过或复制卡片功能，使用时请遵守当地法律法规与卡片协议。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun StandardRow(title: String, detail: String) {
    Column(modifier = Modifier.padding(vertical = 7.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = Ink)
        Spacer(Modifier.height(2.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
    }
}

@Composable
private fun CreditRow(name: String, detail: String) {
    Row(modifier = Modifier.padding(vertical = 7.dp)) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = Ink,
            modifier = Modifier.width(132.dp)
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun Bullet(text: String, bulletColor: Color = Pine) {
    Row(modifier = Modifier.padding(vertical = 5.dp)) {
        Box(
            Modifier
                .padding(top = 7.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(bulletColor)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
    }
}
