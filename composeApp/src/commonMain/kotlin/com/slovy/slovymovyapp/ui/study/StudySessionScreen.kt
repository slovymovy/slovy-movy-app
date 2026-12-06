package com.slovy.slovymovyapp.ui.study

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.Icons
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.slovy.slovymovyapp.ui.SpeakerVector
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.text.toUpperCase
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.slovy.slovymovyapp.data.learning.spelling.SpellingChecker
import com.slovy.slovymovyapp.data.util.HtmlTagParser
import com.slovy.slovymovyapp.i18n.UiText
import com.slovy.slovymovyapp.speech.AudioControl
import com.slovy.slovymovyapp.speech.RowAudioPhase
import com.slovy.slovymovyapp.i18n.resolve
import com.slovy.slovymovyapp.ui.SpeakerOffVector
import com.slovy.slovymovyapp.ui.ThemePreviewProvider
import com.slovy.slovymovyapp.ui.rememberReduceMotion
import com.slovy.slovymovyapp.ui.ThemedPreview
import com.slovy.slovymovyapp.ui.components.ExampleSpeakerGlyphSize
import com.slovy.slovymovyapp.ui.components.LemmaSpeakerGlyphSize
import com.slovy.slovymovyapp.ui.components.SpinningProgressIndicator
import com.slovy.slovymovyapp.ui.components.appendSpeakerPlaceholder
import com.slovy.slovymovyapp.ui.components.speakerInlineContent
import com.slovy.slovymovyapp.ui.components.appendWithCenteredBullets
import com.slovy.slovymovyapp.ui.components.centeredBulletInlineContent
import com.slovy.slovymovyapp.ui.theme.AppSpacing
import com.slovy.slovymovyapp.ui.theme.LocalIsDarkTheme
import com.slovy.slovymovyapp.ui.theme.serifFontFamily
import com.slovy.slovymovyapp.ui.theme.uiItalic
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import slovymovyapp.composeapp.generated.resources.Res
import slovymovyapp.composeapp.generated.resources.guess_by_context
import slovymovyapp.composeapp.generated.resources.study_action_close
import slovymovyapp.composeapp.generated.resources.study_action_retry
import slovymovyapp.composeapp.generated.resources.study_actions_autoplay
import slovymovyapp.composeapp.generated.resources.study_actions_autoplay_description
import slovymovyapp.composeapp.generated.resources.study_actions_autoplay_on
import slovymovyapp.composeapp.generated.resources.study_autoplay_saved_off
import slovymovyapp.composeapp.generated.resources.study_autoplay_saved_on
import slovymovyapp.composeapp.generated.resources.study_actions_explainer
import slovymovyapp.composeapp.generated.resources.study_actions_explainer_description
import slovymovyapp.composeapp.generated.resources.study_actions_menu
import slovymovyapp.composeapp.generated.resources.study_actions_remove
import slovymovyapp.composeapp.generated.resources.study_actions_suspend
import slovymovyapp.composeapp.generated.resources.study_actions_suspend_description
import slovymovyapp.composeapp.generated.resources.study_remove_cancel
import slovymovyapp.composeapp.generated.resources.study_remove_confirm
import slovymovyapp.composeapp.generated.resources.study_remove_message
import slovymovyapp.composeapp.generated.resources.study_remove_removed_message
import slovymovyapp.composeapp.generated.resources.study_remove_title
import slovymovyapp.composeapp.generated.resources.study_remove_undo
import slovymovyapp.composeapp.generated.resources.study_empty_description
import slovymovyapp.composeapp.generated.resources.study_empty_title
import slovymovyapp.composeapp.generated.resources.study_error_title
import slovymovyapp.composeapp.generated.resources.study_chip_fill_in
import slovymovyapp.composeapp.generated.resources.study_chip_listen
import slovymovyapp.composeapp.generated.resources.study_chip_type
import slovymovyapp.composeapp.generated.resources.study_typed_check
import slovymovyapp.composeapp.generated.resources.study_typed_correct_spelling
import slovymovyapp.composeapp.generated.resources.study_typed_expected
import slovymovyapp.composeapp.generated.resources.study_typed_synonym
import slovymovyapp.composeapp.generated.resources.study_typed_hint_description
import slovymovyapp.composeapp.generated.resources.study_typed_hint_more
import slovymovyapp.composeapp.generated.resources.study_typed_placeholder
import slovymovyapp.composeapp.generated.resources.study_typed_show_answer
import slovymovyapp.composeapp.generated.resources.study_typed_you_typed
import slovymovyapp.composeapp.generated.resources.study_cant_listen_now
import slovymovyapp.composeapp.generated.resources.study_listening_postponed_message
import slovymovyapp.composeapp.generated.resources.study_loading
import slovymovyapp.composeapp.generated.resources.study_multi_sense_front_hint
import slovymovyapp.composeapp.generated.resources.study_play_example_audio
import slovymovyapp.composeapp.generated.resources.study_play_prompt_audio
import slovymovyapp.composeapp.generated.resources.study_play_word_audio
import slovymovyapp.composeapp.generated.resources.study_hint_starts_with
import slovymovyapp.composeapp.generated.resources.study_hint_more
import slovymovyapp.composeapp.generated.resources.study_hint_show
import slovymovyapp.composeapp.generated.resources.study_hint_label_sentence
import slovymovyapp.composeapp.generated.resources.study_hint_label_starts_with
import slovymovyapp.composeapp.generated.resources.study_hint_label_translation
import slovymovyapp.composeapp.generated.resources.study_hint_more_description
import slovymovyapp.composeapp.generated.resources.study_hint_show_description
import slovymovyapp.composeapp.generated.resources.study_swipe_other_meanings_hint
import slovymovyapp.composeapp.generated.resources.study_stop_audio
import slovymovyapp.composeapp.generated.resources.study_swipe_back_to_rate
import slovymovyapp.composeapp.generated.resources.study_prompt_translate_to
import slovymovyapp.composeapp.generated.resources.study_progress_count
import slovymovyapp.composeapp.generated.resources.study_suspend_message
import slovymovyapp.composeapp.generated.resources.study_suspend_undo
import slovymovyapp.composeapp.generated.resources.study_rating_again
import slovymovyapp.composeapp.generated.resources.study_rating_easy
import slovymovyapp.composeapp.generated.resources.study_rating_good
import slovymovyapp.composeapp.generated.resources.study_rating_hard
import slovymovyapp.composeapp.generated.resources.study_rating_prompt
import slovymovyapp.composeapp.generated.resources.study_tap_to_check
import slovymovyapp.composeapp.generated.resources.study_tap_to_flip
import slovymovyapp.composeapp.generated.resources.word_details_synonyms

private val MultiSenseFrontHintTopSpacing = 12.dp
private val ListeningFrontStackGap = 24.dp

// The prompt of a card front sits on the bottom edge of a band this tall, as a share of the card,
// so it stays put while hints open below it.
private const val PromptBandFraction = 0.45f
private const val ListeningPromptBandFraction = 0.53f
private val PromptBandToHints = 30.dp
private val ListeningPromptBandToHints = 22.dp
private val ListeningDiscSize = 132.dp
private val ListeningDiscSizeWithHints = 100.dp
private val HintColumnMaxWidth = 300.dp
private val HintGap = 20.dp
private val HintLabelGap = 8.dp
private val HintButtonHeight = 40.dp
private val HintBlankWidth = 64.dp
private val HintSentenceFontSize = 18.sp
private val HintSentenceLineHeight = 27.sp
private val HintSlotWidth = 14.dp
private val HintSlotGap = 5.dp
private const val HintBlankInlineId = "hintBlank"
private val TypedFieldHeight = 56.dp
private val TypedCheckButtonHeight = 52.dp
private val TypedShowAnswerHeight = 48.dp
private val TypedFieldToCheckGap = 20.dp
private val TypedCheckToShowAnswerGap = 10.dp
private val TypedComparisonGap = 18.dp
private val TypedLengthSlotWidth = 11.dp
private val TypedLengthSlotHeight = 2.dp
private val TypedLengthSlotGap = 6.dp
private val TypedMissUnderlineHeight = 3.dp
private const val TypedPromptMaxLines = 3
private val TypedFieldMinFontSize = 14.sp
private val TypedResultLineMinFontSize = 16.sp
private val TypedHeadlineMinFontSize = 14.sp
private val TypedHeadlineFallbackLineHeight = 1.25.em
private const val TypedFitMaxAttempts = 4
private const val TypedFitSafetyFactor = 0.995f
private val TypedLengthSlotMinWidth = 3.dp
private val TypedCheckMinSize = 18.dp
private val TypedCheckMaxSize = 30.dp

@Composable
fun StudySessionScreen(
    viewModel: StudySessionViewModel,
    onOpenStudyFormats: () -> Unit,
    onCancel: () -> Unit,
    onEnd: () -> Unit,
) {
    LifecycleResumeEffect(viewModel) {
        viewModel.loadVoices()
        // Leaving the screen must silence it: a card's word or an example sentence outliving the
        // session, with no visible stop control, reads as a bug.
        onPauseOrDispose { viewModel.stopAudio() }
    }

    // The close action goes through the ViewModel, which may answer it with the reward screen
    // instead of an immediate exit; this leaves once it decides the session really is over.
    LaunchedEffect(viewModel.exitRequested) {
        if (viewModel.exitRequested) onCancel()
    }

    StudySessionScreenContent(
        state = viewModel.state,
        completeScrollState = viewModel.completeScrollState,
        snackbarHostState = viewModel.snackbarHostState,
        onCancel = viewModel::requestExit,
        onEnd = onEnd,
        onReveal = viewModel::reveal,
        onRevealNextHint = viewModel::revealNextHint,
        onTypedInputChange = viewModel::updateTypedInput,
        onRevealTypedHint = viewModel::revealTypedHint,
        onCheckTypedAnswer = viewModel::checkTypedAnswer,
        onShowTypedAnswer = viewModel::showTypedAnswer,
        onRate = viewModel::rate,
        onToggleAudio = viewModel::toggleAudio,
        onPostponeListeningCards = viewModel::postponeListeningCards,
        onRetry = viewModel::retry,
        onViewedSenseChange = viewModel::setViewedSense,
        onOpenOverflowMenu = viewModel::openOverflowMenu,
        onDismissOverflowMenu = viewModel::dismissOverflowMenu,
        onToggleAutoplay = viewModel::toggleAutoplay,
        onSuspendWord = viewModel::suspendCurrentWord,
        onRequestRemoveFromLibrary = viewModel::requestRemoveFromLibrary,
        onDismissRemoveConfirmation = viewModel::dismissRemoveConfirmation,
        onConfirmRemoveFromLibrary = viewModel::confirmRemoveFromLibrary,
        onOpenStudyFormats = { viewModel.openStudyFormats(onOpenStudyFormats) },
    )
}

@Composable
fun StudySessionScreenContent(
    state: StudySessionUiState,
    completeScrollState: ScrollState = ScrollState(0),
    snackbarHostState: SnackbarHostState = SnackbarHostState(),
    onCancel: () -> Unit,
    onEnd: () -> Unit,
    onReveal: () -> Unit = {},
    onRevealNextHint: () -> Unit = {},
    onTypedInputChange: (TextFieldValue) -> Unit = {},
    onRevealTypedHint: () -> Unit = {},
    onCheckTypedAnswer: () -> Unit = {},
    onShowTypedAnswer: () -> Unit = {},
    onRate: (StudyRating) -> Unit = {},
    onToggleAudio: (key: String, text: String) -> Unit = { _, _ -> },
    onPostponeListeningCards: (String) -> Unit = {},
    onRetry: () -> Unit = {},
    onViewedSenseChange: (String) -> Unit = {},
    onOpenOverflowMenu: () -> Unit = {},
    onDismissOverflowMenu: () -> Unit = {},
    onToggleAutoplay: (String, String) -> Unit = { _, _ -> },
    onSuspendWord: (String, String) -> Unit = { _, _ -> },
    onRequestRemoveFromLibrary: () -> Unit = {},
    onDismissRemoveConfirmation: () -> Unit = {},
    onConfirmRemoveFromLibrary: (String, String) -> Unit = { _, _ -> },
    onOpenStudyFormats: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    when (state) {
        is StudySessionUiState.Loading -> {
            val progress = state.progress
            if (progress == null) {
                StudySessionMessageScaffold(
                    modifier = modifier,
                    onClose = onCancel,
                    snackbarHostState = snackbarHostState,
                ) {
                    StudyLoadingIndicator()
                }
            } else {
                StudySessionLoadingContent(
                    progress = progress,
                    onClose = onCancel,
                    snackbarHostState = snackbarHostState,
                    modifier = modifier,
                )
            }
        }

        StudySessionUiState.Empty -> StudySessionMessageScaffold(
            modifier = modifier,
            onClose = onCancel,
            snackbarHostState = snackbarHostState,
        ) {
            Text(
                text = stringResource(Res.string.study_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(AppSpacing.sm))
            Text(
                text = stringResource(Res.string.study_empty_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        is StudySessionUiState.Error -> StudySessionMessageScaffold(
            modifier = modifier,
            onClose = onCancel,
            snackbarHostState = snackbarHostState,
        ) {
            Text(
                text = stringResource(Res.string.study_error_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(AppSpacing.sm))
            Text(
                text = state.message.resolve(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (state.canRetry) {
                Spacer(Modifier.height(AppSpacing.xl))
                OutlinedButton(onClick = onRetry) {
                    Text(stringResource(Res.string.study_action_retry))
                }
            }
        }

        is StudySessionUiState.Active -> StudySessionActiveContent(
            state = state,
            onClose = onCancel,
            onReveal = onReveal,
            onRevealNextHint = onRevealNextHint,
            onTypedInputChange = onTypedInputChange,
            onRevealTypedHint = onRevealTypedHint,
            onCheckTypedAnswer = onCheckTypedAnswer,
            onShowTypedAnswer = onShowTypedAnswer,
            onRate = onRate,
            onToggleAudio = onToggleAudio,
            onPostponeListeningCards = onPostponeListeningCards,
            onViewedSenseChange = onViewedSenseChange,
            onOpenOverflowMenu = onOpenOverflowMenu,
            onDismissOverflowMenu = onDismissOverflowMenu,
            onToggleAutoplay = onToggleAutoplay,
            onSuspendWord = onSuspendWord,
            onRequestRemoveFromLibrary = onRequestRemoveFromLibrary,
            onDismissRemoveConfirmation = onDismissRemoveConfirmation,
            onConfirmRemoveFromLibrary = onConfirmRemoveFromLibrary,
            onOpenStudyFormats = onOpenStudyFormats,
            snackbarHostState = snackbarHostState,
            modifier = modifier,
        )

        is StudySessionUiState.Complete -> StudySessionCompleteContent(
            reward = state.reward,
            scrollState = completeScrollState,
            onClose = onEnd,
            snackbarHostState = snackbarHostState,
            modifier = modifier,
        )
    }
}

@Composable
private fun StudySessionLoadingContent(
    progress: StudySessionProgressUiState,
    onClose: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { StudySessionSnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
        ) {
            StudySessionTopBar(
                progress = progress,
                onClose = onClose,
                isAutoplayEnabled = false,
                onOpenActions = null,
            )
            Spacer(Modifier.height(AppSpacing.md))
            StudyProgressBar(progress = progress)
            Spacer(Modifier.height(AppSpacing.md))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .shadow(
                        elevation = 8.dp,
                        shape = MaterialTheme.shapes.extraLarge,
                        clip = false,
                        ambientColor = StudySessionCardShadowColor.copy(alpha = 0.04f),
                        spotColor = StudySessionCardShadowColor.copy(alpha = 0.06f),
                    ),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)),
                tonalElevation = 0.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(AppSpacing.xl),
                    contentAlignment = Alignment.Center,
                ) {
                    StudyLoadingIndicator()
                }
            }
            Spacer(Modifier.height(AppSpacing.lg))
        }
    }
}

@Composable
private fun StudyLoadingIndicator() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SpinningProgressIndicator(modifier = Modifier.size(32.dp))
        Spacer(Modifier.height(AppSpacing.lg))
        Text(
            text = stringResource(Res.string.study_loading),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StudySessionMessageScaffold(
    onClose: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { StudySessionSnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
        ) {
            StudySessionTopBar(
                progress = null,
                onClose = onClose,
                isAutoplayEnabled = false,
                onOpenActions = null,
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AppSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                content = content,
            )
        }
    }
}

@Composable
private fun StudySessionActiveContent(
    state: StudySessionUiState.Active,
    onClose: () -> Unit,
    onReveal: () -> Unit,
    onRevealNextHint: () -> Unit,
    onTypedInputChange: (TextFieldValue) -> Unit,
    onRevealTypedHint: () -> Unit,
    onCheckTypedAnswer: () -> Unit,
    onShowTypedAnswer: () -> Unit,
    onRate: (StudyRating) -> Unit,
    onToggleAudio: (key: String, text: String) -> Unit,
    onPostponeListeningCards: (String) -> Unit,
    onViewedSenseChange: (String) -> Unit,
    onOpenOverflowMenu: () -> Unit,
    onDismissOverflowMenu: () -> Unit,
    onToggleAutoplay: (String, String) -> Unit,
    onSuspendWord: (String, String) -> Unit,
    onRequestRemoveFromLibrary: () -> Unit,
    onDismissRemoveConfirmation: () -> Unit,
    onConfirmRemoveFromLibrary: (String, String) -> Unit,
    onOpenStudyFormats: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val originalSenseId = state.card.activeSenseId
    val viewedSenseId = state.viewedSenseId ?: originalSenseId
    val isOnOriginalSense = !state.card.hasMultiSense ||
        viewedSenseId == originalSenseId
    val suspendedMessage = stringResource(
        Res.string.study_suspend_message,
        state.card.studyWord(),
    )
    val suspendedUndoLabel = stringResource(Res.string.study_suspend_undo)
    val listeningPostponedMessage = stringResource(Res.string.study_listening_postponed_message)
    val autoplaySavedOnMessage = stringResource(Res.string.study_autoplay_saved_on)
    val autoplaySavedOffMessage = stringResource(Res.string.study_autoplay_saved_off)

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { StudySessionSnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            // The typed card raises the keyboard; the column shrinks above it instead of being
            // covered. consumeWindowInsets keeps the navigation bar, already in innerPadding, from
            // being added a second time by imePadding.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
            ) {
                StudySessionTopBar(
                    progress = state.progress,
                    onClose = onClose,
                    isAutoplayEnabled = state.isAutoplayEnabled,
                    onOpenActions = onOpenOverflowMenu,
                )
                Spacer(Modifier.height(AppSpacing.md))
                StudyProgressBar(progress = state.progress)
                Spacer(Modifier.height(AppSpacing.md))
                StudyCardSurface(
                    card = state.card,
                    side = state.side,
                    // Derived from the state rather than passed in: the keys live on it, so a
                    // caller cannot supply a state whose speakers all render idle.
                    audioPhaseFor = { key -> state.audioPhase(key) },
                    onToggleAudio = onToggleAudio,
                    onPostponeListeningCards = { onPostponeListeningCards(listeningPostponedMessage) },
                    onReveal = onReveal,
                    onRevealNextHint = onRevealNextHint,
                    onTypedInputChange = onTypedInputChange,
                    onRevealTypedHint = onRevealTypedHint,
                    onCheckTypedAnswer = onCheckTypedAnswer,
                    onShowTypedAnswer = onShowTypedAnswer,
                    viewedSenseId = viewedSenseId,
                    onViewedSenseChange = onViewedSenseChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
                // The rating slot stays reserved so the card keeps its height when it flips. The
                // typed front is the exception: its controls sit above the keyboard, where that
                // empty slot would cost the prompt its room.
                val reserveRatingSlot = !(state.card is StudyCardUiState.Typed && state.side == StudyCardSide.FRONT)
                if (reserveRatingSlot) {
                    Spacer(Modifier.height(AppSpacing.md))
                    Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                        if (state.side == StudyCardSide.BACK) {
                            if (isOnOriginalSense) {
                                StudyRatingRow(
                                    ratings = state.ratingOptions,
                                    enabled = !state.isSubmittingReview,
                                    onRate = onRate,
                                    modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                                )
                            } else {
                                Text(
                                    text = stringResource(Res.string.study_swipe_back_to_rate),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontStyle = MaterialTheme.uiItalic,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (state.isOverflowMenuOpen) {
            StudySessionOverflowSheet(
                autoplayEnabled = state.isAutoplayEnabled,
                onOpenStudyFormats = onOpenStudyFormats,
                onToggleAutoplay = { onToggleAutoplay(autoplaySavedOnMessage, autoplaySavedOffMessage) },
                onSuspendWord = { onSuspendWord(suspendedMessage, suspendedUndoLabel) },
                onRequestRemoveFromLibrary = onRequestRemoveFromLibrary,
                onDismiss = onDismissOverflowMenu,
            )
        }
        state.removeConfirmation?.let { confirmation ->
            StudyRemoveConfirmationDialog(
                confirmation = confirmation,
                onDismiss = onDismissRemoveConfirmation,
                onConfirm = onConfirmRemoveFromLibrary,
            )
        }
    }
}

private fun StudyCardUiState.studyWord(): String =
    when (this) {
        is StudyCardUiState.Recognition -> promptWord
        is StudyCardUiState.Production -> back.headline
        is StudyCardUiState.Cloze -> back.headline
        is StudyCardUiState.Listening -> back.headline
        is StudyCardUiState.Typed -> lemma
    }

@Composable
internal fun StudySessionSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
            .fillMaxWidth()
            .padding(AppSpacing.md),
    ) { data ->
        StudySessionSnackbar(data = data)
    }
}

@Composable
private fun StudySessionSnackbar(
    data: SnackbarData,
    modifier: Modifier = Modifier,
) {
    val isDarkTheme = LocalIsDarkTheme.current
    val snackbarBackground = if (isDarkTheme) Color(0xFFF2EEE6) else Color(0xFF1F1A14)
    val snackbarContent = if (isDarkTheme) Color(0xFF2D2620) else Color(0xFFF2EBE0)
    val snackbarAction = if (isDarkTheme) Color(0xFFB87333) else Color(0xFFE8B57A)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = MaterialTheme.shapes.medium,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.18f),
                spotColor = Color.Black.copy(alpha = 0.28f),
            ),
        shape = MaterialTheme.shapes.medium,
        color = snackbarBackground,
        contentColor = snackbarContent,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = data.visuals.message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = snackbarContent,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            data.visuals.actionLabel?.let { actionLabel ->
                TextButton(
                    onClick = data::performAction,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = AppSpacing.xs, vertical = 0.dp),
                ) {
                    Text(
                        text = actionLabel.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = snackbarAction,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
internal fun StudySessionTopBar(
    progress: StudySessionProgressUiState?,
    onClose: () -> Unit,
    isAutoplayEnabled: Boolean,
    onOpenActions: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(Res.string.study_action_close),
            )
        }
        if (progress != null) {
            StudySessionProgressLabel(
                progress = progress,
                isAutoplayEnabled = isAutoplayEnabled,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (onOpenActions != null) {
            IconButton(onClick = onOpenActions) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(Res.string.study_actions_menu),
                )
            }
        } else {
            Spacer(Modifier.size(48.dp))
        }
    }
}

@Composable
private fun StudySessionProgressLabel(
    progress: StudySessionProgressUiState,
    isAutoplayEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isAutoplayEnabled) {
            Icon(
                imageVector = SpeakerVector,
                contentDescription = stringResource(Res.string.study_actions_autoplay_on),
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(AppSpacing.xsPlus))
        }
        Text(
            text = stringResource(
                Res.string.study_progress_count,
                progress.safeCurrent,
                progress.safeTotal,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudySessionOverflowSheet(
    autoplayEnabled: Boolean,
    onOpenStudyFormats: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onSuspendWord: () -> Unit,
    onRequestRemoveFromLibrary: () -> Unit,
    onDismiss: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { focusManager.clearFocus() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        scrimColor = Color.Black.copy(alpha = 0.4f),
    ) {
        StudyOverflowMenuItem(
            icon = {
                Icon(
                    imageVector = SpeakerVector,
                    contentDescription = null,
                )
            },
            label = stringResource(Res.string.study_actions_autoplay),
            supporting = stringResource(Res.string.study_actions_autoplay_description),
            trailing = {
                Switch(
                    checked = autoplayEnabled,
                    onCheckedChange = { onToggleAutoplay() },
                    modifier = Modifier.clearAndSetSemantics {},
                )
            },
            role = Role.Switch,
            toggleValue = autoplayEnabled,
            onClick = onToggleAutoplay,
        )
        StudyOverflowMenuItem(
            icon = {
                Icon(
                    imageVector = Icons.Filled.PauseCircle,
                    contentDescription = null,
                )
            },
            label = stringResource(Res.string.study_actions_suspend),
            supporting = stringResource(Res.string.study_actions_suspend_description),
            onClick = onSuspendWord,
        )
        StudyOverflowMenuItem(
            icon = {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = null,
                )
            },
            label = stringResource(Res.string.study_actions_remove),
            destructive = true,
            onClick = onRequestRemoveFromLibrary,
        )
        // Help lives last, under a hairline: the sheet is opened to act on the card, and
        // the actions keep the top; the page is there for whoever scans further.
        HorizontalDivider(
            modifier = Modifier.padding(vertical = AppSpacing.sm),
            thickness = Dp.Hairline,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        StudyOverflowMenuItem(
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    contentDescription = null,
                )
            },
            label = stringResource(Res.string.study_actions_explainer),
            supporting = stringResource(Res.string.study_actions_explainer_description),
            onClick = onOpenStudyFormats,
        )
        Spacer(Modifier.height(AppSpacing.lg))
    }
}

@Composable
private fun StudyRemoveConfirmationDialog(
    confirmation: StudyRemoveConfirmationUiState,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    val removedMessage = stringResource(Res.string.study_remove_removed_message, confirmation.lemma)
    val undoLabel = stringResource(Res.string.study_remove_undo)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.study_remove_title, confirmation.lemma),
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = MaterialTheme.serifFontFamily,
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.study_remove_message, confirmation.lemma),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(removedMessage, undoLabel) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text(stringResource(Res.string.study_remove_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.study_remove_cancel))
            }
        },
    )
}

@Composable
private fun StudyOverflowMenuItem(
    icon: @Composable () -> Unit,
    label: String,
    onClick: () -> Unit,
    supporting: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    destructive: Boolean = false,
    role: Role = Role.Button,
    toggleValue: Boolean? = null,
) {
    val contentColor = if (destructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val supportingColor = if (destructive) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val itemModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .let { base ->
            if (toggleValue != null) {
                base.toggleable(
                    value = toggleValue,
                    role = role,
                    onValueChange = { onClick() },
                )
            } else {
                base.clickable(role = role, onClick = onClick)
            }
        }
        .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.sm)

    Row(
        modifier = itemModifier,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = AppSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProviderForIconTint(contentColor) {
                    icon()
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xxs),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                )
                supporting?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = supportingColor,
                    )
                }
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun CompositionLocalProviderForIconTint(
    tint: Color,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides tint, content = content)
}

@Composable
private fun StudyProgressBar(
    progress: StudySessionProgressUiState,
    modifier: Modifier = Modifier,
) {
    val total = progress.safeTotal.coerceAtLeast(1)
    val target = (progress.safeCurrent.toFloat() / total).coerceIn(0f, 1f)
    val fraction by animateFloatAsState(targetValue = target, label = "studyProgress")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

@Composable
private fun StudyCardSurface(
    card: StudyCardUiState,
    side: StudyCardSide,
    audioPhaseFor: (key: String) -> RowAudioPhase,
    onToggleAudio: (key: String, text: String) -> Unit,
    onPostponeListeningCards: () -> Unit,
    onReveal: () -> Unit,
    onRevealNextHint: () -> Unit,
    onTypedInputChange: (TextFieldValue) -> Unit,
    onRevealTypedHint: () -> Unit,
    onCheckTypedAnswer: () -> Unit,
    onShowTypedAnswer: () -> Unit,
    viewedSenseId: String?,
    onViewedSenseChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val typedResult = (card as? StudyCardUiState.Typed)?.result
    val flipLabel = stringResource(
        if (card is StudyCardUiState.Recognition) Res.string.study_tap_to_flip else Res.string.study_tap_to_check,
    )
    Surface(
        modifier = modifier.shadow(
            elevation = 8.dp,
            shape = MaterialTheme.shapes.extraLarge,
            clip = false,
            ambientColor = StudySessionCardShadowColor.copy(alpha = 0.04f),
            spotColor = StudySessionCardShadowColor.copy(alpha = 0.06f),
        ),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)),
        tonalElevation = 0.dp,
    ) {
        if (side == StudyCardSide.FRONT && card is StudyCardUiState.Typed) {
            // Fixed layout, no scroll and no tap-to-check footer: the field, Check and Show answer
            // are pinned to the bottom edge, right above the keyboard.
            TypedFront(
                card = card,
                onInputChange = onTypedInputChange,
                onRevealHint = onRevealTypedHint,
                onCheck = onCheckTypedAnswer,
                onShowAnswer = onShowTypedAnswer,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = AppSpacing.xl, top = AppSpacing.xl, end = AppSpacing.xl, bottom = AppSpacing.sm),
            )
        } else if (side == StudyCardSide.FRONT) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val cardHeight = maxHeight
                val frontScroll = rememberScrollState()
                // A hint revealed below the fold would otherwise look like nothing happened.
                val revealedHints = card.hints.revealedCount
                LaunchedEffect(card.id, revealedHints) {
                    if (revealedHints > 0) {
                        // maxValue is only known once the new hint has been laid out.
                        withFrameNanos { }
                        frontScroll.animateScrollTo(frontScroll.maxValue)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(frontScroll)
                        .padding(
                            start = AppSpacing.xl,
                            top = AppSpacing.xl,
                            end = AppSpacing.xl,
                            bottom = AppSpacing.xl + 88.dp,
                        ),
                ) {
                    if (card is StudyCardUiState.Cloze) {
                        StudyChip(label = card.chipLabel)
                        Spacer(Modifier.height(AppSpacing.xl))
                        StudyCardFront(
                            card = card,
                            audioPhaseFor = audioPhaseFor,
                            onToggleAudio = onToggleAudio,
                            onRevealNextHint = onRevealNextHint,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 360.dp),
                        )
                    } else {
                        val isListening = card is StudyCardUiState.Listening
                        val bandFraction = if (isListening) ListeningPromptBandFraction else PromptBandFraction
                        // The chip and the prompt share the band; a prompt too tall for it grows
                        // the band downwards rather than being cut.
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = (cardHeight * bandFraction - AppSpacing.xl).coerceAtLeast(0.dp)),
                        ) {
                            StudyChip(label = card.chipLabel)
                            Spacer(Modifier.height(AppSpacing.xl))
                            Spacer(Modifier.weight(1f))
                            StudyCardFront(
                                card = card,
                                audioPhaseFor = audioPhaseFor,
                                onToggleAudio = onToggleAudio,
                                onRevealNextHint = onRevealNextHint,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        StudyHintLadder(
                            hints = card.hints,
                            audioPhaseFor = audioPhaseFor,
                            onToggleAudio = onToggleAudio,
                            onRevealNext = onRevealNextHint,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = if (isListening) ListeningPromptBandToHints else PromptBandToHints),
                        )
                        if (isListening) {
                            CantListenNowButton(
                                onClick = onPostponeListeningCards,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .padding(top = HintGap - 8.dp),
                            )
                        }
                    }
                }
                // No ripple: it would paint the whole invisible strip; the flip is the feedback.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .align(Alignment.BottomCenter)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = flipLabel,
                        ) { onReveal() },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = flipLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            if (card.hasMultiSense) {
                MultiSenseBack(
                    card = card,
                    typedResult = typedResult,
                    viewedSenseId = viewedSenseId,
                    onViewedSenseChange = onViewedSenseChange,
                    audioPhaseFor = audioPhaseFor,
                    onToggleAudio = onToggleAudio,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(AppSpacing.xl),
                ) {
                    StudyChip(label = card.chipLabel, icon = card.chipIcon)
                    Spacer(Modifier.height(AppSpacing.xl))
                    StudyCardBackContent(
                        back = card.back,
                        senseAudioKey = "back",
                        audioPhaseFor = audioPhaseFor,
                        onToggleAudio = onToggleAudio,
                        typedResult = typedResult,
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiSenseBack(
    card: StudyCardUiState,
    // The typed comparison belongs to the sense that was studied; the other pages are plain backs.
    typedResult: StudyTypedResultUiState?,
    viewedSenseId: String?,
    onViewedSenseChange: (String) -> Unit,
    audioPhaseFor: (key: String) -> RowAudioPhase,
    onToggleAudio: (key: String, text: String) -> Unit,
) {
    val senses = card.senses
    val initialPage = senses
        .indexOfFirst { it.id == viewedSenseId }
        .takeIf { it >= 0 }
        ?: senses.indexOfFirst { it.id == card.activeSenseId }.coerceAtLeast(0)
    key(card.id) {
        val pagerState = rememberPagerState(
            initialPage = initialPage,
            pageCount = { senses.size },
        )
        LaunchedEffect(pagerState, senses) {
            snapshotFlow { pagerState.currentPage }.collect { page ->
                senses.getOrNull(page)?.let { onViewedSenseChange(it.id) }
            }
        }
        val currentSense = senses.getOrNull(pagerState.currentPage) ?: senses.first()
        val otherCount = (senses.size - 1).coerceAtLeast(0)
        val swipeHint = pluralStringResource(
            Res.plurals.study_swipe_other_meanings_hint,
            otherCount,
            otherCount,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AppSpacing.xl),
        ) {
            StudyChip(label = card.chipLabel, icon = card.chipIcon)
            Spacer(Modifier.height(AppSpacing.md))
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    StudyCardBackContent(
                        back = senses[page].back,
                        senseAudioKey = "sense$page",
                        audioPhaseFor = audioPhaseFor,
                        onToggleAudio = onToggleAudio,
                        headlineEmphasized = true,
                        typedResult = typedResult.takeIf { senses[page].id == card.activeSenseId },
                    )
                }
            }
            Spacer(Modifier.height(AppSpacing.md))
            SensePositionIndicator(
                activeSense = currentSense,
                senses = senses,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(AppSpacing.xs))
            Text(
                text = swipeHint,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontStyle = MaterialTheme.uiItalic,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The glyph a card's chip carries before its label; only the typed card has one. */
private val StudyCardUiState.chipIcon: ImageVector?
    get() = if (this is StudyCardUiState.Typed) Icons.Outlined.Keyboard else null

@Composable
private fun StudyChip(
    label: UiText,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.sm, vertical = AppSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            StudyTaggedText(
                text = label.resolve(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun StudyCardFront(
    card: StudyCardUiState,
    audioPhaseFor: (key: String) -> RowAudioPhase,
    onToggleAudio: (key: String, text: String) -> Unit,
    onRevealNextHint: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (card) {
        // The typed front is not a scrolling prompt with a tap-to-check footer; StudyCardSurface
        // lays it out itself and never routes it here.
        is StudyCardUiState.Typed -> Unit

        // These three are the prompt alone: StudyCardSurface anchors it in the prompt band and
        // stacks the hints under it.
        is StudyCardUiState.Recognition -> RecognitionFront(
            card = card,
            audioPhaseFor = audioPhaseFor,
            onToggleAudio = onToggleAudio,
            modifier = modifier,
        )

        is StudyCardUiState.Production -> ProductionFront(card = card, modifier = modifier)

        is StudyCardUiState.Listening -> ListeningFront(
            card = card,
            audioPhaseFor = audioPhaseFor,
            onToggleAudio = onToggleAudio,
            modifier = modifier,
        )

        is StudyCardUiState.Cloze -> ClozeFront(
            card = card,
            audioPhaseFor = audioPhaseFor,
            onToggleAudio = onToggleAudio,
            onRevealNextHint = onRevealNextHint,
            modifier = modifier,
        )
    }
}

@Composable
private fun RecognitionFront(
    card: StudyCardUiState.Recognition,
    audioPhaseFor: (key: String) -> RowAudioPhase,
    onToggleAudio: (key: String, text: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val availableWidth = maxWidth
        val speakerSpace = if (card.promptAudioText != null) 36.dp + AppSpacing.sm else 0.dp
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StudyTaggedText(
                    text = card.promptWord,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = MaterialTheme.serifFontFamily,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 14.sp,
                        maxFontSize = MaterialTheme.typography.displayMedium.fontSize,
                        stepSize = 1.sp,
                    ),
                    modifier = Modifier.widthIn(max = (availableWidth - speakerSpace).coerceAtLeast(0.dp)),
                )
                card.promptAudioText?.let { audioText ->
                    StudySpeakerButton(
                        phase = audioPhaseFor(StudyAudioKeys.WORD),
                        playContentDescription = stringResource(Res.string.study_play_word_audio),
                        stopContentDescription = stringResource(Res.string.study_stop_audio),
                        onToggle = { onToggleAudio(StudyAudioKeys.WORD, audioText) },
                    )
                }
            }
            MultiSenseFrontHint(
                card = card,
                modifier = Modifier.padding(top = MultiSenseFrontHintTopSpacing),
            )
        }
    }
}

@Composable
private fun ProductionFront(
    card: StudyCardUiState.Production,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        StudyEyebrow(text = card.promptLabel.resolve(), textAlign = TextAlign.Center, compact = false)
        Spacer(Modifier.height(AppSpacing.md))
        StudyTaggedText(
            text = card.promptText,
            style = (if (card.isDefinitionPrompt) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall).copy(
                fontFamily = MaterialTheme.serifFontFamily,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ClozeFront(
    card: StudyCardUiState.Cloze,
    audioPhaseFor: (key: String) -> RowAudioPhase,
    onToggleAudio: (key: String, text: String) -> Unit,
    onRevealNextHint: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
        ) {
            StudyEyebrow(text = stringResource(Res.string.guess_by_context), textAlign = TextAlign.Start, compact = false)
            StudyClozeText(
                cloze = card.prompt,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MaterialTheme.serifFontFamily,
                ),
                // The answer is still blanked here; speaking the sentence would give it away.
                audio = null,
                speakerGlyphSize = LemmaSpeakerGlyphSize,
            )
            StudyHintLadder(
                hints = card.hints,
                audioPhaseFor = audioPhaseFor,
                onToggleAudio = onToggleAudio,
                onRevealNext = onRevealNextHint,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun TypedFront(
    card: StudyCardUiState.Typed,
    onInputChange: (TextFieldValue) -> Unit,
    onRevealHint: () -> Unit,
    onCheck: () -> Unit,
    onShowAnswer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        StudyChip(label = card.chipLabel, icon = card.chipIcon)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = AppSpacing.sm)
                .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            // The size must not depend on the height: that follows the keyboard as it slides
            // up, and a prompt sized to it visibly shrinks frame by frame. So the ceiling comes
            // from the text's length, width-based auto-sizing handles long words, and a few lines
            // at those sizes fit above the keyboard on a phone. The box clips the rest.
            val promptTypography = typedPromptTypography(card)
            StudyTaggedText(
                text = card.promptText,
                style = promptTypography.copy(fontFamily = MaterialTheme.serifFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = TypedPromptMaxLines,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 16.sp,
                    maxFontSize = promptTypography.fontSize,
                    stepSize = 1.sp,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(unbounded = true),
            )
        }
        TypedAnswerField(
            card = card,
            onInputChange = onInputChange,
            onRevealHint = onRevealHint,
            onCheck = onCheck,
        )
        Spacer(Modifier.height(TypedFieldToCheckGap))
        Button(
            onClick = onCheck,
            enabled = card.canCheck,
            modifier = Modifier
                .fillMaxWidth()
                .height(TypedCheckButtonHeight),
        ) {
            Text(
                text = stringResource(Res.string.study_typed_check),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(TypedCheckToShowAnswerGap))
        TextButton(
            onClick = onShowAnswer,
            modifier = Modifier
                .fillMaxWidth()
                .height(TypedShowAnswerHeight),
        ) {
            // One line always: at large font scales the label shrinks rather than wraps into a
            // second line the button's height would cut off.
            Text(
                text = stringResource(Res.string.study_typed_show_answer),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 12.sp,
                    maxFontSize = MaterialTheme.typography.titleMedium.fontSize,
                    stepSize = 1.sp,
                ),
            )
        }
    }
}

/** A ceiling for the prompt's size by its length: the longer the cue, the smaller it starts. */
@Composable
private fun typedPromptTypography(card: StudyCardUiState.Typed): TextStyle {
    val length = card.promptText.length
    val typography = MaterialTheme.typography
    return when {
        !card.isDefinitionPrompt && length <= 24 -> typography.displaySmall
        length <= 48 -> typography.headlineMedium
        length <= 90 -> typography.headlineSmall
        else -> typography.titleLarge
    }
}

/**
 * The spelling field. Hint letters keep the primary colour as the learner types on; after the
 * first hint, one slot per letter still to type trails the text. The keyboard is asked for the
 * studied language, no autocorrection and a Go key that checks, which stays inert while Check is.
 */
@Composable
private fun TypedAnswerField(
    card: StudyCardUiState.Typed,
    onInputChange: (TextFieldValue) -> Unit,
    onRevealHint: () -> Unit,
    onCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }
    var textLayout by remember { mutableStateOf<(() -> TextLayoutResult?)?>(null) }
    LaunchedEffect(card.id) {
        focusRequester.requestFocus()
    }
    // The field edits its own state and reports every edit to the ViewModel, which stays the
    // source of truth across recomposition and configuration changes. Text only flows back when
    // the model rewrote it itself (a hint), which it marks by bumping modelRewrites; pushing every
    // model value back would race with typing and drop letters.
    val fieldState = remember(card.id) {
        TextFieldState(initialText = card.input.value.text, initialSelection = card.input.value.selection)
    }
    val currentOnInputChange by rememberUpdatedState(onInputChange)
    LaunchedEffect(fieldState) {
        snapshotFlow { TextFieldValue(text = fieldState.text.toString(), selection = fieldState.selection) }
            .collect { currentOnInputChange(it) }
    }
    var appliedRewrites by remember(card.id) { mutableStateOf(card.input.modelRewrites) }
    LaunchedEffect(card.input.modelRewrites) {
        if (card.input.modelRewrites != appliedRewrites) {
            appliedRewrites = card.input.modelRewrites
            val value = card.input.value
            fieldState.edit {
                replace(0, length, value.text)
                selection = value.selection
            }
        }
    }
    val hintColor = MaterialTheme.colorScheme.primary
    val slotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    val underlineColor = if (isFocused) hintColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val textStyle = MaterialTheme.typography.headlineSmall.copy(
        fontFamily = MaterialTheme.serifFontFamily,
        color = MaterialTheme.colorScheme.onSurface,
    )
    val slots = card.remainingSlots
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(TypedFieldHeight)
            .clip(RoundedCornerShape(14.dp))
            .drawBehind {
                val stroke = 2.dp.toPx()
                drawRect(
                    color = underlineColor,
                    topLeft = Offset(0f, size.height - stroke),
                    size = Size(size.width, stroke),
                )
            }
            .clickable(interactionSource = null, indication = null) { focusRequester.requestFocus() },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = AppSpacing.lg, end = AppSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            BoxWithConstraints(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                // A single-line field scrolls to keep the caret in view, which pushes the start
                // of a long word out of the box. Shrink the text instead so the whole word, plus
                // the room its remaining slots need, always fits.
                val availablePx = with(density) { maxWidth.toPx() }
                val reservedForSlotsPx = with(density) {
                    (slots * (TypedLengthSlotMinWidth + TypedLengthSlotGap).toPx())
                }
                val text = card.input.value.text
                val fittedStyle = remember(text, textStyle, availablePx, reservedForSlotsPx) {
                    val naturalPx = if (text.isEmpty()) 0f else textMeasurer.measure(text, textStyle).size.width.toFloat()
                    val room = (availablePx - reservedForSlotsPx).coerceAtLeast(1f)
                    if (naturalPx <= room) {
                        textStyle
                    } else {
                        val scaled = textStyle.fontSize * (room / naturalPx)
                        textStyle.copy(fontSize = if (scaled < TypedFieldMinFontSize) TypedFieldMinFontSize else scaled)
                    }
                }
                if (text.isEmpty()) {
                    Text(
                        text = card.partOfSpeech?.resolve() ?: stringResource(Res.string.study_typed_placeholder),
                        style = textStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    state = fieldState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused }
                        .drawBehind {
                            if (slots == 0) return@drawBehind
                            val layout = textLayout?.invoke() ?: return@drawBehind
                            val textEnd = if (layout.lineCount == 0) 0f else layout.getLineRight(0)
                            val gap = TypedLengthSlotGap.toPx()
                            // Slots share whatever is left after the text, down to a sliver each.
                            val room = size.width - textEnd - gap
                            val slotWidth = (room / slots - gap)
                                .coerceAtMost(TypedLengthSlotWidth.toPx())
                                .coerceAtLeast(TypedLengthSlotMinWidth.toPx())
                            val slotHeight = TypedLengthSlotHeight.toPx()
                            val baseline = size.height * 0.72f
                            var x = textEnd + gap
                            repeat(slots) {
                                if (x + slotWidth > size.width) return@drawBehind
                                drawRect(
                                    color = slotColor,
                                    topLeft = Offset(x, baseline),
                                    size = Size(slotWidth, slotHeight),
                                )
                                x += slotWidth + gap
                            }
                        },
                    textStyle = fittedStyle,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Go,
                        hintLocales = LocaleList(Locale(card.languageCode)),
                    ),
                    onKeyboardAction = { if (card.canCheck) onCheck() },
                    outputTransformation = remember(card.input.hintedPositions, hintColor) {
                        HintedLettersTransformation(card.input.hintedPositions, hintColor)
                    },
                    onTextLayout = { getResult -> textLayout = getResult },
                    cursorBrush = SolidColor(hintColor),
                )
            }
            // Always present so the text area keeps its width: removing the bulb near the end of
            // a long word would let the shrunken text grow back. It only goes inert.
            TypedHintButton(
                hintsUsed = card.input.hintsUsed,
                // What a screen reader is told the word starts with: the part of the field that
                // already matches, so it grows with each hint rather than staying at one letter.
                revealedPrefix = card.input.value.text.take(
                    SpellingChecker.matchingPrefixLength(card.input.value.text, card.lemma),
                ),
                // The same count the length slots are drawn from.
                letterCount = card.lemma.length,
                enabled = card.canHint,
                onRevealHint = onRevealHint,
            )
        }
    }
}

/** Colours the letters a hint revealed; the text itself is untouched. */
private class HintedLettersTransformation(
    private val hintedPositions: Set<Int>,
    private val color: Color,
) : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        hintedPositions
            .filter { it < length }
            .forEach { addStyle(SpanStyle(color = color), it, it + 1) }
    }
}

/**
 * The lightbulb at the field's trailing edge: an outlined circle until the first hint, then a
 * tonal "+1" pill. It carries no text so its width does not depend on the locale. Disabled, not
 * hidden, once the whole word is in the field.
 */
@Composable
private fun TypedHintButton(
    hintsUsed: Int,
    revealedPrefix: String,
    letterCount: Int,
    enabled: Boolean,
    onRevealHint: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inertAlpha = if (enabled) 1f else 0.38f
    val description = stringResource(Res.string.study_typed_hint_description)
    if (hintsUsed == 0) {
        val outline = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
        Box(
            modifier = modifier
                .size(40.dp)
                .alpha(inertAlpha)
                .clip(CircleShape)
                .drawBehind {
                    drawCircle(
                        color = outline,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
                .clickable(enabled = enabled, role = Role.Button, onClickLabel = description) { onRevealHint() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Lightbulb,
                contentDescription = description,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    // What is in the field now, or just the action when the learner typed over the hints.
    val revealedDescription = if (revealedPrefix.isEmpty()) {
        description
    } else {
        pluralStringResource(Res.plurals.study_hint_starts_with, letterCount, revealedPrefix, letterCount)
    }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier
            .height(36.dp)
            .alpha(inertAlpha)
            .clip(CircleShape)
            .semantics(mergeDescendants = true) {
                contentDescription = revealedDescription
            }
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description) { onRevealHint() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        ) {
            Icon(
                imageVector = Icons.Outlined.Lightbulb,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(Res.string.study_typed_hint_more),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * The check beside a correctly typed word: a heavy stroke, with a green glow that flashes once
 * as the back appears and fades away. A glow that stays reads as a smudge, so under reduced
 * motion there is none at all.
 */
@Composable
private fun TypedCorrectCheck(
    checkSize: Dp,
    modifier: Modifier = Modifier,
) {
    val color = colorsForRating(StudyRating.GOOD).second
    val reduceMotion = rememberReduceMotion()
    val glow = remember { Animatable(0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            glow.snapTo(0f)
        } else {
            glow.snapTo(0f)
            glow.animateTo(1f, tween(durationMillis = 260))
            glow.animateTo(0f, tween(durationMillis = 700))
        }
    }
    val strokeWidth = checkSize * 0.11f
    Canvas(modifier = modifier.size(checkSize)) {
        if (glow.value > 0f) {
            val glowRadius = size.minDimension * 0.95f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.5f * glow.value), color.copy(alpha = 0f)),
                    center = center,
                    radius = glowRadius,
                ),
                radius = glowRadius,
                center = center,
            )
        }
        val w = size.width
        val h = size.height
        val check = Path().apply {
            moveTo(w * 0.24f, h * 0.53f)
            lineTo(w * 0.43f, h * 0.72f)
            lineTo(w * 0.78f, h * 0.32f)
        }
        drawPath(
            path = check,
            color = color,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** The small uppercase caption above a prompt or a typed-result line. */
@Composable
private fun StudyEyebrow(
    text: String,
    textAlign: TextAlign,
    // A tight line box for a caption right above a display line: inheriting the body line height
    // would leave most of a 24sp band empty under an 11sp caption, which reads as a gap.
    compact: Boolean,
) {
    val base = LocalTextStyle.current.copy(fontSize = 11.sp)
    Text(
        text = text.uppercase(),
        style = if (compact) {
            base.copy(
                lineHeight = 13.sp,
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both,
                ),
            )
        } else {
            base
        },
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign,
    )
}

/**
 * The display line under a caption, with its line box trimmed to the glyphs: at this size the
 * default line height leaves a visible band of empty space between the caption and the word. The
 * line height is relative so it follows whatever size auto-sizing settles on for a long word.
 */
@Composable
private fun typedResultLineStyle(): TextStyle =
    MaterialTheme.typography.displaySmall.copy(
        fontFamily = MaterialTheme.serifFontFamily,
        lineHeight = 1.15.em,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both,
        ),
    )

/**
 * One captioned line of a typed result: the caption, the word with an optional check, and what
 * sits after them.
 */
@Composable
private fun TypedResultLine(
    caption: String,
    text: AnnotatedString,
    style: TextStyle,
    showCheck: Boolean,
    trailing: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
        StudyEyebrow(text = caption, textAlign = TextAlign.Start, compact = true)
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TypedFittedWord(
                text = text,
                style = style,
                minFontSize = TypedResultLineMinFontSize,
                showCheck = showCheck,
                modifier = Modifier.weight(1f, fill = false),
            )
            trailing()
        }
    }
}

/**
 * A one-line word shrunk to the width it is given, with the check for a correct answer right
 * after it when asked. Measured and shrunk by hand: TextAutoSize does not shrink on iOS, and a
 * long word must not push the check or the speaker off the row.
 *
 * The word and the check are sized here in one pass, from the width alone. The check follows the
 * height of the word, and the word has to leave room for the check; settling that between two
 * siblings through a layout callback let a long word flip between two sizes on every frame. So
 * the word is fitted against the largest check and the check is then drawn at the size the word
 * came out at.
 */
@Composable
private fun TypedFittedWord(
    text: AnnotatedString,
    style: TextStyle,
    minFontSize: TextUnit,
    showCheck: Boolean,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier) {
        val availablePx = with(density) { maxWidth.toPx() }
        // The measurer and the density are keys: a font-scale change keeps the width and the sp
        // sizes, yet the word no longer measures the same.
        val fitted = remember(text, style, availablePx, minFontSize, showCheck, textMeasurer, density) {
            val natural = textMeasurer.measure(text = text, style = style, maxLines = 1, softWrap = false)
            // The check at the word's natural size is the largest it can be: shrinking the word
            // only shrinks the check.
            val reservedPx = if (showCheck) {
                with(density) { (typedCheckSize(natural.size.height.toDp()) + AppSpacing.sm).toPx() }
            } else {
                0f
            }
            val room = (availablePx - reservedPx).coerceAtLeast(1f)
            var fittedStyle = style
            var measured = natural
            // Glyph advances do not scale exactly with the font size, so one proportional step
            // can land a pixel or two wide; scale again from what was measured until it fits.
            var attempts = 0
            while (measured.size.width > room && fittedStyle.fontSize > minFontSize && attempts < TypedFitMaxAttempts) {
                val scaled = fittedStyle.fontSize * (room / measured.size.width) * TypedFitSafetyFactor
                fittedStyle = fittedStyle.copy(fontSize = if (scaled < minFontSize) minFontSize else scaled)
                measured = textMeasurer.measure(text = text, style = fittedStyle, maxLines = 1, softWrap = false)
                attempts++
            }
            FittedWord(
                style = fittedStyle,
                lineHeightPx = measured.size.height,
                wraps = measured.size.width > room,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = fitted.style,
                color = MaterialTheme.colorScheme.onSurface,
                // At the size floor a very long word breaks onto a second line: on a spelling
                // card every letter has to stay readable, so it is never cut off.
                maxLines = if (fitted.wraps) 2 else 1,
                softWrap = fitted.wraps,
                // The word gives way to the check, not the other way round.
                modifier = Modifier.weight(1f, fill = false),
            )
            if (showCheck) {
                TypedCorrectCheck(checkSize = typedCheckSize(with(density) { fitted.lineHeightPx.toDp() }))
            }
        }
    }
}

/**
 * The style a word was fitted to, the height of one line in that style, and whether the word is
 * still too wide at the smallest size and has to wrap.
 */
private data class FittedWord(val style: TextStyle, val lineHeightPx: Int, val wraps: Boolean)

/**
 * "You typed" over the attempt exactly as entered, then "Correct spelling" over the lemma with the
 * letters the attempt missed or changed in the primary colour and underlined. No verdict text: the
 * comparison carries it.
 */
@Composable
private fun TypedComparisonBlock(
    result: StudyTypedResultUiState.Incorrect,
    lemma: String,
    speaker: @Composable () -> Unit,
) {
    val style = typedResultLineStyle()
    val missColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.tertiary
    // Letters the lemma has no place for are struck through here: there is nothing on the lemma
    // line to point at for them. A different word altogether is struck through whole.
    val struck = SpanStyle(color = missColor, textDecoration = TextDecoration.LineThrough)
    TypedResultLine(
        caption = stringResource(Res.string.study_typed_you_typed),
        text = buildAnnotatedString {
            append(result.attempt)
            if (result.related) {
                result.extraPositions.filter { it < result.attempt.length }.forEach { index ->
                    addStyle(struck, index, index + 1)
                }
            } else {
                addStyle(struck, 0, result.attempt.length)
            }
        },
        style = style,
        showCheck = false,
        trailing = {},
    )
    TypedResultLine(
        caption = stringResource(Res.string.study_typed_correct_spelling),
        text = if (result.related) {
            buildAnnotatedString {
                append(markedWord(word = lemma, positions = result.missedPositions, color = missColor, underline = true))
                // Right letter, wrong accent: a second colour so it reads as a near miss.
                result.accentOnlyPositions.filter { it < lemma.length }.forEach { index ->
                    addStyle(
                        SpanStyle(color = accentColor, textDecoration = TextDecoration.Underline),
                        index,
                        index + 1,
                    )
                }
            }
        } else {
            AnnotatedString(lemma)
        },
        style = style,
        showCheck = false,
        trailing = { speaker() },
    )
}

/**
 * "You typed a synonym" over the attempt with a check, then "Expected" over the lemma: a valid
 * word, but not the one this card teaches. The lemma keeps the larger size and the speaker.
 */
@Composable
private fun TypedSynonymBlock(
    result: StudyTypedResultUiState.Synonym,
    lemma: String,
    speaker: @Composable () -> Unit,
) {
    val lemmaStyle = typedResultLineStyle()
    TypedResultLine(
        caption = stringResource(Res.string.study_typed_synonym),
        text = AnnotatedString(result.attempt),
        style = lemmaStyle.copy(fontSize = MaterialTheme.typography.headlineMedium.fontSize),
        showCheck = true,
        trailing = {},
    )
    TypedResultLine(
        caption = stringResource(Res.string.study_typed_expected),
        text = AnnotatedString(lemma),
        style = lemmaStyle,
        showCheck = false,
        trailing = { speaker() },
    )
}

/** The check beside a word, scaled to the line the word rendered at, within sensible bounds. */
private fun typedCheckSize(lineHeight: Dp): Dp =
    (lineHeight * 0.72f).coerceIn(TypedCheckMinSize, TypedCheckMaxSize)

/** [word] with the characters at [positions] in [color], underlined when asked. */
private fun markedWord(
    word: String,
    positions: Set<Int>,
    color: Color,
    underline: Boolean,
): AnnotatedString = buildAnnotatedString {
    append(word)
    positions
        .filter { it < word.length }
        .forEach { index ->
            addStyle(
                SpanStyle(
                    color = color,
                    textDecoration = if (underline) TextDecoration.Underline else null,
                ),
                index,
                index + 1,
            )
        }
}

@Composable
private fun ListeningFront(
    card: StudyCardUiState.Listening,
    audioPhaseFor: (key: String) -> RowAudioPhase,
    onToggleAudio: (key: String, text: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // With hints to fit under it the disc is drawn smaller, its glyphs scaled with it.
    val discSize = if (card.hints.hints.isEmpty()) ListeningDiscSize else ListeningDiscSizeWithHints
    val discScale = discSize / ListeningDiscSize
    // This card's whole point is its audio, so its hero speaker is the card's word speaker.
    val wordPhase = audioPhaseFor(StudyAudioKeys.WORD)
    val isPreparingAudio = wordPhase == RowAudioPhase.PREPARING
    val isPlayingAudio = wordPhase == RowAudioPhase.PLAYING
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ListeningFrontStackGap),
        ) {
            Surface(
                modifier = Modifier
                    .size(discSize)
                    .clip(CircleShape)
                    .clickable(enabled = !isPreparingAudio, role = Role.Button) {
                        onToggleAudio(StudyAudioKeys.WORD, card.promptAudioText)
                    },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when {
                        isPreparingAudio -> SpinningProgressIndicator(
                            modifier = Modifier.size(48.dp * discScale),
                            strokeWidth = 3.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        isPlayingAudio -> Icon(
                            imageVector = Icons.Filled.StopCircle,
                            contentDescription = stringResource(Res.string.study_stop_audio),
                            modifier = Modifier.size(56.dp * discScale),
                        )
                        else -> Icon(
                            imageVector = SpeakerVector,
                            contentDescription = stringResource(Res.string.study_play_prompt_audio),
                            modifier = Modifier.size(56.dp * discScale),
                        )
                    }
                }
            }
            ListeningMultiSenseByline(card = card)
        }
    }
}

@Composable
private fun CantListenNowButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AppSpacing.smPlus, vertical = AppSpacing.xsPlus),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
    ) {
        Icon(
            imageVector = SpeakerOffVector,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        )
        Text(
            text = stringResource(Res.string.study_cant_listen_now),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        )
    }
}

@Composable
private fun ListeningMultiSenseByline(
    card: StudyCardUiState,
    modifier: Modifier = Modifier,
) {
    if (!card.hasMultiSense) return

    Text(
        text = pluralStringResource(
            Res.plurals.study_multi_sense_front_hint,
            card.senses.size,
            card.senses.size,
        ),
        style = MaterialTheme.typography.bodySmall.copy(
            fontFamily = MaterialTheme.serifFontFamily,
            fontStyle = MaterialTheme.uiItalic,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
        textAlign = TextAlign.Center,
        modifier = modifier.widthIn(max = 240.dp),
    )
}

@Composable
private fun MultiSenseFrontHint(
    card: StudyCardUiState,
    modifier: Modifier = Modifier,
) {
    if (!card.hasMultiSense) return

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = pluralStringResource(
                Res.plurals.study_multi_sense_front_hint,
                card.senses.size,
                card.senses.size,
            ),
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = MaterialTheme.serifFontFamily,
                fontStyle = MaterialTheme.uiItalic,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 240.dp),
        )
    }
}

@Composable
private fun StudyCardBackContent(
    back: StudyCardBackUiState,
    audioPhaseFor: (key: String) -> RowAudioPhase,
    onToggleAudio: (key: String, text: String) -> Unit,
    // Scopes this back's example keys. A multi-sense card renders one back per pager page, so a
    // bare index would make example 0 of every sense the same speaker.
    senseAudioKey: String,
    headlineEmphasized: Boolean = false,
    // The spelling card's comparison, laid over the headline of the sense it tested.
    typedResult: StudyTypedResultUiState?,
) {
    val speaker: @Composable () -> Unit = {
        back.audioText?.let { audioText ->
            StudySpeakerButton(
                phase = audioPhaseFor(StudyAudioKeys.WORD),
                playContentDescription = stringResource(Res.string.study_play_word_audio),
                stopContentDescription = stringResource(Res.string.study_stop_audio),
                onToggle = { onToggleAudio(StudyAudioKeys.WORD, audioText) },
            )
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
    ) {
        // A comparison block carries the lemma itself, so when there is one the standard headline
        // is left out.
        val comparison: (@Composable () -> Unit)? = when (typedResult) {
            is StudyTypedResultUiState.Incorrect -> {
                { TypedComparisonBlock(result = typedResult, lemma = back.headline, speaker = speaker) }
            }

            is StudyTypedResultUiState.Synonym -> {
                { TypedSynonymBlock(result = typedResult, lemma = back.headline, speaker = speaker) }
            }

            is StudyTypedResultUiState.Correct,
            StudyTypedResultUiState.Shown,
            null,
                -> null
        }
        if (comparison != null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(TypedComparisonGap),
                content = { comparison() },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
        }
        back.cloze?.let { cloze ->
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xsPlus)) {
                StudyClozeText(
                    cloze = cloze,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = MaterialTheme.serifFontFamily,
                    ),
                    audio = AudioControl(
                        phase = audioPhaseFor(StudyAudioKeys.cloze(senseAudioKey)),
                        onToggle = {
                            onToggleAudio(StudyAudioKeys.cloze(senseAudioKey), cloze.text)
                        },
                    ),
                    speakerGlyphSize = LemmaSpeakerGlyphSize,
                )
                back.clozeTranslation?.let { translation ->
                    StudyClozeTranslationText(cloze = translation)
                }
            }
        }

        val headlineIsLemma = back.isLemmaHeadline
        if (comparison == null) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // A correct typed answer is a one-line lemma with a check and the speaker beside it;
            // those sit on the text's centre line, which may have shrunk to make room for them.
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalAlignment = if (typedResult is StudyTypedResultUiState.Correct) {
                    Alignment.CenterVertically
                } else {
                    Alignment.Top
                },
            ) {
                val headlineTypography = if (back.isMultiLanguageHeadline) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.headlineLarge
                }
                val emphasizeHeadline = headlineEmphasized && !back.isMultiLanguageHeadline
                val headlineStyle = headlineTypography.copy(
                    fontFamily = MaterialTheme.serifFontFamily,
                    fontSize = if (emphasizeHeadline) 30.sp else headlineTypography.fontSize,
                    lineHeight = if (emphasizeHeadline) 33.sp else headlineTypography.lineHeight,
                )
                val headlineAutoSize = if (headlineIsLemma) TextAutoSize.StepBased(
                    minFontSize = 14.sp,
                    maxFontSize = MaterialTheme.typography.headlineLarge.fontSize,
                    stepSize = 1.sp,
                ) else null
                if (typedResult is StudyTypedResultUiState.Correct) {
                    // Hint letters keep their colour so the learner sees what they were given.
                    TypedFittedWord(
                        text = markedWord(
                            word = back.headline,
                            positions = typedResult.hintedPositions,
                            color = MaterialTheme.colorScheme.primary,
                            underline = false,
                        ),
                        // A relative line height, so a long word that shrank gets a line, and
                        // with it a check, in proportion rather than one that dwarfs it.
                        style = headlineStyle.copy(
                            lineHeight = if (headlineStyle.lineHeight.isSp && headlineStyle.fontSize.isSp) {
                                (headlineStyle.lineHeight.value / headlineStyle.fontSize.value).em
                            } else {
                                TypedHeadlineFallbackLineHeight
                            },
                        ),
                        minFontSize = TypedHeadlineMinFontSize,
                        showCheck = true,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                } else {
                    StudyTaggedText(
                        text = back.headline,
                        style = headlineStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start,
                        maxLines = if (headlineIsLemma) 1 else Int.MAX_VALUE,
                        autoSize = headlineAutoSize,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                speaker()
            }
            // Same slot as `translations` on a lemma-headline back — the other-language line
            // directly under the headline — so it carries that slot's size. Serif because it is
            // studied-language text, onSurfaceVariant because the headline above it is the answer.
            back.sourceWord?.let { sourceWord ->
                StudyTaggedText(
                    text = sourceWord,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MaterialTheme.serifFontFamily,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                )
            }
        }

        back.translations?.let { translations ->
            StudyTaggedText(
                text = translations,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        back.definition?.let { definition ->
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xsPlus)) {
                StudyTaggedText(
                    text = definition,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = MaterialTheme.serifFontFamily,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                back.definitionTranslation?.let { translation ->
                    StudyTaggedText(
                        text = translation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        back.examples.forEachIndexed { index, example ->
            val key = StudyAudioKeys.example(senseAudioKey, index)
            StudyExampleBlock(
                example = example,
                audio = AudioControl(
                    phase = audioPhaseFor(key),
                    onToggle = { onToggleAudio(key, example.text) },
                ),
            )
        }

        StudySynonymsRow(synonyms = back.synonyms)
    }
}

@Composable
private fun StudySynonymsRow(
    synonyms: List<StudySynonymUiState>,
    modifier: Modifier = Modifier,
) {
    if (synonyms.isEmpty()) return

    val knownColor = MaterialTheme.colorScheme.onSurface
    val unknownColor = MaterialTheme.colorScheme.onSurfaceVariant
    val commaColor = unknownColor.copy(alpha = 0.7f)
    val heartColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    val inlineContent = remember(synonyms, heartColor) {
        synonyms.mapIndexedNotNull { index, synonym ->
            if (!synonym.known) return@mapIndexedNotNull null
            val id = "known_synonym_$index"
            id to InlineTextContent(
                placeholder = Placeholder(
                    width = 11.sp,
                    height = 8.sp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.AboveBaseline,
                ),
            ) {
                Box(
                    modifier = Modifier.width(11.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(width = 9.dp, height = 8.dp),
                        tint = heartColor,
                    )
                }
            }
        }.toMap()
    }
    val text = remember(synonyms, knownColor, unknownColor, commaColor) {
        buildAnnotatedString {
            synonyms.forEachIndexed { index, synonym ->
                if (index > 0) {
                    withStyle(SpanStyle(color = commaColor)) {
                        append(", ")
                    }
                }
                if (synonym.known) {
                    appendInlineContent(id = "known_synonym_$index", alternateText = "\u200B")
                }
                withStyle(SpanStyle(color = if (synonym.known) knownColor else unknownColor)) {
                    append(synonym.word)
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.xsPlus),
    ) {
        Text(
            text = stringResource(Res.string.word_details_synonyms).uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        )
        Text(
            text = text,
            inlineContent = inlineContent,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = MaterialTheme.serifFontFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 14.5.sp,
                lineHeight = 21.75.sp,
                color = unknownColor,
            ),
        )
    }
}

@Composable
private fun SensePositionIndicator(
    activeSense: StudyCardSenseUiState,
    senses: List<StudyCardSenseUiState>,
    modifier: Modifier = Modifier,
) {
    val activeIndex = senses.indexOfFirst { it.id == activeSense.id }.takeIf { it >= 0 } ?: 0
    SenseDotRow(
        count = senses.size,
        activeIndex = activeIndex,
        activeColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
        modifier = modifier.clearAndSetSemantics {},
    )
}

@Composable
private fun SenseDotRow(
    count: Int,
    activeIndex: Int?,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xsPlus),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val active = activeIndex == index
            val dotWidth by animateDpAsState(
                targetValue = if (active) 16.dp else 6.dp,
                label = "senseDotWidth",
            )
            Box(
                modifier = Modifier
                    .width(dotWidth)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) activeColor else inactiveColor),
            )
        }
    }
}

@Composable
private fun StudySpeakerButton(
    phase: RowAudioPhase,
    playContentDescription: String,
    stopContentDescription: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPreparingAudio = phase == RowAudioPhase.PREPARING
    val isPlayingAudio = phase == RowAudioPhase.PLAYING
    Surface(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(enabled = !isPreparingAudio, role = Role.Button, onClick = onToggle),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                isPreparingAudio -> SpinningProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                isPlayingAudio -> Icon(
                    imageVector = Icons.Filled.StopCircle,
                    contentDescription = stopContentDescription,
                    modifier = Modifier.size(20.dp),
                )
                else -> Icon(
                    imageVector = SpeakerVector,
                    contentDescription = playContentDescription,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun StudyExampleBlock(
    example: StudyExampleUiState,
    audio: AudioControl?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(1.5.dp))
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xsPlus),
        ) {
            StudyExampleText(
                text = example.text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = MaterialTheme.serifFontFamily,
                    fontStyle = FontStyle.Normal,
                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.1f,
                ),
                audio = audio,
            )
            example.translation?.let { translation ->
                StudyExampleText(
                    text = translation,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.1f,
                    ),
                    // Only the source sentence is speakable; a translation may be in a language
                    // with no installed voice.
                    audio = null,
                )
            }
        }
    }
}

@Composable
private fun StudyExampleText(
    text: String,
    style: TextStyle,
    audio: AudioControl?,
    modifier: Modifier = Modifier,
) {
    val annotated = buildAnnotatedString {
        HtmlTagParser.parseTextSegments(text).forEach { segment ->
            if (segment.isTagged) {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                append(HtmlTagParser.plainText(segment.text))
                pop()
            } else {
                append(segment.text)
            }
        }
        if (audio != null) appendSpeakerPlaceholder(this)
    }
    Text(
        text = annotated,
        style = style,
        modifier = modifier,
        inlineContent = if (audio == null) {
            emptyMap()
        } else {
            speakerInlineContent(
                control = audio,
                glyphSize = ExampleSpeakerGlyphSize,
                playLabel = stringResource(Res.string.study_play_example_audio),
                stopLabel = stringResource(Res.string.study_stop_audio),
            )
        },
    )
}

internal data class StudyClozeDisplayText(
    val text: String,
    val answerRanges: List<IntRange>,
)

internal fun StudyClozeTextUiState.toDisplayText(): StudyClozeDisplayText {
    val normalizedRanges = answerRanges.mapNotNull { range ->
        val start = range.first.coerceIn(0, text.length)
        val endExclusive = (range.last + 1).coerceIn(start, text.length)
        if (start == endExclusive) null else start until endExclusive
    }.sortedBy { it.first }

    val output = StringBuilder()
    val outputRanges = mutableListOf<IntRange>()
    var cursor = 0

    normalizedRanges.forEach { range ->
        val start = maxOf(range.first, cursor)
        val endExclusive = range.last + 1
        if (start >= endExclusive) return@forEach

        output.append(HtmlTagParser.plainText(text.substring(cursor, start)))
        val outputStart = output.length
        val answer = HtmlTagParser.plainText(text.substring(start, endExclusive))
        if (filled) {
            output.append(answer)
        } else {
            repeat(answer.length.coerceAtLeast(6)) {
                output.append('\u00A0')
            }
        }
        outputRanges.add(outputStart until output.length)
        cursor = endExclusive
    }

    output.append(HtmlTagParser.plainText(text.substring(cursor)))
    return StudyClozeDisplayText(
        text = output.toString(),
        answerRanges = outputRanges,
    )
}

@Composable
private fun StudyClozeTranslationText(
    cloze: StudyClozeTextUiState,
    modifier: Modifier = Modifier,
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    val displayText = remember(cloze) { cloze.toDisplayText() }
    val text = buildAnnotatedString {
        var cursor = 0
        displayText.answerRanges.forEach { range ->
            append(displayText.text.substring(cursor, range.first))
            pushStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Medium))
            append(displayText.text.substring(range.first, range.last + 1))
            pop()
            cursor = range.last + 1
        }
        append(displayText.text.substring(cursor))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontStyle = FontStyle.Normal,
            lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.1f,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun StudyClozeText(
    cloze: StudyClozeTextUiState,
    style: TextStyle,
    // Speaker for the sentence, or null where it must stay silent: the front (speaking it would
    // give the answer away) and the translation hint (target language, which may have no voice).
    audio: AudioControl?,
    // The speaker glyph that suits [style]: the lemma one at headline sizes, the example one at body sizes.
    speakerGlyphSize: Dp,
    modifier: Modifier = Modifier,
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    val highlightBackground = MaterialTheme.colorScheme.primaryContainer
    val displayText = remember(cloze) { cloze.toDisplayText() }
    val text = buildAnnotatedString {
        var cursor = 0
        displayText.answerRanges.forEach { range ->
            append(displayText.text.substring(cursor, range.first))
            if (cloze.filled) {
                pushStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.SemiBold))
            } else {
                pushStyle(SpanStyle(color = highlightColor, textDecoration = TextDecoration.Underline))
            }
            append(displayText.text.substring(range.first, range.last + 1))
            pop()
            cursor = range.last + 1
        }
        append(displayText.text.substring(cursor))
        // Appended after every answer range, so the highlight rectangles drawn below are unaffected.
        if (audio != null) appendSpeakerPlaceholder(this)
    }

    var layoutResult by remember(text) { mutableStateOf<TextLayoutResult?>(null) }

    Text(
        text = text,
        style = style,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                if (!cloze.filled) return@drawBehind
                val layout = layoutResult ?: return@drawBehind
                displayText.answerRanges.forEach { highlightRange ->
                    val highlightStart = highlightRange.first
                    val highlightEnd = highlightRange.last + 1
                    val startLine = layout.getLineForOffset(highlightStart)
                    val endLine = layout.getLineForOffset((highlightEnd - 1).coerceAtLeast(highlightStart))
                    for (line in startLine..endLine) {
                        val lineRangeStart = maxOf(layout.getLineStart(line), highlightStart)
                        val lineRangeEnd = minOf(layout.getLineEnd(line), highlightEnd)
                        if (lineRangeStart >= lineRangeEnd) continue
                        val startBound = layout.getBoundingBox(lineRangeStart)
                        val endBound = layout.getBoundingBox((lineRangeEnd - 1).coerceAtLeast(lineRangeStart))
                        drawRoundRect(
                            color = highlightBackground,
                            topLeft = Offset(startBound.left, layout.getLineTop(line)),
                            size = Size(endBound.right - startBound.left, layout.getLineBottom(line) - layout.getLineTop(line)),
                            cornerRadius = CornerRadius(4.dp.toPx()),
                        )
                    }
                }
            },
        onTextLayout = { layoutResult = it },
        inlineContent = if (audio == null) {
            emptyMap()
        } else {
            speakerInlineContent(
                control = audio,
                glyphSize = speakerGlyphSize,
                playLabel = stringResource(Res.string.study_play_example_audio),
                stopLabel = stringResource(Res.string.study_stop_audio),
            )
        },
    )
}

@Composable
private fun StudyTaggedText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    autoSize: TextAutoSize? = null,
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    val annotated = remember(text, highlightColor) {
        buildAnnotatedString {
            HtmlTagParser.parseTextSegments(text).forEach { segment ->
                if (segment.isTagged) {
                    pushStyle(
                        SpanStyle(
                            color = highlightColor,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    appendWithCenteredBullets(this, HtmlTagParser.plainText(segment.text))
                    pop()
                } else {
                    appendWithCenteredBullets(this, segment.text)
                }
            }
        }
    }
    val inlineContent = remember(color) { centeredBulletInlineContent(color) }
    if (autoSize != null) {
        Text(
            text = annotated,
            style = style,
            color = color,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = overflow,
            autoSize = autoSize,
            inlineContent = inlineContent,
            modifier = modifier,
        )
    } else {
        Text(
            text = annotated,
            style = style,
            color = color,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = overflow,
            inlineContent = inlineContent,
            modifier = modifier,
        )
    }
}

@Composable
private fun HintRevealPill(
    label: String,
    contentDescription: String,
    onReveal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
    val dashWidth = 6.dp
    val dashGap = 4.dp
    Box(
        modifier = modifier
            .height(HintButtonHeight)
            .drawBehind {
                val strokeWidth = 1.dp.toPx()
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                    size = Size(
                        width = size.width - strokeWidth,
                        height = size.height - strokeWidth,
                    ),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    style = Stroke(
                        width = strokeWidth,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(dashWidth.toPx(), dashGap.toPx()),
                        ),
                    ),
                )
            }
            .clip(CircleShape)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            }
            .clickable(role = Role.Button, onClickLabel = contentDescription) { onReveal() }
            .padding(horizontal = AppSpacing.mdPlus),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            Icon(
                imageVector = Icons.Outlined.Lightbulb,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * A front's hints: the ones already revealed, in order, then one button that reveals the next. The
 * button reads "Hint" until the first reveal and "Another hint" after it, carries no count, and
 * is removed once the card has nothing left to give.
 */
@Composable
private fun StudyHintLadder(
    hints: StudyHintsUiState,
    audioPhaseFor: (key: String) -> RowAudioPhase,
    onToggleAudio: (key: String, text: String) -> Unit,
    onRevealNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (hints.hints.isEmpty()) return
    Column(
        modifier = modifier
            .widthIn(max = HintColumnMaxWidth)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HintGap),
    ) {
        hints.revealed.forEachIndexed { index, hint ->
            key(index) {
                when (hint) {
                    is StudyHint.FirstLetter -> HintBlock(
                        label = stringResource(Res.string.study_hint_label_starts_with),
                        announceContent = true,
                    ) {
                        StartsWithHint(hint = hint.hint)
                    }

                    is StudyHint.Example -> HintBlock(
                        label = stringResource(Res.string.study_hint_label_sentence),
                        announceContent = hint.audioText == null,
                    ) {
                        HintSentence(
                            cloze = hint.cloze,
                            // Null on a blanked sentence: speaking it would give the answer away.
                            audio = hint.audioText?.let { audioText ->
                                AudioControl(
                                    phase = audioPhaseFor(StudyAudioKeys.HINT_EXAMPLE),
                                    onToggle = { onToggleAudio(StudyAudioKeys.HINT_EXAMPLE, audioText) },
                                )
                            },
                        )
                    }

                    // Target language: study does not gate on voice availability, so it is silent.
                    is StudyHint.Translation -> HintBlock(
                        label = stringResource(Res.string.study_hint_label_translation),
                        announceContent = true,
                    ) {
                        HintSentence(cloze = hint.cloze, audio = null)
                    }

                    is StudyHint.Synonyms -> HintBlock(
                        label = stringResource(Res.string.word_details_synonyms),
                        announceContent = true,
                    ) {
                        SynonymsHint(words = hint.words)
                    }
                }
            }
        }
        if (hints.next != null) {
            val first = hints.revealedCount == 0
            HintRevealPill(
                label = stringResource(if (first) Res.string.study_hint_show else Res.string.study_hint_more),
                contentDescription = stringResource(
                    if (first) Res.string.study_hint_show_description else Res.string.study_hint_more_description,
                ),
                onReveal = onRevealNext,
            )
        }
    }
}

/**
 * One revealed hint: a quiet caps label with the hint centred under it. A hint fades in and rises
 * into place as it is revealed, unless motion is reduced, and is announced politely.
 */
@Composable
private fun HintBlock(
    label: String,
    // False for a block holding a speaker: its description changes with every playback phase,
    // and a live region around it would be read out again each time. The label alone is announced.
    announceContent: Boolean,
    content: @Composable () -> Unit,
) {
    val animate = !rememberReduceMotion() && !LocalInspectionMode.current
    val entrance = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        entrance.animateTo(1f, tween(durationMillis = 240, easing = LinearOutSlowInEasing))
    }
    val risePx = with(LocalDensity.current) { 6.dp.toPx() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = entrance.value
                translationY = (1f - entrance.value) * risePx
            }
            .then(if (announceContent) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HintLabelGap),
    ) {
        // One step quieter than the prompt's own eyebrow. Upper-cased by the UI locale, so a
        // Turkish "i" becomes "İ".
        Text(
            text = label.toUpperCase(Locale.current),
            modifier = if (announceContent) Modifier else Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            fontSize = 10.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.3.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
        content()
    }
}

/**
 * A hint's sentence: the word in the weight the back's example sentences give it, or, when
 * [StudyClozeTextUiState.filled] is false, a fixed-width underlined blank in its place.
 */
@Composable
private fun HintSentence(
    cloze: StudyClozeTextUiState,
    audio: AudioControl?,
    modifier: Modifier = Modifier,
) {
    val text = remember(cloze, audio != null) {
        buildAnnotatedString {
            var cursor = 0
            cloze.answerRanges.sortedBy { it.first }.forEach { range ->
                val start = range.first.coerceIn(cursor, cloze.text.length)
                val end = (range.last + 1).coerceIn(start, cloze.text.length)
                append(cloze.text.substring(cursor, start))
                if (cloze.filled) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(cloze.text.substring(start, end)) }
                } else if (end > start) {
                    appendInlineContent(HintBlankInlineId, "____")
                }
                cursor = end
            }
            append(cloze.text.substring(cursor))
            if (audio != null) appendSpeakerPlaceholder(this)
        }
    }
    val blankWidth = with(LocalDensity.current) { HintBlankWidth.toSp() }
    val blankColor = MaterialTheme.colorScheme.primary
    val blank = HintBlankInlineId to InlineTextContent(
        Placeholder(
            width = blankWidth,
            height = 0.9.em,
            placeholderVerticalAlign = PlaceholderVerticalAlign.AboveBaseline,
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(blankColor),
            )
        }
    }
    Text(
        text = text,
        style = TextStyle(
            fontFamily = MaterialTheme.serifFontFamily,
            fontSize = HintSentenceFontSize,
            lineHeight = HintSentenceLineHeight,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = modifier,
        inlineContent = if (audio == null) {
            mapOf(blank)
        } else {
            speakerInlineContent(
                control = audio,
                glyphSize = ExampleSpeakerGlyphSize,
                playLabel = stringResource(Res.string.study_play_example_audio),
                stopLabel = stringResource(Res.string.study_stop_audio),
            ) + blank
        },
    )
}

@Composable
private fun SynonymsHint(
    words: List<String>,
    modifier: Modifier = Modifier,
) {
    val dotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
    val text = remember(words, dotColor) {
        buildAnnotatedString {
            words.forEachIndexed { index, word ->
                // An en space each side of the dot is the 10dp the design asks for at this size.
                if (index > 0) withStyle(SpanStyle(color = dotColor)) { append("\u2002·\u2002") }
                append(word)
            }
        }
    }
    Text(
        text = text,
        style = TextStyle(
            fontFamily = MaterialTheme.serifFontFamily,
            fontSize = HintSentenceFontSize,
            lineHeight = HintSentenceLineHeight,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

/** The first letter, then one short rule on its baseline for every letter still hidden. */
@Composable
private fun StartsWithHint(
    hint: FirstLetterHint,
    modifier: Modifier = Modifier,
) {
    val description = pluralStringResource(
        Res.plurals.study_hint_starts_with,
        hint.letterCount,
        hint.letter.toString(),
        hint.letterCount,
    )
    val slotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        // A long word narrows its slots rather than running off the hint column.
        val slotWidth = if (hint.dotCount == 0) {
            HintSlotWidth
        } else {
            ((maxWidth - 36.dp) / hint.dotCount - HintSlotGap).coerceIn(3.dp, HintSlotWidth)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(HintSlotGap)) {
            Text(
                text = hint.letter.toString(),
                fontSize = 30.sp,
                fontFamily = MaterialTheme.serifFontFamily,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.alignByBaseline(),
            )
            repeat(hint.dotCount) {
                Box(
                    modifier = Modifier
                        .alignBy { it.measuredHeight }
                        .size(width = slotWidth, height = 2.dp)
                        .background(slotColor),
                )
            }
        }
    }
}

@Composable
private fun StudyRatingRow(
    ratings: List<StudyRatingUiState>,
    enabled: Boolean,
    onRate: (StudyRating) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Res.string.study_rating_prompt).uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                letterSpacing = 0.3.sp,
            ),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 9.sp,
                maxFontSize = 12.sp,
                stepSize = 1.sp,
            ),
        )
        Spacer(Modifier.height(AppSpacing.sm))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            ratings.forEach { option ->
                StudyRatingButton(
                    option = option,
                    enabled = enabled && option.enabled,
                    onRate = onRate,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StudyRatingButton(
    option: StudyRatingUiState,
    enabled: Boolean,
    onRate: (StudyRating) -> Unit,
    modifier: Modifier = Modifier,
) {
    val [containerColor, contentColor] = colorsForRating(option.rating)
    Surface(
        modifier = modifier
            .height(56.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = enabled, role = Role.Button) { onRate(option.rating) },
        shape = MaterialTheme.shapes.large,
        color = containerColor.copy(alpha = if (enabled) 1f else 0.5f),
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AppSpacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = ratingLabel(option.rating),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 9.sp,
                    maxFontSize = MaterialTheme.typography.labelMedium.fontSize,
                    stepSize = 1.sp,
                ),
            )
        }
    }
}

@Composable
private fun ratingLabel(rating: StudyRating): String =
    stringResource(
        when (rating) {
            StudyRating.AGAIN -> Res.string.study_rating_again
            StudyRating.HARD -> Res.string.study_rating_hard
            StudyRating.GOOD -> Res.string.study_rating_good
            StudyRating.EASY -> Res.string.study_rating_easy
        },
    )

private val StudyCardUiState.hasMultiSense: Boolean
    get() = senses.size > 1

private fun sampleRatings() = listOf(
    StudyRatingUiState(StudyRating.AGAIN, "< 1min"),
    StudyRatingUiState(StudyRating.HARD, "6min"),
    StudyRatingUiState(StudyRating.GOOD, "1d"),
    StudyRatingUiState(StudyRating.EASY, "4d"),
)

private fun recognitionCard() = StudyCardUiState.Recognition(
    id = "recognition",
    chipLabel = UiText.Plain("NL -> EN"),
    promptWord = "gezellig",
    mode = StudyRecognitionMode.BILINGUAL,
    hints = StudyHintsUiState(
        listOf(
            StudyHint.Example(
                cloze = StudyClozeTextUiState(
                    text = "Bij Marja is het altijd gezellig.",
                    answerRanges = listOf(24..31),
                    filled = true,
                ),
                audioText = "Bij Marja is het altijd gezellig.",
            ),
            StudyHint.Synonyms(listOf("knus", "behaaglijk", "aangenaam")),
        ),
    ),
    back = StudyCardBackUiState(
        headline = "cosy, sociable",
        sourceWord = "gezellig",
        definition = "a feeling of warmth, comfort, and conviviality from being together with others",
        examples = listOf(
            StudyExampleUiState(
                text = "Het was zo <w>gezellig</w> bij jullie thuis.",
                translation = "It was so lovely at your place.",
            ),
        ),
        synonyms = listOf(
            StudySynonymUiState("knus", known = true),
            StudySynonymUiState("aangenaam"),
            StudySynonymUiState("prettig", known = true),
        ),
        audioText = null,
    ),
)

private fun multiSenseRecognitionCard() = StudyCardUiState.Recognition(
    id = "multi-sense-recognition",
    chipLabel = UiText.Plain("NL -> EN"),
    promptWord = "zetten",
    mode = StudyRecognitionMode.BILINGUAL,
    senses = listOf(
        StudyCardSenseUiState(
            id = "sense-1",
            num = 1,
            back = StudyCardBackUiState(
                headline = "to put, place",
                sourceWord = "zetten",
                definition = "place something somewhere with intent.",
                examples = listOf(
                    StudyExampleUiState(
                        text = "Zet de vaas op <w>tafel</w>.",
                        translation = "Put the vase on the table.",
                    ),
                ),
                audioText = null,
            ),
        ),
        StudyCardSenseUiState(
            id = "sense-2",
            num = 2,
            back = StudyCardBackUiState(
                headline = "to set",
                sourceWord = "zetten",
                definition = "adjust something to a particular position or value.",
                examples = listOf(
                    StudyExampleUiState(
                        text = "Zet de wekker op zeven uur.",
                        translation = "Set the alarm for seven.",
                    ),
                ),
                audioText = null,
            ),
        ),
        StudyCardSenseUiState(
            id = "sense-3",
            num = 3,
            back = StudyCardBackUiState(
                headline = "to turn on",
                sourceWord = "zetten",
                definition = "start a device or source of light.",
                examples = listOf(
                    StudyExampleUiState(
                        text = "Zet het licht aan.",
                        translation = "Turn on the light.",
                    ),
                ),
                audioText = null,
            ),
        ),
    ),
    activeSenseId = "sense-1",
    back = StudyCardBackUiState(
        headline = "to put, place",
        sourceWord = "zetten",
        definition = "place something somewhere with intent.",
        examples = listOf(
            StudyExampleUiState(
                text = "Zet de vaas op <w>tafel</w>.",
                translation = "Put the vase on the table.",
            ),
        ),
        audioText = null,
    ),
)

private fun productionCard() = StudyCardUiState.Production(
    id = "production",
    chipLabel = UiText.Plain("EN -> NL"),
    promptLabel = UiText.Resource(Res.string.study_prompt_translate_to, listOf("Nederlands")),
    promptText = "cosy, sociable",
    hints = StudyHintsUiState(
        listOf(
            StudyHint.FirstLetter(FirstLetterHint(letter = 'g', letterCount = 8, dotCount = 7)),
            StudyHint.Synonyms(listOf("knus", "behaaglijk", "aangenaam")),
        ),
    ),
    back = StudyCardBackUiState(
        headline = "gezellig",
        translations = "cosy, sociable",
        definition = "een typisch Nederlandse vorm van warme gezelligheid",
        definitionTranslation = "a uniquely Dutch flavour of warm conviviality",
        examples = listOf(
            StudyExampleUiState(
                text = "Bij Marja is het altijd <w>gezellig</w>.",
                translation = "It's always cosy at Marja's.",
            ),
        ),
        synonyms = listOf(
            StudySynonymUiState("knus", known = true),
            StudySynonymUiState("behaaglijk"),
            StudySynonymUiState("aangenaam"),
        ),
    ),
)

private fun typedCard() = StudyCardUiState.Typed(
    id = "typed",
    chipLabel = UiText.Resource(Res.string.study_chip_type),
    promptText = "cosy, sociable",
    partOfSpeech = UiText.Plain("adjective"),
    lemma = "gezellig",
    languageCode = "nl",
    back = productionCard().back,
)

private fun typedInput(text: String, hintedPositions: Set<Int>, hintsUsed: Int) = StudyTypedInputUiState(
    value = TextFieldValue(text = text, selection = TextRange(text.length)),
    hintedPositions = hintedPositions,
    hintsUsed = hintsUsed,
)

private fun clozeCard() = StudyCardUiState.Cloze(
    id = "cloze",
    chipLabel = UiText.Resource(Res.string.study_chip_fill_in),
    prompt = StudyClozeTextUiState(
        text = "Het was zo gezellig bij jullie thuis.",
        answerRanges = listOf(11..18),
    ),
    hints = StudyHintsUiState(
        listOf(
            StudyHint.Translation(
                StudyClozeTextUiState(
                    text = "It was so lovely at your place.",
                    answerRanges = listOf(10..15),
                    filled = true,
                ),
            ),
            StudyHint.FirstLetter(FirstLetterHint(letter = 'g', letterCount = 8, dotCount = 7)),
        ),
    ),
    back = StudyCardBackUiState(
        headline = "gezellig",
        translations = "cosy, sociable",
        definition = "een gevoel van warmte en gezelligheid van het samenzijn",
        definitionTranslation = "a feeling of warmth and conviviality from being together",
        cloze = StudyClozeTextUiState(
            text = "Het was zo gezellig bij jullie thuis.",
            answerRanges = listOf(11..18),
            filled = true,
        ),
        clozeTranslation = StudyClozeTextUiState(
            text = "It was so lovely at your place.",
            answerRanges = listOf(10..15),
            filled = true,
        ),
        synonyms = listOf(
            StudySynonymUiState("knus", known = true),
            StudySynonymUiState("aangenaam"),
        ),
    ),
)

private fun translationClozeCard() = StudyCardUiState.Cloze(
    id = "cloze-translation",
    chipLabel = UiText.Plain("Recall NL"),
    prompt = StudyClozeTextUiState(
        text = "It was so lovely at your place.",
        answerRanges = listOf(10..15),
        filled = true,
    ),
    hints = StudyHintsUiState(
        listOf(StudyHint.FirstLetter(FirstLetterHint(letter = 'g', letterCount = 8, dotCount = 7))),
    ),
    back = StudyCardBackUiState(
        headline = "gezellig",
        isLemmaHeadline = true,
        translations = "cosy, sociable",
        definition = "een gevoel van warmte en gezelligheid van het samenzijn",
        definitionTranslation = "a feeling of warmth and conviviality from being together",
        examples = listOf(
            StudyExampleUiState(
                text = "Het was zo gezellig bij jullie thuis.",
                translation = "It was so lovely at your place.",
            ),
        ),
    ),
)

private fun listeningCard() = StudyCardUiState.Listening(
    id = "listening",
    chipLabel = UiText.Resource(Res.string.study_chip_listen),
    promptAudioText = "gezellig",
    hints = recognitionCard().hints,
    back = StudyCardBackUiState(
        headline = "gezellig",
        translations = "cosy, sociable",
        definition = "a feeling of warmth, comfort, and conviviality from being together with others",
        examples = listOf(
            StudyExampleUiState(
                text = "Het was zo <w>gezellig</w> bij jullie thuis.",
                translation = "It was so lovely at your place.",
            ),
        ),
        synonyms = listOf(
            StudySynonymUiState("knus", known = true),
            StudySynonymUiState("aangenaam"),
        ),
    ),
)

private fun multiSenseListeningCard() = StudyCardUiState.Listening(
    id = "multi-sense-listening",
    chipLabel = UiText.Resource(Res.string.study_chip_listen),
    promptAudioText = "zetten",
    senses = multiSenseRecognitionCard().senses.map { sense ->
        sense.copy(
            // A listening back is a lemma-headline back: the word is the headline and carries the
            // speaker, so the separate source-word line the bilingual backs use is cleared here.
            back = sense.back.copy(
                headline = "zetten",
                isLemmaHeadline = true,
                sourceWord = null,
                translations = sense.back.headline,
                audioText = "zetten",
            ),
        )
    },
    activeSenseId = "sense-1",
    back = StudyCardBackUiState(
        headline = "zetten",
        isLemmaHeadline = true,
        translations = "to put, place",
        definition = "place something somewhere with intent.",
        examples = listOf(
            StudyExampleUiState(
                text = "Zet de vaas op <w>tafel</w>.",
                translation = "Put the vase on the table.",
            ),
        ),
        audioText = "zetten",
    ),
)

private fun activeState(
    card: StudyCardUiState,
    side: StudyCardSide,
    current: Int = 3,
) = StudySessionUiState.Active(
    progress = StudySessionProgressUiState(current = current, total = 12),
    card = card,
    side = side,
    ratingOptions = sampleRatings(),
)

@Preview
@Composable
private fun StudySessionLoadingPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = StudySessionUiState.Loading(),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionCardLoadingPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = StudySessionUiState.Loading(
                progress = StudySessionProgressUiState(current = 3, total = 12),
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionEmptyPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = StudySessionUiState.Empty,
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionErrorPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = StudySessionUiState.Error(UiText.Plain("This card is missing example data.")),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionRecognitionFrontPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(recognitionCard(), StudyCardSide.FRONT),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionRecognitionFrontHintRevealedPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(
                recognitionCard().withNextHintRevealed()!!.withNextHintRevealed()!!,
                StudyCardSide.FRONT,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

/**
 * The example speakers in their active phases. Study reuses the sense cards' inline glyph, so this
 * preview is the place to check the two surfaces still look identical: same glyph, same size, same
 * position trailing the sentence.
 */
@Preview
@Composable
private fun StudySessionExampleSpeakerPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    val state = activeState(recognitionCard(), StudyCardSide.BACK).copy(
        playingAudioKey = StudyAudioKeys.example("back", 0),
    )
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = state,
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionRecognitionBackPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(recognitionCard(), StudyCardSide.BACK),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionMultiSenseRecognitionFrontPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(multiSenseRecognitionCard(), StudyCardSide.FRONT),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionMultiSenseRecognitionBackPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(multiSenseRecognitionCard(), StudyCardSide.BACK),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionProductionFrontPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(productionCard(), StudyCardSide.FRONT, current = 5),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionProductionFrontHintRevealedPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(
                productionCard().withNextHintRevealed()!!,
                StudyCardSide.FRONT,
                current = 5,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionProductionFrontAllHintsRevealedPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(productionCard().withNextHintRevealed()!!.withNextHintRevealed()!!, StudyCardSide.FRONT, current = 5),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionProductionBackPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(productionCard(), StudyCardSide.BACK, current = 5),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionTypedFrontEmptyPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(typedCard(), StudyCardSide.FRONT, current = 6),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionTypedFrontHintRevealedPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(
                typedCard().copy(input = typedInput("g", hintedPositions = setOf(0), hintsUsed = 1)),
                StudyCardSide.FRONT,
                current = 6,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionTypedFrontTypingAfterHintsPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(
                typedCard().copy(input = typedInput("gezel", hintedPositions = setOf(0, 1), hintsUsed = 2)),
                StudyCardSide.FRONT,
                current = 6,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionTypedBackExactPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(
                typedCard().copy(result = StudyTypedResultUiState.Correct(hintedPositions = emptySet())),
                StudyCardSide.BACK,
                current = 6,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionTypedBackExactWithHintsPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(
                typedCard().copy(result = StudyTypedResultUiState.Correct(hintedPositions = setOf(0, 1))),
                StudyCardSide.BACK,
                current = 6,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionTypedBackTypoPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(
                typedCard().copy(
                    result = StudyTypedResultUiState.Incorrect(
                        attempt = "gezeelig",
                        related = true,
                        missedPositions = setOf(5),
                        extraPositions = setOf(4),
                    ),
                ),
                StudyCardSide.BACK,
                current = 6,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionTypedBackUnrelatedPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(
                typedCard().copy(
                    result = StudyTypedResultUiState.Incorrect(
                        attempt = "fiets",
                        related = false,
                        missedPositions = setOf(0, 1, 2, 3, 4, 5, 6, 7),
                        extraPositions = setOf(0, 1, 2, 3, 4),
                    ),
                ),
                StudyCardSide.BACK,
                current = 6,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionTypedBackSynonymPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(
                typedCard().copy(result = StudyTypedResultUiState.Synonym(attempt = "knus")),
                StudyCardSide.BACK,
                current = 6,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionTypedBackShowAnswerPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(
                typedCard().copy(result = StudyTypedResultUiState.Shown),
                StudyCardSide.BACK,
                current = 6,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionClozeFrontPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(clozeCard(), StudyCardSide.FRONT, current = 6),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionClozeFrontHintRevealedPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(
                clozeCard().withNextHintRevealed()!!,
                StudyCardSide.FRONT,
                current = 6,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

/**
 * The cloze back's speaker while playing. On a CLOZE_SOURCE back this sentence is the only one on
 * screen — that back carries no examples — so this is the preview to check the glyph does not
 * disturb the highlight rectangles drawn behind the answer span.
 */
@Preview
@Composable
private fun StudySessionClozeBackSpeakerPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    val state = activeState(clozeCard(), StudyCardSide.BACK, current = 6).copy(
        playingAudioKey = StudyAudioKeys.cloze("back"),
    )
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = state,
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionClozeBackPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(clozeCard(), StudyCardSide.BACK, current = 6),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionTranslationClozeFrontPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(translationClozeCard(), StudyCardSide.FRONT, current = 6),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionTranslationClozeFrontHintRevealedPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(
                translationClozeCard().withNextHintRevealed()!!,
                StudyCardSide.FRONT,
                current = 6,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionListeningFrontPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(listeningCard(), StudyCardSide.FRONT, current = 2),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionListeningFrontHintRevealedPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(listeningCard().withNextHintRevealed()!!, StudyCardSide.FRONT, current = 2),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionListeningBackPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(listeningCard(), StudyCardSide.BACK, current = 2),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionMultiSenseListeningFrontPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(multiSenseListeningCard(), StudyCardSide.FRONT, current = 2),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionMultiSenseListeningBackPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(multiSenseListeningCard(), StudyCardSide.BACK, current = 2),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionOverflowMenuOpenPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(recognitionCard(), StudyCardSide.FRONT).copy(
                isOverflowMenuOpen = true,
                isAutoplayEnabled = true,
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionCompletePreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = StudySessionUiState.Complete(
                StudySessionCompleteUiState(
                    cardsReviewed = 12,
                    minutes = 6,
                    streakDays = 1,
                    message = "Goed gedaan!",
                    hero = StudySessionCompleteHero.None,
                )
            ),
            onCancel = {},
            onEnd = {},
        )
    }
}

// Multi-language back previews: two configured translation languages (EN + RU) rendered as
// equal bullet-per-language blocks, one preview per affected card kind.

private const val PreviewMultiLangTranslations = "• cosy, sociable\n• уютный, душевный"
private const val PreviewMultiLangDefinitions =
    "• a feeling of warmth and conviviality from being together\n" +
        "• чувство тепла и уюта от совместного времяпрепровождения"

private fun multiLanguageRecognitionCard() = recognitionCard().let { card ->
    card.copy(
        id = "recognition-multi-language",
        back = card.back.copy(
            headline = PreviewMultiLangTranslations,
            isMultiLanguageHeadline = true,
            definition = PreviewMultiLangDefinitions,
            definitionTranslation = "een gevoel van warmte en gezelligheid van het samenzijn",
        ),
    )
}

private fun multiLanguageProductionCard() = productionCard().let { card ->
    card.copy(
        id = "production-multi-language",
        back = card.back.copy(
            translations = PreviewMultiLangTranslations,
            definitionTranslation = PreviewMultiLangDefinitions,
        ),
    )
}

private fun multiLanguageClozeCard() = clozeCard().let { card ->
    card.copy(
        id = "cloze-multi-language",
        back = card.back.copy(
            translations = PreviewMultiLangTranslations,
            definitionTranslation = PreviewMultiLangDefinitions,
        ),
    )
}

private fun multiLanguageTranslationClozeCard() = translationClozeCard().let { card ->
    card.copy(
        id = "cloze-translation-multi-language",
        back = card.back.copy(
            translations = PreviewMultiLangTranslations,
            definitionTranslation = PreviewMultiLangDefinitions,
        ),
    )
}

private fun multiLanguageListeningCard() = listeningCard().let { card ->
    card.copy(
        id = "listening-multi-language",
        back = card.back.copy(
            translations = PreviewMultiLangTranslations,
            definition = "een gevoel van warmte en gezelligheid van het samenzijn",
            definitionTranslation = PreviewMultiLangDefinitions,
        ),
    )
}

@Preview
@Composable
private fun StudySessionMultiLanguageRecognitionBackPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(multiLanguageRecognitionCard(), StudyCardSide.BACK),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionMultiLanguageProductionBackPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(multiLanguageProductionCard(), StudyCardSide.BACK, current = 5),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionMultiLanguageClozeBackPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(multiLanguageClozeCard(), StudyCardSide.BACK, current = 6),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionMultiLanguageTranslationClozeBackPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(multiLanguageTranslationClozeCard(), StudyCardSide.BACK, current = 7),
            onCancel = {},
            onEnd = {},
        )
    }
}

@Preview
@Composable
private fun StudySessionMultiLanguageListeningBackPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudySessionScreenContent(
            state = activeState(multiLanguageListeningCard(), StudyCardSide.BACK, current = 8),
            onCancel = {},
            onEnd = {},
        )
    }
}
