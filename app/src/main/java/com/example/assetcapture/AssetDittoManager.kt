package live.ditto.assetcapture

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import live.ditto.*
import live.ditto.android.DefaultAndroidDittoDependencies
import java.time.Instant
import java.util.UUID
import live.ditto.transports.DittoTransportConfig


object AssetDittoManager {
    private const val APP_ID     = "2e9a634e-58fc-4919-b606-33a78369fbb9"
    private const val AUTH_TOKEN = "2ad65b9f-cc49-4eb8-85ae-c548cd017b02"
    private const val AUTH_URL   = "https://6b1b5999.cloud.dittolive.app"

    var ditto: Ditto? = null
        private set

    private val _assets = MutableStateFlow<List<Asset>>(emptyList())
    val assets: StateFlow<List<Asset>> = _assets

    // Scan result — NewAssetScreen observes this and clears it after consuming
    val lastScan = MutableStateFlow<String?>(null)

    private var subscription: DittoSyncSubscription? = null
    private var observer: DittoStoreObserver? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    fun startDitto(context: Context) {
        if (ditto != null) return
        DittoLogger.minimumLogLevel = DittoLogLevel.DEBUG
        val deps = DefaultAndroidDittoDependencies(context)
        val d = Ditto(deps, DittoIdentity.OnlinePlayground(
            deps,
            appId = "2e9a634e-58fc-4919-b606-33a78369fbb9",
            token = "2ad65b9f-cc49-4eb8-85ae-c548cd017b02",
            enableDittoCloudSync = false,
            customAuthUrl = "https://6b1b5999.cloud.dittolive.app"
        ))
        d.disableSyncWithV3()
        d.updateTransportConfig { config ->
            config.connect.websocketUrls.add("wss://6b1b5999.cloud.dittolive.app")
            config.enableAllPeerToPeer()
        }
        ditto = d

        scope.launch {
            try {
                d.store.execute("ALTER SYSTEM SET DQL_STRICT_MODE = false")
                d.startSync()
                subscribeAssets()
            } catch (e: Throwable) {
                Log.e("AssetDittoManager", "startDitto: ${e.message}")
            }
        }
    }

    /** Called by MainActivity's BroadcastReceiver with the raw DataWedge scan string. */
    fun onScan(raw: String) {
        lastScan.value = formatAsNsn(raw)
    }

    /**
     * Converts any barcode into NSN format XXXX-XX-XXX-XXXX.
     * Strips non-digits, pads/trims to 13 digits, then inserts dashes.
     */
    private fun formatAsNsn(raw: String): String {
        val digits = raw.filter { it.isDigit() }.padEnd(13, '0').take(13)
        return "${digits.substring(0, 4)}-${digits.substring(4, 6)}-${digits.substring(6, 9)}-${digits.substring(9, 13)}"
    }

    private fun subscribeAssets() {
        val query = "SELECT * FROM assets ORDER BY createdAt DESC"
        val d = ditto ?: return
        subscription = d.sync.registerSubscription(query)
        observer = d.store.registerObserver(query) { results ->
            _assets.value = results.items.mapNotNull { item ->
                try {
                    @Suppress("UNCHECKED_CAST")
                    val doc = item.value as Map<String, Any?>
                    Asset(
                        id               = doc["_id"] as? String ?: return@mapNotNull null,
                        nsn              = doc["nsn"] as? String ?: "",
                        condition        = doc["condition"] as? String ?: "Usable",
                        notes            = doc["notes"] as? String ?: "",
                        createdAt        = doc["createdAt"] as? String ?: "",
                        deviceId         = doc["deviceId"] as? String ?: "",
                        photoJpegBase64s = (doc["photoJpegBase64s"] as? List<*>)?.filterIsInstance<String>()
                    )
                } catch (e: Exception) {
                    Log.e("AssetDittoManager", "decode error: ${e.message}"); null
                }
            }
        }
    }

    fun insertAsset(nsn: String, condition: String, notes: String, images: List<Bitmap>, deviceId: String) {
        val doc = mutableMapOf<String, Any>(
            "_id"       to UUID.randomUUID().toString(),
            "nsn"       to nsn,
            "condition" to condition,
            "notes"     to notes,
            "createdAt" to Instant.now().toString(),
            "deviceId"  to deviceId
        )
        if (images.isNotEmpty()) doc["photoJpegBase64s"] = images.map { it.resizedTo(640).toBase64() }
        scope.launch {
            try {
                ditto?.store?.execute("INSERT INTO assets DOCUMENTS (:doc)", mapOf("doc" to doc))
            } catch (e: Throwable) { Log.e("AssetDittoManager", "insert: ${e.message}") }
        }
    }

    fun updateAsset(asset: Asset, images: List<Bitmap>) {
        val photos = images.map { it.resizedTo(640).toBase64() }
        scope.launch {
            try {
                ditto?.store?.execute(
                    "UPDATE assets SET nsn = :nsn, condition = :condition, notes = :notes, photoJpegBase64s = :photos WHERE _id = :id",
                    mapOf("nsn" to asset.nsn, "condition" to asset.condition, "notes" to asset.notes, "photos" to photos, "id" to asset.id)
                )
            } catch (e: Throwable) { Log.e("AssetDittoManager", "update: ${e.message}") }
        }
    }

    fun deleteAsset(id: String) {
        scope.launch {
            try {
                ditto?.store?.execute("DELETE FROM assets WHERE _id = :id", mapOf("id" to id))
            } catch (e: Throwable) { Log.e("AssetDittoManager", "delete: ${e.message}") }
        }
    }
}
