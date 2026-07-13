package live.ditto.assetcapture

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.result.PickVisualMediaRequest
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewAssetScreen(onDismiss: () -> Unit) {
    val context      = LocalContext.current
    val focusManager = LocalFocusManager.current

    var nsn               by remember { mutableStateOf("") }
    var selectedCondition by remember { mutableIntStateOf(0) }
    var notes             by remember { mutableStateOf("") }
    var capturedImages    by remember { mutableStateOf(listOf<Bitmap>()) }
    var showNsnError      by remember { mutableStateOf(false) }
    var showSourceDialog  by remember { mutableStateOf(false) }
    var pendingPhotoUri   by remember { mutableStateOf<Uri?>(null) }

    // Fill NSN field when a barcode is scanned
    val lastScan by AssetDittoManager.lastScan.collectAsState()
    LaunchedEffect(lastScan) {
        lastScan?.let { nsn = it; AssetDittoManager.lastScan.value = null }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) pendingPhotoUri?.let { capturedImages = capturedImages + it.toBitmap(context) }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { capturedImages = capturedImages + it.toBitmap(context) }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val file = context.createImageFile()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingPhotoUri = uri
            cameraLauncher.launch(uri)
        }
    }

    fun launchCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED) {
            val file = context.createImageFile()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingPhotoUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            title   = { Text("Add Photo") },
            text    = {
                Column {
                    TextButton(onClick = { showSourceDialog = false; launchCamera() }, Modifier.fillMaxWidth()) {
                        Text("Take Photo")
                    }
                    TextButton(onClick = { showSourceDialog = false
                        galleryLauncher.launch(
                            PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                .build()
                        )
                    },
                        Modifier.fillMaxWidth()) {
                        Text("Choose from Library")
                    }
                }
            },
            confirmButton  = {},
            dismissButton  = { TextButton(onClick = { showSourceDialog = false }) { Text("Cancel") } }
        )
    }
    if (showNsnError) {
        AlertDialog(
            onDismissRequest = { showNsnError = false },
            title   = { Text("NSN Required") },
            text    = { Text("Please enter a National Stock Number.") },
            confirmButton   = { TextButton(onClick = { showNsnError = false }) { Text("OK") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New Asset") },
                navigationIcon = { TextButton(onClick = onDismiss) { Text("Cancel") } },
                actions = {
                    TextButton(onClick = {
                        if (nsn.isBlank()) { showNsnError = true; return@TextButton }
                        val deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
                        AssetDittoManager.insertAsset(nsn, Condition.all[selectedCondition].label, notes, capturedImages, deviceId)
                        onDismiss()
                    }) { Text("Save", fontWeight = FontWeight.Bold) }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            SectionLabel("PHOTOS")
            Spacer(Modifier.height(8.dp))
            PhotoSection(
                images        = capturedImages,
                onAddPhoto    = { if (capturedImages.size < 4) showSourceDialog = true },
                onRemovePhoto = { i -> capturedImages = capturedImages.toMutableList().also { it.removeAt(i) } }
            )
            Spacer(Modifier.height(28.dp))
            SectionLabel("NSN / LSN")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = nsn,
                onValueChange = { nsn = it.uppercase() },
                placeholder   = { Text("Scan barcode or type manually") },
                textStyle     = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 16.sp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            Spacer(Modifier.height(28.dp))
            SectionLabel("CONDITION")
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                Condition.all.forEachIndexed { i, cond ->
                    SegmentedButton(
                        selected = selectedCondition == i,
                        onClick  = { selectedCondition = i },
                        shape    = SegmentedButtonDefaults.itemShape(i, Condition.all.size),
                        label    = { Text(cond.label) }
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
            SectionLabel("NOTES")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                placeholder   = { Text("Optional") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
