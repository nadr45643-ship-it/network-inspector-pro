package com.networkinspector.pro.telephony

import android.content.Context
import android.os.Build
import android.telephony.*

/** Real measurements from Android APIs. String values are never fabricated. */
data class CellReading(
    val technology: String,
    val registered: Boolean,
    val mcc: String?, val mnc: String?, val cid: String?, val pci: Int?,
    val tacOrLac: String?, val channel: Int?, val band: Int?,
    val levelDbm: Int?, val qualityDb: Int?, val bsicOrPsc: Int?,
    val asuLevel: Int?
)

data class NetworkSnapshot(
    val operatorName: String,
    val networkName: String,
    val networkType: String,
    val simReady: Boolean,
    val dataEnabled: Boolean,
    val isConnected: Boolean,
    val cells: List<CellReading>
)

class TelephonyRepository(private val context: Context) {
    private val tm = context.getSystemService(TelephonyManager::class.java)

    fun snapshot(): NetworkSnapshot {
        val serviceState = tm.serviceState
        val subInfo = tm.simCarrierIdName
        val name = tm.networkOperatorName?.takeIf { it.isNotBlank() }
            ?: subInfo?.toString()?.takeIf { it.isNotBlank() }
            ?: "غير متاح"
        val operator = tm.networkOperator
        val mcc = operator?.takeIf { it.length >= 3 }?.take(3)
        val mnc = operator?.takeIf { it.length >= 3 }?.drop(3)?.takeIf { it.isNotEmpty() }
        val cells = tm.allCellInfo?.mapNotNull(::mapCell).orEmpty()

        val primary = serviceState?.networkRegistrationInfo?.let { info ->
            info.accessNetworkTechnology?.let { CellIdentity::class.java.name }
        }

        return NetworkSnapshot(
            operatorName = name,
            networkName = name,
            networkType = typeName(tm.dataNetworkType),
            simReady = tm.simState == TelephonyManager.SIM_STATE_READY,
            dataEnabled = tm.isDataEnabled,
            isConnected = tm.dataState == TelephonyManager.DATA_CONNECTED,
            cells = cells
        )
    }

    private fun mapCell(cell: CellInfo): CellReading? = when (cell) {
        is CellInfoGsm -> {
            val i = cell.cellIdentity
            val s = cell.cellSignalStrength
            val mccStr = i.mccString
            val mncStr = i.mncString
            CellReading("GSM", cell.isRegistered, mccStr, mncStr,
                i.cid.takeIf { it != Int.MAX_VALUE }?.toString(), null,
                i.lac.takeIf { it != Int.MAX_VALUE }?.toString(),
                i.arfcn.takeIf { it != Int.MAX_VALUE }, i.band, s.dbm,
                s.rssi.takeIf { it != Int.MAX_VALUE }, i.bsic.takeIf { it != Int.MAX_VALUE }, s.asuLevel)
        }
        is CellInfoWcdma -> {
            val i = cell.cellIdentity; val s = cell.cellSignalStrength
            CellReading("WCDMA/3G", cell.isRegistered, i.mccString, i.mncString,
                i.cid.takeIf { it != Int.MAX_VALUE }?.toString(), i.pci.takeIf { it != Int.MAX_VALUE },
                i.lac.takeIf { it != Int.MAX_VALUE }?.toString(), i.uarfcn.takeIf { it != Int.MAX_VALUE }, null,
                s.dbm, s.ecNo.takeIf { it != Int.MAX_VALUE }, i.psc.takeIf { it != Int.MAX_VALUE }, s.asuLevel)
        }
        is CellInfoLte -> {
            val i = cell.cellIdentity; val s = cell.cellSignalStrength
            CellReading("LTE/4G", cell.isRegistered, i.mccString, i.mncString,
                i.ci.takeIf { it != Int.MAX_VALUE }?.toString(), i.pci.takeIf { it != Int.MAX_VALUE },
                i.tac.takeIf { it != Int.MAX_VALUE }?.toString(), i.earfcn.takeIf { it != Int.MAX_VALUE }, i.bandwidth,
                s.rsrp, s.rsrq.takeIf { it != Int.MAX_VALUE }, null, s.asuLevel)
        }
        is CellInfoNr -> {
            if (Build.VERSION.SDK_INT >= 29) {
                val i = cell.cellIdentity as CellIdentityNr
                val s = cell.cellSignalStrength as? CellSignalStrengthNr
                val nci = i.nci.takeIf { it != java.lang.Long.MAX_VALUE }?.toString()
                val mcc = i.mccString; val mnc = i.mncString
                CellReading("5G NR", cell.isRegistered, mcc, mnc, nci,
                    i.pci.takeIf { it != Int.MAX_VALUE }, i.tac.takeIf { it != Int.MAX_VALUE }?.toString(),
                    i.nrarfcn.takeIf { it != Int.MAX_VALUE }, i.band, s?.ssRsrp,
                    s?.ssRsrq, null, s?.asuLevel)
            } else null
        }
        else -> null
    }

    fun typeName(type: Int): String = when (type) {
        TelephonyManager.NETWORK_TYPE_GSM -> "GSM/2G"
        TelephonyManager.NETWORK_TYPE_WCDMA,
        TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSPAP -> "WCDMA/3G"
        TelephonyManager.NETWORK_TYPE_LTE -> "LTE/4G"
        20 -> "5G NR"
        else -> "غير متاح"
    }
}
