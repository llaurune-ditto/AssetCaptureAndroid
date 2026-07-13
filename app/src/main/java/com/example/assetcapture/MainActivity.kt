package live.ditto.assetcapture

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import live.ditto.transports.DittoSyncPermissions

class MainActivity : ComponentActivity() {

    private val SCAN_ACTION = "live.ditto.assetcapture.SCAN"

    private val scanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val raw = intent.getStringExtra("com.symbol.datawedge.data_string") ?: return
            AssetDittoManager.onScan(raw)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val missing = DittoSyncPermissions(this).missingPermissions()
        if (missing.isNotEmpty()) requestPermissions(missing, 0)
        AssetDittoManager.startDitto(applicationContext)
        setContent {
            MaterialTheme {
                val nav = rememberNavController()
                NavHost(nav, startDestination = "list") {
                    composable("list") {
                        AssetListScreen(
                            onNewAsset    = { nav.navigate("new") },
                            onSelectAsset = { nav.navigate("detail/$it") },
                            onInfoTap     = { startActivity(Intent(this@MainActivity, DittoToolsActivity::class.java)) }
                        )
                    }
                    composable("new") {
                        NewAssetScreen(onDismiss = { nav.popBackStack() })
                    }
                    composable("detail/{assetId}") { back ->
                        val id = back.arguments?.getString("assetId") ?: return@composable
                        AssetDetailScreen(assetId = id, onDismiss = { nav.popBackStack() })
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(scanReceiver, IntentFilter(SCAN_ACTION), RECEIVER_EXPORTED)
        } else {
            registerReceiver(scanReceiver, IntentFilter(SCAN_ACTION))
        }
    }
    override fun onPause() {
        super.onPause()
        unregisterReceiver(scanReceiver)
    }
}
