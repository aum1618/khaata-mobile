package com.example.khaata.ui.screens.bill

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.data.AppRepository
import com.example.khaata.data.BillDraft
import com.example.khaata.data.SplitCalculator
import com.example.khaata.data.SplitResult
import com.example.khaata.data.SplitType
import com.example.khaata.data.round2
import com.example.khaata.navigation.Routes
import com.example.khaata.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val LastStep = 3

data class BillEditorUiState(
    val billId: String? = null,
    val step: Int = 1,
    val title: String = "",
    val amount: String = "",
    val notes: String = "",
    val selectedFriendIds: Set<String> = emptySet(),
    val payerId: String = "",
    val splitType: SplitType = SplitType.EQUAL,
    val inputs: Map<String, String> = emptyMap(),
    val titleError: String? = null,
    val amountError: String? = null,
    val friendsError: String? = null,
    val splitError: String? = null,
    val saving: Boolean = false,
    val deleting: Boolean = false,
) {
    val isEditing: Boolean get() = billId != null
}

class BillEditorViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val meId: String = AppRepository.state.value.currentUserId.orEmpty()
    private val _state = MutableStateFlow(BillEditorUiState(payerId = meId))
    val state: StateFlow<BillEditorUiState> = _state.asStateFlow()

    init {
        val billId: String? = savedStateHandle[Routes.ArgBillId]
        val friendId: String? = savedStateHandle[Routes.ArgFriendId]
        val existing = billId?.let { id -> AppRepository.state.value.bills.firstOrNull { it.id == id } }
        if (existing != null) {
            _state.value = BillEditorUiState(
                billId = existing.id,
                title = existing.title,
                amount = formatNumber(existing.amount),
                notes = existing.notes,
                selectedFriendIds = existing.shares.keys - meId,
                payerId = existing.payerId,
                splitType = existing.splitType,
                inputs = existing.inputs.mapValues { formatNumber(it.value) },
            )
        } else if (friendId != null) {
            _state.update { it.copy(selectedFriendIds = setOf(friendId)) }
        }
    }

    private val currency get() = AppRepository.state.value.currency

    /** Everyone on the bill, "me" first. */
    private fun participants(s: BillEditorUiState): List<String> = listOf(meId) + s.selectedFriendIds.toList()

    fun onTitle(value: String) = _state.update { it.copy(title = value, titleError = null) }
    fun onAmount(value: String) = _state.update { it.copy(amount = value.filter { c -> c.isDigit() || c == '.' }, amountError = null, splitError = null) }
    fun onNotes(value: String) = _state.update { it.copy(notes = value) }

    fun toggleFriend(id: String) = _state.update {
        val selected = if (id in it.selectedFriendIds) it.selectedFriendIds - id else it.selectedFriendIds + id
        it.copy(
            selectedFriendIds = selected,
            friendsError = null,
            splitError = null,
            // If the payer was just removed, fall back to me.
            payerId = if (it.payerId != meId && it.payerId !in selected) meId else it.payerId,
            inputs = it.inputs - id,
        )
    }

    fun setPayer(id: String) = _state.update { it.copy(payerId = id) }

    fun setSplitType(type: SplitType) = _state.update {
        it.copy(
            splitType = type,
            splitError = null,
            inputs = defaultInputs(type, it),
        )
    }

    /** Sensible starting values so the unequal / shares / percentage editors never open blank. */
    private fun defaultInputs(type: SplitType, s: BillEditorUiState): Map<String, String> {
        val people = participants(s)
        val total = Validators.parseAmount(s.amount) ?: 0.0
        return when (type) {
            SplitType.SHARES -> people.associateWith { "1" }
            SplitType.PERCENTAGE -> people.associateWith { formatNumber(round2(100.0 / people.size)) }
            SplitType.UNEQUAL -> people.associateWith { formatNumber(round2(total / people.size)) }
            SplitType.EQUAL -> emptyMap()
        }
    }

    fun setInput(id: String, value: String) = _state.update {
        it.copy(inputs = it.inputs + (id to value), splitError = null)
    }

    /** Validates the current step and advances. Returns nothing; errors land in state. */
    fun next() {
        val s = _state.value
        when (s.step) {
            1 -> {
                val titleError = if (s.title.isBlank()) "Give it a title" else null
                val amountError = if (Validators.parseAmount(s.amount) == null) "Amount must be greater than 0" else null
                if (titleError != null || amountError != null) {
                    _state.update { it.copy(titleError = titleError, amountError = amountError) }
                } else _state.update { it.copy(step = 2) }
            }
            2 -> if (s.selectedFriendIds.isEmpty()) {
                _state.update { it.copy(friendsError = "Pick at least one friend") }
            } else _state.update {
                it.copy(step = 3, inputs = if (it.inputs.isEmpty()) defaultInputs(it.splitType, it) else it.inputs)
            }
        }
    }

    /** Goes back one step; returns false when already on the first step. */
    fun previous(): Boolean {
        if (_state.value.step <= 1) return false
        _state.update { it.copy(step = it.step - 1) }
        return true
    }

    fun save(onSaved: () -> Unit) {
        val s = _state.value
        if (s.saving) return
        val amount = Validators.parseAmount(s.amount) ?: return
        val result = SplitCalculator.calculate(s.splitType, amount, participants(s), s.inputs, currency)
        when (result) {
            is SplitResult.Failure -> _state.update { it.copy(splitError = result.message) }
            is SplitResult.Success -> viewModelScope.launch {
                _state.update { it.copy(saving = true) }
                AppRepository.saveBill(
                    BillDraft(s.title.trim(), amount, s.notes.trim(), s.payerId, s.splitType, result.inputs, result.shares),
                    editingId = s.billId,
                )
                _state.update { it.copy(saving = false) }
                onSaved()
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val id = _state.value.billId ?: return
        if (_state.value.deleting) return
        viewModelScope.launch {
            _state.update { it.copy(deleting = true) }
            AppRepository.deleteBill(id)
            _state.update { it.copy(deleting = false) }
            onDeleted()
        }
    }

    private fun formatNumber(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
}
