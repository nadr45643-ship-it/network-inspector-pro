package com.networkinspector.pro.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.networkinspector.pro.telephony.TelephonyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import java.io.File
import java.time.Instant

class MeasurementRecorder(private val context: Context) {
    private val db = DatabaseProvider.get(context)
    private val telephony = TelephonyRepository(context)

    suspend fun start(name: String): Long = withContext(Dispatchers.IO) {
        db.measurementDao().insertSession(RecordingSession(startedAt = System.currentTimeMillis(), endedAt = null, name = name))
    }

    suspend fun record(sessionId: Long) = withContext(Dispatchers.IO) {
        val snapshot = telephony.snapshot()
        val primary = snapshot.cells.firstOrNull { it.registered }
        var latitude: Double? = null
        var longitude: Double? = null

        val fineOrCoarse = Manifest.permission.ACCESS_FINE_LOCATION
        val granted = context.checkSelfPermission(fineOrCoarse) == PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            try {
                val fused = LocationServices.getFusedLocationProviderClient(context)
                val location = fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token).await()
                latitude = location?.latitude
                longitude = location?.longitude
            } catch (_: Exception) { }
        }

        db.measurementDao().insert(Measurement(
            sessionId = sessionId,
            timestamp = System.currentTimeMillis(),
            technology = primary?.technology ?: snapshot.networkType,
            networkName = snapshot.networkName,
            cellId = primary?.cid,
            pci = primary?.pci,
            tacOrLac = primary?.tacOrLac,
            channel = primary?.channel,
            levelDbm = primary?.levelDbm,
            qualityDb = primary?.qualityDb,
            latitude = latitude,
            longitude = longitude
        ))
    }

    suspend fun end(session: RecordingSession) = withContext(Dispatchers.IO) {
        db.measurementDao().updateSession(session.copy(endedAt = System.currentTimeMillis(), paused = false))
    }

    suspend fun exportCsv(sessionId: Long): File = withContext(Dispatchers.IO) {
        val values = db.measurementDao().getBySession(sessionId)
        val file = File(context.cacheDir, "network_session_${sessionId}.csv")
        file.printWriter().use { out ->
            out.println("timestamp,technology,network,cell_id,pci,tac_lac,channel,level_dbm,quality_db,latitude,longitude")
            values.forEach { v ->
                out.println(listOf(v.timestamp, v.technology, v.networkName, v.cellId, v.pci, v.tacOrLac, v.channel, v.levelDbm, v.qualityDb, v.latitude, v.longitude)
                    .joinToString(separator = ",") { it?.toString()?.replace(',', ' ') ?: "" })
            }
        }
        file
    }
}
