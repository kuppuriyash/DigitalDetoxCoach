package com.example.digitaldetoxcoach.ui.patterns

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.digitaldetoxcoach.data.local.AppDatabase
import com.example.digitaldetoxcoach.detection.PatternResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PatternHistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val patternDao = db.patternResultDao()

    private val _patternsList = MutableStateFlow<List<PatternResult>>(emptyList())
    val patternsList: StateFlow<List<PatternResult>> = _patternsList.asStateFlow()

    init {
        loadHistory()
    }

    fun loadHistory() {
        viewModelScope.launch {
            val results = patternDao.getAllPatterns()
            _patternsList.value = results
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            patternDao.clearAll()
            _patternsList.value = emptyList()
        }
    }
}
