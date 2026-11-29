package com.wouldyouratherextreme.game.data

import android.content.Context
import androidx.core.content.edit
import com.wouldyouratherextreme.game.domain.GameSession
import com.wouldyouratherextreme.game.domain.Question

/**
 * Saves the game on this phone only (nothing leaves the phone), so the group can close the app
 * and later continue exactly where they stopped:
 * - the shuffled order of the questions,
 * - which question they were on and whether the round was over,
 * - whether Premium is unlocked (for now only the simulated test unlock).
 */
class ProgressStore(context: Context) {

    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    /** The saved round, rebuilt with today's questions; null if nothing was saved yet. */
    fun load(pool: List<Question>): GameSession? {
        val ids = prefs.getString(KEY_ORDER, null)
            ?.split(SEPARATOR)
            ?.filter { it.isNotBlank() }
            ?.takeIf { it.isNotEmpty() }
            ?: return null
        return GameSession.resume(
            savedIds = ids,
            savedIndex = prefs.getInt(KEY_INDEX, 0),
            savedFinished = prefs.getBoolean(KEY_FINISHED, false),
            pool = pool,
        )
    }

    fun save(session: GameSession) {
        prefs.edit {
            putString(KEY_ORDER, session.questions.joinToString(SEPARATOR) { it.id })
            putInt(KEY_INDEX, session.index)
            putBoolean(KEY_FINISHED, session.finished)
        }
    }

    var premiumUnlocked: Boolean
        get() = prefs.getBoolean(KEY_PREMIUM, false)
        set(value) = prefs.edit { putBoolean(KEY_PREMIUM, value) }

    private companion object {
        const val KEY_ORDER = "order"
        const val KEY_INDEX = "index"
        const val KEY_FINISHED = "finished"
        const val KEY_PREMIUM = "premium_unlocked"
        const val SEPARATOR = ","
    }
}
