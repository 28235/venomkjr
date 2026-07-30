package com.example.model

enum class TestStatus {
    PENDING,
    TESTING,
    MATCHED,
    EVALUATED,
    REJECTED
}

enum class MatchMode(val displayName: String) {
    CONTAINS("يحتوي على الكلمة"),
    EXACT("مطابقة تامة"),
    STARTS_WITH("يبدأ بـ"),
    AUTO_BEST("أفضل اختيار آلي")
}

data class TestedItem(
    val id: Int,
    val originalText: String,
    val status: TestStatus = TestStatus.PENDING,
    val matchScore: Float = 0f,
    val evaluationNotes: String = ""
)

data class LoadedFileInfo(
    val fileName: String,
    val totalLinesCount: Int,
    val isPreset: Boolean = false,
    val rawLines: List<String> = emptyList()
)
