package com.superreader.app.protocol

import com.superreader.app.data.TransitDatabase
import com.superreader.app.model.ApduLogEntry
import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.RawFile
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.WalletInfo

data class PaymentAppRead(
    val aid: String,
    val protocol: CardProtocol,
    val label: String,
    val identity: CardIdentity,
    val wallets: List<WalletInfo>,
    val transactions: List<TransactionInfo>,
    val preferred: Boolean
)

class ReadSession(val db: TransitDatabase?) {
    var transitIdentity: CardIdentity? = null
        private set
    var bankIdentity: CardIdentity? = null
        private set
    var documentIdentity: CardIdentity? = null
        private set
    var sourceIdentity: CardIdentity? = null
        private set
    var documentPhoto: ByteArray? = null
        private set
    var transitTitle: String? = null
    var hasTransit: Boolean = false
        private set
    var hasPayment: Boolean = false
        private set
    var hasDocument: Boolean = false
        private set
    var partial: Boolean = false
    var latestTuCityCode: String? = null

    val transitIdentities = linkedMapOf<CardProtocol, CardIdentity>()
    val wallets = mutableListOf<WalletInfo>()
    val transactions = mutableListOf<TransactionInfo>()
    val paymentApps = mutableListOf<PaymentAppRead>()
    val applications = mutableListOf<CardApplication>()
    val rawFiles = mutableListOf<RawFile>()
    val warnings = mutableListOf<String>()
    val extraLogs = mutableListOf<ApduLogEntry>()

    private val rawKeys = hashSetOf<String>()

    fun markTransit() {
        hasTransit = true
    }

    fun markPayment() {
        hasPayment = true
    }

    fun setTransitIdentity(identity: CardIdentity, title: String? = null) {
        identity.protocols.firstOrNull()?.let { protocol ->
            transitIdentities.putIfAbsent(protocol, identity)
        }
        if (transitIdentity == null) {
            transitIdentity = identity
            transitTitle = title ?: identity.title
        }
    }

    fun updateTransitIdentity(identity: CardIdentity, title: String? = null) {
        val protocol = identity.protocols.firstOrNull() ?: return
        transitIdentities[protocol] = identity
        if (transitIdentity?.protocols?.firstOrNull() == protocol) {
            transitIdentity = identity
            transitTitle = title ?: identity.title
        }
    }

    fun setBankIdentity(identity: CardIdentity) {
        if (bankIdentity == null) bankIdentity = identity
    }

    fun markDocument() {
        hasDocument = true
    }

    fun setDocumentIdentity(identity: CardIdentity) {
        documentIdentity = identity
    }

    fun setDocumentPhoto(photo: ByteArray?) {
        documentPhoto = photo
    }

    fun setSourceIdentity(identity: CardIdentity) {
        if (sourceIdentity == null) sourceIdentity = identity
    }

    fun addApplication(application: CardApplication) {
        if (applications.none { it.aid.equals(application.aid, ignoreCase = true) }) {
            applications += application
        }
    }

    fun addWallet(wallet: WalletInfo) {
        val duplicate = wallets.any {
            it.protocol == wallet.protocol &&
                it.label == wallet.label &&
                it.balanceCents == wallet.balanceCents &&
                it.currency == wallet.currency
        }
        if (!duplicate) wallets += wallet
    }

    fun addPaymentApp(app: PaymentAppRead) {
        paymentApps.removeAll { it.aid.equals(app.aid, ignoreCase = true) }
        paymentApps += app
    }

    fun addTransaction(transaction: TransactionInfo) {
        if (transactions.size >= 120) return
        transactions += transaction
    }

    fun addRaw(aid: String, protocol: CardProtocol, sfi: Int, record: Int, data: ByteArray, note: String? = null) {
        if (data.isEmpty()) return
        val hex = Hex.string(data)
        if (hex.all { it == '0' }) return
        addRawHex(aid, protocol, sfi, record, hex, note)
    }

    fun addRawHex(
        aid: String,
        protocol: CardProtocol,
        sfi: Int,
        record: Int,
        hex: String,
        note: String? = null
    ) {
        if (rawFiles.size >= 160 || hex.isBlank()) return
        val key = "$aid|$sfi|$record|$hex"
        if (!rawKeys.add(key)) return
        rawFiles += RawFile(aid, protocol, sfi, record, hex, note)
    }

    fun warnOnce(message: String) {
        if (warnings.none { it == message }) warnings += message
    }

    fun addFieldIfValue(fields: MutableList<CardField>, label: String, value: String?, mono: Boolean = false) {
        if (!value.isNullOrBlank() && value != "00000000") {
            fields += CardField(label, value, mono)
        }
    }
}
