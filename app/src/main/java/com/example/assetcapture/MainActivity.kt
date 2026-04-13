package live.ditto.assetcapture

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import live.ditto.transports.DittoSyncPermissions

class MainActivity : ComponentActivity() {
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
}
