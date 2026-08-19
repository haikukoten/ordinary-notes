package com.asmody.ordinarynotes.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A run of rich text inside a block. Plain text plus inline formatting.
 * Links are represented as their visible label; href is optional.
 */
@Serializable
data class RichSpan(
    val t: String = "",
    val b: Boolean = false,
    val i: Boolean = false,
    val c: Boolean = false,
    val h: String? = null,
) {
    val isPlain: Boolean get() = !b && !i && !c && h.isNullOrEmpty()
}

/**
 * Block types we support in v1 (Notion-flavored).
 * `id` is a stable string for diffing/UI keys; `rich` carries the rich-text spans.
 */
@Serializable
sealed class Block {
    abstract val id: String
    abstract val rich: List<RichSpan>

    /** Plain paragraph. */
    @Serializable
    @SerialName("p")
    data class Paragraph(
        override val id: String,
        override val rich: List<RichSpan> = emptyList(),
    ) : Block()

    /** Heading. level: 1, 2, or 3. */
    @Serializable
    @SerialName("h")
    data class Heading(
        val level: Int,
        override val id: String,
        override val rich: List<RichSpan> = emptyList(),
    ) : Block()

    /** Unordered list item. */
    @Serializable
    @SerialName("ul")
    data class Bulleted(
        override val id: String,
        override val rich: List<RichSpan> = emptyList(),
    ) : Block()

    /** Ordered (numbered) list item. */
    @Serializable
    @SerialName("ol")
    data class Numbered(
        val n: Int = 1,
        override val id: String,
        override val rich: List<RichSpan> = emptyList(),
    ) : Block()

    /** Checkbox / todo. */
    @Serializable
    @SerialName("todo")
    data class Todo(
        val checked: Boolean = false,
        override val id: String,
        override val rich: List<RichSpan> = emptyList(),
    ) : Block()

    /** Quoted block. */
    @Serializable
    @SerialName("q")
    data class Quote(
        override val id: String,
        override val rich: List<RichSpan> = emptyList(),
    ) : Block()

    /** Code block. `lang` is an optional language tag like "kotlin". */
    @Serializable
    @SerialName("code")
    data class Code(
        val lang: String = "",
        override val id: String,
        override val rich: List<RichSpan> = emptyList(),
    ) : Block()

    /** Divider — no content. */
    @Serializable
    @SerialName("div")
    data class Divider(override val id: String) : Block() {
        override val rich: List<RichSpan> get() = emptyList()
    }
}

/** Convenience extractor: every block's text as a single string, used for search snippets. */
fun Block.toPlainText(): String = rich.joinToString("") { it.t }

fun emptyBlocks(): List<Block> = listOf(Block.Paragraph(id = newBlockId()))

fun newBlockId(): String = java.util.UUID.randomUUID().toString()
