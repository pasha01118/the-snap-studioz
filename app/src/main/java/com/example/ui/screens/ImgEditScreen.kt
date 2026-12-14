package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EditParameters
import com.example.model.EditorTitanPreset
import com.example.model.StudioCatalog
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.FirebaseSparkStatusBanner
import com.example.ui.theme.GalaxyBase
import com.example.ui.theme.GalaxySurface
import com.example.ui.theme.GalaxySurfaceElevated
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StudioDropdownChip
import com.example.ui.theme.StudioErrorBanner
import com.example.ui.theme.StyleTitanButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.neonGlowFrame
import com.example.viewmodel.SnapStudioUiState

@Composable
fun ImgEditScreen(
    uiState: SnapStudioUiState,
    onSelectEditorTitan: (EditorTitanPreset) -> Unit,
    onUpdateEditParams: ((EditParameters) -> EditParameters) -> Unit,
    onInstructionChange: (String) -> Unit,
    onAddMaskStroke: (List<Offset>) -> Unit,
    onSmartSelect: (Float, Float) -> Unit,
    onUndoStroke: () -> Unit,
    onClearMask: () -> Unit,
    onLoadDevicePhoto: (String) -> Unit,
    onApplyRefine: () -> Unit,
    modifier: Modifier = Modifier
) {
    val editParams = uiState.editParams
    val activeStrokePoints = remember { mutableStateListOf<Offset>() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onLoadDevicePhoto(uri.toString())
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section 1: Dedicated Edit Dropdowns (Inpaint, Denoise, Face Restore, Edge Detect, Feather)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "REFINER CONTROLS (MASK & LOGIC)",
                style = MonoCodeStyle,
                color = NeonViolet,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("edit_dropdown_bar")
            ) {
                item {
                    StudioDropdownChip(
                        label = "Mode",
                        value = editParams.mode,
                        options = StudioCatalog.editModeOptions,
                        icon = Icons.Rounded.Brush,
                        accentColor = NeonViolet,
                        isHighlighted = true,
                        onSelect = { v -> onUpdateEditParams { it.copy(mode = v) } }
                    )
                }
                item {
                    StudioDropdownChip(
                        label = "Denoise",
                        value = "${editParams.denoisingStrength}",
                        options = StudioCatalog.denoiseOptions,
                        icon = Icons.Rounded.Tune,
                        accentColor = NeonViolet,
                        onSelect = { v -> onUpdateEditParams { it.copy(denoisingStrength = v.toFloatOrNull() ?: 0.45f) } }
                    )
                }
                item {
                    StudioDropdownChip(
                        label = "Face Restore",
                        value = editParams.faceRestoration,
                        options = StudioCatalog.faceRestoreOptions,
                        icon = Icons.Rounded.FaceRetouchingNatural,
                        accentColor = NeonViolet,
                        onSelect = { v -> onUpdateEditParams { it.copy(faceRestoration = v) } }
                    )
                }
                item {
                    StudioDropdownChip(
                        label = "Edge Logic",
                        value = editParams.edgeDetection,
                        options = StudioCatalog.edgeDetectOptions,
                        icon = Icons.Rounded.GridOn,
                        accentColor = NeonViolet,
                        onSelect = { v -> onUpdateEditParams { it.copy(edgeDetection = v) } }
                    )
                }
                item {
                    StudioDropdownChip(
                        label = "Feather",
                        value = "${editParams.maskFeatherPx}px",
                        options = StudioCatalog.featherOptions,
                        icon = Icons.Rounded.BlurOn,
                        accentColor = NeonViolet,
                        onSelect = { v ->
                            val px = v.removeSuffix("px").toIntOrNull() ?: 12
                            onUpdateEditParams { it.copy(maskFeatherPx = px) }
                        }
                    )
                }
            }
        }

        // Section 2: 10 Editor Style Titans (Photoshop, Corel Draw, etc.)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("EDITOR STYLE TITANS (10)", style = MonoCodeStyle, color = TextSecondary)
                Text("ACTIVE: ${uiState.activeEditorTitan.name.uppercase()}", style = MonoCodeStyle, color = NeonViolet)
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("editor_style_titans_row")
            ) {
                items(StudioCatalog.editorTitans, key = { it.id }) { titan ->
                    StyleTitanButton(
                        title = titan.name,
                        subtitle = titan.tag,
                        isActive = uiState.activeEditorTitan.id == titan.id,
                        accentColor = NeonViolet,
                        onClick = { onSelectEditorTitan(titan) }
                    )
                }
            }
        }

        // Section 3: Interactive Masking & Drawing Canvas
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.editTargetTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Drag finger across canvas to paint ${if (editParams.softEdgeMask) "soft-edge" else "hard"} mask",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    border = BorderStroke(1.dp, NeonBlue),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("edit_pick_photo_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = stringResource(R.string.cd_pick_media), tint = NeonBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Photo", color = NeonBlue, style = MaterialTheme.typography.labelMedium)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .neonGlowFrame(active = uiState.maskStrokes.isNotEmpty() || uiState.isRefining, accentColor = NeonViolet, cornerRadius = 18.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(GalaxyBase)
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(editParams.brushSizeDp, editParams.softEdgeMask) {
                        detectDragGestures(
                            onDragStart = { start ->
                                activeStrokePoints.clear()
                                activeStrokePoints.add(start)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                activeStrokePoints.add(change.position)
                            },
                            onDragEnd = {
                                if (activeStrokePoints.size >= 2) {
                                    onAddMaskStroke(activeStrokePoints.toList())
                                }
                                activeStrokePoints.clear()
                            },
                            onDragCancel = {
                                activeStrokePoints.clear()
                            }
                        )
                    }
                    .testTag("img_edit_mask_canvas")
            ) {
                AssetImageRenderer(
                    drawableKey = uiState.editTargetDrawableKey,
                    contentUri = uiState.editTargetUri,
                    contentDescription = "Editable studio canvas",
                    modifier = Modifier.fillMaxSize()
                )

                // Mask Stroke Overlay Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    fun drawMaskPath(points: List<Offset>, widthDp: Float, soft: Boolean) {
                        if (points.size < 2) return
                        val path = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 1 until points.size) {
                                lineTo(points[i].x, points[i].y)
                            }
                        }
                        val widthPx = widthDp.dp.toPx()
                        if (soft) {
                            drawPath(
                                path = path,
                                color = NeonViolet.copy(alpha = 0.22f),
                                style = Stroke(width = widthPx * 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                        drawPath(
                            path = path,
                            color = NeonViolet.copy(alpha = 0.52f),
                            style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = path,
                            color = NeonBlue.copy(alpha = 0.72f),
                            style = Stroke(width = widthPx * 0.22f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    uiState.maskStrokes.forEach { stroke ->
                        drawMaskPath(stroke.points, stroke.brushWidth, stroke.softEdge)
                    }
                    if (activeStrokePoints.size >= 2) {
                        drawMaskPath(activeStrokePoints, editParams.brushSizeDp, editParams.softEdgeMask)
                    }
                }

                // Canvas Overlay HUD
                Surface(
                    color = GalaxyBase.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "${editParams.mode} • ${uiState.maskStrokes.size} mask layer(s)",
                        style = MonoCodeStyle,
                        color = NeonViolet,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (uiState.isRefining) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(GalaxyBase.copy(alpha = 0.76f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = NeonViolet)
                            Text(
                                text = "Editor Sir Refining (${uiState.activeEditorTitan.name})...",
                                style = MaterialTheme.typography.titleSmall,
                                color = NeonViolet
                            )
                        }
                    }
                }
            }

            // Brush, Soft-Edge, Smart-Select, Undo & Clear Toolbar
            Surface(
                color = GalaxySurfaceElevated.copy(alpha = 0.92f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSmartSelect(canvasSize.width.toFloat(), canvasSize.height.toFloat()) },
                            border = BorderStroke(1.dp, NeonBlue),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("smart_select_mask_button")
                        ) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Smart-Select", color = NeonBlue, style = MaterialTheme.typography.labelMedium)
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        IconButton(
                            onClick = onUndoStroke,
                            enabled = uiState.maskStrokes.isNotEmpty(),
                            modifier = Modifier.testTag("undo_mask_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = stringResource(R.string.cd_undo_stroke),
                                tint = if (uiState.maskStrokes.isNotEmpty()) TextPrimary else BorderSubtle
                            )
                        }
                        IconButton(
                            onClick = onClearMask,
                            enabled = uiState.maskStrokes.isNotEmpty(),
                            modifier = Modifier.testTag("clear_mask_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = stringResource(R.string.cd_clear_mask),
                                tint = if (uiState.maskStrokes.isNotEmpty()) NeonViolet else BorderSubtle
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Brush ${editParams.brushSizeDp.toInt()}dp",
                            style = MonoCodeStyle,
                            color = TextSecondary
                        )
                        Slider(
                            value = editParams.brushSizeDp,
                            onValueChange = { v -> onUpdateEditParams { it.copy(brushSizeDp = v) } },
                            valueRange = 8f..56f,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonViolet,
                                activeTrackColor = NeonViolet
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text("Soft", style = MonoCodeStyle, color = TextSecondary)
                        Switch(
                            checked = editParams.softEdgeMask,
                            onCheckedChange = { checked -> onUpdateEditParams { it.copy(softEdgeMask = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = GalaxyBase, checkedTrackColor = NeonViolet)
                        )
                    }
                }
            }

            if (uiState.editErrorMessage != null) {
                StudioErrorBanner(message = uiState.editErrorMessage)
            }

            if (uiState.latestEditNote != null) {
                FirebaseSparkStatusBanner(text = uiState.latestEditNote)
            }
        }

        // Section 4: Edit Instruction & Refine CTA
        Surface(
            color = GalaxySurface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.editInstruction,
                    onValueChange = onInstructionChange,
                    label = { Text("Editor Sir Mask Instruction", color = TextSecondary) },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonViolet,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = GalaxyBase,
                        unfocusedContainerColor = GalaxyBase
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_instruction_input")
                )

                Button(
                    onClick = onApplyRefine,
                    enabled = !uiState.isRefining,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonViolet,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("apply_refine_button")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isRefining) "Applying Refine..." else "Apply ${uiState.activeEditorTitan.name} Refine",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
