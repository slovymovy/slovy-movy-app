package com.slovy.slovymovyapp.data.tags

import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.data.settings.SettingsRepository
import com.slovy.slovymovyapp.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.uuid.Uuid

/**
 * User tags on saved meanings. Sense ids go in as the favorites table stores them (strings) and
 * come out as [Uuid], the card table's form, so callers compare them without depending on how a
 * string id is spelled.
 */
class TagsRepository(
    private val db: AppDatabase,
    private val settingsRepository: SettingsRepository,
) {

    /** The language's tags in the user's order, each with its number of saved meanings. */
    suspend fun getTags(language: Language): List<TagSummary> = withContext(Dispatchers.IO) {
        db.tagsQueries.selectTagsByLang(language.code).executeAsList().map { row ->
            TagSummary(
                tag = Tag(id = row.id, language = language, name = row.name),
                senseCount = row.sense_count,
            )
        }
    }

    /** Creates a tag at the end of the language's order. */
    @OptIn(ExperimentalTime::class)
    suspend fun create(language: Language, name: String): TagNameResult = withContext<TagNameResult>(Dispatchers.IO) {
        val normalized = Tag.normalizeName(name)
        if (normalized.isEmpty()) return@withContext TagNameResult.Blank
        val nameKey = Tag.nameKey(normalized)
        val createdAt = Clock.System.now().toEpochMilliseconds()
        db.tagsQueries.transactionWithResult<TagNameResult> {
            val existing = db.tagsQueries.selectTagByNameKey(language.code, nameKey).executeAsOneOrNull()
            if (existing != null) {
                return@transactionWithResult TagNameResult.Taken(
                    Tag(id = existing.id, language = language, name = existing.name)
                )
            }
            val tag = Tag(id = Uuid.random(), language = language, name = normalized)
            db.tagsQueries.insertTag(
                id = tag.id,
                lang_code = language.code,
                name = normalized,
                name_key = nameKey,
                position = db.tagsQueries.selectLastTagPosition(language.code).executeAsOne() + 1,
                created_at = createdAt,
            )
            TagNameResult.Saved(tag)
        }
    }

    /** Renames a tag. A name another tag of the language has is refused; the tag's own name in another case is not. */
    suspend fun rename(tagId: Uuid, name: String): TagNameResult = withContext<TagNameResult>(Dispatchers.IO) {
        val normalized = Tag.normalizeName(name)
        if (normalized.isEmpty()) return@withContext TagNameResult.Blank
        val nameKey = Tag.nameKey(normalized)
        db.tagsQueries.transactionWithResult<TagNameResult> {
            val current = db.tagsQueries.selectTagById(tagId).executeAsOneOrNull()
                ?: return@transactionWithResult TagNameResult.Missing
            val language = Language.fromCode(current.lang_code)
            val holder = db.tagsQueries.selectTagByNameKey(current.lang_code, nameKey).executeAsOneOrNull()
            if (holder != null && holder.id != tagId) {
                return@transactionWithResult TagNameResult.Taken(
                    Tag(id = holder.id, language = language, name = holder.name)
                )
            }
            db.tagsQueries.updateTagName(name = normalized, name_key = nameKey, id = tagId)
            TagNameResult.Saved(Tag(id = tagId, language = language, name = normalized))
        }
    }

    /** Deletes a tag and its links. The meanings stay saved. */
    suspend fun delete(tagId: Uuid) = withContext(Dispatchers.IO) {
        db.tagsQueries.transaction {
            db.tagsQueries.deleteSenseTagsByTag(tagId)
            db.tagsQueries.deleteTag(tagId)
        }
    }

    /**
     * Puts the language's tags in the order of [orderedTagIds]. Ids that are not tags of the
     * language are ignored; tags missing from the list keep their relative order after the listed ones.
     */
    suspend fun reorder(language: Language, orderedTagIds: List<Uuid>) = withContext(Dispatchers.IO) {
        db.tagsQueries.transaction {
            val current = db.tagsQueries.selectTagsByLang(language.code).executeAsList().map { it.id }
            val known = current.toSet()
            val listed = orderedTagIds.filter { it in known }.distinct()
            val listedSet = listed.toSet()
            (listed + current.filterNot { it in listedSet }).forEachIndexed { index, id ->
                db.tagsQueries.updateTagPosition(position = index.toLong(), id = id)
            }
        }
    }

    /**
     * Puts the tag on, or takes it off, each of [senseIds], given as the favorites table stores
     * them. Only saved meanings of the tag's language are tagged; other ids are skipped. Does
     * nothing when the tag no longer exists.
     */
    suspend fun setTagged(tagId: Uuid, senseIds: Collection<String>, tagged: Boolean) =
        withContext(Dispatchers.IO) {
            db.tagsQueries.transaction {
                val tag = db.tagsQueries.selectTagById(tagId).executeAsOneOrNull() ?: return@transaction
                senseIds.forEach { senseId ->
                    val senseUuid = Uuid.parseOrNull(senseId) ?: return@forEach
                    if (!tagged) {
                        db.tagsQueries.deleteSenseTag(tag_id = tagId, sense_id = senseUuid)
                        return@forEach
                    }
                    val saved = db.favoritesQueries.countBySenseIdAndLang(
                        sense_id = senseId,
                        lang_code = tag.lang_code,
                    ).executeAsOne() > 0
                    if (saved) db.tagsQueries.insertSenseTag(tag_id = tagId, sense_id = senseUuid)
                }
            }
        }

    /** The tag ids of every tagged meaning of the language, each list in the user's tag order. */
    suspend fun getTagIdsBySense(language: Language): Map<Uuid, List<Uuid>> = withContext(Dispatchers.IO) {
        db.tagsQueries.selectSenseTagsByLang(language.code).executeAsList()
            .groupBy(keySelector = { it.sense_id }, valueTransform = { it.tag_id })
    }

    /** The meanings that carry the tag. */
    suspend fun getSenseIds(tagId: Uuid): Set<Uuid> = withContext(Dispatchers.IO) {
        db.tagsQueries.selectSenseIdsByTag(tagId).executeAsList().toSet()
    }

    /**
     * The tags applied on the last save in [language], which the next save reuses. Tags deleted
     * since are left out.
     */
    suspend fun getRememberedTags(language: Language): List<Tag> {
        val ids = settingsRepository.getRememberedTagIds(language).mapNotNull(Uuid::parseOrNull).toSet()
        if (ids.isEmpty()) return emptyList()
        return getTags(language).map { it.tag }.filter { it.id in ids }
    }

    suspend fun setRememberedTags(language: Language, tagIds: Collection<Uuid>) {
        settingsRepository.setRememberedTagIds(language, tagIds.distinct().map { it.toString() })
    }
}
