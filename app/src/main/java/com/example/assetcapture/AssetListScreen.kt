package live.ditto.assetcapture

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetListScreen(
    onNewAsset: () -> Unit,
    onSelectAsset: (String) -> Unit,
    onInfoTap: () -> Unit
) {
    val assets by AssetDittoManager.assets.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Asset Capture", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onInfoTap) {
                        Icon(Icons.Default.Info, contentDescription = "Ditto Info")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNewAsset) {
                Icon(Icons.Default.Add, contentDescription = "Add Asset")
            }
        }
    ) { padding ->
        if (assets.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(
                    "No assets captured yet.\nTap + to add one.",
                    textAlign = TextAlign.Center,
                    color = Color.Gray,
                    fontSize = 17.sp
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                items(assets, key = { it.id }) { asset ->
                    AssetRow(
                        asset    = asset,
                        onClick  = { onSelectAsset(asset.id) },
                        onDelete = { AssetDittoManager.deleteAsset(asset.id) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssetRow(asset: Asset, onClick: () -> Unit, onDelete: () -> Unit) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) { onDelete(); true } else false
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().background(Color.Red).padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
            }
        }
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val bitmap = asset.photo
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                )
            } else {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.Gray)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (asset.nsn.isEmpty()) "(No NSN)" else asset.nsn,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(asset.formattedDate, fontSize = 13.sp, color = Color.Gray)
            }
            val cond = asset.conditionEnum
            Box(
                Modifier.width(88.dp).clip(RoundedCornerShape(9.dp))
                    .background(cond.color).padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(cond.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
