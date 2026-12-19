package com.lumora.learning

data class QuestionOption(
    val label: String,
    val correct: Boolean,
    val rationale: String
)

data class QuestionStep(
    val title: String,
    val detail: String
)

data class QuestionItem(
    val id: String,
    val subject: String,
    val badge: String,
    val mode: String,
    val prompt: String,
    val visualType: String?,
    val formula: String?,
    val steps: List<QuestionStep>,
    val hint: String?,
    val options: List<QuestionOption>
)

data class LessonChapter(
    val subject: String,
    val chapter: String,
    val description: String,
    val keyConcepts: List<String>,
    val examples: List<String>
)
