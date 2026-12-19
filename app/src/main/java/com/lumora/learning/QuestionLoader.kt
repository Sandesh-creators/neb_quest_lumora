package com.lumora.learning

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import kotlin.random.Random

class QuestionLoader(private val context: Context) {

    private var allQuestions: List<QuestionItem> = emptyList()

    // Maps display subject names to JSON subject values
    private fun normalizeSubject(subject: String): String {
        return when (subject.lowercase()) {
            "physics" -> "physics"
            "mathematics", "math", "maths" -> "math"
            "chemistry" -> "chemistry"
            "biology" -> "biology"
            else -> subject.lowercase()
        }
    }

    fun loadQuestions(): List<QuestionItem> {
        if (allQuestions.isNotEmpty()) return allQuestions

        val questions = mutableListOf<QuestionItem>()
        try {
            val jsonString = context.assets.open("questions.json").bufferedReader().use { it.readText() }
            val array = JSONArray(jsonString)

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)

                val id = obj.optString("id", "")
                val subject = obj.optString("subject", "")
                val badge = obj.optString("badge", "")
                val mode = obj.optString("mode", "")
                val prompt = obj.optString("prompt", "")
                val visualType = obj.optString("visualType", null)
                val formula = obj.optString("formula", null)
                val hint = obj.optString("hint", null)

                // Parse steps
                val steps = mutableListOf<QuestionStep>()
                val stepsArray = obj.optJSONArray("steps")
                if (stepsArray != null) {
                    for (j in 0 until stepsArray.length()) {
                        val stepObj = stepsArray.getJSONObject(j)
                        steps.add(QuestionStep(
                            stepObj.optString("title", ""),
                            stepObj.optString("detail", "")
                        ))
                    }
                }

                // Parse options
                val options = mutableListOf<QuestionOption>()
                val optionsArray = obj.optJSONArray("options")
                if (optionsArray != null) {
                    for (j in 0 until optionsArray.length()) {
                        val optObj = optionsArray.getJSONObject(j)
                        options.add(QuestionOption(
                            optObj.optString("label", ""),
                            optObj.optBoolean("correct", false),
                            optObj.optString("rationale", "")
                        ))
                    }
                }

                questions.add(QuestionItem(
                    id, subject, badge, mode, prompt,
                    visualType, formula, steps, hint, options
                ))
            }
        } catch (e: Exception) {
            Log.e("QuestionLoader", "Error loading questions", e)
        }

        allQuestions = questions
        return questions
    }

    fun getQuestionsForSubject(subject: String): List<QuestionItem> {
        val normalized = normalizeSubject(subject)
        return allQuestions.filter { normalizeSubject(it.subject) == normalized }
    }

    fun getShuffledQuestions(subject: String, count: Int): List<QuestionItem> {
        val subjectQuestions = getQuestionsForSubject(subject)
        if (subjectQuestions.isEmpty()) {
            return emptyList()
        }
        val shuffled = subjectQuestions.toMutableList()
        shuffled.shuffle()
        return shuffled.take(count.coerceAtMost(shuffled.size))
    }

    fun getAvailableSubjects(): List<String> {
        return listOf("Physics", "Mathematics", "Chemistry", "Biology")
    }

    companion object {
        fun mapToDisplaySubject(subject: String): String {
            return when (subject.lowercase()) {
                "physics" -> "Physics"
                "math", "maths", "mathematics" -> "Mathematics"
                "chemistry" -> "Chemistry"
                "biology" -> "Biology"
                else -> subject.capitalize()
            }
        }
    }
}
