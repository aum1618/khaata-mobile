package com.example.khaata.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.data.AppRepository
import com.example.khaata.data.AuthResult
import com.example.khaata.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val formError: String? = null,
    val loading: Boolean = false,
)

class LoginViewModel : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmail(value: String) = _state.update { it.copy(email = value, emailError = null, formError = null) }
    fun onPassword(value: String) = _state.update { it.copy(password = value, passwordError = null, formError = null) }

    fun submit(onSuccess: () -> Unit) {
        val s = _state.value
        if (s.loading) return
        val emailError = when {
            s.email.isBlank() -> "Email is missing"
            !Validators.isEmail(s.email) -> "That email looks off"
            else -> null
        }
        val passwordError = if (s.password.isEmpty()) "Password is missing" else null
        if (emailError != null || passwordError != null) {
            _state.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, formError = null) }
            when (AppRepository.login(s.email, s.password)) {
                AuthResult.Success -> {
                    _state.update { it.copy(loading = false) }
                    onSuccess()
                }
                AuthResult.Inactive -> _state.update { it.copy(loading = false, formError = "This account is deactivated") }
                AuthResult.Offline -> _state.update { it.copy(loading = false, formError = "You're offline. Connect to log in") }
                AuthResult.Error -> _state.update { it.copy(loading = false, formError = "Something went wrong. Try again") }
                else -> _state.update { it.copy(loading = false, formError = "Email or password looks wrong") }
            }
        }
    }
}

data class SignUpUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirm: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmError: String? = null,
    val loading: Boolean = false,
)

class SignUpViewModel : ViewModel() {
    private val _state = MutableStateFlow(SignUpUiState())
    val state: StateFlow<SignUpUiState> = _state.asStateFlow()

    fun onName(value: String) = _state.update { it.copy(name = value, nameError = null) }
    fun onEmail(value: String) = _state.update { it.copy(email = value, emailError = null) }
    fun onPassword(value: String) = _state.update { it.copy(password = value, passwordError = null) }
    fun onConfirm(value: String) = _state.update { it.copy(confirm = value, confirmError = null) }

    fun submit(onSuccess: () -> Unit) {
        val s = _state.value
        if (s.loading) return
        val nameError = if (s.name.isBlank()) "Name is missing" else null
        val emailError = when {
            s.email.isBlank() -> "Email is missing"
            !Validators.isEmail(s.email) -> "That email looks off"
            else -> null
        }
        val passwordError = Validators.passwordError(s.password)
        val confirmError = when {
            s.confirm.isEmpty() -> "Type it again"
            s.confirm != s.password -> "Passwords do not match"
            else -> null
        }
        if (listOf(nameError, emailError, passwordError, confirmError).any { it != null }) {
            _state.update {
                it.copy(nameError = nameError, emailError = emailError, passwordError = passwordError, confirmError = confirmError)
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            when (AppRepository.signUp(s.name, s.email, s.password)) {
                AuthResult.Success -> {
                    _state.update { it.copy(loading = false) }
                    onSuccess()
                }
                AuthResult.Offline -> _state.update { it.copy(loading = false, emailError = "You're offline. Connect to sign up") }
                AuthResult.EmailTaken -> _state.update { it.copy(loading = false, emailError = "An account with this email already exists") }
                else -> _state.update { it.copy(loading = false, emailError = "Something went wrong. Try again") }
            }
        }
    }
}
