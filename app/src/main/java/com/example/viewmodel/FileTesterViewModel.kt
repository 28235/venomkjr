package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SampleFiles
import com.example.model.LoadedFileInfo
import com.example.model.MatchMode
import com.example.model.TestStatus
import com.example.model.TestedItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader

enum class AppScreen {
    WELCOME,
    MAIN
}

enum class FilterTab {
    ALL,
    MATCHED_ONLY,
    REJECTED_ONLY
}

data class UiState(
    val currentScreen: AppScreen = AppScreen.WELCOME,
    val loadedFile: LoadedFileInfo? = null,
    val items: List<TestedItem> = emptyList(),
    val currentIndex: Int = -1,
    val isTestingActive: Boolean = false,
    val isPaused: Boolean = false,
    val targetKeyword: String = "",
    val matchMode: MatchMode = MatchMode.CONTAINS,
    val testingSpeedMs: Long = 300L,
    val bestMatchedItem: TestedItem? = null,
    val filterTab: FilterTab = FilterTab.ALL,
    val errorMessage: String? = null
)

class FileTesterViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var testingJob: Job? = null

    init {
        // Load default preset so user immediately has sample data available
        loadPresetCandidateNames()
    }

    fun navigateTo(screen: AppScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
    }

    fun loadPresetCandidateNames() {
        val lines = SampleFiles.presetCandidateNames
        setLoadedLines("أسماء المرشحين التجريبية.txt", lines, isPreset = true)
    }

    fun loadPresetProducts() {
        val lines = SampleFiles.presetProductList
        setLoadedLines("دليل أسماء المنتجات.csv", lines, isPreset = true)
    }

    fun loadPresetCompanies() {
        val lines = SampleFiles.presetCompanyCodes
        setLoadedLines("أسماء وتراخيص الشركات.txt", lines, isPreset = true)
    }

    fun loadFromFileUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val lines = mutableListOf<String>()
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                        var line: String? = reader.readLine()
                        while (line != null) {
                            val trimmed = line.trim()
                            if (trimmed.isNotEmpty()) {
                                lines.add(trimmed)
                            }
                            line = reader.readLine()
                        }
                    }
                }

                val fileName = getFileNameFromUri(context, uri) ?: "ملف محمل.txt"
                if (lines.isEmpty()) {
                    _uiState.update { it.copy(errorMessage = "الملف المختار فارغ أو لا يحتوي على نصوص قابلة للقراءة.") }
                } else {
                    setLoadedLines(fileName, lines, isPreset = false)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "خطأ في قراءة الملف: ${e.localizedMessage}") }
            }
        }
    }

    private fun setLoadedLines(fileName: String, lines: List<String>, isPreset: Boolean) {
        stopTestingJob()
        val initialItems = lines.mapIndexed { index, text ->
            TestedItem(
                id = index + 1,
                originalText = text,
                status = TestStatus.PENDING,
                matchScore = 0f,
                evaluationNotes = "لم يتم الاختبار"
            )
        }

        val loadedInfo = LoadedFileInfo(
            fileName = fileName,
            totalLinesCount = lines.size,
            isPreset = isPreset,
            rawLines = lines
        )

        _uiState.update {
            it.copy(
                loadedFile = loadedInfo,
                items = initialItems,
                currentIndex = -1,
                isTestingActive = false,
                isPaused = false,
                bestMatchedItem = null,
                errorMessage = null
            )
        }
    }

    fun setTargetKeyword(keyword: String) {
        _uiState.update { it.copy(targetKeyword = keyword) }
    }

    fun setMatchMode(mode: MatchMode) {
        _uiState.update { it.copy(matchMode = mode) }
    }

    fun setTestingSpeed(speedMs: Long) {
        _uiState.update { it.copy(testingSpeedMs = speedMs) }
    }

    fun setFilterTab(tab: FilterTab) {
        _uiState.update { it.copy(filterTab = tab) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun startOrResumeTesting() {
        val currentState = _uiState.value
        if (currentState.items.isEmpty()) return

        if (currentState.isPaused) {
            _uiState.update { it.copy(isPaused = false, isTestingActive = true) }
            runTestingLoop()
            return
        }

        // Fresh start
        resetTestingState()
        _uiState.update { it.copy(isTestingActive = true, isPaused = false) }
        runTestingLoop()
    }

    fun pauseTesting() {
        stopTestingJob()
        _uiState.update { it.copy(isTestingActive = false, isPaused = true) }
    }

    fun resetTesting() {
        stopTestingJob()
        resetTestingState()
    }

    fun stepNextItem() {
        val currentState = _uiState.value
        if (currentState.items.isEmpty()) return

        val nextIndex = currentState.currentIndex + 1
        if (nextIndex < currentState.items.size) {
            evaluateIndex(nextIndex)
        }
    }

    private fun resetTestingState() {
        _uiState.update { state ->
            val resetItems = state.items.map { item ->
                item.copy(
                    status = TestStatus.PENDING,
                    matchScore = 0f,
                    evaluationNotes = "لم يتم الاختبار"
                )
            }
            state.copy(
                items = resetItems,
                currentIndex = -1,
                isTestingActive = false,
                isPaused = false,
                bestMatchedItem = null
            )
        }
    }

    private fun runTestingLoop() {
        stopTestingJob()
        testingJob = viewModelScope.launch {
            while (_uiState.value.isTestingActive) {
                val currentState = _uiState.value
                val nextIndex = currentState.currentIndex + 1

                if (nextIndex >= currentState.items.size) {
                    // Completed testing all items
                    _uiState.update { it.copy(isTestingActive = false, isPaused = false) }
                    break
                }

                evaluateIndex(nextIndex)
                delay(_uiState.value.testingSpeedMs)
            }
        }
    }

    private fun evaluateIndex(index: Int) {
        _uiState.update { state ->
            val keyword = state.targetKeyword.trim()
            val mode = state.matchMode
            val item = state.items[index]

            val (status, score, notes) = calculateEvaluation(item.originalText, keyword, mode)
            val updatedItem = item.copy(
                status = status,
                matchScore = score,
                evaluationNotes = notes
            )

            val updatedList = state.items.toMutableList()
            updatedList[index] = updatedItem

            // Check if this updated item is better than the current bestMatchedItem
            val currentBest = state.bestMatchedItem
            val newBest = if (currentBest == null || updatedItem.matchScore > currentBest.matchScore) {
                if (updatedItem.matchScore > 0f) updatedItem else currentBest
            } else {
                currentBest
            }

            state.copy(
                items = updatedList,
                currentIndex = index,
                bestMatchedItem = newBest
            )
        }
    }

    private fun calculateEvaluation(
        text: String,
        keyword: String,
        mode: MatchMode
    ): Triple<TestStatus, Float, String> {
        if (keyword.isEmpty()) {
            // When no keyword is entered, evaluate based on length and clarity score
            val lengthScore = (text.length.coerceIn(5, 30) / 30f)
            val status = if (lengthScore > 0.4f) TestStatus.MATCHED else TestStatus.EVALUATED
            return Triple(status, lengthScore, "تم التقييم التلقائي بناءً على ملاءمة الاسم")
        }

        val normalizedText = text.lowercase().trim()
        val normalizedKeyword = keyword.lowercase().trim()

        return when (mode) {
            MatchMode.EXACT -> {
                if (normalizedText == normalizedKeyword) {
                    Triple(TestStatus.MATCHED, 1.0f, "مطابقة تامة 100% للمدخل المطلوبة")
                } else {
                    Triple(TestStatus.REJECTED, 0.0f, "غير مطابق للمصطلح المطلوبة")
                }
            }
            MatchMode.CONTAINS -> {
                if (normalizedText.contains(normalizedKeyword)) {
                    val score = 0.8f + (normalizedKeyword.length.toFloat() / normalizedText.length.coerceAtLeast(1) * 0.2f)
                    Triple(TestStatus.MATCHED, score.coerceIn(0f, 1f), "يحتوي على الاسم المطلوبة")
                } else {
                    Triple(TestStatus.REJECTED, 0.1f, "لا يحتوي على النص المطلوبة")
                }
            }
            MatchMode.STARTS_WITH -> {
                if (normalizedText.startsWith(normalizedKeyword)) {
                    Triple(TestStatus.MATCHED, 0.9f, "يبدأ بالاسم المطلوبة")
                } else {
                    Triple(TestStatus.REJECTED, 0.05f, "لا يبدأ بالمصطلح المحدد")
                }
            }
            MatchMode.AUTO_BEST -> {
                val contains = normalizedText.contains(normalizedKeyword)
                if (contains) {
                    Triple(TestStatus.MATCHED, 0.95f, "الاسم المناسب والأقرب للمطلوب")
                } else {
                    // Similarity check
                    val simScore = computeSimpleSimilarity(normalizedText, normalizedKeyword)
                    val status = if (simScore > 0.4f) TestStatus.MATCHED else TestStatus.REJECTED
                    Triple(status, simScore, "درجة التوافق التقريبي: ${(simScore * 100).toInt()}%")
                }
            }
        }
    }

    private fun computeSimpleSimilarity(s1: String, s2: String): Float {
        var matches = 0
        val minLen = minOf(s1.length, s2.length)
        if (minLen == 0) return 0f
        for (i in 0 until minLen) {
            if (s1[i] == s2[i]) matches++
        }
        return matches.toFloat() / maxOf(s1.length, s2.length)
    }

    private fun stopTestingJob() {
        testingJob?.cancel()
        testingJob = null
    }

    private fun getFileNameFromUri(context: Context, uri: Uri): String? {
        var name: String? = null
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val displayNameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (displayNameIndex != -1) {
                    name = it.getString(displayNameIndex)
                }
            }
        }
        return name ?: uri.lastPathSegment
    }
}
