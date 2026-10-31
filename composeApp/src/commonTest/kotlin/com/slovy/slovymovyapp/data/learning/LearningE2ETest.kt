package com.slovy.slovymovyapp.data.learning

import app.cash.sqldelight.db.SqlDriver
import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.data.db.DatabaseProvider
import com.slovy.slovymovyapp.data.dictionary.*
import com.slovy.slovymovyapp.data.dictionary.LearnerLevel
import com.slovy.slovymovyapp.data.dictionary.NameType
import com.slovy.slovymovyapp.data.dictionary.SenseFrequency
import com.slovy.slovymovyapp.data.favorites.FavoritesRepository
import com.slovy.slovymovyapp.data.learning.fsrs.FsrsConfig
import com.slovy.slovymovyapp.data.learning.fsrs.FsrsDefaults
import com.slovy.slovymovyapp.data.learning.fsrs.FsrsScheduler
import com.slovy.slovymovyapp.data.learning.fsrs.crossFamilyCreditFactor
import com.slovy.slovymovyapp.data.learning.fsrs.ladderCreditFactor
import com.slovy.slovymovyapp.data.learning.intake.IntakeService
import com.slovy.slovymovyapp.data.learning.intake.SkipReason
import com.slovy.slovymovyapp.data.learning.session.ExamplePicker
import com.slovy.slovymovyapp.data.learning.session.SessionCard
import com.slovy.slovymovyapp.data.learning.session.SessionCardLoadState
import com.slovy.slovymovyapp.data.learning.session.SessionService
import com.slovy.slovymovyapp.data.learning.stats.StatsService
import com.slovy.slovymovyapp.data.local.LocalDbManager
import com.slovy.slovymovyapp.data.remote.*
import com.slovy.slovymovyapp.data.settings.Setting
import com.slovy.slovymovyapp.data.settings.SettingsRepository
import com.slovy.slovymovyapp.db.AppDatabase
import com.slovy.slovymovyapp.dictionary.DictionaryDatabase
import com.slovy.slovymovyapp.test.BaseTest
import com.slovy.slovymovyapp.test.TestContext
import com.slovy.slovymovyapp.test.testPlatformDbSupport
import com.slovy.slovymovyapp.test.testRemoteDataProvider
import com.slovy.slovymovyapp.translation.TranslationDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.abs
import kotlin.test.*
import kotlin.time.*
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

@OptIn(ExperimentalTime::class)
class LearningE2ETest : BaseTest() {
    private val start = Instant.fromEpochMilliseconds(1_700_000_000_000L)

    @Test
    fun favorites_repository_stores_user_intake_row() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val fixture = env.seedSense(lemma = "learn")

            env.favorites.add(fixture.senseId.toString(), Language.ENGLISH, "learn")

            val favorite =
                env.app.favoritesQueries.selectFavoriteWithActivation(fixture.senseId.toString(), "en").executeAsOne()
            assertEquals(fixture.senseId.toString(), favorite.sense_id)
            assertEquals("en", favorite.lang_code)
            assertEquals("learn", favorite.lemma)
            assertNull(favorite.activated_at)
        }
    }

    @Test
    fun intake_without_configured_translation_creates_recognition_task() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val fixture = env.seedSense(lemma = "sourceonly")
            env.addFavorite(fixture)

            val result = env.intake.runIntake("en")

            assertEquals(1, result.cardsCreated)
            val cards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
            assertEquals(listOf(CardFamily.RECOGNIZE_SENSE), cards.map { it.family })
            assertNotNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(fixture.senseId.toString(), "en")
                    .executeAsOne().activated_at
            )
        }
    }

    @Test
    fun intake_with_translation_creates_recognition_task() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "translated")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)

            val result = env.intake.runIntake("en")

            assertEquals(1, result.cardsCreated)
            val cards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
            assertEquals(listOf(CardFamily.RECOGNIZE_SENSE), cards.map { it.family })
        }
    }

    @Test
    fun intake_is_idempotent() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "repeatfixtureword")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)

            val first = env.intake.runIntake("en")
            val second = env.intake.runIntake("en")

            assertEquals(1, first.cardsCreated)
            assertEquals(0, second.cardsCreated)
            assertEquals(1, env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().size)
        }
    }

    @Test
    fun removing_favorite_suspends_learning_cards_and_readding_preserves_delay() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val fixture = env.seedSense(lemma = "restoresuspendcards")
            env.addFavorite(fixture)
            env.intake.runIntake("en")
            val cards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
            val availableAfter = (start + 10.minutes).toEpochMilliseconds()
            env.app.favoritesQueries.setCardAvailableAfter(
                availableAfter = availableAfter,
                id = cards.first().id,
            )

            env.favorites.remove(fixture.senseId.toString(), Language.ENGLISH)

            assertFalse(env.favorites.exists(fixture.senseId.toString(), Language.ENGLISH))
            val suspendedCards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
            assertEquals(1, suspendedCards.size)
            assertTrue(suspendedCards.all { it.suspended })
            assertEquals(availableAfter, suspendedCards.first().available_after)
            assertNull(env.session.nextCard("en", start, emptySet()).first())

            env.favorites.add(fixture.senseId.toString(), Language.ENGLISH, fixture.lemma)

            val restoredFavorite = env.app.favoritesQueries
                .selectFavoriteWithActivation(fixture.senseId.toString(), "en")
                .executeAsOne()
            assertNotNull(restoredFavorite.activated_at)
            val restoredCards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
            assertEquals(1, restoredCards.size)
            assertTrue(restoredCards.none { it.suspended })
            assertEquals(availableAfter, restoredCards.first().available_after)
            assertNull(env.session.nextCard("en", start, emptySet()).first())
        }
    }

    @Test
    fun undoing_removed_favorite_replays_snapshot_preserving_scheduling() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val fixture = env.seedSense(lemma = "undoremovedfavorite")
            env.addFavorite(fixture)
            env.intake.runIntake("en")
            val card = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en")
                .executeAsOne()
            val availableAfter = (start + 10.minutes).toEpochMilliseconds()
            env.app.favoritesQueries.setCardAvailableAfter(
                availableAfter = availableAfter,
                id = card.id,
            )

            val snapshot = assertNotNull(
                env.favorites.remove(fixture.senseId.toString(), Language.ENGLISH),
            )
            env.favorites.restoreForUndo(snapshot)

            val restoredCards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
            assertEquals(1, restoredCards.size)
            assertTrue(restoredCards.none { it.suspended })
            assertEquals(availableAfter, restoredCards.first().available_after)
        }
    }

    @Test
    fun suspending_word_applies_delay_to_removed_meanings() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val fixture = env.seedSense(lemma = "delayremovedmeaning")
            env.addFavorite(fixture)
            env.intake.runIntake("en")
            val card = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsOne()

            env.favorites.remove(fixture.senseId.toString(), Language.ENGLISH)
            val availableAfter = (start + 30.days).toEpochMilliseconds()
            env.app.favoritesQueries.setCardsAvailableAfterByLemma(
                availableAfter = availableAfter,
                lang_code = "en",
                lemma_id = card.lemma_id,
            )

            val suspendedCard = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsOne()
            assertTrue(suspendedCard.suspended)
            assertEquals(availableAfter, suspendedCard.available_after)

            env.favorites.add(fixture.senseId.toString(), Language.ENGLISH, fixture.lemma)

            val restoredCard = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsOne()
            assertFalse(restoredCard.suspended)
            assertEquals(availableAfter, restoredCard.available_after)
            assertNull(env.session.nextCard("en", start, emptySet()).first())
        }
    }

    @Test
    fun next_card_excluding_family_applies_filter_before_candidate_limit() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            repeat(60) { index ->
                val fixture = env.seedSense(lemma = "voicecandidate$index")
                env.insertTask(
                    fixture = fixture,
                    family = CardFamily.RECOGNIZE_VOICE,
                    due = (start - 10.minutes).toEpochMilliseconds(),
                )
            }
            val recognition = env.seedSense(lemma = "recognitioncandidate")
            env.addFavorite(recognition)
            val recognitionCard = env.insertTask(
                fixture = recognition,
                family = CardFamily.RECOGNIZE_SENSE,
                due = (start - 1.minutes).toEpochMilliseconds(),
            )

            val next = env.session.nextCard(
                langCode = "en",
                sessionStartedAt = start,
                excludedFamilies = setOf(CardFamily.RECOGNIZE_VOICE),
            ).first { it == null || it.loadState() != SessionCardLoadState.LOADING }

            assertEquals(recognitionCard.id, assertNotNull(next).card.id)
        }
    }

    @Test
    fun intake_respects_task_budget() = runBlocking {
        val config = FsrsDefaults.config().copy(dailyNewTaskFamilyBudget = 1)
        withEnv(includeTranslation = true, config = config) { env ->
            val first = env.seedSense(lemma = "firstbudget")
            val second = env.seedSense(lemma = "secondbudget")
            env.addFavorite(first, createdAt = start.toEpochMilliseconds())
            env.addFavorite(second, createdAt = (start + 1.milliseconds).toEpochMilliseconds())

            val result = env.intake.runIntake("en")

            assertEquals(1, result.cardsCreated)
            assertEquals(1, env.app.favoritesQueries.selectCardsByFavorite(first.senseId, "en").executeAsList().size)
            assertEquals(0, env.app.favoritesQueries.selectCardsByFavorite(second.senseId, "en").executeAsList().size)
            assertNotNull(
                env.app.favoritesQueries
                    .selectFavoriteWithActivation(first.senseId.toString(), "en")
                    .executeAsOne()
                    .activated_at,
            )
        }
    }

    @Test
    fun continue_now_pending_intake_activates_five_queued_lemmas() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val fixtures = (1..7).map { index ->
                env.seedSense(lemma = "continuepending$index").also { fixture ->
                    env.addFavorite(
                        fixture = fixture,
                        createdAt = (start + index.milliseconds).toEpochMilliseconds(),
                    )
                }
            }

            val result = env.intake.continueWithPendingFavoritesNow("en")

            assertEquals(5, result.cardsCreated)
            assertEquals(fixtures.take(5).map { it.senseId }, result.activated)
            fixtures.take(5).forEach { fixture ->
                assertEquals(
                    1,
                    env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().size,
                )
                assertNotNull(
                    env.app.favoritesQueries.selectFavoriteWithActivation(fixture.senseId.toString(), "en")
                        .executeAsOne().activated_at,
                )
            }
            fixtures.drop(5).forEach { fixture ->
                assertEquals(
                    0,
                    env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().size,
                )
                assertNull(
                    env.app.favoritesQueries.selectFavoriteWithActivation(fixture.senseId.toString(), "en")
                        .executeAsOne().activated_at,
                )
            }
        }
    }

    @Test
    fun continue_now_pending_intake_bypasses_daily_new_card_budget() = runBlocking {
        val config = FsrsDefaults.config().copy(dailyNewTaskFamilyBudget = 0)
        withEnv(includeTranslation = false, config = config) { env ->
            val fixture = env.seedSense(lemma = "continueignoresbudget")
            env.addFavorite(fixture)

            val result = env.intake.continueWithPendingFavoritesNow("en")

            assertEquals(1, result.cardsCreated)
            assertTrue(result.skipped.isEmpty(), "unexpected skips: ${result.skipped}")
            assertNotNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(fixture.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
        }
    }

    @Test
    fun continue_now_pending_intake_respects_full_queue_pause() = runBlocking {
        val config = FsrsDefaults.config().copy(pauseIntakeIfQueueAbove = 0)
        withEnv(includeTranslation = false, config = config) { env ->
            val queued = env.seedSense(lemma = "continuequeuequeued")
            val due = env.seedSense(lemma = "continuequeuedue")
            env.addFavorite(queued)
            env.addFavorite(due)
            env.insertTask(
                fixture = due,
                family = CardFamily.RECOGNIZE_SENSE,
            )

            assertFalse(env.intake.canContinueWithPendingFavoritesNow("en", env.studyFormats.get(Language.ENGLISH).families))

            val result = env.intake.continueWithPendingFavoritesNow("en")

            assertEquals(0, result.cardsCreated)
            assertEquals(listOf(SkipReason.QUEUE_TOO_FULL), result.skipped)
            assertNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(queued.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
        }
    }

    @Test
    fun continue_now_pending_intake_respects_retention_pause() = runBlocking {
        val config = FsrsDefaults.config().copy(pauseIntakeRetentionMinReviews = 1L)
        withEnv(includeTranslation = false, config = config) { env ->
            val reviewed = env.seedSense(lemma = "continueretentionreviewed")
            val queued = env.seedSense(lemma = "continueretentionqueued")
            env.addFavorite(reviewed)
            env.addFavorite(queued, createdAt = (start + 1.milliseconds).toEpochMilliseconds())
            val card = env.insertTask(
                fixture = reviewed,
                family = CardFamily.RECOGNIZE_SENSE,
            )
            env.insertReviewLog(
                cardId = card.id,
                variantKind = CardKind.WORD_TO_SOURCE_DEFINITION,
                rating = Rating.AGAIN,
            )

            assertFalse(env.intake.canContinueWithPendingFavoritesNow("en", env.studyFormats.get(Language.ENGLISH).families))

            val result = env.intake.continueWithPendingFavoritesNow("en")

            assertEquals(0, result.cardsCreated)
            assertEquals(listOf(SkipReason.RETENTION_TOO_LOW), result.skipped)
            assertNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(queued.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
        }
    }

    @Test
    fun retention_pause_ignores_reviews_of_removed_favorites() = runBlocking {
        val config = FsrsDefaults.config().copy(pauseIntakeRetentionMinReviews = 1L)
        withEnv(includeTranslation = false, config = config) { env ->
            val removed = env.seedSense(lemma = "retentionremoved")
            val queued = env.seedSense(lemma = "retentionqueued")
            env.addFavorite(removed)
            env.addFavorite(queued, createdAt = (start + 1.milliseconds).toEpochMilliseconds())
            val card = env.insertTask(
                fixture = removed,
                family = CardFamily.RECOGNIZE_SENSE,
            )
            env.insertReviewLog(
                cardId = card.id,
                variantKind = CardKind.WORD_TO_SOURCE_DEFINITION,
                rating = Rating.AGAIN,
            )
            assertFalse(env.intake.canContinueWithPendingFavoritesNow("en"), "failed review of a kept favorite pauses intake")

            env.favorites.remove(removed.senseId.toString(), Language.ENGLISH)

            assertTrue(env.intake.canContinueWithPendingFavoritesNow("en"), "review of a removed favorite must not pause intake")
            val result = env.intake.continueWithPendingFavoritesNow("en")
            assertTrue(result.cardsCreated > 0, "pending favorite activates once the failed word is removed")
            assertEquals(emptyList(), result.skipped, "nothing is skipped once the failed word is removed")
            assertNotNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(queued.senseId.toString(), "en")
                    .executeAsOne().activated_at,
                "the pending favorite is marked activated",
            )

            env.addFavorite(removed)

            assertFalse(env.intake.canContinueWithPendingFavoritesNow("en"), "re-adding the word counts its failed review again")
        }
    }

    @Test
    fun intake_activates_pending_favorites_of_same_lemma_together() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val first = env.seedSense(lemma = "polysamefirst")
            val second = env.seedAdditionalSense(first)
            env.addFavorite(first, createdAt = start.toEpochMilliseconds())
            env.addFavorite(second, createdAt = (start + 1.milliseconds).toEpochMilliseconds())

            val result = env.intake.runIntake("en")

            assertEquals(2, result.cardsCreated)
            assertTrue(result.skipped.isEmpty(), "unexpected skips: ${result.skipped}")
            assertEquals(setOf(first.senseId, second.senseId), result.activated.toSet())
            assertEquals(
                1,
                env.app.favoritesQueries.selectCardsByFavorite(first.senseId, "en").executeAsList().size,
            )
            assertEquals(
                1,
                env.app.favoritesQueries.selectCardsByFavorite(second.senseId, "en").executeAsList().size,
            )
            assertNotNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(first.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
            assertNotNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(second.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
        }
    }

    @Test
    fun intake_skips_lemma_group_when_total_exceeds_budget() = runBlocking {
        val config = FsrsDefaults.config().copy(dailyNewTaskFamilyBudget = 1)
        withEnv(includeTranslation = false, config = config) { env ->
            val first = env.seedSense(lemma = "groupbudget")
            val second = env.seedAdditionalSense(first)
            env.addFavorite(first, createdAt = start.toEpochMilliseconds())
            env.addFavorite(second, createdAt = (start + 1.milliseconds).toEpochMilliseconds())

            val result = env.intake.runIntake("en")

            assertEquals(0, result.cardsCreated)
            assertTrue(result.activated.isEmpty(), "unexpected activated: ${result.activated}")
            assertEquals(listOf(SkipReason.BUDGET_EXHAUSTED), result.skipped)
            assertEquals(
                0,
                env.app.favoritesQueries.selectCardsByFavorite(first.senseId, "en").executeAsList().size,
            )
            assertEquals(
                0,
                env.app.favoritesQueries.selectCardsByFavorite(second.senseId, "en").executeAsList().size,
            )
            assertNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(first.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
            assertNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(second.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
        }
    }

    @Test
    fun intake_activates_smaller_group_when_larger_group_overflows_budget() = runBlocking {
        val config = FsrsDefaults.config().copy(dailyNewTaskFamilyBudget = 1)
        withEnv(includeTranslation = false, config = config) { env ->
            val pairFirst = env.seedSense(lemma = "twoseat")
            val pairSecond = env.seedAdditionalSense(pairFirst)
            val solo = env.seedSense(lemma = "oneseat")
            env.addFavorite(pairFirst, createdAt = start.toEpochMilliseconds())
            env.addFavorite(pairSecond, createdAt = (start + 1.milliseconds).toEpochMilliseconds())
            env.addFavorite(solo, createdAt = (start + 2.milliseconds).toEpochMilliseconds())

            val result = env.intake.runIntake("en")

            assertEquals(1, result.cardsCreated)
            assertEquals(listOf(solo.senseId), result.activated)
            assertEquals(listOf(SkipReason.BUDGET_EXHAUSTED), result.skipped)
            assertEquals(
                0,
                env.app.favoritesQueries.selectCardsByFavorite(pairFirst.senseId, "en").executeAsList().size,
            )
            assertEquals(
                0,
                env.app.favoritesQueries.selectCardsByFavorite(pairSecond.senseId, "en").executeAsList().size,
            )
            assertEquals(
                1,
                env.app.favoritesQueries.selectCardsByFavorite(solo.senseId, "en").executeAsList().size,
            )
            assertNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(pairFirst.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
            assertNotNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(solo.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
        }
    }

    @Test
    fun intake_schedules_new_sense_of_active_lemma_when_daily_budget_exhausted() = runBlocking {
        val config = FsrsDefaults.config().copy(dailyNewTaskFamilyBudget = 0)
        withEnv(includeTranslation = false, config = config) { env ->
            val first = env.seedSense(lemma = "budgetextension")
            val second = env.seedAdditionalSense(first)
            env.addFavorite(first, createdAt = start.toEpochMilliseconds())
            env.insertTask(fixture = first, family = CardFamily.RECOGNIZE_SENSE)
            env.app.favoritesQueries.markFavoriteActivated(
                activated_at = start.toEpochMilliseconds(),
                sense_id = first.senseId.toString(),
                lang_code = "en",
            )
            env.addFavorite(second, createdAt = (start + 1.milliseconds).toEpochMilliseconds())

            val result = env.intake.runIntake("en")

            assertEquals(1, result.cardsCreated)
            assertEquals(listOf(second.senseId), result.activated)
            assertTrue(result.skipped.isEmpty(), "unexpected skips: ${result.skipped}")
            assertEquals(
                1,
                env.app.favoritesQueries.selectCardsByFavorite(second.senseId, "en").executeAsList().size,
            )
            assertNotNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(second.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
        }
    }

    @Test
    fun intake_schedules_new_sense_of_active_lemma_when_queue_paused() = runBlocking {
        val config = FsrsDefaults.config().copy(pauseIntakeIfQueueAbove = 0)
        withEnv(includeTranslation = false, config = config) { env ->
            val first = env.seedSense(lemma = "queueextension")
            val second = env.seedAdditionalSense(first)
            val newcomer = env.seedSense(lemma = "queuenewcomer")
            env.addFavorite(first, createdAt = start.toEpochMilliseconds())
            env.insertTask(fixture = first, family = CardFamily.RECOGNIZE_SENSE)
            env.app.favoritesQueries.markFavoriteActivated(
                activated_at = start.toEpochMilliseconds(),
                sense_id = first.senseId.toString(),
                lang_code = "en",
            )
            env.addFavorite(second, createdAt = (start + 1.milliseconds).toEpochMilliseconds())
            env.addFavorite(newcomer, createdAt = (start + 2.milliseconds).toEpochMilliseconds())

            val result = env.intake.runIntake("en")

            assertEquals(1, result.cardsCreated)
            assertEquals(listOf(second.senseId), result.activated)
            assertEquals(listOf(SkipReason.QUEUE_TOO_FULL), result.skipped)
            assertNotNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(second.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
            assertNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(newcomer.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
        }
    }

    @Test
    fun intake_schedules_new_sense_of_active_lemma_when_retention_paused() = runBlocking {
        val config = FsrsDefaults.config().copy(pauseIntakeRetentionMinReviews = 1L)
        withEnv(includeTranslation = false, config = config) { env ->
            val first = env.seedSense(lemma = "retentionextension")
            val second = env.seedAdditionalSense(first)
            env.addFavorite(first, createdAt = start.toEpochMilliseconds())
            val card = env.insertTask(fixture = first, family = CardFamily.RECOGNIZE_SENSE)
            env.app.favoritesQueries.markFavoriteActivated(
                activated_at = start.toEpochMilliseconds(),
                sense_id = first.senseId.toString(),
                lang_code = "en",
            )
            env.insertReviewLog(
                cardId = card.id,
                variantKind = CardKind.WORD_TO_SOURCE_DEFINITION,
                rating = Rating.AGAIN,
            )
            env.addFavorite(second, createdAt = (start + 1.milliseconds).toEpochMilliseconds())

            val result = env.intake.runIntake("en")

            assertEquals(1, result.cardsCreated)
            assertEquals(listOf(second.senseId), result.activated)
            assertTrue(result.skipped.isEmpty(), "unexpected skips: ${result.skipped}")
            assertNotNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(second.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
        }
    }

    @Test
    fun intake_treats_lemma_as_newcomer_after_all_active_favorites_removed() = runBlocking {
        val config = FsrsDefaults.config().copy(pauseIntakeIfQueueAbove = 0)
        withEnv(includeTranslation = false, config = config) { env ->
            val first = env.seedSense(lemma = "removedextension")
            val second = env.seedAdditionalSense(first)
            val pressure = env.seedSense(lemma = "removedpressure")
            env.addFavorite(first, createdAt = start.toEpochMilliseconds())
            env.insertTask(fixture = first, family = CardFamily.RECOGNIZE_SENSE)
            env.app.favoritesQueries.markFavoriteActivated(
                activated_at = start.toEpochMilliseconds(),
                sense_id = first.senseId.toString(),
                lang_code = "en",
            )
            env.addFavorite(pressure, createdAt = (start + 1.milliseconds).toEpochMilliseconds())
            env.insertTask(fixture = pressure, family = CardFamily.RECOGNIZE_SENSE)
            env.app.favoritesQueries.markFavoriteActivated(
                activated_at = start.toEpochMilliseconds(),
                sense_id = pressure.senseId.toString(),
                lang_code = "en",
            )

            env.favorites.remove(first.senseId.toString(), Language.ENGLISH)
            env.addFavorite(second, createdAt = (start + 2.milliseconds).toEpochMilliseconds())

            val result = env.intake.runIntake("en")

            assertEquals(0, result.cardsCreated)
            assertEquals(listOf(SkipReason.QUEUE_TOO_FULL), result.skipped)
            assertNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(second.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
        }
    }

    @Test
    fun continue_now_extension_bypasses_pending_lemma_limit() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val activeFirst = env.seedSense(lemma = "continueextensionactive")
            val activeSecond = env.seedAdditionalSense(activeFirst)
            env.addFavorite(activeFirst, createdAt = start.toEpochMilliseconds())
            env.insertTask(fixture = activeFirst, family = CardFamily.RECOGNIZE_SENSE)
            env.app.favoritesQueries.markFavoriteActivated(
                activated_at = start.toEpochMilliseconds(),
                sense_id = activeFirst.senseId.toString(),
                lang_code = "en",
            )
            env.addFavorite(activeSecond, createdAt = (start + 1.milliseconds).toEpochMilliseconds())
            val newcomers = (1..6).map { index ->
                env.seedSense(lemma = "continueextensionnew$index").also { fixture ->
                    env.addFavorite(
                        fixture = fixture,
                        createdAt = (start + (10 + index).milliseconds).toEpochMilliseconds(),
                    )
                }
            }

            val result = env.intake.continueWithPendingFavoritesNow("en")

            assertEquals(6, result.cardsCreated)
            assertTrue(result.activated.contains(activeSecond.senseId))
            assertEquals(5, result.activated.count { it != activeSecond.senseId })
            assertEquals(
                5,
                newcomers.count {
                    env.app.favoritesQueries.selectFavoriteWithActivation(it.senseId.toString(), "en")
                        .executeAsOne().activated_at != null
                },
            )
            assertNotNull(
                env.app.favoritesQueries.selectFavoriteWithActivation(activeSecond.senseId.toString(), "en")
                    .executeAsOne().activated_at,
            )
        }
    }

    @Test
    fun intake_creates_recognition_task_before_translation_exists() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "configured")
            env.addFavorite(fixture)
            val result = env.intake.runIntake("en")

            val card = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().single()
            assertEquals(1, result.cardsCreated)
            assertEquals(CardFamily.RECOGNIZE_SENSE, card.family)
        }
    }

    @Test
    fun intake_reports_unavailable_data_when_favorite_card_data_is_missing() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val missingSenseId = Uuid.parse("00000000-0000-0000-0000-000000000401")
            env.favorites.add(missingSenseId.toString(), Language.ENGLISH, "missingcarddata")

            val result = env.intake.runIntake("en")

            assertEquals(0, result.cardsCreated)
            assertEquals(listOf(SkipReason.CARD_DATA_UNAVAILABLE), result.skipped)
            assertNull(
                env.app.favoritesQueries
                    .selectFavoriteWithActivation(missingSenseId.toString(), "en")
                    .executeAsOne()
                    .activated_at,
            )
        }
    }

    @Test
    fun learning_flow_reviews_card_buries_siblings_and_updates_stats() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "sessionfixtureword")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.intake.runIntake("en")

            val card = env.nextLoadedCard("en")
            val preview = env.session.previewRatings(card)
            assertEquals(Rating.entries.toList(), preview.map { it.rating })
            env.clock.advance(2.minutes)

            env.session.submitReview(
                card,
                preview.first { it.rating == Rating.GOOD },
                durationMs = 2.seconds.inWholeMilliseconds
            )

            val reviewed = env.app.favoritesQueries.selectCardById(card.card.id).executeAsOne()
            assertEquals(1, reviewed.reps)
            assertNotNull(reviewed.last_review)
            assertTrue(reviewed.due > start.toEpochMilliseconds())
            assertEquals(1, env.app.favoritesQueries.selectReviewLogsByCard(card.card.id, 10).executeAsList().size)
            val siblings = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
                .filter { it.id != card.card.id }
            assertTrue(siblings.isNotEmpty())
            assertTrue(siblings.all { assertNotNull(it.available_after) > (start + 2.minutes).toEpochMilliseconds() })

            val global = env.stats.globalStats("en")
            assertEquals(2, global.totalCards)
            assertEquals(1, global.reviewedLast7d)
        }
    }

    @Test
    fun review_log_records_elapsed_and_scheduled_days_from_ms_fields() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val fixture = env.seedSense(lemma = "elapsedfixture")
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.REVIEW,
                stability = 4.0,
                difficulty = 5.0,
                due = start.toEpochMilliseconds(),
                lastReview = (start - 3.days).toEpochMilliseconds(),
                reps = 3,
            )

            val card = env.nextLoadedCard("en")
            env.session.submitReview(
                card,
                env.session.previewRatings(card).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val log = env.app.favoritesQueries.selectReviewLogsByCard(card.card.id, 10).executeAsList().single()
            assertEquals(3L, log.elapsed_days)
            assertEquals(3L, log.scheduled_days)
        }
    }

    @Test
    fun again_review_does_not_bury_siblings() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val fixture = env.seedSense(lemma = "againfixtureword")
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                cardId = Uuid.parse("00000000-0000-0000-0000-000000000201"),
            )
            env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD,
                cardId = Uuid.parse("00000000-0000-0000-0000-000000000202"),
            )
            env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD_IN_CONTEXT,
                cardId = Uuid.parse("00000000-0000-0000-0000-000000000203"),
            )

            val card = env.nextLoadedCard("en")
            env.session.submitReview(
                card,
                env.session.previewRatings(card).first { it.rating == Rating.AGAIN },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val siblings = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
                .filter { it.id != card.card.id }
            assertEquals(2, siblings.size)
            assertTrue(siblings.all { it.available_after == null })
        }
    }

    @Test
    fun again_review_does_not_repeat_card_before_displayed_interval() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val fixture = env.seedSense(lemma = "againintervalfixture")
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
            )

            val card = env.nextLoadedCard("en")
            val again = env.session.previewRatings(card).first { it.rating == Rating.AGAIN }
            env.session.submitReview(card, again, durationMs = 1.seconds.inWholeMilliseconds)

            val reviewed = env.app.favoritesQueries.selectCardById(card.card.id).executeAsOne()
            assertEquals(reviewed.due, reviewed.available_after)
            assertNull(env.session.nextCard("en", start, emptySet()).first())

            env.clock.advance(again.intervalMillis.toDuration(DurationUnit.MILLISECONDS))

            val repeated = assertNotNull(
                env.session.nextCard("en", env.clock.now(), emptySet())
                    .first { it == null || it.loadState() != SessionCardLoadState.LOADING }
            )
            assertEquals(card.card.id, repeated.card.id)
        }
    }

    @Test
    fun again_review_does_not_unlock_next_family_even_when_stability_is_eligible() = runBlocking {
        val config = FsrsDefaults.config().copy(
            unlockRules = FsrsDefaults.UNLOCK_RULES.map { rule ->
                if (rule.targetFamily == CardFamily.PRODUCE_WORD) rule.copy(minStability = 0.minutes) else rule
            },
        )
        withEnv(includeTranslation = false, config = config) { env ->
            val fixture = env.seedSense(lemma = "againunlockfixture")
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.REVIEW,
                stability = 30.0,
                due = (start - 1.milliseconds).toEpochMilliseconds(),
                lastReview = (start - 30.minutes).toEpochMilliseconds(),
                reps = 5,
            )

            val card = env.nextLoadedCard("en")
            env.session.submitReview(
                card,
                env.session.previewRatings(card).first { it.rating == Rating.AGAIN },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val cards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
            assertEquals(1, cards.size)
            assertEquals(CardFamily.RECOGNIZE_SENSE, cards.single().family)
        }
    }

    @Test
    fun production_good_unlocks_spelling_from_the_credit_factor_even_for_a_learned_sense() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = true, config = config) { env ->
            val fixture = env.seedSense(lemma = "spellunlock")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            val farFuture = (start + 365.days).toEpochMilliseconds()
            val yesterday = (start - 1.days).toEpochMilliseconds()
            // A LEARNED sense: every card past the 90-day maturity line, only the produce-word card due.
            env.insertTask(fixture, CardFamily.RECOGNIZE_SENSE, state = CardState.REVIEW, stability = 200.0, due = farFuture, lastReview = yesterday, reps = 8)
            env.insertTask(fixture, CardFamily.PRODUCE_WORD, state = CardState.REVIEW, stability = 150.0, lastReview = yesterday, reps = 6)
            env.insertTask(fixture, CardFamily.PRODUCE_WORD_IN_CONTEXT, state = CardState.REVIEW, stability = 120.0, due = farFuture, lastReview = yesterday, reps = 5)
            val stabilitiesBefore = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en")
                .executeAsList().associate { it.family to it.stability }

            val production = env.nextLoadedCard("en")
            assertEquals(CardFamily.PRODUCE_WORD, production.card.family, "Only the produce-word card is due")
            val reviewed = env.session.submitReview(
                production,
                env.session.previewRatings(production).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val cards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
            val spelling = cards.single { it.family == CardFamily.SPELL_WORD }
            assertClose(reviewed.card.scheduling.stability * 0.35, spelling.stability)
            assertEquals(CardState.LEARNING, spelling.state, "An unlocked card starts in LEARNING like every unlock")
            assertTrue(spelling.due <= (start + 4.days).toEpochMilliseconds(), "The new card is due within days")
            cards.filter { it.family != CardFamily.SPELL_WORD }.forEach { sibling ->
                assertTrue(
                    sibling.stability >= stabilitiesBefore.getValue(sibling.family),
                    "${sibling.family} must not lose stability when spelling is unlocked",
                )
            }
        }
    }

    @Test
    fun production_good_below_the_spelling_threshold_does_not_unlock_spelling() = runBlocking {
        val config = FsrsDefaults.config().copy(
            cooldownJitterRatio = 0.0,
            unlockRules = FsrsDefaults.UNLOCK_RULES.map { rule ->
                if (rule.targetFamily == CardFamily.SPELL_WORD) rule.copy(minStability = 30.days) else rule
            },
        )
        withEnv(includeTranslation = true, config = config) { env ->
            val fixture = env.seedSense(lemma = "spellthreshold")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.insertTask(fixture, CardFamily.PRODUCE_WORD, state = CardState.REVIEW, stability = 10.0, lastReview = (start - 1.days).toEpochMilliseconds(), reps = 3)

            val production = env.nextLoadedCard("en")
            env.session.submitReview(
                production,
                env.session.previewRatings(production).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val families = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().map { it.family }
            assertFalse(CardFamily.SPELL_WORD in families, "Below the spelling threshold no spelling card is created")
            assertTrue(CardFamily.PRODUCE_WORD_IN_CONTEXT in families, "The in-context unlock at 72 h is unaffected")
        }
    }

    @Test
    fun spelling_good_credits_weaker_siblings_and_never_lowers_stronger_ones() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = true, config = config) { env ->
            val fixture = env.seedSense(lemma = "spellcredit")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            val farFuture = (start + 365.days).toEpochMilliseconds()
            val yesterday = (start - 1.days).toEpochMilliseconds()
            env.insertTask(fixture, CardFamily.RECOGNIZE_SENSE, state = CardState.REVIEW, stability = 50.0, due = farFuture, lastReview = yesterday, reps = 8)
            env.insertTask(fixture, CardFamily.PRODUCE_WORD, state = CardState.REVIEW, stability = 2.0, due = farFuture, lastReview = yesterday, reps = 2)
            env.insertTask(fixture, CardFamily.PRODUCE_WORD_IN_CONTEXT, state = CardState.REVIEW, stability = 3.0, due = farFuture, lastReview = yesterday, reps = 2)
            val spellingId = env.insertTask(fixture, CardFamily.SPELL_WORD, state = CardState.REVIEW, stability = 10.0, lastReview = yesterday, reps = 3).id

            val spelling = env.nextLoadedCard("en")
            assertEquals(CardFamily.SPELL_WORD, spelling.card.family, "Only the spelling card is due")
            assertEquals(CardKind.TRANSLATION_TO_WORD_TYPED, spelling.variant.kind, "The spelling family plays as the typed card")
            val reviewed = env.session.submitReview(
                spelling,
                env.session.previewRatings(spelling).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val cards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().associateBy { it.family }
            assertClose(reviewed.card.scheduling.stability * 0.85, cards.getValue(CardFamily.PRODUCE_WORD).stability)
            assertClose(reviewed.card.scheduling.stability * 0.75, cards.getValue(CardFamily.PRODUCE_WORD_IN_CONTEXT).stability)
            assertEquals(50.0, cards.getValue(CardFamily.RECOGNIZE_SENSE).stability, "A stronger sibling is never lowered")
            val lastReview = env.app.favoritesQueries.selectLastReviewVariantByCard(spellingId).executeAsOne()
            assertEquals(CardKind.TRANSLATION_TO_WORD_TYPED, lastReview.variant_kind, "The review log records the typed kind")
        }
    }

    @Test
    fun recognition_good_unlocks_production_with_delayed_first_presentation() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = false, config = config) { env ->
            val fixture = env.seedSense(lemma = "forwarddelay")
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.NEW,
                stability = 0.0,
                difficulty = 0.0,
                due = start.toEpochMilliseconds(),
            )

            val recognition = env.nextLoadedCard("en")
            val reviewed = env.session.submitReview(
                recognition,
                env.session.previewRatings(recognition).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val production = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en")
                .executeAsList()
                .single { it.family == CardFamily.PRODUCE_WORD }
            val expectedDue = start + stabilityDelay(
                stability = production.stability,
                ratio = config.forwardCreditDelayRatio,
                floor = config.forwardCreditDelayFloor,
                cap = config.forwardCreditDelayCap,
            )
            val expectedAvailableAfter = start + stabilityDelay(
                stability = reviewed.card.scheduling.stability,
                ratio = config.sameSenseExposureRatio,
                floor = config.sameSenseExposureFloor,
                cap = config.sameSenseExposureCap,
            )
            assertEquals(expectedDue.toEpochMilliseconds(), production.due)
            assertEquals(expectedAvailableAfter.toEpochMilliseconds(), production.available_after)
            assertTrue(production.due > (start + 10.minutes).toEpochMilliseconds())
        }
    }

    @Test
    fun recognition_easy_gives_production_more_credit_and_later_presentation_than_good() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = false, config = config) { env ->
            val goodFixture = env.seedSense(lemma = "forwardgood")
            val easyFixture = env.seedSense(lemma = "forwardeasy")
            env.addFavorite(goodFixture, createdAt = start.toEpochMilliseconds())
            env.addFavorite(easyFixture, createdAt = (start + 1.milliseconds).toEpochMilliseconds())
            env.insertTask(
                fixture = goodFixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.NEW,
                stability = 0.0,
                difficulty = 0.0,
                due = start.toEpochMilliseconds(),
            )
            env.insertTask(
                fixture = easyFixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.NEW,
                stability = 0.0,
                difficulty = 0.0,
                due = start.toEpochMilliseconds(),
            )

            val first = env.nextLoadedCard("en")
            env.session.submitReview(
                first,
                env.session.previewRatings(first).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )
            val second = env.nextLoadedCard("en")
            env.session.submitReview(
                second,
                env.session.previewRatings(second).first { it.rating == Rating.EASY },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val goodProduction = env.app.favoritesQueries
                .selectCardsByFavorite(Uuid.parse(first.senseId), "en")
                .executeAsList()
                .single { it.family == CardFamily.PRODUCE_WORD }
            val easyProduction = env.app.favoritesQueries
                .selectCardsByFavorite(Uuid.parse(second.senseId), "en")
                .executeAsList()
                .single { it.family == CardFamily.PRODUCE_WORD }
            assertTrue(easyProduction.stability > goodProduction.stability)
            assertTrue(easyProduction.due > goodProduction.due)
        }
    }

    @Test
    fun forward_credit_bumps_existing_sibling_and_preserves_later_due() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = false, config = config) { env ->
            val fixture = env.seedSense(lemma = "existingforward")
            val futureDue = (start + 2.days).toEpochMilliseconds()
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.NEW,
                stability = 0.0,
                difficulty = 0.0,
                due = start.toEpochMilliseconds(),
            )
            val production = env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD,
                state = CardState.LEARNING,
                stability = 0.2,
                difficulty = 5.0,
                due = futureDue,
            )

            val recognition = env.nextLoadedCard("en")
            val reviewed = env.session.submitReview(
                recognition,
                env.session.previewRatings(recognition).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val credit = config.crossFamilyCredits.single {
                it.sourceFamily == CardFamily.RECOGNIZE_SENSE && it.targetFamily == CardFamily.PRODUCE_WORD
            }
            val updatedProduction = env.app.favoritesQueries.selectCardById(production.id).executeAsOne()
            assertEquals(CardState.LEARNING, updatedProduction.state)
            assertClose(reviewed.card.scheduling.stability * credit.goodFactor, updatedProduction.stability)
            assertEquals(futureDue, updatedProduction.due)
            assertEquals(0L, updatedProduction.reps)
            assertNull(updatedProduction.last_review)
        }
    }

    @Test
    fun forward_credit_can_graduate_existing_practiced_sibling() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = false, config = config) { env ->
            val fixture = env.seedSense(lemma = "existingpracticed")
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.NEW,
                stability = 0.0,
                difficulty = 0.0,
                due = start.toEpochMilliseconds(),
            )
            val production = env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD,
                state = CardState.LEARNING,
                stability = 0.2,
                difficulty = 5.0,
                due = (start + 2.days).toEpochMilliseconds(),
                lastReview = (start - 1.days).toEpochMilliseconds(),
                reps = 1,
            )

            val recognition = env.nextLoadedCard("en")
            env.session.submitReview(
                recognition,
                env.session.previewRatings(recognition).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val updatedProduction = env.app.favoritesQueries.selectCardById(production.id).executeAsOne()
            assertEquals(CardState.REVIEW, updatedProduction.state)
            assertEquals(1L, updatedProduction.reps)
            assertEquals((start - 1.days).toEpochMilliseconds(), updatedProduction.last_review)
        }
    }

    @Test
    fun forward_credit_keeps_sibling_without_direct_review_timestamp_in_learning() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = false, config = config) { env ->
            val fixture = env.seedSense(lemma = "existinguntimestamped")
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.NEW,
                stability = 0.0,
                difficulty = 0.0,
                due = start.toEpochMilliseconds(),
            )
            val production = env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD,
                state = CardState.LEARNING,
                stability = 0.2,
                difficulty = 5.0,
                due = (start + 2.days).toEpochMilliseconds(),
                reps = 1,
            )

            val recognition = env.nextLoadedCard("en")
            env.session.submitReview(
                recognition,
                env.session.previewRatings(recognition).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val updatedProduction = env.app.favoritesQueries.selectCardById(production.id).executeAsOne()
            assertEquals(CardState.LEARNING, updatedProduction.state)
            assertEquals(1L, updatedProduction.reps)
            assertNull(updatedProduction.last_review)
        }
    }

    @Test
    fun forward_credit_does_not_lower_stronger_existing_sibling() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = false, config = config) { env ->
            val fixture = env.seedSense(lemma = "existingstrong")
            val futureDue = (start + 2.days).toEpochMilliseconds()
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.NEW,
                stability = 0.0,
                difficulty = 0.0,
                due = start.toEpochMilliseconds(),
            )
            val production = env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD,
                state = CardState.REVIEW,
                stability = 5.0,
                difficulty = 4.0,
                due = futureDue,
            )

            val recognition = env.nextLoadedCard("en")
            env.session.submitReview(
                recognition,
                env.session.previewRatings(recognition).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val updatedProduction = env.app.favoritesQueries.selectCardById(production.id).executeAsOne()
            assertEquals(CardState.REVIEW, updatedProduction.state)
            assertEquals(5.0, updatedProduction.stability)
            assertEquals(4.0, updatedProduction.difficulty)
            assertEquals(futureDue, updatedProduction.due)
        }
    }

    @Test
    fun production_easy_advances_recognition_without_reviewing_it() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = false, config = config) { env ->
            val fixture = env.seedSense(lemma = "backwardcredit")
            env.addFavorite(fixture)
            val recognition = env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.LEARNING,
                stability = 0.5,
                difficulty = 0.0,
                due = (start + 2.days).toEpochMilliseconds(),
            )
            env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD,
                state = CardState.LEARNING,
                stability = 4.0,
                difficulty = 5.0,
                due = (start - 2.milliseconds).toEpochMilliseconds(),
            )

            val production = env.nextLoadedCard("en")
            assertEquals(CardFamily.PRODUCE_WORD, production.card.family)
            val reviewed = env.session.submitReview(
                production,
                env.session.previewRatings(production).first { it.rating == Rating.EASY },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val updatedRecognition = env.app.favoritesQueries.selectCardById(recognition.id).executeAsOne()
            assertEquals(CardState.LEARNING, updatedRecognition.state)
            assertClose(reviewed.card.scheduling.stability, updatedRecognition.stability)
            assertEquals(0L, updatedRecognition.reps)
            assertNull(updatedRecognition.last_review)
            assertEquals(
                0,
                env.app.favoritesQueries.selectReviewLogsByCard(recognition.id, 10).executeAsList().size,
            )
        }
    }

    @Test
    fun hard_review_does_not_propagate_cross_family_credit() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = false, config = config) { env ->
            val fixture = env.seedSense(lemma = "hardnocredit")
            env.addFavorite(fixture)
            val recognition = env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.NEW,
                stability = 0.0,
                difficulty = 0.0,
                due = (start - 1.milliseconds).toEpochMilliseconds(),
            )
            env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD,
                state = CardState.LEARNING,
                stability = 4.0,
                difficulty = 5.0,
                due = (start - 2.milliseconds).toEpochMilliseconds(),
            )

            val production = env.nextLoadedCard("en")
            env.session.submitReview(
                production,
                env.session.previewRatings(production).first { it.rating == Rating.HARD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val updatedRecognition = env.app.favoritesQueries.selectCardById(recognition.id).executeAsOne()
            assertEquals(CardState.NEW, updatedRecognition.state)
            assertEquals(0.0, updatedRecognition.stability)
            assertEquals(0L, updatedRecognition.reps)
        }
    }

    @Test
    fun same_lemma_new_senses_wait_for_lightweight_cooldown_after_successful_review() = runBlocking {
        val config = FsrsDefaults.config().copy(
            lemmaCooldownFloor = 2.minutes,
            lemmaCooldownCap = 2.minutes,
            cooldownJitterRatio = 0.0,
        )
        withEnv(includeTranslation = false, config = config) { env ->
            val firstSense = env.seedSense(lemma = "polysemenew")
            val secondSense = env.seedAdditionalSense(firstSense)
            val thirdSense = env.seedAdditionalSense(firstSense)
            val senses = listOf(firstSense, secondSense, thirdSense)
            env.addFavorite(firstSense, createdAt = start.toEpochMilliseconds())
            env.addFavorite(secondSense, createdAt = (start + 1.milliseconds).toEpochMilliseconds())
            env.addFavorite(thirdSense, createdAt = (start + 2.milliseconds).toEpochMilliseconds())
            val result = env.intake.runIntake("en")
            assertEquals(3, result.cardsCreated)

            val firstCard = env.nextLoadedCard("en")
            val expectedSenseIds = setOf(
                firstSense.senseId.toString(),
                secondSense.senseId.toString(),
                thirdSense.senseId.toString(),
            )
            assertTrue(firstCard.senseId in expectedSenseIds)
            env.session.submitReview(
                firstCard,
                env.session.previewRatings(firstCard).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val delayedCards = senses
                .filter { it.senseId.toString() != firstCard.senseId }
                .map { env.app.favoritesQueries.selectCardsByFavorite(it.senseId, "en").executeAsOne() }
            assertEquals(2, delayedCards.size)
            delayedCards.forEach { delayedCard ->
                assertEquals(CardState.NEW, delayedCard.state)
                assertEquals((start + 2.minutes).toEpochMilliseconds(), delayedCard.available_after)
            }
            assertNull(env.session.nextCard("en", start, emptySet()).first())

            env.clock.advance(2.minutes)
            val nextCard = assertNotNull(
                env.session.nextCard("en", start, emptySet())
                    .first { it == null || it.loadState() != SessionCardLoadState.LOADING }
            )
            assertTrue(nextCard.senseId in expectedSenseIds - firstCard.senseId)
        }
    }

    @Test
    fun same_lemma_started_sense_waits_for_lightweight_cooldown() = runBlocking {
        val config = FsrsDefaults.config().copy(
            sameSenseCooldownRatio = 0.0,
            sameLemmaCooldownRatio = 0.02,
            sameAnswerCooldownRatio = 0.0,
            lemmaCooldownFloor = 2.minutes,
            lemmaCooldownCap = 2.minutes,
            cooldownJitterRatio = 0.0,
        )
        withEnv(includeTranslation = false, config = config) { env ->
            val firstSense = env.seedSense(lemma = "polyseme")
            val secondSense = env.seedAdditionalSense(firstSense)
            env.addFavorite(firstSense, createdAt = start.toEpochMilliseconds())
            env.addFavorite(secondSense, createdAt = (start + 1.milliseconds).toEpochMilliseconds())
            env.insertTask(
                fixture = firstSense,
                family = CardFamily.RECOGNIZE_SENSE,
            )
            env.insertTask(
                fixture = secondSense,
                family = CardFamily.RECOGNIZE_SENSE,
            )

            val firstCard = assertNotNull(
                env.session.nextCard("en", start, emptySet())
                    .first { it == null || it.loadState() != SessionCardLoadState.LOADING }
            )
            val expectedSenseIds = setOf(firstSense.senseId.toString(), secondSense.senseId.toString())
            assertTrue(firstCard.senseId in expectedSenseIds)
            env.clock.advance(1.minutes)
            env.session.submitReview(
                firstCard,
                env.session.previewRatings(firstCard).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val delayedSense = if (firstCard.senseId == firstSense.senseId.toString()) secondSense else firstSense
            val delayedSenseId = delayedSense.senseId.toString()
            val delayedCard = env.app.favoritesQueries.selectCardsByFavorite(delayedSense.senseId, "en")
                .executeAsOne()
            assertEquals((start + 3.minutes).toEpochMilliseconds(), delayedCard.available_after)
            assertNull(env.session.nextCard("en", start, emptySet()).first())

            env.clock.advance(3.minutes)
            val secondCard = assertNotNull(
                env.session.nextCard("en", start, emptySet())
                    .first { it == null || it.loadState() != SessionCardLoadState.LOADING }
            )
            assertEquals(setOf(delayedSenseId), setOf(secondCard.senseId))
        }
    }

    @Test
    fun continue_delayed_cards_now_clears_available_after_for_limited_lemmas() = runBlocking {
        val config = FsrsDefaults.config().copy(continueNowLemmaLimit = 2)
        withEnv(includeTranslation = false, config = config) { env ->
            val first = env.seedSense(lemma = "continueone")
            val second = env.seedSense(lemma = "continuetwo")
            val third = env.seedSense(lemma = "continuethree")
            val futureDue = env.seedSense(lemma = "continuefuture")
            env.addFavorite(first)
            env.addFavorite(second)
            env.addFavorite(third)
            env.addFavorite(futureDue)

            env.insertTask(
                fixture = first,
                family = CardFamily.RECOGNIZE_SENSE,
                availableAfter = (start + 10.minutes).toEpochMilliseconds(),
            )
            env.insertTask(
                fixture = second,
                family = CardFamily.RECOGNIZE_SENSE,
                availableAfter = (start + 11.minutes).toEpochMilliseconds(),
            )
            env.insertTask(
                fixture = third,
                family = CardFamily.RECOGNIZE_SENSE,
                availableAfter = (start + 12.minutes).toEpochMilliseconds(),
            )
            env.insertTask(
                fixture = futureDue,
                family = CardFamily.RECOGNIZE_SENSE,
                due = (start + 1.hours).toEpochMilliseconds(),
                availableAfter = (start + 10.minutes).toEpochMilliseconds(),
            )

            env.session.continueDelayedCardsNow("en")

            val cards = env.app.favoritesQueries.selectDueCards(
                lang_code = "en",
                now = start.toEpochMilliseconds(),
                new_state = CardState.NEW,
                allowed_families = CardFamily.entries,
                limit = 10,
            ).executeAsList()
            assertEquals(setOf(first.senseId, second.senseId), cards.mapTo(HashSet()) { it.sense_id })
            assertNotNull(
                env.app.favoritesQueries.selectCardsByFavorite(third.senseId, "en")
                    .executeAsOne().available_after
            )
            assertNotNull(
                env.app.favoritesQueries.selectCardsByFavorite(futureDue.senseId, "en")
                    .executeAsOne().available_after
            )
        }
    }

    @Test
    fun continue_delayed_cards_now_unlocks_next_session_card() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val fixture = env.seedSense(lemma = "continuesession")
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                availableAfter = (start + 10.minutes).toEpochMilliseconds(),
            )

            assertNull(env.session.nextCard("en", start, emptySet()).first())

            env.session.continueDelayedCardsNow("en")

            val card = env.nextLoadedCard("en")
            assertEquals(fixture.senseId.toString(), card.senseId)
        }
    }

    @Test
    fun same_sense_siblings_get_per_card_jittered_cooldowns() = runBlocking {
        val config = FsrsDefaults.config().copy(
            sameSenseCooldownRatio = 0.15,
            sameLemmaCooldownRatio = 0.0,
            sameAnswerCooldownRatio = 0.0,
            siblingCooldownFloor = 10.minutes,
            siblingCooldownCap = 10.minutes,
            sameSenseExposureRatio = 0.0,
            cooldownJitterRatio = 0.5,
        )
        withEnv(includeTranslation = false, config = config) { env ->
            val fixture = env.seedSense(lemma = "jitterfixture")
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                cardId = Uuid.parse("00000000-0000-0000-0000-000000000101"),
            )
            env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD,
                cardId = Uuid.parse("00000000-0000-0000-0000-000000000102"),
            )
            env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD_IN_CONTEXT,
                cardId = Uuid.parse("00000000-0000-0000-0000-000000000103"),
            )

            val reviewed = env.nextLoadedCard("en")
            env.session.submitReview(
                reviewed,
                env.session.previewRatings(reviewed).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val siblingAvailableAfter = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en")
                .executeAsList()
                .filter { it.id != reviewed.card.id }
                .map { assertNotNull(it.available_after) }
            assertEquals(2, siblingAvailableAfter.size)
            assertEquals(2, siblingAvailableAfter.toSet().size)
            assertTrue(
                siblingAvailableAfter.all {
                    it in (start + 5.minutes).toEpochMilliseconds()..
                            (start + 15.minutes).toEpochMilliseconds()
                }
            )
        }
    }

    @Test
    fun translation_card_loads_translation_content() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "contentfixtureword")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.intake.runIntake("en")
            val translationCard = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en")
                .executeAsList()
                .single()
            env.app.favoritesQueries.updateCardAfterReview(
                state = CardState.REVIEW,
                stability = translationCard.stability,
                difficulty = translationCard.difficulty,
                due = (start - 1.milliseconds).toEpochMilliseconds(),
                last_review = null,
                reps = 0,
                lapses = 0,
                id = translationCard.id,
            )
            env.insertReviewLog(translationCard.id, CardKind.WORD_TO_SOURCE_DEFINITION)

            val card = env.nextLoadedCard("en")

            assertEquals(CardKind.WORD_TO_TRANSLATION, card.variant.kind)
            val sense = assertNotNull(card.loadedSense())
            assertEquals(listOf("учиться"), sense.translations[Language.RUSSIAN].orEmpty().map { it.targetLangWord })
            assertEquals("to gain knowledge", sense.targetLangDefinitions[Language.RUSSIAN])
        }
    }

    @Test
    fun cloze_card_uses_tagged_example_occurrence() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "clozetaggedfixture")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.intake.runIntake("en")
            // CLOZE_SOURCE is gated below 7 days of stability and ranks behind CLOZE_TRANSLATION;
            // bump stability past the gate and bury the translation variant so the source variant is picked.
            val clozeCard = env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD_IN_CONTEXT,
                stability = 8.0,
            )
            env.insertReviewLog(clozeCard.id, CardKind.CLOZE_TRANSLATION, Language.RUSSIAN.code)

            val card = env.nextLoadedCard("en")

            assertEquals(CardKind.CLOZE_SOURCE, card.variant.kind)
            val example = assertNotNull(card.example)
            assertEquals("I ${fixture.lemma} every day.", example.text)
            assertEquals(listOf(2..(fixture.lemma.length + 1)), example.clozeRanges)
        }
    }

    @Test
    fun cloze_card_keeps_all_tagged_example_occurrences() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "multiclozetaggedfixture", includeExamples = false)
            env.dictionary.dictionaryQueries.insertSenseExample(
                fixture.senseId,
                1,
                "I <w>take</w> it <w>away</w>.",
            )
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.intake.runIntake("en")
            val clozeCard = env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD_IN_CONTEXT,
                stability = 8.0,
            )
            env.insertReviewLog(clozeCard.id, CardKind.CLOZE_TRANSLATION, Language.RUSSIAN.code)

            val card = env.nextLoadedCard("en")

            assertEquals(CardKind.CLOZE_SOURCE, card.variant.kind)
            val example = assertNotNull(card.example)
            assertEquals("I take it away.", example.text)
            assertEquals(listOf(2..5, 10..13), example.clozeRanges)
        }
    }

    @Test
    fun cloze_card_strips_nested_tag_markup_from_example_text() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "nestedclozetaggedfixture", includeExamples = false)
            env.dictionary.dictionaryQueries.insertSenseExample(
                fixture.senseId,
                1,
                "I <w>take <w>away</w></w> luggage.",
            )
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.intake.runIntake("en")
            val clozeCard = env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD_IN_CONTEXT,
                stability = 8.0,
            )
            env.insertReviewLog(clozeCard.id, CardKind.CLOZE_TRANSLATION, Language.RUSSIAN.code)

            val card = env.nextLoadedCard("en")

            assertEquals(CardKind.CLOZE_SOURCE, card.variant.kind)
            val example = assertNotNull(card.example)
            assertEquals("I take away luggage.", example.text)
            assertEquals(listOf(2..10), example.clozeRanges)
        }
    }

    @Test
    fun translation_cloze_card_uses_target_language_example_translation() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "translatedcloze")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.intake.runIntake("en")
            val clozeCard = env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD_IN_CONTEXT,
            )
            env.insertReviewLog(clozeCard.id, CardKind.CLOZE_SOURCE, Language.RUSSIAN.code)

            val card = env.nextLoadedCard("en")

            assertEquals(CardKind.CLOZE_TRANSLATION, card.variant.kind)
            val example = assertNotNull(card.example)
            assertEquals("Я учусь каждый день.", example.text)
            assertEquals(listOf(2..6), example.clozeRanges)
        }
    }

    @Test
    fun next_card_returns_null_when_favorite_disappears_mid_session() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            val fixture = env.seedSense(lemma = "removedmidfixture")
            env.addFavorite(fixture)
            env.intake.runIntake("en")
            env.app.favoritesQueries.deleteFavorite(fixture.senseId.toString(), "en")

            assertNull(env.session.nextCard("en", start, emptySet()).first())
        }
    }

    @Test
    fun study_formats_setting_round_trips_per_language_and_ignores_unknown_names() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            assertEquals(StudyFormatSelection.ALL, env.settings.getStudyFormats(Language.ENGLISH))

            val chosen = StudyFormatSelection(setOf(StudyFormat.WORD_TO_TRANSLATION, StudyFormat.LISTEN))
            env.settings.setStudyFormats(Language.ENGLISH, chosen)

            assertEquals(chosen, env.settings.getStudyFormats(Language.ENGLISH))
            assertEquals(
                StudyFormatSelection.ALL,
                env.settings.getStudyFormats(Language.DUTCH),
                "The choice is per language",
            )

            env.settings.insert(
                Setting(
                    Setting.Name.STUDY_FORMATS,
                    JsonObject(mapOf("en" to JsonArray(listOf(JsonPrimitive("NO_SUCH_FORMAT"))))),
                )
            )
            assertEquals(
                StudyFormatSelection.ALL,
                env.settings.getStudyFormats(Language.ENGLISH),
                "A stored selection with no known format falls back to all",
            )
        }
    }

    @Test
    fun session_never_serves_a_switched_off_family() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "switchedoff")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.insertTask(fixture = fixture, family = CardFamily.PRODUCE_WORD, state = CardState.REVIEW, stability = 5.0)
            env.settings.setStudyFormats(
                Language.ENGLISH,
                StudyFormatSelection(setOf(StudyFormat.WORD_TO_TRANSLATION, StudyFormat.FILL_THE_GAP)),
            )

            val card = env.session.nextCard("en", start, emptySet()).first()

            assertNull(card, "A due production card must not be served while production is switched off")
            assertEquals(
                0,
                env.stats.dueNow("en", env.settings.getStudyFormats(Language.ENGLISH).families),
                "The due count must agree with what the session serves",
            )
            assertEquals(
                1,
                env.stats.dueNow("en", CardFamily.entries),
                "The card itself is untouched: it is still due in its own family",
            )
        }
    }

    @Test
    fun review_queue_reads_next_review_and_delays_over_studied_families_only() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "hiddenduecard")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            // Due now, but in a family that is about to be switched off.
            env.insertTask(fixture = fixture, family = CardFamily.RECOGNIZE_SENSE, state = CardState.REVIEW, stability = 5.0)
            val productionDue = (start + 2.days).toEpochMilliseconds()
            env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD,
                state = CardState.REVIEW,
                stability = 5.0,
                due = productionDue,
            )
            val delayed = env.seedSense(lemma = "hiddendelayedcard")
            env.seedTranslation(delayed.senseId, delayed.lemmaPosId)
            env.addFavorite(delayed)
            env.insertTask(
                fixture = delayed,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.REVIEW,
                stability = 5.0,
                availableAfter = (start + 1.hours).toEpochMilliseconds(),
            )
            val selection = StudyFormatSelection(setOf(StudyFormat.TRANSLATION_TO_WORD, StudyFormat.FILL_THE_GAP))
            env.settings.setStudyFormats(Language.ENGLISH, selection)

            val queue = env.stats.reviewQueueStats("en", selection.families)

            assertEquals(0, queue.dueToday, "The hidden recognition card is not due for the session")
            assertEquals(
                productionDue,
                queue.nextReviewAtEpochMs,
                "The next review is the production card's, not the hidden card's 'now'; otherwise My words shows no study block at all",
            )
            assertEquals(0, queue.delayedDueLemmaCount, "A delayed card in a hidden family offers no 'review more'")

            env.session.continueDelayedCardsNow("en")
            val stillDelayed = env.app.favoritesQueries.selectCardsByFavorite(delayed.senseId, "en").executeAsList().single()
            assertEquals(
                (start + 1.hours).toEpochMilliseconds(),
                stillDelayed.available_after,
                "Continue-now must not release a card the session could not serve",
            )
        }
    }

    @Test
    fun recognition_good_steps_over_switched_off_production_and_unlocks_context() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = true, config = config) { env ->
            val fixture = env.seedSense(lemma = "skipproduction")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.NEW,
                stability = 0.0,
                difficulty = 0.0,
                due = start.toEpochMilliseconds(),
            )
            env.settings.setStudyFormats(
                Language.ENGLISH,
                StudyFormatSelection(setOf(StudyFormat.WORD_TO_TRANSLATION, StudyFormat.FILL_THE_GAP)),
            )

            val recognition = env.nextLoadedCard("en")
            val reviewed = env.session.submitReview(
                recognition,
                env.session.previewRatings(recognition).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val cards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
            assertEquals(
                listOf(CardFamily.RECOGNIZE_SENSE, CardFamily.PRODUCE_WORD_IN_CONTEXT),
                cards.map { it.family },
                "The ladder must step over the switched-off production family, not stall on it",
            )
            val context = cards.single { it.family == CardFamily.PRODUCE_WORD_IN_CONTEXT }
            val chainedFactor = config.ladderCreditFactor(
                CardFamily.RECOGNIZE_SENSE,
                CardFamily.PRODUCE_WORD_IN_CONTEXT,
                Rating.GOOD,
            )!!
            assertEquals(
                reviewed.card.scheduling.stability * chainedFactor,
                context.stability,
                absoluteTolerance = 1e-9,
                message = "The far family inherits through the skipped step's credit",
            )
            assertEquals(CardState.LEARNING, context.state)
        }
    }

    @Test
    fun intake_reenters_a_sense_whose_cards_are_all_in_switched_off_families() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = true, config = config) { env ->
            val fixture = env.seedSense(lemma = "reroutedword")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.app.favoritesQueries.markFavoriteActivated(
                start.toEpochMilliseconds(),
                fixture.senseId.toString(),
                "en",
            )
            val paused = (start + 2.days).toEpochMilliseconds()
            val recognition = env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.REVIEW,
                stability = 10.0,
                difficulty = 5.0,
                availableAfter = paused,
                lastReview = (start - 1.days).toEpochMilliseconds(),
                reps = 3,
            )
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.TRANSLATION_TO_WORD)))

            val result = env.intake.runIntake("en")

            assertEquals(1, result.rerouted)
            assertEquals(1, result.cardsCreated)
            val cards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
            assertEquals(listOf(CardFamily.RECOGNIZE_SENSE, CardFamily.PRODUCE_WORD), cards.map { it.family })
            val untouched = cards.single { it.family == CardFamily.RECOGNIZE_SENSE }
            assertEquals(recognition, untouched, "The switched-off card keeps its scheduling to the last field")

            val production = cards.single { it.family == CardFamily.PRODUCE_WORD }
            val factor = config.crossFamilyCreditFactor(CardFamily.RECOGNIZE_SENSE, CardFamily.PRODUCE_WORD, Rating.GOOD)!!
            assertEquals(10.0 * factor, production.stability, absoluteTolerance = 1e-9)
            assertEquals(CardState.LEARNING, production.state)
            assertEquals(5.0, production.difficulty)
            val expectedDue = start + stabilityDelay(
                stability = production.stability,
                ratio = config.forwardCreditDelayRatio,
                floor = config.forwardCreditDelayFloor,
                cap = config.forwardCreditDelayCap,
            )
            assertEquals(expectedDue.toEpochMilliseconds(), production.due)
            assertEquals(paused, production.available_after, "A paused word stays paused in its new family")

            val again = env.intake.runIntake("en")
            assertEquals(0, again.rerouted, "Re-entry happens once; the word now has a card in a studied family")
            assertEquals(0, again.cardsCreated)
        }
    }

    @Test
    fun intake_reenters_a_never_reviewed_sense_as_a_new_card() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "freshreroute")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.app.favoritesQueries.markFavoriteActivated(
                start.toEpochMilliseconds(),
                fixture.senseId.toString(),
                "en",
            )
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.NEW,
                stability = 0.0,
                difficulty = 0.0,
                due = start.toEpochMilliseconds(),
            )
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.TRANSLATION_TO_WORD)))

            env.intake.runIntake("en")

            val production = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
                .single { it.family == CardFamily.PRODUCE_WORD }
            assertEquals(CardState.NEW, production.state, "Nothing was earned yet, so nothing is inherited")
            assertEquals(0.0, production.stability)
            assertEquals(start.toEpochMilliseconds(), production.due)
        }
    }

    @Test
    fun intake_starts_a_new_word_in_the_first_studied_family() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "startinproduction")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.settings.setStudyFormats(
                Language.ENGLISH,
                StudyFormatSelection(setOf(StudyFormat.TRANSLATION_TO_WORD, StudyFormat.LISTEN)),
            )

            val result = env.intake.runIntake("en")

            assertEquals(1, result.cardsCreated)
            assertEquals(0, result.rerouted)
            val cards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
            assertEquals(listOf(CardFamily.PRODUCE_WORD), cards.map { it.family })
            assertEquals(CardState.NEW, cards.single().state)
        }
    }

    @Test
    fun sibling_credit_does_not_chain_over_families_without_a_configured_credit() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "nochainedcredit")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.NEW,
                stability = 0.0,
                difficulty = 0.0,
                due = start.toEpochMilliseconds(),
            )
            // Weak enough that a chained credit from recognition would raise it.
            val context = env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD_IN_CONTEXT,
                state = CardState.LEARNING,
                stability = 0.01,
                due = (start + 5.days).toEpochMilliseconds(),
            )

            val recognition = env.nextLoadedCard("en")
            env.session.submitReview(
                recognition,
                env.session.previewRatings(recognition).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val after = env.app.favoritesQueries.selectCardById(context.id).executeAsOne()
            // The same-sense bury may delay the sibling; its memory must not have moved.
            assertEquals(
                Triple(context.stability, context.state, context.due),
                Triple(after.stability, after.state, after.due),
                "With every format on, recognition must credit only the production family, as before this branch",
            )
        }
    }

    @Test
    fun grading_a_card_uses_the_formats_as_they_stand_at_submit_time() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "latetoggle")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.NEW,
                stability = 0.0,
                difficulty = 0.0,
                due = start.toEpochMilliseconds(),
            )

            // Loaded with every format on; production is switched off while it is on screen.
            val recognition = env.nextLoadedCard("en")
            env.settings.setStudyFormats(
                Language.ENGLISH,
                StudyFormatSelection(setOf(StudyFormat.WORD_TO_TRANSLATION, StudyFormat.FILL_THE_GAP)),
            )
            env.session.submitReview(
                recognition,
                env.session.previewRatings(recognition).first { it.rating == Rating.GOOD },
                durationMs = 1.seconds.inWholeMilliseconds,
            )

            val families = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().map { it.family }
            assertEquals(
                listOf(CardFamily.RECOGNIZE_SENSE, CardFamily.PRODUCE_WORD_IN_CONTEXT),
                families,
                "A family switched off after the card loaded must not be unlocked by grading it",
            )
        }
    }

    @Test
    fun reroute_is_paid_from_the_daily_budget_and_resumes_the_next_day() = runBlocking {
        val config = FsrsDefaults.config().copy(dailyNewTaskFamilyBudget = 1)
        withEnv(includeTranslation = true, config = config) { env ->
            val fixtures = listOf("reroutebudgetone", "reroutebudgettwo").map { lemma ->
                val fixture = env.seedSense(lemma = lemma)
                env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
                env.addFavorite(fixture)
                env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), fixture.senseId.toString(), "en")
                // Created on an earlier day, or the seeded cards would spend today's budget themselves.
                env.insertTask(
                    fixture = fixture,
                    family = CardFamily.RECOGNIZE_SENSE,
                    state = CardState.REVIEW,
                    stability = 10.0,
                    createdAt = (start - 2.days).toEpochMilliseconds(),
                )
                fixture
            }
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.TRANSLATION_TO_WORD)))

            val first = env.intake.runIntake("en")
            assertEquals(1, first.rerouted, "One re-entry fits the budget of one")

            val sameDay = env.intake.runIntake("en")
            assertEquals(0, sameDay.rerouted, "The budget is spent for today")

            env.clock.advance(1.days)
            val nextDay = env.intake.runIntake("en")
            assertEquals(1, nextDay.rerouted, "A new day re-enters the next sense")
            fixtures.forEach { fixture ->
                val families = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().map { it.family }
                assertEquals(listOf(CardFamily.RECOGNIZE_SENSE, CardFamily.PRODUCE_WORD), families, fixture.lemma)
            }
        }
    }

    @Test
    fun reroute_skips_a_sense_with_no_playable_variant_in_the_studied_family() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            // No translation data at all, so no listening variant can be built.
            val fixture = env.seedSense(lemma = "unplayablelisten")
            env.addFavorite(fixture)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), fixture.senseId.toString(), "en")
            env.insertTask(fixture = fixture, family = CardFamily.RECOGNIZE_SENSE, state = CardState.REVIEW, stability = 10.0)
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.LISTEN)))

            val result = env.intake.runIntake("en")

            assertEquals(0, result.rerouted)
            assertTrue(SkipReason.NO_TASKS_VARIANT_AVAILABLE in result.skipped)
            assertEquals(
                listOf(CardFamily.RECOGNIZE_SENSE),
                env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().map { it.family },
                "A card nobody could ever play must not be created",
            )
        }
    }

    @Test
    fun reroute_leaves_a_sense_alone_when_the_target_family_already_has_a_card() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "suspendedtarget")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), fixture.senseId.toString(), "en")
            env.insertTask(fixture = fixture, family = CardFamily.RECOGNIZE_SENSE, state = CardState.REVIEW, stability = 10.0)
            val suspendedId = Uuid.random()
            env.app.favoritesQueries.insertCard(
                id = suspendedId,
                sense_id = fixture.senseId,
                lemma_id = fixture.lemmaId,
                lang_code = "en",
                family = CardFamily.PRODUCE_WORD,
                state = CardState.REVIEW,
                stability = 3.0,
                difficulty = 5.0,
                due = start.toEpochMilliseconds(),
                last_review = null,
                reps = 1,
                lapses = 0,
                created_at = start.toEpochMilliseconds(),
                available_after = null,
                answer_key = fixture.lemma,
                suspended = true,
            )
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.TRANSLATION_TO_WORD)))

            val result = env.intake.runIntake("en")

            assertEquals(0, result.rerouted, "The unique task index must never be hit")
            assertEquals(2, env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().size)
            assertFalse(
                SkipReason.NO_TASKS_VARIANT_AVAILABLE in result.skipped,
                "A sense with a card in the target family is not stranded and must not be reported as unplayable",
            )
        }
    }

    @Test
    fun without_translation_targets_the_source_only_format_is_always_on() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.WORD_TO_TRANSLATION)))

            val effective = env.studyFormats.get(Language.ENGLISH)
            assertEquals(
                setOf(StudyFormat.SOURCE_ONLY),
                effective.enabled,
                "With no translation language the only playable format is the whole selection: anything else would count families nothing can play",
            )
            assertEquals(
                setOf(StudyFormat.WORD_TO_TRANSLATION),
                env.settings.getStudyFormats(Language.ENGLISH).enabled,
                "The stored choice is kept for when a translation language returns",
            )

            val fixture = env.seedSense(lemma = "sourceonlyforced")
            env.addFavorite(fixture)
            val result = env.intake.runIntake("en")
            assertEquals(1, result.cardsCreated, "The word can still be studied")
        }
    }

    @Test
    fun intake_pause_ignores_due_cards_of_switched_off_families() = runBlocking {
        val config = FsrsDefaults.config().copy(pauseIntakeIfQueueAbove = 0)
        withEnv(includeTranslation = true, config = config) { env ->
            val hidden = env.seedSense(lemma = "hiddenqueue")
            env.seedTranslation(hidden.senseId, hidden.lemmaPosId)
            env.addFavorite(hidden)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), hidden.senseId.toString(), "en")
            env.insertTask(
                fixture = hidden,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.REVIEW,
                stability = 5.0,
                createdAt = (start - 2.days).toEpochMilliseconds(),
            )
            // A production card too, so the sense is not stranded and only the pause gate is tested.
            env.insertTask(
                fixture = hidden,
                family = CardFamily.PRODUCE_WORD,
                state = CardState.REVIEW,
                stability = 5.0,
                due = (start + 3.days).toEpochMilliseconds(),
                createdAt = (start - 2.days).toEpochMilliseconds(),
            )
            val newcomer = env.seedSense(lemma = "newcomerword")
            env.seedTranslation(newcomer.senseId, newcomer.lemmaPosId)
            env.addFavorite(newcomer)
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.TRANSLATION_TO_WORD)))

            assertTrue(
                env.intake.canContinueWithPendingFavoritesNow("en", env.studyFormats.get(Language.ENGLISH).families),
                "A card due in a switched-off family is never served, so it must not count as a full queue",
            )
            val result = env.intake.runIntake("en")

            assertFalse(SkipReason.QUEUE_TOO_FULL in result.skipped)
            assertEquals(1, result.activated.size, "The new word is taken in")
        }
    }

    @Test
    fun continue_now_spends_its_limit_on_pending_words_not_on_reentry() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val stranded = env.seedSense(lemma = "strandedlater")
            env.seedTranslation(stranded.senseId, stranded.lemmaPosId)
            env.addFavorite(stranded)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), stranded.senseId.toString(), "en")
            env.insertTask(
                fixture = stranded,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.REVIEW,
                stability = 10.0,
                createdAt = (start - 2.days).toEpochMilliseconds(),
            )
            val pending = env.seedSense(lemma = "pendingword")
            env.seedTranslation(pending.senseId, pending.lemmaPosId)
            env.addFavorite(pending)
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.TRANSLATION_TO_WORD)))

            val continueNow = env.intake.continueWithPendingFavoritesNow("en")
            assertEquals(0, continueNow.rerouted, "Continue-now is about the pending words")
            assertEquals(1, continueNow.activated.size)

            val daily = env.intake.runIntake("en")
            assertEquals(1, daily.rerouted, "The daily run re-enters the stranded word")
        }
    }

    @Test
    fun reroute_back_down_the_ladder_uses_the_backward_delay() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = true, config = config) { env ->
            val fixture = env.seedSense(lemma = "backwardreroute")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), fixture.senseId.toString(), "en")
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_VOICE,
                state = CardState.REVIEW,
                stability = 30.0,
                createdAt = (start - 2.days).toEpochMilliseconds(),
            )
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.WORD_TO_TRANSLATION)))

            val result = env.intake.runIntake("en")

            assertEquals(1, result.rerouted)
            val recognition = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
                .single { it.family == CardFamily.RECOGNIZE_SENSE }
            val factor = config.crossFamilyCreditFactor(CardFamily.RECOGNIZE_VOICE, CardFamily.RECOGNIZE_SENSE, Rating.GOOD)!!
            assertEquals(30.0 * factor, recognition.stability, absoluteTolerance = 1e-9)
            val expectedDue = start + stabilityDelay(
                stability = recognition.stability,
                ratio = config.backwardCreditDelayRatio,
                floor = config.backwardCreditDelayFloor,
                cap = config.backwardCreditDelayCap,
            )
            assertEquals(expectedDue.toEpochMilliseconds(), recognition.due, "Credit back down the ladder waits like backward sibling credit")
        }
    }

    @Test
    fun reroute_walks_past_unplayable_senses_to_the_ones_behind_them() = runBlocking {
        val config = FsrsDefaults.config().copy(dailyNewTaskFamilyBudget = 1)
        withEnv(includeTranslation = true, config = config) { env ->
            // Several senses with no translation data: never playable in production, and with a
            // page size of one they would each fill a page.
            val unplayable = (1..3).map { index ->
                val fixture = env.seedSense(lemma = "unplayable$index")
                env.addFavorite(fixture)
                env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), fixture.senseId.toString(), "en")
                env.insertTask(
                    fixture = fixture,
                    family = CardFamily.RECOGNIZE_SENSE,
                    state = CardState.REVIEW,
                    stability = 10.0,
                    createdAt = (start - 2.days).toEpochMilliseconds(),
                )
                fixture
            }
            val playable = env.seedSense(lemma = "playablebehind")
            env.seedTranslation(playable.senseId, playable.lemmaPosId)
            env.addFavorite(playable)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), playable.senseId.toString(), "en")
            env.insertTask(
                fixture = playable,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.REVIEW,
                stability = 10.0,
                createdAt = (start - 2.days).toEpochMilliseconds(),
            )
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.TRANSLATION_TO_WORD)))

            val result = env.intake.runIntake("en")

            assertEquals(1, result.rerouted, "The playable sense is reached whatever its position among unplayable ones")
            assertEquals(
                listOf(CardFamily.RECOGNIZE_SENSE, CardFamily.PRODUCE_WORD),
                env.app.favoritesQueries.selectCardsByFavorite(playable.senseId, "en").executeAsList().map { it.family },
            )
            unplayable.forEach { fixture ->
                assertEquals(
                    listOf(CardFamily.RECOGNIZE_SENSE),
                    env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().map { it.family },
                    fixture.lemma,
                )
            }
        }
    }

    @Test
    fun reroute_runs_even_while_low_retention_pauses_new_words() = runBlocking {
        val config = FsrsDefaults.config().copy(pauseIntakeRetentionMinReviews = 1, pauseIntakeIfRetentionBelow = 1.0)
        withEnv(includeTranslation = true, config = config) { env ->
            val stranded = env.seedSense(lemma = "strandedlowretention")
            env.seedTranslation(stranded.senseId, stranded.lemmaPosId)
            env.addFavorite(stranded)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), stranded.senseId.toString(), "en")
            val card = env.insertTask(
                fixture = stranded,
                family = CardFamily.RECOGNIZE_SENSE,
                state = CardState.REVIEW,
                stability = 10.0,
                createdAt = (start - 2.days).toEpochMilliseconds(),
            )
            // One failed review this week: retention 0 < 1.0, so new words are paused.
            env.insertReviewLog(cardId = card.id, variantKind = CardKind.WORD_TO_TRANSLATION, variantTargetLang = "ru", rating = Rating.AGAIN)
            val pending = env.seedSense(lemma = "pausednewword")
            env.seedTranslation(pending.senseId, pending.lemmaPosId)
            env.addFavorite(pending)
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.TRANSLATION_TO_WORD)))

            val result = env.intake.runIntake("en")

            assertEquals(1, result.rerouted, "A known word comes back whatever the pause rules say about new ones")
            assertEquals(0, result.activated.size, "The new word waits")
            assertTrue(SkipReason.RETENTION_TOO_LOW in result.skipped)
        }
    }

    @Test
    fun a_card_unplayable_only_under_the_formats_rests_longer_than_a_failed_load() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = true, config = config) { env ->
            // A translation word but no translated definition: word-to-translation needs both, so
            // with source-only off the recognition family has nothing to play, while the data
            // itself is complete as far as a fetch is concerned.
            val fixture = env.seedSense(lemma = "formatsonlyblock")
            env.translation!!.translationQueries.insertSenseTranslation(
                sense_id = fixture.senseId,
                from_lang_code = "en",
                target_lang_code = "ru",
                idx = 0,
                target_lang_word = "слово",
                target_lang_word_normalized = "слово",
                target_lang_sense_clarification = null,
                lemma_id = Uuid.random(),
                lemma_pos_id = fixture.lemmaPosId,
            )
            env.addFavorite(fixture)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), fixture.senseId.toString(), "en")
            val card = env.insertTask(fixture = fixture, family = CardFamily.RECOGNIZE_SENSE, state = CardState.REVIEW, stability = 5.0)
            env.settings.setStudyFormats(
                Language.ENGLISH,
                StudyFormatSelection(StudyFormat.entries.toSet() - StudyFormat.SOURCE_ONLY),
            )

            val served = env.session.nextCard("en", start, emptySet()).first { it == null || it.loadState() != SessionCardLoadState.LOADING }

            assertNull(served)
            val buried = env.app.favoritesQueries.selectCardById(card.id).executeAsOne()
            assertEquals(
                (start + config.buryUnplayableUnderFormatsFor).toEpochMilliseconds(),
                buried.available_after,
                "A sense playable in a switched-off format rests for the longer cooldown, since no fetch will change that",
            )
        }
    }

    @Test
    fun reroute_paging_is_not_shifted_by_its_own_inserts() = runBlocking {
        // Page size equals the budget: three playable senses and one unplayable one need a
        // second page, and the rows inserted from the first page must not move it.
        val config = FsrsDefaults.config().copy(dailyNewTaskFamilyBudget = 3)
        withEnv(includeTranslation = true, config = config) { env ->
            fun stranded(lemma: String, withTranslation: Boolean): SenseFixture {
                val fixture = env.seedSense(lemma = lemma)
                if (withTranslation) env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
                return fixture
            }
            val playable = listOf("pageone", "pagetwo", "pagethree").map { stranded(it, withTranslation = true) }
            val unplayable = stranded("pagenone", withTranslation = false)
            (playable + unplayable).forEach { fixture ->
                env.addFavorite(fixture)
                env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), fixture.senseId.toString(), "en")
                env.insertTask(
                    fixture = fixture,
                    family = CardFamily.RECOGNIZE_SENSE,
                    state = CardState.REVIEW,
                    stability = 10.0,
                    createdAt = (start - 2.days).toEpochMilliseconds(),
                )
            }
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.TRANSLATION_TO_WORD)))

            val result = env.intake.runIntake("en")

            assertEquals(3, result.rerouted, "Every playable sense is reached within the budget, whatever page it falls on")
            playable.forEach { fixture ->
                assertEquals(
                    listOf(CardFamily.RECOGNIZE_SENSE, CardFamily.PRODUCE_WORD),
                    env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().map { it.family },
                    fixture.lemma,
                )
            }
        }
    }

    @Test
    fun without_translation_targets_a_listening_only_choice_hides_voice_cards_and_reenters_the_word() = runBlocking {
        withEnv(includeTranslation = false) { env ->
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.LISTEN)))
            val fixture = env.seedSense(lemma = "listeningonlyword")
            env.addFavorite(fixture)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), fixture.senseId.toString(), "en")
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_VOICE,
                state = CardState.REVIEW,
                stability = 10.0,
                createdAt = (start - 2.days).toEpochMilliseconds(),
            )

            val families = env.studyFormats.get(Language.ENGLISH).families
            assertFalse(CardFamily.RECOGNIZE_VOICE in families, "Nothing can play listening without a translation")
            assertEquals(0, env.stats.dueNow("en", families), "A due card nobody can play is not due")

            val result = env.intake.runIntake("en")

            assertEquals(1, result.rerouted, "The word comes back in a family the source-only format can play")
            assertEquals(
                listOf(CardFamily.RECOGNIZE_SENSE, CardFamily.RECOGNIZE_VOICE),
                env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().map { it.family },
            )
        }
    }

    @Test
    fun a_card_in_a_studied_family_the_formats_cannot_play_is_reentered_by_the_session() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = true, config = config) { env ->
            // The definition reveals the answer, so with only the source-only format on the
            // production family has no variant, while recognition can still be played.
            val fixture = env.seedSense(lemma = "revealed", definition = "to have <w>revealed</w> something")
            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            env.addFavorite(fixture)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), fixture.senseId.toString(), "en")
            val production = env.insertTask(
                fixture = fixture,
                family = CardFamily.PRODUCE_WORD,
                state = CardState.REVIEW,
                stability = 10.0,
                difficulty = 5.0,
                createdAt = (start - 2.days).toEpochMilliseconds(),
            )
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.SOURCE_ONLY)))

            val served = env.session.nextCard("en", start, emptySet())
                .first { it == null || it.loadState() != SessionCardLoadState.LOADING }

            assertNull(served, "The re-entered card waits for its own due time; inferred knowledge is not tested early")
            val cards = env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList()
            assertEquals(listOf(CardFamily.RECOGNIZE_SENSE, CardFamily.PRODUCE_WORD), cards.map { it.family })
            val recognition = cards.single { it.family == CardFamily.RECOGNIZE_SENSE }
            val factor = config.crossFamilyCreditFactor(CardFamily.PRODUCE_WORD, CardFamily.RECOGNIZE_SENSE, Rating.GOOD)!!
            assertEquals(10.0 * factor, recognition.stability, absoluteTolerance = 1e-9)
            assertEquals(CardState.LEARNING, recognition.state)
            val expectedDue = start + stabilityDelay(
                stability = recognition.stability,
                ratio = config.backwardCreditDelayRatio,
                floor = config.backwardCreditDelayFloor,
                cap = config.backwardCreditDelayCap,
            )
            assertEquals(expectedDue.toEpochMilliseconds(), recognition.due, "Credit back down the ladder waits the backward delay")
            val buried = env.app.favoritesQueries.selectCardById(production.id).executeAsOne()
            assertEquals(
                (start + config.buryUnplayableUnderFormatsFor).toEpochMilliseconds(),
                buried.available_after,
                "The unplayable card rests; its scheduling is otherwise untouched",
            )
            assertEquals(production.stability, buried.stability)

            // Once due, the recognition card is served, and the selection adds nothing to the sense.
            env.clock.advance(7.days)
            val later = env.nextLoadedCard("en")
            assertEquals(CardFamily.RECOGNIZE_SENSE, later.card.family)
            assertEquals(CardKind.WORD_TO_SOURCE_DEFINITION, later.variant.kind)
            assertEquals(2, env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().size)
        }
    }

    @Test
    fun reroute_takes_the_first_studied_family_that_can_play_the_sense() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            // Translation words and a tagged source example, but no translated definition: the
            // word-to-translation variant cannot be built, while the source cloze can.
            val fixture = env.seedSense(lemma = "clozeonlyword")
            val q = env.translation!!.translationQueries
            q.insertSenseTranslation(
                sense_id = fixture.senseId,
                from_lang_code = "en",
                target_lang_code = "ru",
                idx = 0,
                target_lang_word = "слово",
                target_lang_word_normalized = "слово",
                target_lang_sense_clarification = null,
                lemma_id = Uuid.random(),
                lemma_pos_id = fixture.lemmaPosId,
            )
            env.addFavorite(fixture)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), fixture.senseId.toString(), "en")
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_VOICE,
                state = CardState.REVIEW,
                stability = 10.0,
                createdAt = (start - 2.days).toEpochMilliseconds(),
            )
            env.settings.setStudyFormats(
                Language.ENGLISH,
                StudyFormatSelection(setOf(StudyFormat.WORD_TO_TRANSLATION, StudyFormat.FILL_THE_GAP)),
            )

            val result = env.intake.runIntake("en")

            assertEquals(1, result.rerouted, "The second studied family can play the sense, so it is used")
            assertEquals(
                listOf(CardFamily.PRODUCE_WORD_IN_CONTEXT, CardFamily.RECOGNIZE_VOICE),
                env.app.favoritesQueries.selectCardsByFavorite(fixture.senseId, "en").executeAsList().map { it.family },
            )
        }
    }

    @Test
    fun reroute_looks_again_once_missing_data_arrives() = runBlocking {
        withEnv(includeTranslation = true) { env ->
            val fixture = env.seedSense(lemma = "dataarriveslater")
            env.addFavorite(fixture)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), fixture.senseId.toString(), "en")
            env.insertTask(
                fixture = fixture,
                family = CardFamily.RECOGNIZE_VOICE,
                state = CardState.REVIEW,
                stability = 10.0,
                createdAt = (start - 2.days).toEpochMilliseconds(),
            )
            env.settings.setStudyFormats(Language.ENGLISH, StudyFormatSelection(setOf(StudyFormat.TRANSLATION_TO_WORD)))

            val before = env.intake.runIntake("en")
            assertEquals(0, before.rerouted, "No translation words yet, so production cannot be played")

            env.seedTranslation(fixture.senseId, fixture.lemmaPosId)
            // Every path that brings data in, ingestion or recovery, drops the cached sense.
            env.dictionaryRepository.invalidateSenses(setOf(fixture.senseId.toString()))
            env.clock.advance(1.days)
            val after = env.intake.runIntake("en")

            assertEquals(1, after.rerouted, "A sense rejected for missing data is looked at again once the data is there")
        }
    }

    @Test
    fun a_failed_translation_fetch_keeps_the_short_cooldown_even_when_formats_would_block_it() = runBlocking {
        val config = FsrsDefaults.config().copy(cooldownJitterRatio = 0.0)
        withEnv(includeTranslation = true, config = config) { env ->
            // No translation data anywhere and the test server does not know the word, so the
            // translation fetch ends in an error: the data may still arrive on a later attempt.
            val fixture = env.seedSense(lemma = "fetchfailsword")
            env.addFavorite(fixture)
            env.app.favoritesQueries.markFavoriteActivated(start.toEpochMilliseconds(), fixture.senseId.toString(), "en")
            val card = env.insertTask(fixture = fixture, family = CardFamily.RECOGNIZE_SENSE, state = CardState.REVIEW, stability = 5.0)
            env.settings.setStudyFormats(
                Language.ENGLISH,
                StudyFormatSelection(StudyFormat.entries.toSet() - StudyFormat.SOURCE_ONLY),
            )

            val served = env.session.nextCard("en", start, emptySet()).first { it == null || it.loadState() != SessionCardLoadState.LOADING }

            assertNull(served)
            val buried = env.app.favoritesQueries.selectCardById(card.id).executeAsOne()
            assertEquals(
                (start + config.buryFailedSessionCardsFor).toEpochMilliseconds(),
                buried.available_after,
                "After a failed fetch the card gets the short retry cooldown, not the formats rest",
            )
        }
    }

    private suspend fun withEnv(
        includeTranslation: Boolean,
        config: FsrsConfig = FsrsDefaults.config(),
        block: suspend (Env) -> Unit,
    ) {
        val platform = testPlatformDbSupport()
        val app = openApp(platform)
        val localDbManager = LocalDbManager(platform)
        localDbManager.deleteAll()
        val dictionary = localDbManager.openLocalDictionary()
        val translation = if (includeTranslation) localDbManager.openLocalTranslation() else null
        val settings = SettingsRepository(app.database)
        settings.insert(
            Setting(
                Setting.Name.LANGUAGE,
                if (includeTranslation) JsonPrimitive("ru") else JsonArray(emptyList()),
            )
        )
        val dataDbManager = DataDbManager(platform, settings, testRemoteDataProvider())
        val favorites = FavoritesRepository(app.database)
        val dictionaryRepository = DictionaryRepository(
            dataDbManager = dataDbManager,
            localDbManager = localDbManager,
            favoritesRepository = favorites,
            settingsRepository = settings,
        )
        val port = TestContext.getCiEnv("TEST_SERVER_PORT") ?: "9090"
        val host = TestContext.testServerHost()
        val dictionaryClient = DictionaryClient(
            platform = platform,
            dictionaryRepository = dictionaryRepository,
            localDbManager = localDbManager,
            dataDbManager = dataDbManager,
            baseUrl = "http://$host:$port",
        )
        val wordFetchManager = WordFetchManager(dictionaryClient)
        val clock = MutableClock(start)
        try {
            val scheduler = FsrsScheduler(
                config.requestRetention,
                config.weights,
                config.maximumInterval,
                enableFuzz = config.enableFuzz,
            )
            val studyFormats = StudyFormatsRepository(
                settingsRepository = settings,
                translationTargets = dictionaryRepository::defaultTranslationTargets,
            )
            val intake = IntakeService(
                learning = app.database.favoritesQueries,
                dictionary = dictionaryRepository,
                config = config,
                clock = clock,
                studyFormats = studyFormats::get,
            )
            val session = SessionService(
                learning = app.database.favoritesQueries,
                wordFetchManager = wordFetchManager,
                scheduler = scheduler,
                examplePicker = ExamplePicker(app.database.favoritesQueries),
                config = config,
                clock = clock,
                translationTargets = dictionaryRepository::defaultTranslationTargets,
                studyFormats = studyFormats::get,
            )
            val stats = StatsService(
                learning = app.database.favoritesQueries,
                clock = clock,
            )
            block(Env(app.database, dictionary, translation, intake, session, stats, favorites, settings, studyFormats, dictionaryRepository, clock))
        } finally {
            dataDbManager.closeAllReadOnlyDatabases()
            localDbManager.deleteAll()
            app.close()
        }
    }

    private fun Env.seedSense(
        lemma: String,
        includeExamples: Boolean = true,
        definition: String = "to learn something",
    ): SenseFixture {
        val lemmaId = Uuid.random()
        val lemmaPosId = Uuid.random()
        val senseId = Uuid.random()
        val q = dictionary.dictionaryQueries
        q.insertLemma(lemmaId, "en", lemma, lemma, 6.2, false)
        q.insertLemmaPos(lemmaPosId, lemmaId, DictionaryPos.VERB)
        q.insertForm(Uuid.random(), lemmaPosId, lemma, lemma, FormSource.NATIVE)
        q.insertSense(
            sense_id = senseId,
            lemma_pos_id = lemmaPosId,
            sense_definition = definition,
            learner_level = LearnerLevel.A1,
            frequency = SenseFrequency.HIGH,
            semantic_group_id = "sg",
            name_type = NameType.NO,
        )
        if (includeExamples) {
            q.insertSenseExample(senseId, 1, "I <w>$lemma</w> every day.")
            q.insertSenseExample(senseId, 2, "They <w>$lemma</w> quickly.")
        }
        return SenseFixture(lemmaId, lemmaPosId, senseId, lemma)
    }

    private fun Env.seedAdditionalSense(
        existing: SenseFixture,
        includeExamples: Boolean = true,
    ): SenseFixture {
        val senseId = Uuid.random()
        val q = dictionary.dictionaryQueries
        q.insertSense(
            sense_id = senseId,
            lemma_pos_id = existing.lemmaPosId,
            sense_definition = "to learn something",
            learner_level = LearnerLevel.A1,
            frequency = SenseFrequency.HIGH,
            semantic_group_id = "sg",
            name_type = NameType.NO,
        )
        if (includeExamples) {
            q.insertSenseExample(senseId, 1, "I <w>${existing.lemma}</w> every day.")
            q.insertSenseExample(senseId, 2, "They <w>${existing.lemma}</w> quickly.")
        }
        return SenseFixture(existing.lemmaId, existing.lemmaPosId, senseId, existing.lemma)
    }

    private fun Env.seedTranslation(
        senseId: Uuid,
        lemmaPosId: Uuid,
        includeExampleTranslation: Boolean = true,
    ) {
        val q = translation!!.translationQueries
        q.insertSenseTargetDefinition(senseId, "en", "ru", "to gain knowledge")
        q.insertSenseTranslation(
            sense_id = senseId,
            from_lang_code = "en",
            target_lang_code = "ru",
            idx = 0,
            target_lang_word = "учиться",
            target_lang_word_normalized = "учиться",
            target_lang_sense_clarification = null,
            lemma_id = Uuid.random(),
            lemma_pos_id = lemmaPosId,
        )
        if (includeExampleTranslation) {
            q.insertExampleTranslation(senseId, "en", "ru", 1, "Я <w>учусь</w> каждый день.")
        }
    }

    private fun Env.insertTask(
        fixture: SenseFixture,
        family: CardFamily,
        lemmaId: Uuid = fixture.lemmaId,
        cardId: Uuid = Uuid.random(),
        state: CardState = CardState.LEARNING,
        stability: Double = 1.0,
        difficulty: Double = 1.0,
        due: Long = (start - 1.milliseconds).toEpochMilliseconds(),
        availableAfter: Long? = null,
        lastReview: Long? = null,
        reps: Long = 0,
        createdAt: Long = start.toEpochMilliseconds(),
    ): com.slovy.slovymovyapp.db.Card {
        app.favoritesQueries.insertCard(
            id = cardId,
            sense_id = fixture.senseId,
            lemma_id = lemmaId,
            lang_code = "en",
            family = family,
            state = state,
            stability = stability,
            difficulty = difficulty,
            due = due,
            last_review = lastReview,
            reps = reps,
            lapses = 0,
            created_at = createdAt,
            available_after = availableAfter,
            answer_key = fixture.lemma.lowercase(),
            suspended = false,
        )
        return app.favoritesQueries.selectCardById(cardId).executeAsOne()
    }

    private fun Env.insertReviewLog(
        cardId: Uuid,
        variantKind: CardKind,
        variantTargetLang: String? = null,
        rating: Rating = Rating.GOOD,
    ) {
        app.favoritesQueries.insertReviewLog(
            id = Uuid.random(),
            card_id = cardId,
            reviewed_at = (start - 1.milliseconds).toEpochMilliseconds(),
            rating = rating,
            variant_kind = variantKind,
            variant_target_lang = variantTargetLang,
            example_id = null,
            state_before = CardState.REVIEW,
            stability_before = 1.0,
            difficulty_before = 1.0,
            elapsed_days = 0,
            scheduled_days = 0,
            stability_after = 1.0,
            difficulty_after = 1.0,
            duration_ms = 1.seconds.inWholeMilliseconds,
        )
    }

    private suspend fun Env.addFavorite(fixture: SenseFixture, createdAt: Long? = null) {
        if (createdAt == null) {
            favorites.add(fixture.senseId.toString(), Language.ENGLISH, fixture.lemma)
        } else {
            favorites.add(fixture.senseId.toString(), Language.ENGLISH, fixture.lemma, createdAt)
        }
    }

    private fun openApp(platform: PlatformDbSupport): DbHandle<AppDatabase> {
        val driver = platform.createAppDataDriver(platform.getDatabasePath("${Uuid.random()}-app.db"))
        return DbHandle(driver, DatabaseProvider.createAppDatabase(driver))
    }

    private suspend fun Env.nextLoadedCard(langCode: String) =
        session.nextCard(langCode, start, emptySet())
            .first { it == null || it.loadState() != SessionCardLoadState.LOADING }
            .let { card ->
                assertNotNull(
                    card,
                    "Expected a session card; cards=${
                        app.favoritesQueries.countCardsByLang(langCode).executeAsOne()
                    } " +
                            "new=${
                                app.favoritesQueries.selectNewCards(
                                    lang_code = langCode,
                                    new_state = CardState.NEW,
                                    now = clock.now().toEpochMilliseconds(),
                                    allowed_families = CardFamily.entries,
                                    limit = 10,
                                )
                                    .executeAsList().size
                            } " +
                            "due=${
                                app.favoritesQueries.selectDueCards(
                                    lang_code = langCode,
                                    now = clock.now().toEpochMilliseconds(),
                                    new_state = CardState.NEW,
                                    allowed_families = CardFamily.entries,
                                    limit = 10,
                                )
                                    .executeAsList().size
                            }",
                )
            }
            .also {
                assertEquals(
                    SessionCardLoadState.READY,
                    it.loadState(),
                    "Expected ready card, got ${it.loadError()?.reason}",
                )
            }

    private fun SessionCard.loadedSense() =
        wordResult.card?.entries
            ?.flatMap { it.senses }
            ?.firstOrNull { it.senseId == senseId }

    private fun assertClose(expected: Double, actual: Double) {
        assertTrue(abs(expected - actual) < 0.0001, "expected=$expected actual=$actual")
    }

    private fun stabilityDelay(
        stability: Double,
        ratio: Double,
        floor: Duration,
        cap: Duration,
    ): Duration =
        (stability.toDuration(DurationUnit.DAYS) * ratio).coerceIn(floor, cap)

}

private data class SenseFixture(
    val lemmaId: Uuid,
    val lemmaPosId: Uuid,
    val senseId: Uuid,
    val lemma: String,
)

private data class Env(
    val app: AppDatabase,
    val dictionary: DictionaryDatabase,
    val translation: TranslationDatabase?,
    val intake: IntakeService,
    val session: SessionService,
    val stats: StatsService,
    val favorites: FavoritesRepository,
    val settings: SettingsRepository,
    val studyFormats: StudyFormatsRepository,
    val dictionaryRepository: DictionaryRepository,
    val clock: MutableClock,
)

private class DbHandle<T>(
    private val driver: SqlDriver,
    val database: T,
) {
    fun close() {
        driver.close()
    }
}

@OptIn(ExperimentalTime::class)
private class MutableClock(private var current: Instant) : Clock {
    override fun now(): Instant = current

    fun advance(duration: Duration) {
        current += duration
    }
}
