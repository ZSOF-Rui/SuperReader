package com.superreader.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.nfc.tech.MifareClassic
import android.nfc.tech.MifareUltralight
import android.nfc.tech.NfcF
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.superreader.app.data.ThemeMode
import com.superreader.app.data.ThemeStyle
import com.superreader.app.protocol.AndroidMifareUltralightTransport
import com.superreader.app.protocol.IsoDepTransport
import com.superreader.app.protocol.MifareClassicTransport
import com.superreader.app.protocol.NfcFTransport
import com.superreader.app.ui.ReaderViewModel
import com.superreader.app.ui.SuperReaderApp
import com.superreader.app.ui.TagDiscoveryGate
import com.superreader.app.ui.theme.SuperReaderTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ReaderViewModel by viewModels()

    private val nfcAdapter: NfcAdapter? by lazy { NfcAdapter.getDefaultAdapter(this) }

    private val readerCallback = NfcAdapter.ReaderCallback { tag: Tag ->
        onTagDiscovered(tag)
    }

    private var readerModeActive = false
    private var feliCaOnlyMode = false
    private var receiverRegistered = false
    private val discoveryGate = TagDiscoveryGate { SystemClock.elapsedRealtime() }

    private val nfcStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == NfcAdapter.ACTION_ADAPTER_STATE_CHANGED) {
                syncNfc()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (state.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }
            val themeStyle = if (BuildConfig.PREVIEW) state.themeStyle else ThemeStyle.BRAND
            LaunchedEffect(state.waitingForOctopusFeliCa) {
                updateOctopusFeliCaMode(state.waitingForOctopusFeliCa)
            }
            LaunchedEffect(state.report, state.reading) {
                if (!state.reading && state.report != null) discoveryGate.onReportReady()
            }
            SuperReaderTheme(style = themeStyle, darkTheme = darkTheme) {
                SuperReaderApp(
                    viewModel = viewModel,
                    onOpenNfcSettings = ::openNfcSettings
                )
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Compose 的 LazyColumn 支持系统滚动截图，显式允许窗口参与采集。
            window.decorView.setScrollCaptureHint(View.SCROLL_CAPTURE_HINT_INCLUDE)
            window.decorView.findViewById<View>(android.R.id.content)
                ?.setScrollCaptureHint(View.SCROLL_CAPTURE_HINT_INCLUDE)
        }
    }

    override fun onResume() {
        super.onResume()
        ContextCompat.registerReceiver(
            this,
            nfcStateReceiver,
            IntentFilter(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
        syncNfc()
    }

    override fun onPause() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(nfcStateReceiver) }
            receiverRegistered = false
        }
        if (readerModeActive) {
            nfcAdapter?.disableReaderMode(this)
            readerModeActive = false
        }
        if (BuildConfig.DEV) viewModel.stopBridge()
        super.onPause()
    }

    private fun syncNfc() {
        val adapter = nfcAdapter
        val enabled = adapter?.isEnabled == true
        viewModel.refreshNfc(supported = adapter != null, enabled = enabled)
        if (adapter != null && enabled) {
            if (!readerModeActive) {
                val options = Bundle().apply {
                    putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 250)
                }
                val flags = if (feliCaOnlyMode) {
                    NfcAdapter.FLAG_READER_NFC_F
                } else {
                    READER_FLAGS
                }
                adapter.enableReaderMode(this, readerCallback, flags, options)
                readerModeActive = true
            }
        } else if (readerModeActive) {
            adapter?.disableReaderMode(this)
            readerModeActive = false
        }
    }

    private fun updateOctopusFeliCaMode(enabled: Boolean) {
        if (feliCaOnlyMode == enabled) return
        feliCaOnlyMode = enabled
        if (readerModeActive) {
            nfcAdapter?.disableReaderMode(this)
            readerModeActive = false
        }
        syncNfc()
    }

    private fun onTagDiscovered(tag: Tag) {
        if (BuildConfig.LAB && viewModel.isLabActive()) {
            viewModel.runLabProbe(tag)
            return
        }
        val state = viewModel.state.value
        if (state.reading && !state.waitingForOctopusFeliCa) return
        val signature = buildString {
            append(tag.id?.let { com.superreader.app.protocol.Hex.string(it) }.orEmpty())
            append('|')
            append(tag.techList.sorted().joinToString(","))
        }
        if (!discoveryGate.shouldAccept(signature, allowDuringSuppression = state.waitingForOctopusFeliCa)) {
            return
        }
        IsoDep.get(tag)?.let {
            viewModel.readTag(IsoDepTransport(it))
            return
        }
        if (BuildConfig.EXPERIMENTAL) {
            NfcF.get(tag)?.let {
                viewModel.readTag(NfcFTransport(it))
                return
            }
            MifareClassic.get(tag)?.let {
                viewModel.readTag(MifareClassicTransport(it))
                return
            }
            MifareUltralight.get(tag)?.let {
                viewModel.readTag(AndroidMifareUltralightTransport(it))
                return
            }
        }
        viewModel.readSourceTag(tag)
    }

    private fun openNfcSettings() {
        val nfcSettings = Intent(Settings.ACTION_NFC_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(nfcSettings) }.onFailure {
            runCatching {
                startActivity(
                    Intent(Settings.ACTION_WIRELESS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    private companion object {
        val READER_FLAGS = NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            (if (BuildConfig.EXPERIMENTAL) NfcAdapter.FLAG_READER_NFC_V else 0)
    }
}
