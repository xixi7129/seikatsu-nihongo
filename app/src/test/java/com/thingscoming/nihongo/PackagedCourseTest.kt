package com.thingscoming.nihongo

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PackagedCourseTest {
    private val assets = File("src/main/assets")

    @Test
    fun theThreeScenesHaveFivePlayableTopicsEach() {
        val course = Course.parse(assets.resolve("content.json").readText())
        assertEquals(listOf("shopping", "restaurant", "transit"), course.scenes.map { it.id })
        assertEquals(listOf(5, 5, 5), course.scenes.map { it.topics.size })

        val expectedClips = course.topics.flatMap { topic ->
            assertEquals(topic.id, course.topic(topic.id)?.id)
            assertEquals(3, topic.question.choices.size)
            listOf(topic.dialogueAudioPath, topic.promptAudioPath, topic.answerAudioPath)
        }

        assertEquals(45, expectedClips.distinct().size)
        for (path in expectedClips) {
            val clip = assets.resolve(path)
            assertTrue("Missing or empty voice clip: $path", clip.isFile && clip.length() > 0)
        }
        val actual = assets.resolve("audio").listFiles().orEmpty()
            .filter { it.extension == "mp3" }.map { "audio/${it.name}" }.toSet()
        assertEquals(expectedClips.toSet(), actual)
    }
}
