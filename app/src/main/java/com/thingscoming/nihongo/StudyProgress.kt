package com.thingscoming.nihongo

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class StudyMode { LEARN, PRACTICE, FEEDBACK }

data class StudyBookmark(val topicId: String, val mode: StudyMode, val selectedIndex: Int? = null)

data class StudyProgress(
    val bookmark: StudyBookmark? = null,
    val seenDialogueIds: Set<String> = emptySet(),
    val answeredTopicIds: Set<String> = emptySet(),
    val wrongTopicIds: Set<String> = emptySet(),
)

private object LocalStudyPreferences {
    private var instance: DataStore<Preferences>? = null

    @Synchronized
    fun get(context: Context): DataStore<Preferences> = instance ?: PreferenceDataStoreFactory.create {
        context.noBackupFilesDir.resolve("study_progress.preferences_pb")
    }.also { instance = it }
}

class StudyProgressStore(context: Context) {
    private val store = LocalStudyPreferences.get(context.applicationContext)

    val progress: Flow<StudyProgress> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            StudyProgress(
                bookmark = preferences.readBookmark(),
                seenDialogueIds = preferences[seenDialoguesKey].orEmpty(),
                answeredTopicIds = preferences[answeredTopicsKey].orEmpty(),
                wrongTopicIds = preferences[wrongTopicsKey].orEmpty(),
            )
        }

    suspend fun rememberBookmark(bookmark: StudyBookmark?) {
        store.edit { it.writeBookmark(bookmark) }
    }

    suspend fun markLessonSeen(topicId: String) {
        store.edit { preferences ->
            preferences[seenDialoguesKey] = preferences[seenDialoguesKey].orEmpty() + topicId
        }
    }

    suspend fun openLesson(topicId: String) {
        store.edit { preferences ->
            preferences.writeBookmark(StudyBookmark(topicId, StudyMode.LEARN))
            preferences[seenDialoguesKey] = preferences[seenDialoguesKey].orEmpty() + topicId
        }
    }

    suspend fun submitAnswer(topicId: String, selectedIndex: Int, isCorrect: Boolean) {
        store.edit { preferences ->
            preferences[answeredTopicsKey] = preferences[answeredTopicsKey].orEmpty() + topicId
            if (!isCorrect) {
                preferences[wrongTopicsKey] = preferences[wrongTopicsKey].orEmpty() + topicId
            }
            val currentBookmark = preferences.readBookmark()
            if (currentBookmark == null || currentBookmark == StudyBookmark(topicId, StudyMode.PRACTICE)) {
                preferences.writeBookmark(StudyBookmark(topicId, StudyMode.FEEDBACK, selectedIndex))
            }
        }
    }
}

private val bookmarkTopicKey = stringPreferencesKey("bookmark_topic")
private val bookmarkModeKey = stringPreferencesKey("bookmark_mode")
private val bookmarkAnswerKey = intPreferencesKey("bookmark_answer")
private val seenDialoguesKey = stringSetPreferencesKey("seen_dialogues")
private val answeredTopicsKey = stringSetPreferencesKey("answered_topics")
private val wrongTopicsKey = stringSetPreferencesKey("wrong_topics")

private fun Preferences.readBookmark(): StudyBookmark? {
    val topicId = this[bookmarkTopicKey] ?: return null
    val mode = StudyMode.entries.firstOrNull { it.name == this[bookmarkModeKey] } ?: return null
    val selectedIndex = if (mode == StudyMode.FEEDBACK) this[bookmarkAnswerKey] else null
    return StudyBookmark(topicId, mode, selectedIndex)
}

private fun MutablePreferences.writeBookmark(bookmark: StudyBookmark?) {
    remove(bookmarkAnswerKey)
    if (bookmark == null) {
        remove(bookmarkTopicKey)
        remove(bookmarkModeKey)
    } else {
        this[bookmarkTopicKey] = bookmark.topicId
        this[bookmarkModeKey] = bookmark.mode.name
        bookmark.selectedIndex?.let { this[bookmarkAnswerKey] = it }
    }
}
