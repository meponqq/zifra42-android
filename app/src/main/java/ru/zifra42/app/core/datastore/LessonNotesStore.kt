package ru.zifra42.app.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.lessonNotesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zifra_lesson_notes",
)

/** Builds a deterministic, collision-resistant key for a lesson note. */
fun lessonNoteKey(date: LocalDate, pairNumber: Int, discipline: String): String {
    val cleanTitle = discipline.trim().lowercase().replace(Regex("\\s+"), " ").take(80)
    return "note|$date|$pairNumber|$cleanTitle"
}

/**
 * Lightweight local storage for personal student notes attached to lessons.
 * Kept in its own Preferences DataStore so notes never interfere with appearance settings.
 */
class LessonNotesStore(private val context: Context) {
    val notes: Flow<Map<String, String>> = context.lessonNotesDataStore.data.map { prefs ->
        buildMap {
            for ((key, value) in prefs.asMap()) {
                if (key.name.startsWith("note|") && value is String && value.isNotBlank()) {
                    put(key.name, value)
                }
            }
        }
    }

    suspend fun setNote(noteKey: String, text: String) {
        val cleaned = text.trim()
        val prefKey = stringPreferencesKey(noteKey)
        context.lessonNotesDataStore.edit { prefs ->
            if (cleaned.isEmpty()) prefs.remove(prefKey)
            else prefs[prefKey] = cleaned.take(500)
        }
    }

    suspend fun clearAll() {
        context.lessonNotesDataStore.edit { it.clear() }
    }
}
