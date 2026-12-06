package com.slovy.slovymovyapp.db

import app.cash.sqldelight.db.SqlDriver
import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.data.db.DatabaseProvider
import com.slovy.slovymovyapp.data.favorites.FavoritesRepository
import com.slovy.slovymovyapp.data.settings.SettingsRepository
import com.slovy.slovymovyapp.data.tags.Tag
import com.slovy.slovymovyapp.data.tags.TagNameResult
import com.slovy.slovymovyapp.data.tags.TagsRepository
import com.slovy.slovymovyapp.test.BaseTest
import com.slovy.slovymovyapp.test.testPlatformDbSupport
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

open class TagsRepositoryTest : BaseTest() {
    private val sense1 = "00000000-0000-0000-0000-000000000001"
    private val sense2 = "00000000-0000-0000-0000-000000000002"
    private val sense3 = "00000000-0000-0000-0000-000000000003"
    private val dutch = Language.DUTCH

    private class Repositories(val tags: TagsRepository, val favorites: FavoritesRepository)

    private suspend fun withRepositories(block: suspend (Repositories) -> Unit) {
        val platform = testPlatformDbSupport()
        val driver: SqlDriver = platform.createAppDataDriver(platform.getDatabasePath("${Uuid.random()}-tags-test.db"))
        try {
            val database = DatabaseProvider.createAppDatabase(driver)
            block(Repositories(TagsRepository(database, SettingsRepository(database)), FavoritesRepository(database)))
        } finally {
            driver.close()
        }
    }

    private suspend fun TagsRepository.createTag(language: Language, name: String): Tag =
        assertIs<TagNameResult.Saved>(create(language, name), "Tag '$name' must be created").tag

    private suspend fun TagsRepository.names(language: Language): List<String> =
        getTags(language).map { it.tag.name }

    @Test
    fun new_tags_go_to_the_end_and_are_kept_per_language() = runBlocking {
        withRepositories { repos ->
            repos.tags.createTag(dutch, "Exam prep")
            repos.tags.createTag(dutch, "Travel")
            repos.tags.createTag(Language.ENGLISH, "Work")

            assertEquals(listOf("Exam prep", "Travel"), repos.tags.names(dutch), "Dutch tags in creation order")
            assertEquals(listOf("Work"), repos.tags.names(Language.ENGLISH), "English has its own tag set")
            assertEquals(emptyList(), repos.tags.names(Language.POLISH), "A language with no tags has none")
        }
    }

    @Test
    fun names_are_trimmed_capped_and_unique_per_language_ignoring_case() = runBlocking {
        withRepositories { repos ->
            val work = repos.tags.createTag(dutch, "  Work  ")
            assertEquals("Work", work.name, "The name must be trimmed")

            assertEquals(TagNameResult.Blank, repos.tags.create(dutch, "   "), "A blank name is refused")
            assertEquals(
                TagNameResult.Taken(work),
                repos.tags.create(dutch, "WORK"),
                "A name differing only in case is the same name",
            )

            val cyrillic = repos.tags.createTag(dutch, "Работа")
            assertEquals(
                TagNameResult.Taken(cyrillic),
                repos.tags.create(dutch, "РАБОТА"),
                "Case is ignored outside ASCII too",
            )

            assertIs<TagNameResult.Saved>(
                repos.tags.create(Language.ENGLISH, "Work"),
                "The same name is free in another language",
            )

            val long = repos.tags.createTag(dutch, "x".repeat(Tag.MAX_NAME_LENGTH + 5))
            assertEquals(Tag.MAX_NAME_LENGTH, long.name.length, "A long name is cut to the limit")
        }
    }

    @Test
    fun rename_refuses_another_tags_name_and_keeps_the_tags_place() = runBlocking {
        withRepositories { repos ->
            val work = repos.tags.createTag(dutch, "Work")
            val travel = repos.tags.createTag(dutch, "Travel")

            assertEquals(
                TagNameResult.Taken(work),
                repos.tags.rename(travel.id, "work"),
                "Renaming to another tag's name is refused",
            )
            assertEquals(TagNameResult.Blank, repos.tags.rename(travel.id, " "), "A blank name is refused")
            assertEquals(listOf("Work", "Travel"), repos.tags.names(dutch), "Refused renames change nothing")

            assertEquals(
                TagNameResult.Saved(work.copy(name = "WORK")),
                repos.tags.rename(work.id, "WORK"),
                "A tag may change the case of its own name",
            )
            assertIs<TagNameResult.Saved>(repos.tags.rename(travel.id, "Trips"), "A free name is accepted")
            assertEquals(listOf("WORK", "Trips"), repos.tags.names(dutch), "Renamed tags keep their order")

            assertEquals(
                TagNameResult.Missing,
                repos.tags.rename(Uuid.random(), "Anything"),
                "Renaming a tag that does not exist reports it",
            )
        }
    }

    @Test
    fun reorder_sets_the_listed_order_and_keeps_unlisted_tags_after_it() = runBlocking {
        withRepositories { repos ->
            val a = repos.tags.createTag(dutch, "A")
            val b = repos.tags.createTag(dutch, "B")
            val c = repos.tags.createTag(dutch, "C")
            val d = repos.tags.createTag(dutch, "D")

            repos.tags.reorder(dutch, listOf(c.id, a.id, d.id, b.id))
            assertEquals(listOf("C", "A", "D", "B"), repos.tags.names(dutch), "The listed order is stored")

            repos.tags.reorder(dutch, listOf(b.id, Uuid.random()))
            assertEquals(
                listOf("B", "C", "A", "D"),
                repos.tags.names(dutch),
                "Unlisted tags follow in their previous order and unknown ids are ignored",
            )

            repos.tags.createTag(dutch, "E")
            assertEquals(listOf("B", "C", "A", "D", "E"), repos.tags.names(dutch), "A new tag still goes last")
        }
    }

    @Test
    fun tagging_links_saved_meanings_only_and_counts_them() = runBlocking {
        withRepositories { repos ->
            repos.favorites.add(sense1, dutch, "omslag")
            repos.favorites.add(sense2, dutch, "stampen")
            val exam = repos.tags.createTag(dutch, "Exam prep")
            val work = repos.tags.createTag(dutch, "Work")

            repos.tags.setTagged(exam.id, listOf(sense1, "not-a-uuid", sense2, sense3), tagged = true)
            repos.tags.setTagged(work.id, listOf(sense1), tagged = true)
            repos.tags.setTagged(work.id, listOf(sense1), tagged = true)

            assertEquals(
                setOf(Uuid.parse(sense1), Uuid.parse(sense2)),
                repos.tags.getSenseIds(exam.id),
                "A meaning that is not saved, or an id that is not one, must not stop the others or be tagged",
            )
            assertEquals(
                listOf(2L, 1L),
                repos.tags.getTags(dutch).map { it.senseCount },
                "Counts are per tag and tagging twice counts once",
            )
            assertEquals(
                mapOf(
                    Uuid.parse(sense1) to listOf(exam.id, work.id),
                    Uuid.parse(sense2) to listOf(exam.id),
                ),
                repos.tags.getTagIdsBySense(dutch),
                "Each meaning lists its tags in tag order",
            )

            repos.tags.setTagged(exam.id, listOf(sense1), tagged = false)
            assertEquals(setOf(Uuid.parse(sense2)), repos.tags.getSenseIds(exam.id), "Untagging removes the link")

            repos.tags.setTagged(Uuid.random(), listOf(sense1), tagged = true)
            assertEquals(
                mapOf(Uuid.parse(sense1) to listOf(work.id), Uuid.parse(sense2) to listOf(exam.id)),
                repos.tags.getTagIdsBySense(dutch),
                "Tagging with a tag that does not exist changes nothing",
            )
        }
    }

    @Test
    fun deleting_a_tag_removes_its_links_and_keeps_the_meanings_saved() = runBlocking {
        withRepositories { repos ->
            repos.favorites.add(sense1, dutch, "omslag")
            val exam = repos.tags.createTag(dutch, "Exam prep")
            val work = repos.tags.createTag(dutch, "Work")
            repos.tags.setTagged(exam.id, listOf(sense1), tagged = true)
            repos.tags.setTagged(work.id, listOf(sense1), tagged = true)

            repos.tags.delete(exam.id)

            assertEquals(listOf("Work"), repos.tags.names(dutch), "Only the deleted tag is gone")
            assertEquals(
                mapOf(Uuid.parse(sense1) to listOf(work.id)),
                repos.tags.getTagIdsBySense(dutch),
                "The deleted tag's links are gone and the other tag's stay",
            )
            assertTrue(repos.favorites.exists(sense1, dutch), "Deleting a tag must keep the meaning saved")
        }
    }

    @Test
    fun unsaving_a_meaning_removes_its_tags_and_undo_restores_the_ones_that_still_exist() = runBlocking {
        withRepositories { repos ->
            repos.favorites.add(sense1, dutch, "omslag")
            repos.favorites.add(sense2, dutch, "stampen")
            val exam = repos.tags.createTag(dutch, "Exam prep")
            val work = repos.tags.createTag(dutch, "Work")
            repos.tags.setTagged(exam.id, listOf(sense1, sense2), tagged = true)
            repos.tags.setTagged(work.id, listOf(sense1), tagged = true)

            val snapshot = assertNotNull(repos.favorites.remove(sense1, dutch), "The favorite must be removed")
            assertEquals(
                mapOf(Uuid.parse(sense2) to listOf(exam.id)),
                repos.tags.getTagIdsBySense(dutch),
                "Un-saving a meaning removes its tag links only",
            )

            repos.tags.delete(work.id)
            repos.favorites.restoreForUndo(snapshot)
            assertEquals(
                mapOf(Uuid.parse(sense1) to listOf(exam.id), Uuid.parse(sense2) to listOf(exam.id)),
                repos.tags.getTagIdsBySense(dutch),
                "Undo restores the tags that still exist and not the one deleted meanwhile",
            )

            val resaved = assertNotNull(repos.favorites.remove(sense2, dutch), "The favorite must be removed")
            repos.favorites.add(sense2, dutch, "stampen")
            repos.favorites.restoreForUndo(resaved)
            assertEquals(
                listOf(exam.id),
                repos.tags.getTagIdsBySense(dutch)[Uuid.parse(sense2)],
                "Undo restores the tags of a meaning that was saved again before the undo",
            )

            repos.favorites.removeAll(listOf(sense1, sense2), dutch)
            assertEquals(emptyMap(), repos.tags.getTagIdsBySense(dutch), "A bulk un-save removes the links too")
            assertEquals(listOf("Exam prep"), repos.tags.names(dutch), "The tag itself outlives its meanings")
        }
    }

    @Test
    fun deleting_all_favorites_removes_every_link_and_keeps_the_tags() = runBlocking {
        withRepositories { repos ->
            repos.favorites.add(sense1, dutch, "omslag")
            val exam = repos.tags.createTag(dutch, "Exam prep")
            repos.tags.setTagged(exam.id, listOf(sense1), tagged = true)

            repos.favorites.deleteAll()

            assertEquals(emptyMap(), repos.tags.getTagIdsBySense(dutch), "No link may outlive its favorite")
            assertEquals(listOf(0L), repos.tags.getTags(dutch).map { it.senseCount }, "The tag stays, now empty")
        }
    }

    @Test
    fun remembered_tags_are_per_language_and_skip_deleted_tags() = runBlocking {
        withRepositories { repos ->
            val exam = repos.tags.createTag(dutch, "Exam prep")
            val work = repos.tags.createTag(dutch, "Work")
            val english = repos.tags.createTag(Language.ENGLISH, "Reading")

            assertEquals(emptyList(), repos.tags.getRememberedTags(dutch), "Nothing is remembered before a save")

            repos.tags.setRememberedTags(dutch, listOf(work.id, exam.id))
            repos.tags.setRememberedTags(Language.ENGLISH, listOf(english.id))
            assertEquals(listOf(exam, work), repos.tags.getRememberedTags(dutch), "Remembered tags come in tag order")
            assertEquals(
                listOf(english),
                repos.tags.getRememberedTags(Language.ENGLISH),
                "Each language remembers its own tags",
            )

            repos.tags.delete(exam.id)
            assertEquals(listOf(work), repos.tags.getRememberedTags(dutch), "A deleted tag is no longer remembered")

            repos.tags.setRememberedTags(dutch, emptyList())
            assertEquals(emptyList(), repos.tags.getRememberedTags(dutch), "Remembered tags can be cleared")
            assertEquals(
                listOf(english),
                repos.tags.getRememberedTags(Language.ENGLISH),
                "Clearing one language leaves the other",
            )
        }
    }
}
