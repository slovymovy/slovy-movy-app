package com.slovy.slovymovyapp.data.settings

import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

class SettingsRepository(private val db: AppDatabase) {

    suspend fun insert(setting: Setting) = withContext(Dispatchers.IO) {
        db.settingsQueries.insertSetting(
            id = setting.id,
            json_value = setting.value
        )
    }

    suspend fun getAll(): List<Setting> = withContext(Dispatchers.IO) {
        db.settingsQueries.selectAll().executeAsList().map { row ->
            Setting(id = row.id, value = row.json_value)
        }
    }

    suspend fun getById(id: Setting.Name): Setting? = withContext(Dispatchers.IO) {
        db.settingsQueries.selectById(id).executeAsOneOrNull()?.let { row ->
            Setting(id = row.id, value = row.json_value)
        }
    }

    suspend fun getTranslationLanguagesOrNull(): Set<Language>? {
        val json = getById(Setting.Name.LANGUAGE)?.value ?: return null
        val codes = if (json is JsonArray) {
            json.mapNotNull { it.jsonPrimitive.content }
        } else {
            listOf(json.jsonPrimitive.content)
        }
        return codes.mapNotNull { Language.fromCodeOrNull(it) }.toSet()
    }

    suspend fun getTranslationLanguages(): Set<Language> =
        getTranslationLanguagesOrNull().orEmpty()

    suspend fun setTranslationLanguages(languages: Collection<Language>) {
        val codes = languages.distinct().sortedBy { it.ordinal }.map { JsonPrimitive(it.code) }
        insert(Setting(Setting.Name.LANGUAGE, JsonArray(codes)))
    }

    /** Adds [language] to the stored translation languages, leaving the existing ones untouched. */
    suspend fun addTranslationLanguage(language: Language) {
        setTranslationLanguages(getTranslationLanguages() + language)
    }

    suspend fun deleteById(id: Setting.Name) = withContext(Dispatchers.IO) {
        db.settingsQueries.deleteById(id)
    }

    /** The dictionary language last picked in Search, or null for "any" or an unknown stored code. */
    suspend fun getSearchLanguage(): Language? =
        getById(Setting.Name.SEARCH_LANGUAGE)?.value?.jsonPrimitive?.content?.let { Language.fromCodeOrNull(it) }

    /** Saves [language] as the Search language; null clears the choice. */
    suspend fun setSearchLanguage(language: Language?) {
        if (language != null) {
            insert(Setting(Setting.Name.SEARCH_LANGUAGE, JsonPrimitive(language.code)))
        } else {
            deleteById(Setting.Name.SEARCH_LANGUAGE)
        }
    }

    /** The learning language the user last picked; see [Setting.Name.DICTIONARY]. */
    suspend fun getLastPickedLanguage(): Language? =
        getById(Setting.Name.DICTIONARY)?.value?.jsonPrimitive?.content?.let { Language.fromCodeOrNull(it) }

    /** Records [language], explicitly picked on a screen, as the last picked language. */
    suspend fun setLastPickedLanguage(language: Language) {
        insert(Setting(Setting.Name.DICTIONARY, JsonPrimitive(language.code)))
    }

    suspend fun getDeveloperMode(default: Boolean): Boolean =
        getById(Setting.Name.DEVELOPER_MODE)?.value?.jsonPrimitive?.booleanOrNull ?: default

    suspend fun setDeveloperMode(enabled: Boolean) {
        insert(Setting(Setting.Name.DEVELOPER_MODE, JsonPrimitive(enabled)))
    }

    suspend fun isLegacyVoiceMigrationDone(): Boolean =
        getById(Setting.Name.LEGACY_VOICE_MIGRATION_DONE)?.value?.jsonPrimitive?.booleanOrNull ?: false

    suspend fun setLegacyVoiceMigrationDone() {
        insert(Setting(Setting.Name.LEGACY_VOICE_MIGRATION_DONE, JsonPrimitive(true)))
    }

    suspend fun isSpellingBackfillDone(): Boolean =
        getById(Setting.Name.SPELLING_BACKFILL_DONE)?.value?.jsonPrimitive?.booleanOrNull ?: false

    suspend fun setSpellingBackfillDone() {
        insert(Setting(Setting.Name.SPELLING_BACKFILL_DONE, JsonPrimitive(true)))
    }

    /** Whether study sessions speak each card's word on their own. Off until the user turns it on. */
    suspend fun getStudyAutoplay(): Boolean =
        getById(Setting.Name.STUDY_AUTOPLAY)?.value?.jsonPrimitive?.booleanOrNull ?: false

    suspend fun setStudyAutoplay(enabled: Boolean) {
        insert(Setting(Setting.Name.STUDY_AUTOPLAY, JsonPrimitive(enabled)))
    }

    // A session opened just after a tap reads the committed preference, including across screens.
    private val studyFormatsMutex = Mutex()

    suspend fun isSourceOnlyEnabled(language: Language): Boolean = studyFormatsMutex.withLock {
        val formats = getById(Setting.Name.STUDY_FORMATS)?.value as? JsonObject
        sourceOnlyEnabled(formats, language)
    }

    private fun sourceOnlyEnabled(formats: JsonObject?, language: Language): Boolean =
        (formats?.get(language.code) as? JsonPrimitive)?.booleanOrNull ?: true

    suspend fun toggleSourceOnly(language: Language): Boolean = studyFormatsMutex.withLock {
        withContext(Dispatchers.IO) {
            db.settingsQueries.transactionWithResult {
                val key = Setting.Name.STUDY_FORMATS
                val formats = db.settingsQueries.selectById(key).executeAsOneOrNull()?.json_value as? JsonObject
                val enabled = !sourceOnlyEnabled(formats, language)
                db.settingsQueries.insertSetting(key, JsonObject(formats.orEmpty() + (language.code to JsonPrimitive(enabled))))
                enabled
            }
        }
    }

    /** The ids of the tags applied on the last save in [language]; `TagsRepository` resolves them. */
    suspend fun getRememberedTagIds(language: Language): List<String> {
        val stored = getById(Setting.Name.REMEMBERED_TAGS)?.value as? JsonObject
        return (stored?.get(language.code) as? JsonArray).orEmpty()
            .mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
    }

    suspend fun setRememberedTagIds(language: Language, tagIds: List<String>) = withContext(Dispatchers.IO) {
        db.settingsQueries.transaction {
            val key = Setting.Name.REMEMBERED_TAGS
            val stored = db.settingsQueries.selectById(key).executeAsOneOrNull()?.json_value as? JsonObject
            db.settingsQueries.insertSetting(
                key,
                JsonObject(stored.orEmpty() + (language.code to JsonArray(tagIds.map { JsonPrimitive(it) }))),
            )
        }
    }

    companion object {
        /**
         * The first of [preferred] whose dictionary is [installed], else any installed
         * dictionary; null when none is installed.
         */
        fun pickLanguage(installed: List<Language>, vararg preferred: Language?): Language? =
            preferred.firstOrNull { it != null && it in installed } ?: installed.firstOrNull()
    }
}
