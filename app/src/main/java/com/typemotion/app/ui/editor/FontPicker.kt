package com.typemotion.app.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typemotion.app.ui.fonts.AppFont
import com.typemotion.app.ui.fonts.FONT_PREVIEW_SAMPLE_LATIN
import com.typemotion.app.ui.fonts.FontCategory
import com.typemotion.app.ui.fonts.FontRegistry

/**
 * Font picker bottom sheet (Part A / Step 2).
 *
 * Lists all 100 bundled fonts with a LIVE preview of the typed text in
 * each font (falling back to the "TypeMotion AaBb 123" sample when there
 * is no typed text yet). Categories mirror the registry — Main, Caption,
 * Language — plus search. Tapping a font applies it; the sheet stays
 * open so the user can try several fonts in a row.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FontPickerSheet(
    typedText: String,
    selectedFontId: String,
    onFontSelected: (AppFont) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<FontCategory?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val filtered = remember(query, category) {
        val byCategory = if (category == null) FontRegistry.allFonts()
        else FontRegistry.fontsByCategory(category!!)
        val q = query.trim().lowercase()
        if (q.isEmpty()) byCategory
        else byCategory.filter {
            it.displayName.lowercase().contains(q) || it.id.contains(q)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                text = "Add font",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${FontRegistry.allFonts().size} fonts bundled — tap one to try it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search fonts") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = category == null,
                    onClick = { category = null },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = category == FontCategory.MAIN,
                    onClick = { category = FontCategory.MAIN },
                    label = { Text("Main") }
                )
                FilterChip(
                    selected = category == FontCategory.CAPTION,
                    onClick = { category = FontCategory.CAPTION },
                    label = { Text("Caption") }
                )
                FilterChip(
                    selected = category == FontCategory.LANGUAGE,
                    onClick = { category = FontCategory.LANGUAGE },
                    label = { Text("Language") }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(420.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.id }) { font ->
                    val preview = typedText.ifBlank { FONT_PREVIEW_SAMPLE_LATIN }
                    val family = remember(font.id) {
                        FontRegistry.fontFamilyFor(context, font)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onFontSelected(font) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            text = preview,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = family
                            ),
                            fontWeight = if (font.id == selectedFontId) FontWeight.Bold else FontWeight.Normal,
                            color = if (font.id == selectedFontId)
                                MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = font.displayName +
                                if (font.id == selectedFontId) "  •  selected" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
