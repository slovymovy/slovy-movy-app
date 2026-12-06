package com.slovy.slovymovyapp.data.tags

import com.slovy.slovymovyapp.data.Language
import kotlin.uuid.Uuid

/** A user tag on saved meanings. Tags belong to one learning language. */
data class Tag(
    val id: Uuid,
    val language: Language,
    val name: String,
) {
    companion object {
        const val MAX_NAME_LENGTH = 40

        /** [raw] as a tag name is stored: trimmed and cut to [MAX_NAME_LENGTH]. Blank when unusable. */
        fun normalizeName(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.length <= MAX_NAME_LENGTH) return trimmed
            // Do not cut between the two halves of a surrogate pair.
            val end = if (trimmed[MAX_NAME_LENGTH - 1].isHighSurrogate()) MAX_NAME_LENGTH - 1 else MAX_NAME_LENGTH
            return trimmed.substring(0, end).trim()
        }

        /**
         * The form two names are compared in: names equal in it are the same tag name. It folds
         * case only. Unicode normalization is not available in common code, so a composed and a
         * decomposed spelling of one name count as two names.
         */
        fun nameKey(normalizedName: String): String = normalizedName.lowercase()
    }
}

/** A tag with the number of saved meanings that carry it. */
data class TagSummary(
    val tag: Tag,
    val senseCount: Long,
)

/** Outcome of creating or renaming a tag. */
sealed interface TagNameResult {
    data class Saved(val tag: Tag) : TagNameResult

    /** The name was empty after trimming; nothing changed. */
    data object Blank : TagNameResult

    /** Another tag of the language already has this name, ignoring case; nothing changed. */
    data class Taken(val existing: Tag) : TagNameResult

    /** The tag to rename no longer exists. */
    data object Missing : TagNameResult
}
