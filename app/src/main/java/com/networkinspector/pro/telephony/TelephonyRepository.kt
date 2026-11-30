package com.networkinspector.pro.telephony

import android.content.Context
import android.os.Build
import android.telephony.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

/** Only values returned by Android APIs are populated. */
data class CellReading(
    val technology: String,
    val registered: Boolean,
    val mcc: String?, val mnc: String?, val cid: String?, val pci: Int?,
    val tacOrLac: String?, val channel: Int?, val band: Int?,
    val levelDbm: Int?, val qualityDb: Int?, val pscOrBsic: Int?,
    val asuLevel: Int?, val bandWidthKhz: Int? = null,
    val sinrDb: Int? = null, val cqi: Int? = null
)

data class NetworkSnapshot(
    val operatorName: String,
    val networkName: String,
    val networkType: String,
    val simReady: Boolean,
    val dataEnabled: Boolean,
    val isConnected: Boolean,
    val localIp: String?,
    val cells: List<CellReading>
)

class TelephonyRepository(private val context: Context) {
    private val tm: TelephonyManager = context.getSystemService(TelephonyManager::class.java)

    fun snapshot(): NetworkSnapshot {
        val name = tm.networkOperatorName?.takeIf { it.isNotBlank() }
            ?: tm.simOperatorName?.takeIf { it.isNotBlank() }
            ?: "غير متاح"
        val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val isConnected = cm.activeNetwork != null &&
            cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val dataEnabled = tm.isDataEnabled
        val linkProperties = cm.getLinkProperties(cm.activeNetwork)
        val localIp = linkProperties?.linkAddresses
            ?.map { it.address.hostAddress }
            ?.firstOrNull { it != null && !it.contains(":") && it != "0.0.0.0" }

        val cells = tm.allCellInfo?.mapNotNull(::mapCell).orEmpty()
        return NetworkSnapshot(name, name, typeName(tm.dataNetworkType),
            tm.simState == TelephonyManager.SIM_STATE_READY, dataEnabled,
            isConnected, localIp, cells)
    }

    fun observeChanges() = callbackFlow {
        trySend(snapshot())
        if (Build.VERSION.SDK_INT >= 31) {
            val callback = object : TelephonyCallback(), TelephonyCallback.CellInfoListener,
                TelephonyCallback.DataConnectionStateListener,
                TelephonyCallback.ServiceStateListener {
                override fun onCellInfoChanged(info: MutableList<CellInfo>) { trySend(snapshot()) }
                override fun onDataConnectionStateChanged(state: Int, networkType: Int) { trySend(snapshot()) }
                override fun onServiceStateChanged(serviceState: android.telephony.ServiceState) { trySend(snapshot()) }
            }
            tm.registerTelephonyCallback(context.mainExecutor, callback)
            awaitClose { tm.unregisterTelephonyCallback(callback) }
        } else {
            val listener = object : PhoneStateListener() {
                override fun onSignalStrengths(s: android.telephony.SignalStrength?) { trySend(snapshot()) }
                override fun onDataConnectionStateChanged(state: Int, networkType: Int) { trySend(snapshot()) }
                override fun onCellInfoChanged(info: MutableList<CellInfo>?) { trySend(snapshot()) }
            }
            @Suppress("DEPRECATION")
            tm.listen(listener, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS or
                PhoneStateListener.LISTEN_DATA_CONNECTION_STATE or
                PhoneStateListener.LISTEN_CELL_INFO)
            awaitClose { tm.listen(listener, PhoneStateListener.LISTEN_NONE) }
        }
    }

    private fun mapCell(cell: CellInfo): CellReading? = when (cell) {
        is CellInfoGsm -> {
            val i = cell.cellIdentity; val s = cell.cellSignalStrength
            CellReading("GSM/2G", cell.isRegistered, i.mccString, i.mncString,
                i.cid.takeIf { it != Int.MAX_VALUE }?.toString(), null,
                i.lac.takeIf { it != Int.MAX_VALUE }?.toString(),
                i.arfcn.takeIf { it != Int.MAX_VALUE }, null,
                s.dbm, s.rssi.takeIf { it != Int.MAX_VALUE },
                i.bsic.takeIf { it != Int.MAX_VALUE }, s.asuLevel)
        }
        is CellInfoWcdma -> {
            val i = cell.cellIdentity; val s = cell.cellSignalStrength
            CellReading("WCDMA/3G", cell.isRegistered, i.mccString, i.mncString,
                i.cid.takeIf { it != Int.MAX_VALUE }?.toString(), null,
                i.lac.takeIf { it != Int.MAX_VALUE }?.toString(),
                i.uarfcn.takeIf { it != Int.MAX_VALUE }, null,
                s.dbm, s.ecNo.takeIf { it != Int.MAX_VALUE },
                i.psc.takeIf { it != Int.MAX_VALUE }, s.asuLevel)
        }
        is CellInfoLte -> {
            val i = cell.cellIdentity; val s = cell.cellSignalStrength
            val band = if (Build.VERSION.SDK_INT >= 29) i.band else null
            val sinr = if (Build.VERSION.SDK_INT >= 29) s.rssnr.takeIf { it != Int.MAX_VALUE } else null
            val cqi = if (Build.VERSION.SDK_INT >= 29) s.cqi.takeIf { it != Int.MAX_VALUE } else null
            CellReading("LTE/4G", cell.isRegistered, i.mccString, i.mncString,
                i.ci.takeIf { it != Int.MAX_VALUE }?.toString(),
                i.pci.takeIf { it != Int.MAX_VALUE },
                i.tac.takeIf { it != Int.MAX_VALUE }?.toString(),
                i.earfcn.takeIf { it != Int.MAX_VALUE }, band,
                s.rsrp, s.rsrq.takeIf { it != Int.MAX_VALUE }, null,
                s.asuLevel, i.bandwidth.takeIf { it != Int.MAX_VALUE }, sinr, cqi)
        }
        is CellInfoNr -> {
            if (Build.VERSION.SDK_INT >= 29) {
                val i = cell.cellIdentity as CellIdentityNr
                val s = cell.cellSignalStrength as? CellSignalStrengthNr
                val band = if (Build.VERSION.SDK_INT >= 29) i.band else null
                CellReading("5G NR", cell.isRegistered, i.mccString, i.mncString,
                    i.nci.takeIf { it != java.lang.Long.MAX_VALUE }?.toString(),
                    i.pci.takeIf { it != Int.MAX_VALUE },
                    i.tac.takeIf { it != Int.MAX_VALUE }?.toString(),
                    i.nrarfcn.takeIf { it != Int.MAX_VALUE }, band,
                    s?.ssRsrp, s?.ssRsrq, null, s?.asuLevel,
                    sinrDb = s?.ssSinr)
            } else null
        }
        else -> null
    }

    fun typeName(type: Int): String = when (type) {
        TelephonyManager.NETWORK_TYPE_GSM -> "GSM/2G"
        TelephonyManager.NETWORK_TYPE_WCDMA, TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSPAP -> "WCDMA/3G"
        TelephonyManager.NETWORK_TYPE_LTE -> "LTE/4G"
        TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
        else -> "غير متاح"
    }
}
