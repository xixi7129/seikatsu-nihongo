package com.thingscoming.nihongo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Paper = Color(0xFFFFF9F1)
private val Card = Color(0xFFFFFDF9)
private val Ink = Color(0xFF172E28)
private val Muted = Color(0xFF56635B)
private val Action = Color(0xFFAB442F)
private val Line = Color(0xFFE6DCD0)
private val Sage = Color(0xFFE7EFE3)
private val Apricot = Color(0xFFF6E5DC)
private val Indigo = Color(0xFFE8EAF4)
private val InverseMuted = Color(0xFFD4E1D6)
private val LargeCard = RoundedCornerShape(26.dp)
private val SmallCard = RoundedCornerShape(18.dp)
private val Chinese = LocaleList(Locale("zh-CN"))
private val Japanese = LocaleList(Locale("ja-JP"))

private val StudyColors = lightColorScheme(
    primary = Action,
    onPrimary = Color.White,
    secondary = Ink,
    onSecondary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = Sage,
    onSurfaceVariant = Muted,
    outline = Line,
)

private val StudyTypography = Typography(
    headlineLarge = chineseStyle(34, 43, FontWeight.Bold),
    headlineMedium = chineseStyle(28, 37, FontWeight.Bold),
    titleLarge = chineseStyle(22, 31, FontWeight.Bold),
    titleMedium = chineseStyle(17, 25, FontWeight.SemiBold),
    bodyLarge = chineseStyle(16, 25),
    bodyMedium = chineseStyle(14, 22),
    labelLarge = chineseStyle(15, 22, FontWeight.SemiBold),
    labelMedium = chineseStyle(13, 20, FontWeight.Medium),
)

private fun chineseStyle(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontSize = size.sp, lineHeight = lineHeight.sp, fontWeight = weight, localeList = Chinese)

@Composable
fun StudyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = StudyColors, typography = StudyTypography, content = content)
}

@Composable
fun HomeScreen(
    course: Course,
    progress: StudyProgress,
    onContinue: () -> Unit,
    onWrong: () -> Unit,
    onScene: (String) -> Unit,
    onAbout: () -> Unit,
) {
    val bookmark = progress.bookmark
    val bookmarkedTopic = bookmark?.let { course.topic(it.topicId) }
    val bookmarkedScene = bookmarkedTopic?.let { course.sceneForTopic(it.id) }
    val wrongCount = course.topics.count { it.id in progress.wrongTopicIds }
    StudyPage {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Emblem(Glyph.Talk, Sage, Ink, 46)
            Text(
                "生活日语",
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
            )
            TextButton(onClick = onAbout) { Text("关于", color = Muted) }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = LargeCard,
            color = Ink,
            contentColor = Color.White,
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("继续上次", style = MaterialTheme.typography.titleLarge)
                if (bookmark != null && bookmarkedTopic != null && bookmarkedScene != null) {
                    Text(
                        "${bookmarkedScene.title} · ${bookmarkedTopic.title}",
                        color = InverseMuted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(onClick = onContinue, shape = SmallCard) {
                        Text(if (bookmark.mode == StudyMode.LEARN) "继续学表达" else "继续做练习")
                    }
                } else {
                    Text("开始一个场景后可在这里继续。", color = InverseMuted, style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = onContinue,
                        enabled = false,
                        shape = SmallCard,
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = Color(0xFF344B43),
                            disabledContentColor = InverseMuted,
                        ),
                    ) { Text("继续学习") }
                }
            }
        }

        NavigationCard(
            title = "错题复习",
            subtitle = if (wrongCount == 0) "暂无错题" else "$wrongCount 道错题",
            glyph = Glyph.Book,
            color = Card,
            emblemColor = Apricot,
            onClick = onWrong,
        )

        Text("生活场景", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            course.scenes.forEach { scene ->
                val look = scene.look()
                val learned = scene.topics.count { it.id in progress.seenDialogueIds }
                val answered = scene.topics.count { it.id in progress.answeredTopicIds }
                NavigationCard(
                    title = scene.title,
                    subtitle = "已学 $learned/${scene.topics.size} · 已练 $answered/${scene.topics.size}",
                    glyph = look.glyph,
                    color = look.background,
                    emblemColor = look.emblem,
                    onClick = { onScene(scene.id) },
                )
            }
        }
    }
}

@Composable
fun SceneScreen(
    scene: Scene,
    progress: StudyProgress,
    onLearn: (String) -> Unit,
    onPractice: (String) -> Unit,
    onBack: () -> Unit,
) {
    var practice by rememberSaveable(scene.id) {
        val bookmark = progress.bookmark
        mutableStateOf(bookmark != null && bookmark.mode != StudyMode.LEARN && scene.topics.any { it.id == bookmark.topicId })
    }
    val completed = if (practice) progress.answeredTopicIds else progress.seenDialogueIds
    val count = scene.topics.count { it.id in completed }
    val look = scene.look()
    StudyPage {
        BackButton(onBack)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Emblem(look.glyph, look.emblem, Ink, 52)
            Text(scene.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        }

        ModeSelector(practice = practice, onMode = { practice = it })
        Text("已${if (practice) "练" else "学"} $count / ${scene.topics.size}", color = Muted)

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            scene.topics.forEach { topic ->
                TopicRow(
                    topic = topic,
                    status = if (topic.id !in completed) null else if (practice) "已答" else "已学",
                    onClick = { if (practice) onPractice(topic.id) else onLearn(topic.id) },
                )
            }
        }
    }
}

@Composable
fun LearnScreen(
    scene: Scene,
    topic: Topic,
    playback: PlaybackState,
    onPlay: (String) -> Unit,
    onNext: (() -> Unit)?,
    onBack: () -> Unit,
) = key(topic.id) {
    StudyPage {
        ScreenHeader(topic.title, scene.title, onBack)
        Surface(color = scene.look().background, contentColor = Ink, shape = LargeCard) {
            Column(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(topic.context, style = MaterialTheme.typography.titleMedium)
                AudioControl(topic.dialogueAudioPath, "完整对话", playback, onPlay)
            }
        }
        Surface(color = Card, shape = LargeCard, border = BorderStroke(1.dp, Line)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                topic.dialogue.forEachIndexed { index, line ->
                    if (index > 0) HorizontalDivider(color = Line)
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(line.speaker, color = Action, style = MaterialTheme.typography.labelMedium)
                        JapaneseText(line.ja, prominent = true)
                        Text(line.zh, color = Muted, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        if (onNext != null) PrimaryAction("下一段对话", onNext)
    }
}

@Composable
fun QuizScreen(
    scene: Scene,
    topic: Topic,
    playback: PlaybackState,
    isSaving: Boolean,
    onPlay: (String) -> Unit,
    onAnswer: (Int) -> Unit,
    onBack: () -> Unit,
) = key(topic.id) {
    var transcriptVisible by rememberSaveable(topic.id) { mutableStateOf(false) }
    val question = topic.question
    StudyPage {
        ScreenHeader(topic.title, scene.title, onBack)
        Surface(color = scene.look().background, contentColor = Ink, shape = LargeCard) {
            Column(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("情境", style = MaterialTheme.typography.labelMedium)
                Text(question.intent, style = MaterialTheme.typography.bodyLarge)
                AudioControl(topic.promptAudioPath, "题干", playback, onPlay)
                TextButton(onClick = { transcriptVisible = !transcriptVisible }) {
                    Text(if (transcriptVisible) "收起日语原句" else "查看日语原句")
                }
                if (transcriptVisible) JapaneseText(question.prompt, prominent = true)
            }
        }
        Text("选一句合适的回答", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            question.choices.forEachIndexed { index, choice ->
                Surface(
                    onClick = { onAnswer(index) },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth(),
                    color = Card,
                    shape = SmallCard,
                    border = BorderStroke(1.dp, Line),
                ) {
                    Row(
                        Modifier.heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        JapaneseText(choice, modifier = Modifier.weight(1f))
                        DrawGlyph(Glyph.Chevron, tint = Muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (isSaving) Text("正在保存…", color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun FeedbackScreen(
    scene: Scene,
    topic: Topic,
    selectedIndex: Int,
    playback: PlaybackState,
    hasNext: Boolean,
    onPlay: (String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
) = key(topic.id) {
    val correct = topic.question.correctIndex == selectedIndex
    StudyPage {
        ScreenHeader(topic.title, scene.title, onBack)
        Surface(color = if (correct) Sage else Apricot, contentColor = Ink, shape = LargeCard) {
            Column(
                Modifier.fillMaxWidth().padding(19.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    if (correct) "答对了" else "答错了",
                    Modifier.semantics { heading() },
                    color = if (correct) Ink else Action,
                    style = MaterialTheme.typography.titleLarge,
                )
                if (!correct) {
                    topic.question.choices.getOrNull(selectedIndex)?.let { answer ->
                        Text("你的回答", color = Muted, style = MaterialTheme.typography.labelMedium)
                        JapaneseText(answer)
                    }
                }
            }
        }
        ModelAnswer(topic, playback, onPlay)
        PrimaryAction(if (hasNext) "下一题" else "完成练习", onNext)
    }
}

@Composable
fun CompletionScreen(scene: Scene, onWrong: () -> Unit, onBack: () -> Unit) {
    StudyPage {
        BackButton(onBack)
        Surface(color = scene.look().background, contentColor = Ink, shape = LargeCard) {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Emblem(Glyph.Check, scene.look().emblem, Ink, 48)
                Text("练习完成", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                Text(scene.title, color = Muted, style = MaterialTheme.typography.bodyLarge)
            }
        }
        PrimaryAction("返回场景", onBack)
        OutlinedButton(
            onClick = onWrong,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            shape = SmallCard,
            border = BorderStroke(1.dp, Line),
        ) { Text("查看错题") }
    }
}

@Composable
fun WrongListScreen(course: Course, progress: StudyProgress, onTopic: (String) -> Unit, onBack: () -> Unit) {
    val hasWrongTopics = course.topics.any { it.id in progress.wrongTopicIds }
    StudyPage {
        ScreenHeader("错题复习", null, onBack)
        if (!hasWrongTopics) {
            Surface(color = Sage, contentColor = Ink, shape = LargeCard) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("暂无错题", style = MaterialTheme.typography.titleLarge)
                    Text("答错的题会保存在这里。", color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            course.scenes.forEach { scene ->
                val topics = scene.topics.filter { it.id in progress.wrongTopicIds }
                if (topics.isNotEmpty()) {
                    Text(scene.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        topics.forEach { topic -> TopicRow(topic, status = null, onClick = { onTopic(topic.id) }) }
                    }
                }
            }
        }
    }
}

@Composable
fun WrongDetailScreen(
    scene: Scene,
    topic: Topic,
    playback: PlaybackState,
    onPlay: (String) -> Unit,
    onBack: () -> Unit,
) = key(topic.id) {
    StudyPage {
        ScreenHeader(topic.title, scene.title, onBack)
        Surface(color = scene.look().background, contentColor = Ink, shape = LargeCard) {
            Column(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("原题", style = MaterialTheme.typography.titleMedium)
                Text(topic.question.intent, color = Muted, style = MaterialTheme.typography.bodyMedium)
                JapaneseText(topic.question.prompt, prominent = true)
                AudioControl(topic.promptAudioPath, "题干", playback, onPlay)
                HorizontalDivider(color = Line)
                Text("原题选项", color = Muted, style = MaterialTheme.typography.labelMedium)
                topic.question.choices.forEach { choice -> JapaneseText(choice) }
            }
        }
        ModelAnswer(topic, playback, onPlay)
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    StudyPage {
        ScreenHeader("关于", null, onBack)
        Surface(color = Sage, contentColor = Ink, shape = LargeCard) {
            Column(
                Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Emblem(Glyph.Talk, Color(0xFFD5E5D3), Ink, 46)
                Text("生活日语", style = MaterialTheme.typography.titleLarge)
                Text("通过短对话学习超市便利店、餐厅和乘车时的实用日语。", color = Muted)
            }
        }
        Surface(color = Card, shape = SmallCard, border = BorderStroke(1.dp, Line)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("应用源码：MIT 许可证", style = MaterialTheme.typography.bodyLarge)
                HorizontalDivider(color = Line)
                Text("日语配音：VOICEVOX Nemo", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun StudyPage(content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = Paper, contentColor = Ink) {
        Box(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 21.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun ScreenHeader(title: String, subtitle: String?, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BackButton(onBack)
        Column(Modifier.weight(1f)) {
            if (subtitle != null) Text(subtitle, color = Muted, style = MaterialTheme.typography.labelMedium)
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    IconButton(
        onClick = onBack,
        modifier = Modifier.size(48.dp).background(Card, CircleShape)
            .semantics { contentDescription = "返回" },
    ) { DrawGlyph(Glyph.Back) }
}

@Composable
private fun ModeSelector(practice: Boolean, onMode: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFFF1E8DC), SmallCard).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(false to "学表达", true to "做练习").forEach { (value, label) ->
            val selected = practice == value
            val shape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier.weight(1f).heightIn(min = 49.dp).clip(shape)
                    .background(if (selected) Ink else Color.Transparent)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onMode(value) })
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (selected) Color.White else Ink, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun NavigationCard(
    title: String,
    subtitle: String,
    glyph: Glyph,
    color: Color,
    emblemColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = SmallCard,
        color = color,
        contentColor = Ink,
        border = if (color == Card) BorderStroke(1.dp, Line) else null,
    ) {
        Row(
            Modifier.heightIn(min = 75.dp).padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Emblem(glyph, emblemColor, Ink, 44)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            DrawGlyph(Glyph.Chevron, tint = Muted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun TopicRow(topic: Topic, status: String?, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = SmallCard,
        color = Card,
        border = BorderStroke(1.dp, Line),
    ) {
        Row(
            Modifier.heightIn(min = 70.dp).padding(horizontal = 15.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(topic.title, style = MaterialTheme.typography.titleMedium)
                Text(topic.context, color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            if (status != null) Text(status, color = Muted, style = MaterialTheme.typography.labelMedium)
            DrawGlyph(Glyph.Chevron, tint = Muted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ModelAnswer(topic: Topic, playback: PlaybackState, onPlay: (String) -> Unit) {
    Surface(color = Card, shape = LargeCard, border = BorderStroke(1.dp, Line)) {
        Column(
            Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text("示范回答", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            JapaneseText(topic.question.correctAnswer, prominent = true)
            Text(topic.question.answerZh, color = Muted, style = MaterialTheme.typography.bodyLarge)
            AudioControl(topic.answerAudioPath, "示范回答", playback, onPlay)
        }
    }
}

@Composable
private fun AudioControl(path: String, clipName: String, playback: PlaybackState, onPlay: (String) -> Unit) {
    var requested by rememberSaveable(path) { mutableStateOf(false) }
    val playing = playback.currentPath == path && playback.isPlaying
    val loading = playback.currentPath == path && playback.isLoading
    val failed = playback.failedPath == path
    val label = when {
        loading -> "正在加载音频…"
        failed -> "重试播放$clipName"
        playing -> "暂停$clipName"
        playback.currentPath == path -> "继续播放$clipName"
        requested -> "重播$clipName"
        else -> "播放$clipName"
    }
    OutlinedButton(
        onClick = {
            requested = true
            onPlay(path)
        },
        enabled = !loading,
        modifier = Modifier.fillMaxWidth().heightIn(min = 49.dp),
        shape = SmallCard,
        border = BorderStroke(1.dp, if (failed) Action else Line),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Card, contentColor = Action),
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(17.dp), color = Action, strokeWidth = 2.dp)
        } else {
            DrawGlyph(if (playing) Glyph.Pause else Glyph.Play, tint = Action, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.size(8.dp))
        Text(label)
    }
}

@Composable
private fun JapaneseText(text: String, modifier: Modifier = Modifier, prominent: Boolean = false) {
    val style = if (prominent) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge
    Text(text, modifier, color = Ink, style = style.copy(localeList = Japanese))
}

@Composable
private fun PrimaryAction(text: String, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 51.dp), shape = SmallCard) { Text(text) }
}

private data class SceneLook(val background: Color, val emblem: Color, val glyph: Glyph)

private fun Scene.look(): SceneLook = when (id) {
    "shopping" -> SceneLook(Sage, Color(0xFFD5E5D3), Glyph.Bag)
    "restaurant" -> SceneLook(Apricot, Color(0xFFF1CDBE), Glyph.Bowl)
    else -> SceneLook(Indigo, Color(0xFFD8D9EE), Glyph.Train)
}

private enum class Glyph { Back, Chevron, Play, Pause, Check, Talk, Bag, Bowl, Train, Book }

@Composable
private fun Emblem(glyph: Glyph, background: Color, tint: Color, size: Int) {
    Box(Modifier.size(size.dp).background(background, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
        DrawGlyph(glyph, tint = tint)
    }
}

@Composable
private fun DrawGlyph(glyph: Glyph, tint: Color = Ink, modifier: Modifier = Modifier.size(23.dp)) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val width = 1.65f * u
        val stroke = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun point(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, point(x1, y1), point(x2, y2), width, StrokeCap.Round)

        fun shape(vararg points: Pair<Float, Float>, closed: Boolean = false, fill: Boolean = false) {
            val path = Path().apply {
                moveTo(points[0].first * u, points[0].second * u)
                points.drop(1).forEach { (x, y) -> lineTo(x * u, y * u) }
                if (closed) close()
            }
            if (fill) drawPath(path, tint) else drawPath(path, tint, style = stroke)
        }

        when (glyph) {
            Glyph.Back -> {
                shape(11f to 6f, 5f to 12f, 11f to 18f)
                line(5f, 12f, 20f, 12f)
            }
            Glyph.Chevron -> shape(9f to 5f, 15f to 12f, 9f to 19f)
            Glyph.Play -> shape(8f to 4f, 20f to 12f, 8f to 20f, closed = true, fill = true)
            Glyph.Pause -> {
                line(8f, 5f, 8f, 19f)
                line(16f, 5f, 16f, 19f)
            }
            Glyph.Check -> shape(5f to 12f, 10f to 17f, 20f to 7f)
            Glyph.Talk -> {
                shape(4f to 5f, 20f to 5f, 20f to 16f, 11f to 16f, 6f to 20f, 6f to 16f, 4f to 16f, closed = true)
                line(8f, 9f, 16f, 9f)
                line(8f, 12f, 13f, 12f)
            }
            Glyph.Bag -> {
                shape(5f to 8f, 19f to 8f, 20f to 21f, 4f to 21f, closed = true)
                drawArc(tint, 180f, 180f, false, point(8f, 3f), Size(8 * u, 9 * u), style = stroke)
            }
            Glyph.Bowl -> {
                drawArc(tint, 0f, 180f, false, point(3f, 5f), Size(18 * u, 14 * u), style = stroke)
                line(3f, 12f, 21f, 12f)
                line(9f, 21f, 15f, 21f)
                line(9f, 8f, 15f, 3f)
                line(13f, 8f, 19f, 3f)
            }
            Glyph.Train -> {
                drawRoundRect(tint, point(5f, 3f), Size(14 * u, 16 * u), CornerRadius(3 * u), style = stroke)
                line(5f, 12f, 19f, 12f)
                line(12f, 4f, 12f, 12f)
                drawCircle(tint, u, point(9f, 15.5f))
                drawCircle(tint, u, point(15f, 15.5f))
                line(8f, 19f, 6f, 22f)
                line(16f, 19f, 18f, 22f)
            }
            Glyph.Book -> {
                shape(5f to 4f, 19f to 4f, 19f to 20f, 5f to 20f, closed = true)
                line(8f, 4f, 8f, 20f)
                line(11f, 9f, 16f, 9f)
                line(11f, 13f, 15f, 13f)
            }
        }
    }
}
