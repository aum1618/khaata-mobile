package com.example.khaata.ui.screens.settings

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.data.AppRepository
import com.example.khaata.data.Currency
import com.example.khaata.util.ImageUtils
import com.example.khaata.util.Validators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Field-level result of a sheet submit. */
data class FormErrors(
    val first: String? = null,
    val second: String? = null,
    val third: String? = null,
) {
    val hasAny: Boolean get() = first != null || second != null || third != null
}

class SettingsViewModel : ViewModel() {
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private inline fun run(crossinline block: suspend () -> Unit) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                block()
            } finally {
                _busy.value = false
            }
        }
    }

    fun setCurrency(currency: Currency) = AppRepository.setCurrency(currency)

    fun logout(onDone: () -> Unit) = run {
        AppRepository.logout()
        onDone()
    }

    /** Writes the JSON export to a document the user picked with the system file dialog. */
    fun exportTo(resolver: ContentResolver, uri: Uri) = run {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                resolver.openOutputStream(uri)?.use { it.write(AppRepository.exportJson().toByteArray()) } != null
            }.getOrDefault(false)
        }
        AppRepository.announce(if (ok) "Export saved. Your data is in that file." else "Export failed. Try another location.")
    }

    fun setPhoto(context: Context, uri: Uri) = run {
        val encoded = withContext(Dispatchers.Default) { ImageUtils.toAvatarBase64(context, uri) }
        if (encoded == null) AppRepository.announce("Couldn't read that image. Try another one.")
        else AppRepository.updatePhoto(encoded)
    }

    fun removePhoto() = AppRepository.updatePhoto(null)

    /** [onResult] receives field errors, or null when the profile was saved. */
    fun updateProfile(name: String, email: String, onResult: (FormErrors?) -> Unit) {
        val nameError = if (name.isBlank()) "Name is missing" else null
        val emailError = when {
            email.isBlank() -> "Email is missing"
            !Validators.isEmail(email) -> "That email looks off"
            else -> null
        }
        if (nameError != null || emailError != null) {
            onResult(FormErrors(first = nameError, second = emailError))
            return
        }
        run {
            val error = AppRepository.updateProfile(name, email)
            onResult(error?.let { FormErrors(second = it) })
        }
    }

    fun changePassword(current: String, new: String, confirm: String, onResult: (FormErrors?) -> Unit) {
        val currentError = if (current.isEmpty()) "Fill every password field" else null
        val newError = Validators.passwordError(new)
        val confirmError = if (confirm != new) "Passwords do not match" else null
        if (currentError != null || newError != null || confirmError != null) {
            onResult(FormErrors(currentError, newError, confirmError))
            return
        }
        run {
            val error = AppRepository.changePassword(current, new)
            onResult(error?.let { FormErrors(first = it) })
        }
    }

    /** [onResult] receives an error message, or null once the account is gone. */
    fun deleteAccount(password: String, onResult: (String?) -> Unit) {
        if (password.isEmpty()) return onResult("Enter your password to confirm")
        run { onResult(AppRepository.deleteAccount(password)) }
    }
}
