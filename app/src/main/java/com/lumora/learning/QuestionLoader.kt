package com.lumora.learning

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

class QuestionLoader(private val context: Context) {

    private var allQuestions: List<QuestionItem> = emptyList()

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
        val questions = try {
            val jsonString = context.assets.open("questions.json").bufferedReader().use { it.readText() }
            parseQuestions(jsonString)
        } catch (e: Exception) {
            Log.e("QuestionLoader", "Error loading questions", e)
            emptyList()
        }
        allQuestions = questions
        return questions
    }

    fun getQuestionsForSubject(subject: String): List<QuestionItem> {
        val source = if (allQuestions.isNotEmpty()) allQuestions else loadQuestions()
        val normalized = normalizeSubject(subject)
        return source.filter { normalizeSubject(it.subject) == normalized }
    }

    fun getShuffledQuestions(subject: String, count: Int): List<QuestionItem> {
        val subjectQuestions = getQuestionsForSubject(subject)
        if (subjectQuestions.isEmpty()) return emptyList()
        val shuffled = subjectQuestions.toMutableList()
        shuffled.shuffle()
        return shuffled.take(count.coerceAtMost(shuffled.size))
    }

    fun getAvailableSubjects(): List<String> = listOf("Physics", "Mathematics", "Chemistry", "Biology")

    companion object {
        fun mapToDisplaySubject(subject: String): String {
            return when (subject.lowercase()) {
                "physics" -> "Physics"
                "math", "maths", "mathematics" -> "Mathematics"
                "chemistry" -> "Chemistry"
                "biology" -> "Biology"
                else -> subject.replaceFirstChar { it.uppercase() }
            }
        }

        fun parseQuestions(jsonString: String): List<QuestionItem> {
            val questions = mutableListOf<QuestionItem>()
            try {
                val array = JSONArray(jsonString)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val steps = mutableListOf<QuestionStep>()
                    obj.optJSONArray("steps")?.let { stepsArr ->
                        for (j in 0 until stepsArr.length()) {
                            val s = stepsArr.getJSONObject(j)
                            steps.add(QuestionStep(s.optString("title", ""), s.optString("detail", "")))
                        }
                    }
                    val options = mutableListOf<QuestionOption>()
                    obj.optJSONArray("options")?.let { optArr ->
                        for (j in 0 until optArr.length()) {
                            val o = optArr.getJSONObject(j)
                            options.add(QuestionOption(o.optString("label", ""), o.optBoolean("correct", false), o.optString("rationale", "")))
                        }
                    }
                    if (options.isNotEmpty()) {
                        questions.add(QuestionItem(
                            id = obj.optString("id", ""),
                            subject = obj.optString("subject", ""),
                            badge = obj.optString("badge", ""),
                            mode = obj.optString("mode", ""),
                            prompt = obj.optString("prompt", ""),
                            visualType = obj.optString("visualType", "").ifBlank { null },
                            formula = obj.optString("formula", "").ifBlank { null },
                            steps = steps,
                            hint = obj.optString("hint", "").ifBlank { null },
                            options = options
                        ))
                    }
                }
            } catch (e: Exception) {
                Log.e("QuestionLoader", "Error parsing questions", e)
            }
            return questions
        }
    }
}
