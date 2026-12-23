package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalAppStrings
import com.example.editor.StickerCatalog
import com.example.editor.StickerCategory
import com.example.editor.VectorStickerType
import com.example.editor.WorldFlagsCatalog
import com.example.ui.theme.AmberGoldOnPrimary
import com.example.ui.theme.EditorAccentGold
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerPickerSheet(
    onSelectSticker: (VectorStickerType, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    var activeCategory by remember { mutableStateOf(StickerCategory.entries.first()) }
    var countryQuery by remember { mutableStateOf("") }

    val stickers = remember(activeCategory) {
        VectorStickerType.entries.filter {
            it.category == activeCategory && it != VectorStickerType.FLAG_COUNTRY
        }
    }

    val filteredFlags = remember(countryQuery) {
        val q = countryQuery.trim().lowercase()
        if (q.isEmpty()) {
            WorldFlagsCatalog.ALL_FLAGS
        } else {
            WorldFlagsCatalog.ALL_FLAGS.filter {
                it.nameEn.lowercase().contains(q) ||
                    it.nameId.lowercase().contains(q) ||
                    it.iso.lowercase().contains(q)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1D1C1B),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = s.stickerPickerTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = s.cancel,
                        tint = Color.White.copy(alpha = 0.8f),
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StickerCategory.entries) { cat ->
                    val count = remember(cat) {
                        if (cat == StickerCategory.FLAGS) {
                            WorldFlagsCatalog.ALL_FLAGS.size
                        } else {
                            VectorStickerType.entries.count {
                                it.category == cat && it != VectorStickerType.FLAG_COUNTRY
                            }
                        }
                    }
                    val label = if (s.isIndonesian) "${cat.labelId} ($count)" else "${cat.labelEn} ($count)"
                    FilterChip(
                        selected = cat == activeCategory,
                        onClick = { activeCategory = cat },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EditorAccentGold,
                            selectedLabelColor = AmberGoldOnPrimary,
                            labelColor = Color.White.copy(alpha = 0.85f),
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sticker_cat_${cat.name.lowercase()}"),
                    )
                }
            }

            if (activeCategory == StickerCategory.FLAGS) {
                OutlinedTextField(
                    value = countryQuery,
                    onValueChange = { countryQuery = it },
                    singleLine = true,
                    placeholder = {
                        Text(s.searchCountryHint, color = Color.White.copy(alpha = 0.55f))
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = EditorAccentGold)
                    },
                    trailingIcon = {
                        if (countryQuery.isNotEmpty()) {
                            IconButton(onClick = { countryQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = s.cancel, tint = Color.White.copy(alpha = 0.7f))
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = EditorAccentGold,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                        focusedContainerColor = Color(0xFF282624),
                        unfocusedContainerColor = Color(0xFF282624),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sticker_country_search"),
                )

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 84.dp),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 380.dp),
                ) {
                    items(filteredFlags, key = { it.iso }) { flag ->
                        val label = if (s.isIndonesian) flag.nameId else flag.nameEn
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF2B2927),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectSticker(VectorStickerType.FLAG_COUNTRY, flag.iso) }
                                .testTag("sticker_flag_${flag.iso.lowercase()}"),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.2f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawIntoCanvas { canvas ->
                                            val nc = canvas.nativeCanvas
                                            nc.save()
                                            nc.translate(size.width / 2f, size.height / 2f)
                                            WorldFlagsCatalog.drawFlagByIso(
                                                canvas = nc,
                                                iso = flag.iso,
                                                radius = min(size.width, size.height) * 0.44f,
                                            )
                                            nc.restore()
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 82.dp),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 380.dp),
                ) {
                    items(stickers, key = { it.name }) { sticker ->
                        val label = if (s.isIndonesian) sticker.labelId else sticker.labelEn
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF2B2927),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectSticker(sticker, null) }
                                .testTag("sticker_item_${sticker.name.lowercase()}"),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawIntoCanvas { canvas ->
                                            val nc = canvas.nativeCanvas
                                            nc.save()
                                            nc.translate(size.width / 2f, size.height / 2f)
                                            StickerCatalog.drawSticker(
                                                canvas = nc,
                                                type = sticker,
                                                radius = min(size.width, size.height) * 0.42f,
                                            )
                                            nc.restore()
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
