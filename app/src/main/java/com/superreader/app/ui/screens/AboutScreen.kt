package com.superreader.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.superreader.app.BuildConfig
import com.superreader.app.model.CardProtocol
import com.superreader.app.ui.components.BrandMark
import com.superreader.app.ui.components.MetaTag
import com.superreader.app.ui.components.Panel
import com.superreader.app.ui.components.ProtocolTag
import com.superreader.app.ui.components.SimpleTopBar
import com.superreader.app.ui.theme.Amber
import com.superreader.app.ui.theme.AmberSoft
import com.superreader.app.ui.theme.Ink
import com.superreader.app.ui.theme.InkSecondary
import com.superreader.app.ui.theme.Mist
import com.superreader.app.ui.theme.Pine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        SimpleTopBar(title = "关于卡阅", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(size = 64.dp)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("卡阅", style = MaterialTheme.typography.headlineSmall, color = Ink)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                if (BuildConfig.LAB) {
                                    "离线读卡 · 越界诊断 · 数据留在本机"
                                } else {
                                    "离线读卡 · 只读 · 数据留在本机"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MetaTag("版本 ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                                if (BuildConfig.EDITION == "lab") {
                                    MetaTag("实验室版 · 越界诊断", color = Amber, background = AmberSoft)
                                } else if (BuildConfig.EDITION == "dev") {
                                    MetaTag("开发版 · 实验协议", color = Amber, background = AmberSoft)
                                } else if (BuildConfig.EDITION == "preview") {
                                    MetaTag("预览版 · 实验协议", color = Amber, background = AmberSoft)
                                }
                            }                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "把交通卡、银行卡或电子证件贴近手机，读出卡里的公开信息：发卡机构、余额、最近交易与证件资料。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        buildList {
                            add(CardProtocol.T_UNION)
                            add(CardProtocol.CITY_UNION)
                            if (BuildConfig.EXPERIMENTAL) {
                                add(CardProtocol.OCTOPUS)
                                add(CardProtocol.MACAU_PASS)
                                add(CardProtocol.EASYCARD)
                                add(CardProtocol.T_MONEY)
                                add(CardProtocol.SUICA)
                                add(CardProtocol.ICOCA)
                                add(CardProtocol.EZLINK)
                                add(CardProtocol.NETS_FLASHPAY)
                                add(CardProtocol.LOCAL_TRANSIT)
                                add(CardProtocol.CALYPSO)
                                add(CardProtocol.GLOBAL_TRANSIT)
                            }
                            add(CardProtocol.UNIONPAY)
                            add(CardProtocol.VISA)
                            add(CardProtocol.MASTERCARD)
                            add(CardProtocol.AMEX)
                            add(CardProtocol.JCB)
                        }.forEach { ProtocolTag(it) }
                    }
                }
            }

            item {
                Panel {
                    PrincipleRow(
                        if (BuildConfig.LAB) "默认只读" else "只读",
                        if (BuildConfig.LAB) {
                            "默认只读；仅在手动开启并二次确认后，对本人卡上的空白块做一次性写入恢复测试。不克隆、不模拟，也不发起消费或圈存。"
                        } else {
                            "不写卡、不克隆、不模拟卡片，也不发起消费或圈存。"
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    PrincipleRow(
                        "联网",
                        if (BuildConfig.EDITION == "lab") {
                            "启动时与手动“检查更新”会读取版本清单，本版按预览通道比较；不启用读卡桥接。可读 MIFARE 尾块并可选写入恢复测试，请只在归你所有的卡上使用。无账号、无广告、无统计 SDK。"
                        } else if (BuildConfig.EDITION == "dev" || BuildConfig.EDITION == "preview") {
                            "启动时与手动“检查更新”会通过 HTTPS 读取官网、GitHub 与镜像站的版本清单；本版另为手机读卡桥接监听局域网，桥接只传脱敏诊断文本，不上传卡片数据。无账号、无广告、无统计 SDK。"
                        } else {
                            "启动时与手动“检查更新”会通过 HTTPS 读取官网、GitHub 与镜像站的版本清单，不上传卡片数据；无账号、无广告、无统计 SDK。"
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    PrincipleRow("本机", "历史与卡包只保存在应用私有目录，卸载即清除，不上传任何数据。")
                }
            }

            item {
                Text(
                    text = "支持的标准、读不到的字段、隐私说明和数据来源，已按需整理到设置页；这里只保留应用本身的介绍。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text(
                    text = "请只读取本人持有或已获得明确授权的卡片。使用时请遵守当地法律法规与卡片协议。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PrincipleRow(title: String, detail: String) {
    Row {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = Pine,
            modifier = Modifier.width(56.dp)
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
            modifier = Modifier.weight(1f)
        )
    }
}
