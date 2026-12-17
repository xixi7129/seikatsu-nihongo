package com.thingscoming.nihongo

import android.content.res.AssetManager
import org.json.JSONArray
import org.json.JSONObject

data class Course(val scenes: List<Scene>) {
    val topics: List<Topic> = scenes.flatMap { it.topics }

    init {
        require(scenes.isNotEmpty()) { "The course must contain at least one scene." }
        require(scenes.map { it.id }.toSet().size == scenes.size) { "Scene IDs must be unique." }
        require(topics.map { it.id }.toSet().size == topics.size) { "Topic IDs must be unique." }
    }

    fun topic(topicId: String): Topic? = topics.firstOrNull { it.id == topicId }

    fun sceneForTopic(topicId: String): Scene? = scenes.firstOrNull { scene ->
        scene.topics.any { it.id == topicId }
    }

    companion object {
        fun load(assets: AssetManager): Course = assets.open("content.json").bufferedReader().use { reader ->
            parse(reader.readText())
        }

        fun parse(text: String): Course {
            val root = JSONObject(text)
            return Course(root.getJSONArray("scenes").objects(::readScene))
        }
    }
}

data class Scene(val id: String, val title: String, val topics: List<Topic>)

data class Topic(
    val id: String,
    val title: String,
    val context: String,
    val dialogue: List<DialogueLine>,
    val question: Question,
) {
    val dialogueAudioPath: String get() = "audio/$id-dialogue.mp3"
    val promptAudioPath: String get() = "audio/$id-prompt.mp3"
    val answerAudioPath: String get() = "audio/$id-answer.mp3"
}

data class DialogueLine(val speaker: String, val ja: String, val zh: String)

data class Question(
    val prompt: String,
    val intent: String,
    val choices: List<String>,
    val correctIndex: Int,
    val answerZh: String,
) {
    val correctAnswer: String get() = choices[correctIndex]
}

private fun readScene(json: JSONObject): Scene {
    val id = json.readId()
    val topics = json.getJSONArray("topics").objects(::readTopic)
    require(topics.isNotEmpty()) { "Scene $id must contain at least one topic." }
    return Scene(id, json.readText("title"), topics)
}

private fun readTopic(json: JSONObject): Topic {
    val id = json.readId()
    val dialogue = json.getJSONArray("dialogue").objects { line ->
        DialogueLine(line.readText("speaker"), line.readText("ja"), line.readText("zh"))
    }
    require(dialogue.isNotEmpty()) { "Topic $id must contain dialogue." }
    return Topic(
        id = id,
        title = json.readText("title"),
        context = json.readText("context"),
        dialogue = dialogue,
        question = readQuestion(id, json.getJSONObject("question")),
    )
}

private fun readQuestion(topicId: String, json: JSONObject): Question {
    val jsonChoices = json.getJSONArray("choices")
    val choices = List(jsonChoices.length()) { jsonChoices.getString(it) }
    val correctIndex = json.getInt("correctIndex")
    require(choices.size >= 2 && choices.none { it.isBlank() } && choices.distinct().size == choices.size) {
        "Topic $topicId must contain distinct, nonempty answer choices."
    }
    require(correctIndex in choices.indices) { "Topic $topicId has an invalid correct answer index." }
    return Question(
        prompt = json.readText("prompt"),
        intent = json.readText("intent"),
        choices = choices,
        correctIndex = correctIndex,
        answerZh = json.readText("answerZh"),
    )
}

private val contentIdPattern = Regex("[a-z0-9][a-z0-9_-]*")

private fun JSONObject.readId(): String = readText("id").also { id ->
    require(contentIdPattern.matches(id)) { "Invalid content ID: $id" }
}

private fun JSONObject.readText(key: String): String = getString(key).also { text ->
    require(text.isNotBlank() && !isNull(key)) { "Content field $key must not be empty." }
}

private fun <T> JSONArray.objects(transform: (JSONObject) -> T): List<T> =
    List(length()) { index -> transform(getJSONObject(index)) }
