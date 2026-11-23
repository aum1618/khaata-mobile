package com.example.khaata.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.khaata.ui.components.AppIcons
import com.example.khaata.ui.components.BrandHeader
import com.example.khaata.ui.components.ErrorBanner
import com.example.khaata.ui.components.KhaataScaffold
import com.example.khaata.ui.components.KhaataTextField
import com.example.khaata.ui.components.PrimaryButton
import com.example.khaata.ui.components.TextAction
import com.example.khaata.ui.components.ScreenPadding
import com.example.khaata.ui.theme.KhaataColors

/** Scrollable, keyboard-aware column shared by log in and sign up. */
@Composable
private fun AuthLayout(compact: Boolean = false, content: @Composable () -> Unit) {
    KhaataScaffold {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding + 4.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BrandHeader(subtitle = "Split bills with friends, no drama", compact = compact)
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onSignUp: () -> Unit,
    viewModel: LoginViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    AuthLayout {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Back again?", style = MaterialTheme.typography.headlineLarge, color = KhaataColors.OnBackground)
            KhaataTextField(
                value = state.email,
                onValueChange = viewModel::onEmail,
                label = "Email",
                placeholder = "you@example.com",
                leadingIcon = AppIcons.Mail,
                keyboardType = KeyboardType.Email,
                error = state.emailError,
                enabled = !state.loading,
                onImeAction = { focus.moveFocus(FocusDirection.Down) },
            )
            KhaataTextField(
                value = state.password,
                onValueChange = viewModel::onPassword,
                label = "Password",
                placeholder = "Your secret code",
                leadingIcon = AppIcons.Lock,
                isPassword = true,
                imeAction = ImeAction.Done,
                error = state.passwordError,
                enabled = !state.loading,
                onImeAction = { focus.clearFocus(); viewModel.submit(onLoggedIn) },
            )
            state.formError?.let { ErrorBanner(it) }
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Log in", onClick = { focus.clearFocus(); viewModel.submit(onLoggedIn) }, loading = state.loading, loadingText = "Letting you in...")
            TextAction("New here? Join up", onSignUp, modifier = Modifier.align(Alignment.CenterHorizontally), enabled = !state.loading)
        }
    }
}

@Composable
fun SignUpScreen(
    onSignedUp: () -> Unit,
    onLogIn: () -> Unit,
    viewModel: SignUpViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    AuthLayout(compact = true) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Make it official", style = MaterialTheme.typography.headlineLarge, color = KhaataColors.OnBackground)
            KhaataTextField(
                value = state.name,
                onValueChange = viewModel::onName,
                label = "Your name",
                placeholder = "Alex Carter",
                leadingIcon = AppIcons.Person,
                error = state.nameError,
                enabled = !state.loading,
            )
            KhaataTextField(
                value = state.email,
                onValueChange = viewModel::onEmail,
                label = "Email",
                placeholder = "you@example.com",
                leadingIcon = AppIcons.Mail,
                keyboardType = KeyboardType.Email,
                error = state.emailError,
                enabled = !state.loading,
            )
            KhaataTextField(
                value = state.password,
                onValueChange = viewModel::onPassword,
                label = "Password",
                placeholder = "Make a password",
                leadingIcon = AppIcons.Lock,
                isPassword = true,
                error = state.passwordError,
                helper = "Use at least 8 characters with letters and numbers",
                enabled = !state.loading,
            )
            KhaataTextField(
                value = state.confirm,
                onValueChange = viewModel::onConfirm,
                label = "Confirm password",
                placeholder = "Run it back",
                leadingIcon = AppIcons.Lock,
                isPassword = true,
                imeAction = ImeAction.Done,
                error = state.confirmError,
                enabled = !state.loading,
                onImeAction = { focus.clearFocus(); viewModel.submit(onSignedUp) },
            )
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Create it", onClick = { focus.clearFocus(); viewModel.submit(onSignedUp) }, loading = state.loading, loadingText = "Creating your account...")
            TextAction("Already vibing? Log in", onLogIn, modifier = Modifier.align(Alignment.CenterHorizontally), enabled = !state.loading)
        }
    }
}
