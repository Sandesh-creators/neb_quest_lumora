package com.lumora.learning.data.supabase

data class Profile(
    val id: String,
    val fullName: String,
    val email: String,
    val role: String,
    val approvalStatus: String,
    val gradeLevel: String = "",
    val qualifications: String = "",
    val rejectionReason: String = "",
    val requestedSubjects: List<String> = emptyList()
)

data class Subject(
    val id: String,
    val slug: String,
    val name: String,
    val colorHex: String = "#3B82F6",
    val description: String = "",
    val isActive: Boolean = true
)

data class Lesson(
    val id: String,
    val subjectId: String,
    val chapterTitle: String,
    val summary: String = "",
    val contentMarkdown: String = "",
    val keyConcepts: List<String> = emptyList(),
    val examples: List<String> = emptyList(),
    val orderIndex: Int = 0,
    val isPublished: Boolean = false,
    val estimatedMinutes: Int = 20,
    val difficulty: String = "beginner",
    val updatedAt: String = ""
)

data class StudyMaterial(
    val id: String,
    val lessonId: String?,
    val subjectId: String,
    val title: String,
    val materialType: String, // pdf|image|document|link|note|markdown
    val storagePath: String = "",
    val externalUrl: String = "",
    val noteText: String = "",
    val isRequired: Boolean = false,
    val fileSizeBytes: Long = 0,
    val updatedAt: String = "",
    val isPublished: Boolean = true,
    // AI PDF -> Markdown conversion pipeline metadata
    val convertedMdPath: String = "",
    val conversionStatus: String = "none", // none|queued|processing|needs_review|approved|failed
    val conversionError: String = "",
    val sourceMaterialId: String? = null
)

data class LessonProgress(
    val lessonId: String,
    val readCompleted: Boolean = false,
    val completedMaterialIds: List<String> = emptyList(),
    val unlockedQuiz: Boolean = false
)

data class Announcement(
    val id: String,
    val subjectId: String?,
    val title: String,
    val body: String,
    val createdAt: String = ""
)
