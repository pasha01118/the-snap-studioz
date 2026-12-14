package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.StudioAsset
import com.example.model.AssetCategory
import com.example.model.StudioCatalog
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.FirebaseSparkStatusBanner
import com.example.ui.theme.GalaxyBase
import com.example.ui.theme.GalaxySurface
import com.example.ui.theme.GalaxySurfaceElevated
import com.example.ui.theme.GuardianGreen
import com.example.ui.theme.GuardianRed
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StudioErrorBanner
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.neonGlowFrame
import com.example.viewmodel.AssetsFeedState
import com.example.viewmodel.SnapStudioUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetHubScreen(
    uiState: SnapStudioUiState,
    assetsFeed: AssetsFeedState,
    onSelectTab: (AssetCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onInspectAsset: (StudioAsset) -> Unit,
    onCloseInspector: () -> Unit,
    onImportDeviceUri: (String, String) -> Unit,
    onSendToEdit: (StudioAsset) -> Unit,
    onRemixInGen: (StudioAsset) -> Unit,
    onAnalyzeAsset: (Bitmap?) -> Unit,
    onDeleteAsset: (StudioAsset) -> Unit,
    onJumpToCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val assets = (assetsFeed as? AssetsFeedState.Success)?.items ?: emptyList()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportDeviceUri(uri.toString(), "Device Capture #${(100..999).random()}")
        }
    }

    val filteredAssets = remember(assets, uiState.activeAssetTab, uiState.searchQuery) {
        val q = uiState.searchQuery.trim().lowercase()
        assets.filter { entity ->
            val tabMatches = entity.category.equals(uiState.activeAssetTab.name, ignoreCase = true)
            val queryMatches = q.isEmpty() ||
                entity.title.lowercase().contains(q) ||
                entity.prompt.lowercase().contains(q) ||
                entity.styleTitan.lowercase().contains(q) ||
                entity.model.lowercase().contains(q)
            tabMatches && queryMatches
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 164.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            StudioHeroHeader(
                totalCount = assets.size,
                onJumpToCreate = onJumpToCreate
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            FirebaseSparkStatusBanner()
        }

        if (assetsFeed is AssetsFeedState.Error) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                StudioErrorBanner(message = assetsFeed.message)
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        "Search prompts, seeds, titans, models...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonBlue)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonBlue,
                    unfocusedBorderColor = BorderSubtle,
                    focusedContainerColor = GalaxySurface.copy(alpha = 0.9f),
                    unfocusedContainerColor = GalaxySurface.copy(alpha = 0.85f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asset_search_input")
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssetCategory.entries.forEach { tab ->
                    val active = uiState.activeAssetTab == tab
                    val accent = when (tab) {
                        AssetCategory.GENERATED -> NeonBlue
                        AssetCategory.EDITED -> NeonViolet
                        AssetCategory.DEVICE -> NeonBlue
                    }
                    val count = assets.count { it.category.equals(tab.name, ignoreCase = true) }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .neonGlowFrame(active = active, accentColor = accent, cornerRadius = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(tab) }
                            .testTag("asset_tab_${tab.name.lowercase()}"),
                        color = if (active) accent.copy(alpha = 0.16f) else GalaxySurface,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) accent else TextSecondary,
                                maxLines = 1
                            )
                            Text(
                                text = "$count",
                                style = MonoCodeStyle,
                                color = if (active) TextPrimary else TextMuted
                            )
                        }
                    }
                }
            }
        }

        if (uiState.activeAssetTab == AssetCategory.DEVICE) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                DeviceImportAndCloudCard(
                    onPickPhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }
        }

        if (assetsFeed is AssetsFeedState.Loading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = NeonBlue)
                        Text(
                            text = "Syncing Cloud Firestore Asset Hub...",
                            style = MonoCodeStyle,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else if (filteredAssets.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyAssetStateCard(
                    category = uiState.activeAssetTab,
                    onPrimaryAction = {
                        if (uiState.activeAssetTab == AssetCategory.DEVICE) {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } else {
                            onJumpToCreate()
                        }
                    }
                )
            }
        } else {
            items(filteredAssets, key = { it.id.ifBlank { it.title + it.seed } }) { asset ->
                AssetGridCard(
                    asset = asset,
                    onClick = { onInspectAsset(asset) }
                )
            }
        }
    }

    val inspecting = uiState.inspectingAsset
    if (inspecting != null) {
        ModalBottomSheet(
            onDismissRequest = onCloseInspector,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = GalaxySurface,
            contentColor = TextPrimary
        ) {
            AssetInspectorContent(
                asset = inspecting,
                analysisOutput = uiState.assetAnalysisOutput,
                analysisError = uiState.assetAnalysisError,
                isAnalyzing = uiState.isAnalyzingAsset,
                onSendToEdit = { onSendToEdit(inspecting) },
                onRemixInGen = { onRemixInGen(inspecting) },
                onAnalyze = {
                    val bitmap = runCatching {
                        if (!inspecting.contentUri.isNullOrBlank()) {
                            context.contentResolver.openInputStream(Uri.parse(inspecting.contentUri))
                                ?.use { BitmapFactory.decodeStream(it) }
                        } else {
                            BitmapFactory.decodeResource(
                                context.resources,
                                StudioCatalog.drawableResForKey(inspecting.drawableKey)
                            )
                        }
                    }.getOrNull()
                    onAnalyzeAsset(bitmap)
                },
                onDelete = { onDeleteAsset(inspecting) }
            )
        }
    }
}

@Composable
private fun StudioHeroHeader(
    totalCount: Int,
    onJumpToCreate: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .neonGlowFrame(active = true, accentColor = NeonBlue.copy(alpha = 0.7f), cornerRadius = 18.dp)
            .clip(RoundedCornerShape(18.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_studio_hero_1797278915937),
            contentDescription = stringResource(R.string.cd_snap_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            GalaxyBase.copy(alpha = 0.90f),
                            GalaxyBase.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = NeonBlue.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonBlue)
                ) {
                    Text(
                        text = "CLOUD FIRESTORE • LIVE",
                        style = MonoCodeStyle,
                        color = NeonBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "$totalCount SYNCED",
                    style = MonoCodeStyle,
                    color = TextSecondary
                )
            }
            Column {
                Text(
                    text = "Snap Studio Hub",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Owner-isolated metadata & node presets",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onJumpToCreate,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonBlue,
                            contentColor = GalaxyBase
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hero_new_generation_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceImportAndCloudCard(onPickPhoto: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp)),
        color = GalaxySurfaceElevated.copy(alpha = 0.92f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = GuardianGreen)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Device Media & Firestore Metadata Sync",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Import photos via Android Photo Picker with zero broad storage permissions. Metadata syncs automatically to Cloud Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            Button(
                onClick = onPickPhoto,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonViolet,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("device_import_photo_button")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_import_device))
            }
        }
    }
}

@Composable
private fun AssetGridCard(
    asset: StudioAsset,
    onClick: () -> Unit
) {
    val badgeColor = if (asset.category == AssetCategory.EDITED.name) NeonViolet else NeonBlue
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("asset_card_${asset.id}"),
        color = GalaxySurface.copy(alpha = 0.95f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(GalaxyBase)
            ) {
                AssetImageRenderer(
                    drawableKey = asset.drawableKey,
                    contentUri = asset.contentUri,
                    contentDescription = asset.title,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = GalaxyBase.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = asset.styleTitan,
                        style = MonoCodeStyle,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (asset.seed > 0L) {
                    Surface(
                        color = GalaxyBase.copy(alpha = 0.76f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "#${asset.seed.toString().takeLast(5)}",
                            style = MonoCodeStyle,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = asset.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${asset.model} • ${asset.resolution}",
                    style = MonoCodeStyle,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AssetImageRenderer(
    drawableKey: String?,
    contentUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    if (!contentUri.isNullOrBlank()) {
        AsyncImage(
            model = contentUri,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = StudioCatalog.drawableResForKey(drawableKey)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
private fun EmptyAssetStateCard(
    category: AssetCategory,
    onPrimaryAction: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
        color = GalaxySurface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (category == AssetCategory.DEVICE) Icons.Rounded.FolderOpen else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = NeonBlue,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "No ${category.label} assets yet",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = when (category) {
                    AssetCategory.GENERATED -> "Launch Img-Gen with Adobe or Nano Banana presets to synthesize assets."
                    AssetCategory.EDITED -> "Open Img-Edit to mask, inpaint, and save refined studio versions."
                    AssetCategory.DEVICE -> "Import any image from your device gallery to start editing."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Button(
                onClick = onPrimaryAction,
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = GalaxyBase),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (category == AssetCategory.DEVICE) "Pick Device Photo" else "Open Studio")
            }
        }
    }
}

@Composable
private fun AssetInspectorContent(
    asset: StudioAsset,
    analysisOutput: String?,
    analysisError: String?,
    isAnalyzing: Boolean,
    onSendToEdit: () -> Unit,
    onRemixInGen: () -> Unit,
    onAnalyze: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, NeonBlue.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
        ) {
            AssetImageRenderer(
                drawableKey = asset.drawableKey,
                contentUri = asset.contentUri,
                contentDescription = asset.title,
                modifier = Modifier.fillMaxSize()
            )
        }

        Text(
            text = asset.title,
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary
        )

        Text(
            text = asset.prompt,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Surface(
            color = GalaxyBase,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(16.dp))
                    Text("CLOUD FIRESTORE METADATA CHUNK", style = MonoCodeStyle, color = NeonBlue)
                }
                Text(
                    text = asset.metadataJson,
                    style = MonoCodeStyle,
                    color = TextPrimary.copy(alpha = 0.88f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onSendToEdit,
                colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = Color.White),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("inspector_send_to_edit")
            ) {
                Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Img-Edit")
            }
            Button(
                onClick = onRemixInGen,
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = GalaxyBase),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("inspector_remix_gen")
            ) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Remix")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onAnalyze,
                border = BorderStroke(1.dp, NeonBlue),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("inspector_analyze_ai")
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = NeonBlue)
                } else {
                    Icon(Icons.Rounded.DocumentScanner, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gemini Vision Audit", color = NeonBlue)
            }
            OutlinedButton(
                onClick = onDelete,
                border = BorderStroke(1.dp, GuardianRed.copy(alpha = 0.7f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("inspector_delete_asset")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete asset", tint = GuardianRed)
            }
        }

        if (analysisError != null) {
            StudioErrorBanner(message = analysisError)
        }

        if (analysisOutput != null) {
            Surface(
                color = GalaxySurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = analysisOutput,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
