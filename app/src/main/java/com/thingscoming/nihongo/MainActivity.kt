package com.thingscoming.nihongo

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.io.IOException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var playback: AssetPlayback

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val navigationScrim = 0xFFFFF9F1.toInt()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(0, navigationScrim),
            navigationBarStyle = SystemBarStyle.light(navigationScrim, navigationScrim),
        )
        playback = AssetPlayback(applicationContext)
        val course = runCatching { Course.load(assets) }.getOrNull()
        val model = course?.let { loadedCourse ->
            ViewModelProvider(this, viewModelFactory {
                initializer { StudySession(loadedCourse, StudyProgressStore(applicationContext)) }
            })[StudySession::class.java]
        }

        setContent {
            StudyTheme {
                if (model == null) {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        Box(Modifier.fillMaxSize().safeDrawingPadding(), Alignment.Center) {
                            Text("课程无法打开，请重新安装应用。")
                        }
                    }
                } else {
                    LaunchedEffect(model.message) {
                        model.message?.let { Toast.makeText(this@MainActivity, it, Toast.LENGTH_SHORT).show() }
                        model.clearMessage()
                    }
                    StudyApp(model, playback)
                }
            }
        }
    }

    override fun onStop() {
        playback.stop()
        super.onStop()
    }
}

@Composable
private fun StudyApp(model: StudySession, playback: AssetPlayback) {
    val progress by model.progress.collectAsStateWithLifecycle()
    val screen = model.screen
    val play = playback::toggle
    val back = model::back

    BackHandler(enabled = screen != StudyScreen.Home || model.saving, onBack = back)
    DisposableEffect(screen) { onDispose { playback.stop() } }

    key(screen) {
        when (screen) {
            StudyScreen.Home -> HomeScreen(
                course = model.course, progress = progress,
                onContinue = { progress.bookmark?.let(model::resume) },
                onWrong = model::wrongList, onScene = model::showScene, onAbout = model::about,
            )
            is StudyScreen.SceneMenu -> SceneScreen(
                screen.scene, progress, model::learn, model::practice, back,
            )
            is StudyScreen.Lesson -> {
                val next = nextTopic(screen.scene, screen.topic)
                LearnScreen(screen.scene, screen.topic, playback.state, play,
                    next?.let { topic -> { model.learn(topic.id) } }, back)
            }
            is StudyScreen.Quiz -> QuizScreen(
                screen.scene, screen.topic, playback.state, model.saving, play, model::answer, back,
            )
            is StudyScreen.Feedback -> FeedbackScreen(
                screen.scene, screen.topic, screen.selectedIndex, playback.state,
                nextTopic(screen.scene, screen.topic) != null, play, model::nextQuestion, back,
            )
            is StudyScreen.Completion -> CompletionScreen(screen.scene, model::wrongList, back)
            is StudyScreen.WrongList -> WrongListScreen(model.course, progress, model::showWrong, back)
            is StudyScreen.WrongDetail -> WrongDetailScreen(
                screen.scene, screen.topic, playback.state, play, back,
            )
            StudyScreen.About -> AboutScreen(back)
        }
    }
}

private sealed interface StudyScreen {
    data object Home : StudyScreen
    data class SceneMenu(val scene: Scene) : StudyScreen
    data class Lesson(val scene: Scene, val topic: Topic) : StudyScreen
    data class Quiz(val scene: Scene, val topic: Topic) : StudyScreen
    data class Feedback(val scene: Scene, val topic: Topic, val selectedIndex: Int) : StudyScreen
    data class Completion(val scene: Scene) : StudyScreen
    data class WrongList(val origin: Completion? = null) : StudyScreen
    data class WrongDetail(val scene: Scene, val topic: Topic, val origin: WrongList) : StudyScreen
    data object About : StudyScreen
}

private class StudySession(val course: Course, private val store: StudyProgressStore) : ViewModel() {
    val progress = store.progress.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StudyProgress())
    var screen by mutableStateOf<StudyScreen>(StudyScreen.Home)
        private set
    var saving by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    fun showScene(id: String) {
        course.scenes.firstOrNull { it.id == id }?.let { goTo(StudyScreen.SceneMenu(it)) }
    }

    fun resume(bookmark: StudyBookmark) = when (bookmark.mode) {
        StudyMode.LEARN -> learn(bookmark.topicId)
        StudyMode.PRACTICE -> practice(bookmark.topicId)
        StudyMode.FEEDBACK -> resumeFeedback(bookmark)
    }

    private fun resumeFeedback(bookmark: StudyBookmark) {
        val topic = course.topic(bookmark.topicId) ?: return
        val scene = course.sceneForTopic(topic.id) ?: return
        val choice = bookmark.selectedIndex
        if (choice != null && choice in topic.question.choices.indices) {
            goTo(StudyScreen.Feedback(scene, topic, choice))
        } else {
            practice(topic.id)
        }
    }

    fun learn(id: String) {
        val topic = course.topic(id) ?: return
        val scene = course.sceneForTopic(id) ?: return
        saveAndShow(StudyScreen.Lesson(scene, topic)) { store.openLesson(id) }
    }

    fun practice(id: String) {
        val topic = course.topic(id) ?: return
        val scene = course.sceneForTopic(id) ?: return
        saveAndShow(StudyScreen.Quiz(scene, topic)) {
            store.rememberBookmark(StudyBookmark(id, StudyMode.PRACTICE))
        }
    }

    fun answer(index: Int) {
        val quiz = screen as? StudyScreen.Quiz ?: return
        if (index !in quiz.topic.question.choices.indices) return
        saveAndShow(StudyScreen.Feedback(quiz.scene, quiz.topic, index)) {
            store.submitAnswer(quiz.topic.id, index, index == quiz.topic.question.correctIndex)
        }
    }

    fun nextQuestion() {
        val feedback = screen as? StudyScreen.Feedback ?: return
        val next = nextTopic(feedback.scene, feedback.topic)
        if (next == null) {
            saveAndShow(StudyScreen.Completion(feedback.scene)) { store.rememberBookmark(null) }
        } else {
            practice(next.id)
        }
    }

    fun wrongList() = goTo(StudyScreen.WrongList(screen as? StudyScreen.Completion))

    fun showWrong(id: String) {
        val origin = screen as? StudyScreen.WrongList ?: return
        val topic = course.topic(id) ?: return
        val scene = course.sceneForTopic(id) ?: return
        goTo(StudyScreen.WrongDetail(scene, topic, origin))
    }

    fun about() = goTo(StudyScreen.About)

    fun back() = goTo(when (val current = screen) {
        StudyScreen.Home, is StudyScreen.SceneMenu, StudyScreen.About -> StudyScreen.Home
        is StudyScreen.WrongList -> current.origin ?: StudyScreen.Home
        is StudyScreen.Lesson -> StudyScreen.SceneMenu(current.scene)
        is StudyScreen.Quiz -> StudyScreen.SceneMenu(current.scene)
        is StudyScreen.Feedback -> StudyScreen.SceneMenu(current.scene)
        is StudyScreen.Completion -> StudyScreen.SceneMenu(current.scene)
        is StudyScreen.WrongDetail -> current.origin
    })

    fun clearMessage() {
        message = null
    }

    private fun goTo(destination: StudyScreen) {
        if (!saving) screen = destination
    }

    private fun saveAndShow(destination: StudyScreen, write: suspend () -> Unit) {
        if (saving) return
        saving = true
        viewModelScope.launch {
            try {
                write()
                screen = destination
            } catch (_: IOException) {
                message = "暂时无法保存学习记录，请重试。"
            } finally {
                saving = false
            }
        }
    }
}

private fun nextTopic(scene: Scene, topic: Topic): Topic? {
    val index = scene.topics.indexOfFirst { it.id == topic.id }
    return if (index < 0) null else scene.topics.getOrNull(index + 1)
}
