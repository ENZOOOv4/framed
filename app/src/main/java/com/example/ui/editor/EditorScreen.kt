package com.example.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AspectRatioOption
import com.example.data.BorderStyle
import com.example.data.DateStampStyle
import com.example.data.EditRecipe
import com.example.data.FilmLook
import com.example.data.LightLeakStyle
import com.example.data.PhotoRecord
import com.example.data.SplitTonePreset
import com.example.ui.components.FramedPhotoPreview
import com.example.ui.theme.AmberGold
import com.example.ui.theme.Charcoal
import com.example.ui.theme.Graphite
import com.example.ui.theme.Hairline
import com.example.ui.theme.HalationRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Obsidian
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SilverMist
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun EditorScreen(
    photoId: Long,
    viewModel: EditorViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(photoId) {
        viewModel.loadPhoto(photoId)
    }

    LaunchedEffect(state.feedbackMessage) {
        if (state.feedbackMessage != null) {
            delay(2400)
            viewModel.clearFeedback()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Obsidian)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // ── TOP EDITOR BAR ─────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = WarmIvory
                        )
                    }
                    Text(
                        text = stringResource(R.string.label_editor_title),
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 22.sp,
                        color = WarmIvory
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = viewModel::toggleFavorite,
                        modifier = Modifier.testTag("editor_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (state.photo?.isFavorite == true) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (state.photo?.isFavorite == true) HalationRed else SilverMist
                        )
                    }
                    IconButton(
                        onClick = viewModel::resetEdits,
                        modifier = Modifier.testTag("editor_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = stringResource(R.string.cd_reset_edits),
                            tint = SilverMist
                        )
                    }
                    IconButton(
                        onClick = { viewModel.sharePhoto(context) },
                        modifier = Modifier.testTag("editor_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.cd_share_photo),
                            tint = WarmIvory
                        )
                    }
                    Surface(
                        onClick = viewModel::exportToGallery,
                        color = AmberGold,
                        shape = CircleShape,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .testTag("editor_export_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = stringResource(R.string.cd_export_photo),
                                tint = Obsidian,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Export",
                                style = MaterialTheme.typography.labelLarge,
                                color = Obsidian,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // ── LIVE PHOTO PREVIEW STAGE (PRESS & HOLD FOR BEFORE/AFTER) ─
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (state.isLoading || state.photo == null) {
                    CircularProgressIndicator(color = AmberGold)
                } else {
                    val photo = state.photo!!
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        viewModel.setComparingOriginal(true)
                                        tryAwaitRelease()
                                        viewModel.setComparingOriginal(false)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        FramedPhotoPreview(
                            record = photo,
                            recipe = state.draftRecipe,
                            showOriginal = state.isComparingOriginal,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Before / After badge while pressing
                    if (state.isComparingOriginal) {
                        Surface(
                            color = Obsidian.copy(alpha = 0.85f),
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp)
                        ) {
                            Text(
                                text = "ORIGINAL",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = AmberGold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Subtle feedback toast pill
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.feedbackMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    ) {
                        Surface(
                            color = Charcoal.copy(alpha = 0.94f),
                            shape = CircleShape,
                            modifier = Modifier.border(1.dp, AmberGold.copy(alpha = 0.6f), CircleShape)
                        ) {
                            Text(
                                text = state.feedbackMessage.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberGold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (state.isWorking) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Obsidian.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = AmberGold)
                        }
                    }
                }
            }

            // ── HINT + SAVE ROW ────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Compare,
                        contentDescription = null,
                        tint = SilverMist,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Hold photo to compare",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMist
                    )
                }
                if (state.hasUnsavedChanges) {
                    Surface(
                        onClick = viewModel::saveEdits,
                        color = Graphite,
                        shape = CircleShape,
                        modifier = Modifier
                            .border(1.dp, AmberGold, CircleShape)
                            .testTag("editor_save_button")
                    ) {
                        Text(
                            text = "Save Edits",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberGold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                } else {
                    Text(
                        text = state.photo?.specsSummary.orEmpty(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = SilverMist
                    )
                }
            }

            // ── BOTTOM FILM LAB CONTROL DECK ───────────────────────────
            Surface(
                color = Charcoal,
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = Hairline,
                        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Tab bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        EditorTab.entries.forEach { tab ->
                            val selected = tab == state.activeTab
                            Surface(
                                onClick = { viewModel.setTab(tab) },
                                color = if (selected) AmberGold.copy(alpha = 0.16f) else Color.Transparent,
                                shape = CircleShape,
                                modifier = Modifier.testTag("editor_tab_${tab.name.lowercase()}")
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontSize = 12.sp,
                                    color = if (selected) AmberGold else SilverMist,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }

                    // Active panel content
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        val photo = state.photo
                        if (photo != null) {
                            when (state.activeTab) {
                                EditorTab.LOOKS -> LooksTabPanel(
                                    photo = photo,
                                    recipe = state.draftRecipe,
                                    onSelectLook = viewModel::selectLook,
                                    onIntensityChange = viewModel::setLookIntensity
                                )
                                EditorTab.COLOR -> ColorTabPanel(
                                    recipe = state.draftRecipe,
                                    viewModel = viewModel
                                )
                                EditorTab.FX -> FxTabPanel(
                                    recipe = state.draftRecipe,
                                    viewModel = viewModel
                                )
                                EditorTab.FINISH -> FinishTabPanel(
                                    recipe = state.draftRecipe,
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LooksTabPanel(
    photo: PhotoRecord,
    recipe: EditRecipe,
    onSelectLook: (FilmLook) -> Unit,
    onIntensityChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilmLook.entries.forEach { look ->
                val selected = recipe.filmLook == look
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(78.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectLook(look) }
                        .padding(vertical = 4.dp)
                        .testTag("editor_look_${look.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) AmberGold else Hairline,
                                shape = RoundedCornerShape(10.dp)
                            )
                    ) {
                        FramedPhotoPreview(
                            record = photo,
                            recipe = EditRecipe(
                                filmLook = look,
                                cropAspect = AspectRatioOption.RATIO_1_1,
                                borderStyle = BorderStyle.PLAIN
                            ),
                            compactMode = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = look.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (selected) AmberGold else WarmIvory,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "${recipe.filmLook.displayName}  ·  ${recipe.filmLook.tagline}",
            style = MaterialTheme.typography.bodyMedium,
            color = SilverMist
        )
        Spacer(modifier = Modifier.height(4.dp))
        EditorSliderRow(
            label = "INTENSITY",
            value = recipe.lookIntensity,
            range = 0f..1f,
            formatText = "${(recipe.lookIntensity * 100).toInt()}%",
            onValueChange = onIntensityChange
        )
    }
}

@Composable
private fun ColorTabPanel(recipe: EditRecipe, viewModel: EditorViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        EditorSliderRow("EXPOSURE", recipe.exposure, -1f..1f, formatSigned(recipe.exposure), viewModel::setExposure)
        EditorSliderRow("CONTRAST", recipe.contrast, -1f..1f, formatSigned(recipe.contrast), viewModel::setContrast)
        EditorSliderRow("HIGHLIGHTS", recipe.highlights, -1f..1f, formatSigned(recipe.highlights), viewModel::setHighlights)
        EditorSliderRow("SHADOWS", recipe.shadows, -1f..1f, formatSigned(recipe.shadows), viewModel::setShadows)
        EditorSliderRow("FADE", recipe.fade, 0f..1f, "${(recipe.fade * 100).toInt()}%", viewModel::setFade)
        EditorSliderRow("WARMTH", recipe.warmth, -1f..1f, formatSigned(recipe.warmth), viewModel::setWarmth)
        EditorSliderRow("TINT", recipe.tint, -1f..1f, formatSigned(recipe.tint), viewModel::setTint)
        EditorSliderRow("SATURATION", recipe.saturation, -1f..1f, formatSigned(recipe.saturation), viewModel::setSaturation)

        Spacer(modifier = Modifier.height(8.dp))
        Text("COLOR GRADE", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SilverMist)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SplitTonePreset.entries.forEach { preset ->
                val sel = preset == recipe.splitTonePreset
                Surface(
                    onClick = { viewModel.setSplitTone(preset) },
                    color = if (sel) AmberGold else Graphite,
                    shape = CircleShape
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 11.sp,
                        color = if (sel) Obsidian else WarmIvory,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun FxTabPanel(recipe: EditRecipe, viewModel: EditorViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        EditorSliderRow("GRAIN", recipe.grain, 0f..1f, "${(recipe.grain * 100).toInt()}%", viewModel::setGrain)
        EditorSliderRow("HALATION", recipe.halation, 0f..1f, "${(recipe.halation * 100).toInt()}%", viewModel::setHalation)
        EditorSliderRow("GLOW", recipe.glow, 0f..1f, "${(recipe.glow * 100).toInt()}%", viewModel::setGlow)
        EditorSliderRow("VIGNETTE", recipe.vignette, 0f..1f, "${(recipe.vignette * 100).toInt()}%", viewModel::setVignette)
        EditorSliderRow("DUST", recipe.dustScratches, 0f..1f, "${(recipe.dustScratches * 100).toInt()}%", viewModel::setDustScratches)

        Spacer(modifier = Modifier.height(8.dp))
        Text("LIGHT LEAKS", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SilverMist)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LightLeakStyle.entries.forEach { leak ->
                val sel = leak == recipe.lightLeakStyle
                Surface(
                    onClick = { viewModel.setLightLeak(leak) },
                    color = if (sel) AmberGold else Graphite,
                    shape = CircleShape
                ) {
                    Text(
                        text = leak.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 11.sp,
                        color = if (sel) Obsidian else WarmIvory,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun FinishTabPanel(recipe: EditRecipe, viewModel: EditorViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("BORDER", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SilverMist)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BorderStyle.entries.forEach { style ->
                val sel = style == recipe.borderStyle
                Surface(
                    onClick = { viewModel.setBorder(style) },
                    color = if (sel) AmberGold else Graphite,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("border_${style.name.lowercase()}")
                ) {
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 11.5.sp,
                        color = if (sel) Obsidian else WarmIvory,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }

        if (recipe.borderStyle == BorderStyle.SPECS) {
            OutlinedTextField(
                value = recipe.specsCaption,
                onValueChange = viewModel::setSpecsCaption,
                label = { Text("Custom caption (optional)", fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AmberGold,
                    unfocusedBorderColor = Hairline,
                    focusedTextColor = WarmIvory,
                    unfocusedTextColor = WarmIvory,
                    cursorColor = AmberGold
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text("DATE STAMP", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SilverMist)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DateStampStyle.entries.forEach { stamp ->
                val sel = stamp == recipe.dateStampStyle
                Surface(
                    onClick = { viewModel.setDateStamp(stamp) },
                    color = if (sel) AmberGold else Graphite,
                    shape = CircleShape
                ) {
                    Text(
                        text = stamp.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 11.sp,
                        color = if (sel) Obsidian else WarmIvory,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Text("ASPECT RATIO", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SilverMist)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AspectRatioOption.entries.forEach { aspect ->
                val sel = aspect == recipe.cropAspect
                Surface(
                    onClick = { viewModel.setCropAspect(aspect) },
                    color = if (sel) WarmIvory else Graphite,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = aspect.label,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = if (sel) Obsidian else WarmIvory,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun EditorSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    formatText: String,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.5.sp,
            color = SilverMist,
            modifier = Modifier.width(74.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = AmberGold,
                activeTrackColor = AmberGold,
                inactiveTrackColor = Hairline
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatText,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.5.sp,
            color = AmberGold,
            modifier = Modifier.width(44.dp)
        )
    }
}

private fun formatSigned(v: Float): String {
    val pct = (v * 100).toInt()
    return if (pct > 0) "+$pct" else "$pct"
}
