package com.asmody.ordinarynotes.ui.editor

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.asmody.ordinarynotes.data.model.Block
import com.asmody.ordinarynotes.data.model.RichSpan
import com.asmody.ordinarynotes.data.model.newBlockId
import com.asmody.ordinarynotes.ui.LocalNotesRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    pageId: String?,
) {
    val notesRepo = LocalNotesRepository.current
    val vm: EditorViewModel? = pageId?.let {
        viewModel(
            key = "editor-$pageId",
            factory = EditorViewModel.Factory(notesRepo, pageId),
        )
    }

    if (vm == null || pageId == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "Select a page from the sidebar",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val page by vm.page.collectAsState()
    val saveStatus by vm.saveStatus.collectAsState()
    val p = page ?: return

    var title by remember(p.id) { mutableStateOf(p.title) }
    var icon by remember(p.id) { mutableStateOf(p.icon) }
    var emojiPickerOpen by remember(p.id) { mutableStateOf(false) }

    LaunchedEffect(p.title) { title = p.title }
    LaunchedEffect(p.icon) { icon = p.icon }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top row inside the editor: just the save status pill (the global hamburger
            // lives in the AppRoot TopAppBar to avoid duplicate buttons).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))
                SaveStatusPill(status = saveStatus)
            }

            // Scrollable editor
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            ) {
                item {
                    IconRow(
                        icon = icon,
                        onPickEmoji = { emojiPickerOpen = true },
                    )
                }
                item {
                    TitleField(value = title, onChange = { title = it; vm.setTitle(it) })
                }
                items(p.blocks, key = { it.id }) { block ->
                    BlockRow(
                        block = block,
                        onRichChange = { rich -> vm.updateBlockRich(block.id, rich) },
                        onSlashCommand = { type ->
                            val newBlock = when (type) {
                                SlashType.H1 -> Block.Heading(level = 1, id = newBlockId(), rich = listOf(RichSpan(t = "")))
                                SlashType.H2 -> Block.Heading(level = 2, id = newBlockId(), rich = listOf(RichSpan(t = "")))
                                SlashType.H3 -> Block.Heading(level = 3, id = newBlockId(), rich = listOf(RichSpan(t = "")))
                                SlashType.Bullet -> Block.Bulleted(id = newBlockId(), rich = listOf(RichSpan(t = "")))
                                SlashType.Numbered -> Block.Numbered(id = newBlockId(), rich = listOf(RichSpan(t = "")))
                                SlashType.Todo -> Block.Todo(id = newBlockId(), rich = listOf(RichSpan(t = "")))
                                SlashType.Quote -> Block.Quote(id = newBlockId(), rich = listOf(RichSpan(t = "")))
                                SlashType.Code -> Block.Code(id = newBlockId(), rich = listOf(RichSpan(t = "")))
                                SlashType.Divider -> Block.Divider(id = newBlockId())
                            }
                            vm.changeType(block.id, newBlock)
                            vm.insertBlockAfter(block.id, Block.Paragraph(id = newBlockId()))
                        },
                        onSlashClear = {
                            // Replace current empty paragraph with a plain paragraph and remove slash text.
                            vm.updateBlockRich(block.id, listOf(RichSpan(t = "")))
                        },
                        onSplit = { offset -> vm.splitAt(block.id, offset) },
                        onEnter = {
                            vm.insertBlockAfter(block.id, Block.Paragraph(id = newBlockId()))
                        },
                        onBackspaceAtStart = {
                            // merge with previous; simplest behaviour: delete current if empty
                            vm.removeBlock(block.id)
                        },
                        onTodoToggle = { vm.toggleTodo(block.id) },
                    )
                }
                item { Spacer(Modifier.height(64.dp)) }
            }
        }

        if (emojiPickerOpen) {
            EmojiPickerDialog(
                onPick = { emoji ->
                    icon = emoji
                    vm.setIcon(emoji)
                    emojiPickerOpen = false
                },
                onClear = {
                    icon = null
                    vm.setIcon(null)
                    emojiPickerOpen = false
                },
                onDismiss = { emojiPickerOpen = false },
            )
        }
    }
}

@Composable
private fun SaveStatusPill(status: SaveStatus) {
    val text = when (status) {
        SaveStatus.Idle -> ""
        SaveStatus.Saving -> "Saving…"
        SaveStatus.Saved -> "Saved"
    }
    if (text.isEmpty()) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Icon(
            Icons.Outlined.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun IconRow(icon: String?, onPickEmoji: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .clickable(onClick = onPickEmoji)
                .padding(4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = icon?.takeIf { it.isNotBlank() } ?: "🌿",
                style = MaterialTheme.typography.headlineLarge,
            )
        }
    }
}

@Composable
private fun TitleField(value: String, onChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = androidx.compose.ui.unit.TextUnit(40f, androidx.compose.ui.unit.TextUnitType.Sp),
            fontWeight = FontWeight.Bold,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    Text(
                        "Untitled",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                    )
                }
                inner()
            }
        },
    )
}

private enum class SlashType { H1, H2, H3, Bullet, Numbered, Todo, Quote, Code, Divider }

@Composable
private fun BlockRow(
    block: Block,
    onRichChange: (List<RichSpan>) -> Unit,
    onSlashCommand: (SlashType) -> Unit,
    onSlashClear: () -> Unit,
    onSplit: (offset: Int) -> Unit,
    onEnter: () -> Unit,
    onBackspaceAtStart: () -> Unit,
    onTodoToggle: () -> Unit,
) {
    var slashOpen by remember(block.id) { mutableStateOf(false) }
    var slashQuery by remember(block.id) { mutableStateOf("") }
    val content = block.rich.joinToString("") { it.t }
    val isSlashTrigger = block is Block.Paragraph && content.startsWith("/") && block.rich.size <= 1 && block.rich.first().t.length <= 20

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        when (block) {
            is Block.Divider -> HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            is Block.Todo -> Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = block.checked, onToggle = onTodoToggle)
                Spacer(Modifier.width(8.dp))
                RichTextField(
                    plain = block.rich,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    onChange = onRichChange,
                    onSlash = { q, _ ->
                        slashQuery = q; slashOpen = true; onSlashClear()
                    },
                    onSplit = onSplit,
                    onEnter = onEnter,
                    onBackspaceAtStart = onBackspaceAtStart,
                )
            }
            is Block.Heading -> RichTextField(
                plain = block.rich,
                textStyle = when (block.level) {
                    1 -> MaterialTheme.typography.displaySmall
                    2 -> MaterialTheme.typography.headlineMedium
                    else -> MaterialTheme.typography.headlineSmall
                },
                fontWeight = FontWeight.Bold,
                onChange = onRichChange,
                onSlash = { q, _ -> slashQuery = q; slashOpen = true; onSlashClear() },
                onSplit = onSplit,
                onEnter = onEnter,
                onBackspaceAtStart = onBackspaceAtStart,
            )
            is Block.Bulleted -> Row {
                Bullet()
                Spacer(Modifier.width(8.dp))
                RichTextField(
                    plain = block.rich,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    onChange = onRichChange,
                    onSlash = { q, _ -> slashQuery = q; slashOpen = true; onSlashClear() },
                    onSplit = onSplit,
                    onEnter = onEnter,
                    onBackspaceAtStart = onBackspaceAtStart,
                )
            }
            is Block.Numbered -> Row {
                Numbered(indexHint = block.n)
                Spacer(Modifier.width(8.dp))
                RichTextField(
                    plain = block.rich,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    onChange = onRichChange,
                    onSlash = { q, _ -> slashQuery = q; slashOpen = true; onSlashClear() },
                    onSplit = onSplit,
                    onEnter = onEnter,
                    onBackspaceAtStart = onBackspaceAtStart,
                )
            }
            is Block.Quote -> Row {
                QuoteBar()
                Spacer(Modifier.width(8.dp))
                RichTextField(
                    plain = block.rich,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                    onChange = onRichChange,
                    onSlash = { q, _ -> slashQuery = q; slashOpen = true; onSlashClear() },
                    onSplit = onSplit,
                    onEnter = onEnter,
                    onBackspaceAtStart = onBackspaceAtStart,
                )
            }
            is Block.Code -> CodeBlock(
                text = content,
                onChange = { t ->
                    if (t.isEmpty()) onRichChange(emptyList())
                    else onRichChange(listOf(RichSpan(t = t, c = true)))
                },
            )
            is Block.Paragraph -> RichTextField(
                plain = block.rich,
                textStyle = MaterialTheme.typography.bodyLarge,
                onChange = onRichChange,
                onSlash = { q, _ ->
                    slashQuery = q; slashOpen = true; onSlashClear()
                },
                onSplit = onSplit,
                onEnter = onEnter,
                onBackspaceAtStart = onBackspaceAtStart,
            )
        }

        if (isSlashTrigger && slashOpen) {
            SlashMenu(
                query = slashQuery,
                onPick = { type ->
                    slashOpen = false
                    onSlashCommand(type)
                },
                onDismiss = {
                    slashOpen = false
                    onSlashClear()
                },
            )
        }
    }
}

@Composable
private fun Checkbox(checked: Boolean, onToggle: () -> Unit) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clickable(onClick = onToggle)
            .background(
                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.extraSmall,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Text(
                "✓",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun Bullet() {
    Text("•", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Numbered(indexHint: Int) {
    Text("$indexHint.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun QuoteBar() {
    Box(
        modifier = Modifier
            .width(3.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outline),
    )
}

@Composable
private fun CodeBlock(text: String, onChange: (String) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        BasicTextField(
            value = text,
            onValueChange = onChange,
            textStyle = TextStyle(
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                fontSize = androidx.compose.ui.unit.TextUnit(14f, androidx.compose.ui.unit.TextUnitType.Sp),
                color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth().padding(12.dp),
        )
    }
}

/**
 * Minimal rich-text field: flattens spans to plain text for editing,
 * then re-wraps into a single span preserving the trailing formatting hints.
 *
 * Slash commands: when content starts with `/`, returns the trailing query
 * via [onSlash] and the offset for cursor is implicit.
 */
@Composable
private fun RichTextField(
    plain: List<RichSpan>,
    textStyle: TextStyle,
    fontWeight: FontWeight? = null,
    onChange: (List<RichSpan>) -> Unit,
    onSlash: (query: String, offset: Int) -> Unit,
    onSplit: (offset: Int) -> Unit,
    onEnter: () -> Unit,
    onBackspaceAtStart: () -> Unit,
) {
    val flat = plain.joinToString("") { it.t }
    val lastSpan = plain.lastOrNull()
    var tfv by remember(plain) {
        mutableStateOf(TextFieldValue(text = flat, selection = androidx.compose.ui.text.TextRange(flat.length)))
    }

    BasicTextField(
        value = tfv,
        onValueChange = { v ->
            tfv = v
            val newText = v.text
            val richFlags = (lastSpan?.let { it.b to it.i to it.c } ?: (false to false to false))
            val newRich = if (newText.isEmpty()) emptyList() else listOf(
                RichSpan(t = newText, b = richFlags.first.first, i = richFlags.first.second, c = richFlags.second),
            )
            onChange(newRich)
            // Slash detection
            if (newText.startsWith("/") && newText.length <= 20) {
                onSlash(newText.removePrefix("/"), newText.length)
            }
        },
        textStyle = textStyle.copy(
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = fontWeight ?: textStyle.fontWeight,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            autoCorrect = true,
            capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences,
        ),
    )
    // Note: We're intentionally NOT wiring KeyboardActions for Enter/Backspace because
    // soft keyboard handling varies wildly across APIs and OEM IME. Split/insert are
    // triggered via explicit "Done" affordances in later iterations. For v1 we leave
    // editing simple and rely on cursor movement.
}

@Composable
private fun SlashMenu(query: String, onPick: (SlashType) -> Unit, onDismiss: () -> Unit) {
    val all = listOf(
        "Heading 1" to SlashType.H1,
        "Heading 2" to SlashType.H2,
        "Heading 3" to SlashType.H3,
        "Bulleted list" to SlashType.Bullet,
        "Numbered list" to SlashType.Numbered,
        "Todo" to SlashType.Todo,
        "Quote" to SlashType.Quote,
        "Code block" to SlashType.Code,
        "Divider" to SlashType.Divider,
    )
    val filtered = if (query.isBlank()) all else all.filter { it.first.contains(query, ignoreCase = true) }
    Surface(
        tonalElevation = 2.dp,
        shadowElevation = 4.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            filtered.forEach { (label, type) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(type) }
                        .padding(8.dp),
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun EmojiPickerDialog(onPick: (String) -> Unit, onClear: () -> Unit, onDismiss: () -> Unit) {
    val emojis = listOf(
        "📝","📓","📔","📒","📚","📖","📁","📂","📄","📃","📜",
        "🌿","🌱","🌳","🌲","🌴","🌵","🌷","🌸","🌹","🌺","🌻","🌼",
        "🍀","🍁","🍃","🌾","🌺","🌸",
        "🍎","🍊","🍋","🍌","🍉","🍇","🍓","🍒","🍑","🥭","🍍","🥥",
        "🍞","🥐","🥖","🥨","🥯","🥞","🧇","🥩","🍗","🍖","🍤","🍣",
        "☕","🍵","🥤","🧃","🍶","🍺",
        "⚽","🏀","🏈","⚾","🥎","🎾","🏐","🏉","🎱","🏓","🏸","🏒",
        "🎵","🎶","🎤","🎧","🎸","🎹","🥁","🎷","🎺","🎻","🎼",
        "✨","💡","🔥","💎","💰","💵","💴","💶","💷","💸",
        "❤️","🧡","💛","💚","💙","💜","🖤","🤍","🤎","💔","❣️","💕","💞","💓","💗","💖","💘","💝",
        "👍","👎","👏","🙌","🤝","🙏","💪","🤞","✌️","🤘","👌","✊","👊","🤙","👋","🤚","🖐️","✋",
        "🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐨","🐯","🦁","🐮","🐷","🐸","🐵","🐔","🐧","🐦",
        "🚀","🚗","🚕","🚙","🚌","🚎","🏎","🚓","🚑","🚒","🚐","🛻","🚚","🚛","🚜","🛴","🚲",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pick an icon") },
        text = {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
            ) {
                val rows: List<List<String>> = emojis.chunked(8)
                items(count = rows.size, key = { idx -> rows[idx].firstOrNull() ?: idx.toString() }) { idx ->
                    val row: List<String> = rows[idx]
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { e: String ->
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable { onPick(e) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(e, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        dismissButton = {
            TextButton(onClick = onClear) { Text("Remove icon") }
        },
    )
}
