package com.pretair.launcher.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pretair.launcher.data.QuickNoteItem
import com.pretair.launcher.ui.theme.LocalPretairAppearance
import com.pretair.launcher.ui.theme.LocalPretairStrings
import com.pretair.launcher.ui.theme.PretairColors
import com.pretair.launcher.ui.theme.pretairSurface

@Composable
fun NotesDialog(
    notes: List<QuickNoteItem>,
    onAddNote: (title: String, content: String, isUrl: Boolean) -> Unit,
    onDeleteNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    val context = LocalContext.current

    var titleInput by remember { mutableStateOf("") }
    var contentInput by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(86f)
            .background(Color.Black.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .fillMaxHeight(0.82f),
            shape = RoundedCornerShape(28.dp),
            color = if (appearance.isLiquidGlass) Color.Transparent else appearance.tonalBackground,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .let { m ->
                        if (appearance.isLiquidGlass) {
                            m.pretairSurface(
                                appearance = appearance,
                                shape = RoundedCornerShape(28.dp),
                                isHovered = false,
                                isAccentTinted = false,
                                useHazeBackdrop = true,
                                borderWidth = 1.dp
                            )
                        } else {
                            m.border(1.dp, appearance.tonalBorder, RoundedCornerShape(28.dp))
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(appearance.tonalSurfaceElevated.copy(alpha = 0.85f))
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isEnglish) "Notes & Quick Links" else "Заметки и быстрые ссылки",
                            style = MaterialTheme.typography.titleLarge,
                            color = PretairColors.TextPrimary
                        )
                        Text(
                            text = if (strings.isEnglish) {
                                "Store server codes, Wi-Fi notes or URLs to open in Quest Browser"
                            } else {
                                "Коды серверов, пароли Wi-Fi или ссылки для открытия в браузере"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = PretairColors.TextSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(appearance.tonalSurfaceHover)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = PretairColors.TextPrimary)
                    }
                }

                HorizontalDivider(color = PretairColors.BorderSubtle)

                // Add note row
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    if (strings.isEnglish) "Title..." else "Название...",
                                    color = PretairColors.TextMuted
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = appearance.accent,
                                unfocusedBorderColor = appearance.tonalBorder,
                                focusedTextColor = PretairColors.TextPrimary,
                                unfocusedTextColor = PretairColors.TextPrimary,
                                focusedContainerColor = appearance.tonalSurface,
                                unfocusedContainerColor = appearance.tonalSurface
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.38f)
                        )
                        OutlinedTextField(
                            value = contentInput,
                            onValueChange = { contentInput = it },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    if (strings.isEnglish) "Text or https://..." else "Текст или https://...",
                                    color = PretairColors.TextMuted
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = appearance.accent,
                                unfocusedBorderColor = appearance.tonalBorder,
                                focusedTextColor = PretairColors.TextPrimary,
                                unfocusedTextColor = PretairColors.TextPrimary,
                                focusedContainerColor = appearance.tonalSurface,
                                unfocusedContainerColor = appearance.tonalSurface
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.62f)
                        )
                        Button(
                            onClick = {
                                val t = titleInput.trim()
                                val c = contentInput.trim()
                                if (c.isNotEmpty()) {
                                    val isUrl = c.startsWith("http://", true) || c.startsWith("https://", true)
                                    onAddNote(if (t.isNotEmpty()) t else c.take(28), c, isUrl)
                                    titleInput = ""
                                    contentInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = appearance.accent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                HorizontalDivider(color = PretairColors.BorderSubtle)

                if (notes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (strings.isEnglish) "No notes yet" else "Пока нет заметок",
                            style = MaterialTheme.typography.titleMedium,
                            color = PretairColors.TextMuted
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        items(notes, key = { it.id }) { note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pretairSurface(
                                        appearance = appearance,
                                        shape = RoundedCornerShape(16.dp),
                                        isHovered = false,
                                        isAccentTinted = note.isUrl,
                                        useHazeBackdrop = true,
                                        borderWidth = 1.dp
                                    )
                                    .let { m ->
                                        if (note.isUrl) {
                                            m.clickable {
                                                runCatching {
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(note.content))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    context.startActivity(intent)
                                                }
                                            }
                                        } else m
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (note.isUrl) Icons.Rounded.Link else Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = appearance.accentBright,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = PretairColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PretairColors.TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (note.isUrl) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = appearance.accentBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteNote(note.id) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.delete,
                                        tint = PretairColors.Danger,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
