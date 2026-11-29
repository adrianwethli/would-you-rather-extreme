package com.wouldyouratherextreme.game.ui

import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.wouldyouratherextreme.game.data.ProgressStore
import com.wouldyouratherextreme.game.domain.Choice
import com.wouldyouratherextreme.game.domain.GameSession
import com.wouldyouratherextreme.game.domain.Question
import com.wouldyouratherextreme.game.domain.QuestionLibrary
import com.wouldyouratherextreme.game.ui.agegate.AgeGateScreen
import com.wouldyouratherextreme.game.ui.game.FinishedScreen
import com.wouldyouratherextreme.game.ui.game.GameScreen
import com.wouldyouratherextreme.game.ui.home.HomeScreen
import com.wouldyouratherextreme.game.ui.premium.PremiumScreen

/**
 * AGE_GATE and FINISHED are never stored as "the current screen": they are shown automatically
 * (before the age is confirmed, and when the round is over).
 */
private enum class Screen { AGE_GATE, HOME, GAME, PREMIUM, FINISHED }

/**
 * Root of the app. With only a few screens, a simple switch between them is enough;
 * a proper navigation library can be added later if the app grows.
 *
 * - [library] holds the free and the premium questions.
 * - [progress] saves the round (order, position, Premium) on the phone, so the group can continue later.
 * - [allowTestUnlock] is true only in test builds: it lets the Premium page simulate a purchase
 *   without paying, so the extra questions can be tried. Real purchases (Google Play Billing) come later.
 */
@Composable
fun WouldYouRatherExtremeApp(
    library: QuestionLibrary,
    progress: ProgressStore,
    allowTestUnlock: Boolean,
    onExit: () -> Unit,
) {
    // The 18+ warning shows every time the app starts, until it is confirmed.
    var ageConfirmed by rememberSaveable { mutableStateOf(false) }
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var premiumUnlocked by rememberSaveable { mutableStateOf(progress.premiumUnlocked) }

    val questions = library.playable(premiumUnlocked)
    // Continue the round saved on this phone; the very first time, start a fresh random order.
    val sessionSaver = remember(questions) { gameSessionSaver(questions) }
    var session by rememberSaveable(stateSaver = sessionSaver) {
        mutableStateOf(progress.load(questions) ?: GameSession.shuffled(questions))
    }
    // Every change (next, back, new round) is saved right away.
    LaunchedEffect(session) { progress.save(session) }

    val unlockForTesting = {
        premiumUnlocked = true
        progress.premiumUnlocked = true
        // Keep the round going: the new questions are added at the end, so a group that already
        // finished the free questions continues directly with question 51.
        session = session.withPool(library.playable(true))
    }

    val shown = when {
        !ageConfirmed -> Screen.AGE_GATE
        screen == Screen.GAME && session.finished -> Screen.FINISHED
        else -> screen
    }

    Crossfade(targetState = shown, label = "screen") { current ->
        when (current) {
            Screen.AGE_GATE -> AgeGateScreen(
                onConfirm = { ageConfirmed = true },
                onLeave = onExit,
            )

            Screen.HOME -> HomeScreen(
                continueAt = if (session.hasProgress) session.number else null,
                total = session.total,
                onContinue = { screen = Screen.GAME },
                onNewGame = {
                    // A new game always starts with all questions in a new random order.
                    session = session.reshuffled()
                    screen = Screen.GAME
                },
                onPremium = { screen = Screen.PREMIUM },
                premiumUnlocked = premiumUnlocked,
            )

            Screen.GAME -> GameScreen(
                session = session,
                onChoose = { session = session.choose(it) },
                onNext = { session = session.next() },
                onPrevious = { session = session.previous() },
                onBack = { screen = Screen.HOME },
            )

            Screen.FINISHED -> FinishedScreen(
                total = session.total,
                showPremiumOffer = !premiumUnlocked,
                onReshuffle = { session = session.reshuffled() },
                onPremium = { screen = Screen.PREMIUM },
                onHome = { screen = Screen.HOME },
            )

            Screen.PREMIUM -> PremiumScreen(
                onBack = { screen = Screen.HOME },
                premiumUnlocked = premiumUnlocked,
                onTestUnlock = if (allowTestUnlock) unlockForTesting else null,
            )
        }
    }
}

// Saved layout: [index, choice (-1 = none), finished (0/1), question ids in the shuffled order...]
private const val SAVED_HEADER_SIZE = 3

/**
 * Keeps the shuffled order, the current question, the pick and the finished state
 * when the phone is rotated. If anything looks wrong, it quietly starts a fresh shuffled round.
 */
private fun gameSessionSaver(pool: List<Question>): Saver<GameSession, Any> = listSaver<GameSession, Any>(
    save = { session ->
        listOf<Any>(
            session.index,
            session.choice?.ordinal ?: -1,
            if (session.finished) 1 else 0,
        ) + session.questions.map { it.id }
    },
    restore = { saved ->
        val byId = pool.associateBy { it.id }
        val ordered = saved.drop(SAVED_HEADER_SIZE).mapNotNull { byId[it as? String] }
        if (ordered.size != pool.size) {
            GameSession.shuffled(pool)
        } else {
            GameSession(
                questions = ordered,
                index = (saved[0] as Int).coerceIn(ordered.indices),
                choice = Choice.entries.getOrNull(saved[1] as Int),
                finished = saved[2] == 1,
            )
        }
    },
)
