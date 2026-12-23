package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.LedgerSnapshot
import com.example.data.repository.AddDateResult
import com.example.data.repository.LedgerRepository
import com.example.data.repository.RestoreResult
import com.example.util.BengaliFormat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val route: String) {
    SUMMARY("summary"),
    SHEET("sheet"),
    WORKERS("workers"),
    BACKUP("backup"),
}

sealed interface LedgerUiState {
    data object Loading : LedgerUiState
    data class Ready(val snapshot: LedgerSnapshot) : LedgerUiState
}

data class ActiveCellEdit(
    val workerId: Int,
    val workerName: String,
    val dateIso: String,
    val currentAmount: Double,
)

class LedgerViewModel(
    private val repository: LedgerRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<LedgerUiState>(LedgerUiState.Loading)
    val uiState: StateFlow<LedgerUiState> = _uiState.asStateFlow()

    private val _selectedTab = MutableStateFlow(AppTab.SUMMARY)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _activeCellEdit = MutableStateFlow<ActiveCellEdit?>(null)
    val activeCellEdit: StateFlow<ActiveCellEdit?> = _activeCellEdit.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            repository.ledgerFlow.collect { snapshot ->
                _uiState.value = LedgerUiState.Ready(snapshot)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun currentSnapshot(): LedgerSnapshot? =
        (uiState.value as? LedgerUiState.Ready)?.snapshot

    fun openCellEdit(workerId: Int, workerName: String, dateIso: String, currentAmount: Double) {
        _activeCellEdit.value = ActiveCellEdit(workerId, workerName, dateIso, currentAmount)
    }

    fun dismissCellEdit() {
        _activeCellEdit.value = null
    }

    fun saveCellEdit(workerId: Int, dateIso: String, rawAmount: String) {
        val parsed = BengaliFormat.parseAmount(rawAmount)
        if (parsed == null) {
            emitMessage("সঠিক টাকার পরিমাণ লিখুন")
            return
        }
        viewModelScope.launch {
            repository.setCollectionValue(workerId, dateIso, parsed)
            _activeCellEdit.value = null
            emitMessage("আদায় সংরক্ষিত হয়েছে")
        }
    }

    fun addWorker(name: String, openingRaw: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            emitMessage("কর্মীর নাম লিখুন")
            return
        }
        val opening = BengaliFormat.parseAmount(openingRaw) ?: 0.0
        viewModelScope.launch {
            repository.addWorker(trimmed, opening)
            emitMessage("$trimmed যুক্ত হয়েছেন")
        }
    }

    fun updateWorker(id: Int, name: String, openingRaw: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            emitMessage("কর্মীর নাম খালি রাখা যাবে না")
            return
        }
        val opening = BengaliFormat.parseAmount(openingRaw)
        if (opening == null) {
            emitMessage("সঠিক শুরুর বকেয়া লিখুন")
            return
        }
        viewModelScope.launch {
            repository.updateWorkerDetails(id, trimmed, opening)
            emitMessage("কর্মীর তথ্য হালনাগাদ হয়েছে")
        }
    }

    fun deleteWorker(id: Int, name: String) {
        viewModelScope.launch {
            repository.deleteWorker(id)
            emitMessage("$name-এর তথ্য মুছে ফেলা হয়েছে")
        }
    }

    fun addDateFromIso(dateIso: String) {
        viewModelScope.launch {
            when (repository.addDate(dateIso)) {
                AddDateResult.Added -> emitMessage("${BengaliFormat.formatDateDisplay(dateIso)} তারিখ যুক্ত হয়েছে")
                AddDateResult.AlreadyExists -> emitMessage("তারিখটি আগে থেকেই আছে")
            }
        }
    }

    fun addDateFromUserText(raw: String): Boolean {
        val iso = BengaliFormat.parseUserDateToIso(raw)
        if (iso == null) {
            emitMessage("সঠিক ফরমেট: দিন/মাস/বছর (যেমন 31/12/2026)")
            return false
        }
        addDateFromIso(iso)
        return true
    }

    fun deleteDate(dateIso: String) {
        viewModelScope.launch {
            repository.deleteDate(dateIso)
            emitMessage("${BengaliFormat.formatDateDisplay(dateIso)} তারিখ বাদ দেওয়া হয়েছে")
        }
    }

    fun updateReportMeta(title: String, dateFrom: String, dateTo: String) {
        viewModelScope.launch {
            repository.updateReportMeta(title, dateFrom, dateTo)
            emitMessage("রিপোর্টের শিরোনাম ও তারিখ সংরক্ষিত হয়েছে")
        }
    }

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            when (val result = repository.restoreFromJson(rawJson)) {
                is RestoreResult.Success -> emitMessage(
                    "ব্যাকআপ ফিরিয়ে আনা হয়েছে (${BengaliFormat.toBengaliDigits(result.workerCount.toString())} জন কর্মী, ${BengaliFormat.toBengaliDigits(result.dateCount.toString())}টি তারিখ)"
                )
                is RestoreResult.Error -> emitMessage(result.messageBn)
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetToDefaults()
            emitMessage("সব তথ্য মুছে নতুন করে শুরু করা হয়েছে")
        }
    }

    fun notifyMessage(message: String) {
        emitMessage(message)
    }

    private fun emitMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    class Factory(private val repository: LedgerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LedgerViewModel(repository) as T
        }
    }
}
