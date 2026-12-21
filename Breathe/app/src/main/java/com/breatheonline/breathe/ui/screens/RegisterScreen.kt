package com.breatheonline.breathe.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import android.util.Patterns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.breatheonline.breathe.R
import com.breatheonline.breathe.ui.components.AuthTextField
import com.breatheonline.breathe.ui.components.PasswordTextField
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.viewmodel.AuthUiState
import com.breatheonline.breathe.viewmodel.AuthViewModel

@Composable
fun RegisterScreen(
    navController: NavController,
    colors: AppColors,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val registerState by viewModel.registerState.collectAsState()
    val focusManager = LocalFocusManager.current

    var name            by rememberSaveable { mutableStateOf("") }
    var email           by rememberSaveable { mutableStateOf("") }
    var password        by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    var nameError    by remember { mutableStateOf<String?>(null) }
    var emailError   by remember { mutableStateOf<String?>(null) }
    var passError    by remember { mutableStateOf<String?>(null) }
    var confirmError by remember { mutableStateOf<String?>(null) }

    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    LaunchedEffect(registerState) {
        if (registerState is AuthUiState.Success) {
            navController.navigate(Route.HOME) {
                popUpTo(Route.LOGIN) { inclusive = true }
            }
            viewModel.resetRegisterState()
        }
    }

    val isLoading = registerState is AuthUiState.Loading
    val nameErrMsg    = stringResource(R.string.register_name_error)
    val emailErrMsg   = stringResource(R.string.login_email_error)
    val passErrMsg    = stringResource(R.string.register_password_error)
    val confirmErrMsg = stringResource(R.string.register_passwords_no_match)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding(),
    ) {
        AnimatedVisibility(
            visible = visible,
            enter   = fadeIn(tween(500)) + slideInVertically(
                animationSpec  = tween(500),
                initialOffsetY = { it / 14 },
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // ── Top bar ───────────────────────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector        = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint               = colors.primary,
                        )
                    }
                    Text(
                        text     = stringResource(R.string.register_title),
                        style    = MaterialTheme.typography.headlineSmall,
                        color    = colors.title,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }

                // ── Subtitle ──────────────────────────────────────────────────
                Text(
                    text      = stringResource(R.string.register_subtitle),
                    style     = MaterialTheme.typography.titleMedium,
                    color     = colors.subtitle,
                    textAlign = TextAlign.Center,
                    modifier  = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 32.dp),
                )

                // ── Name ──────────────────────────────────────────────────────
                AuthTextField(
                    value = name,
                    onValueChange = { name = it; nameError = null },
                    label = stringResource(R.string.register_full_name),
                    error = nameError,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(12.dp))

                // ── Email ─────────────────────────────────────────────────────
                AuthTextField(
                    value = email,
                    onValueChange = { email = it; emailError = null },
                    label = stringResource(R.string.login_email),
                    error = emailError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(12.dp))

                // ── Password ──────────────────────────────────────────────────
                PasswordTextField(
                    value = password,
                    onValueChange = { password = it; passError = null },
                    label = stringResource(R.string.login_password),
                    error = passError,
                    imeAction = ImeAction.Next,
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(12.dp))

                // ── Confirm password ──────────────────────────────────────────
                PasswordTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; confirmError = null },
                    label = stringResource(R.string.register_confirm_password),
                    error = confirmError,
                    imeAction = ImeAction.Done,
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            submitRegister(
                                name, email, password, confirmPassword,
                                nameErr    = nameErrMsg,
                                emailErr   = emailErrMsg,
                                passErr    = passErrMsg,
                                confirmErr = confirmErrMsg,
                                onNameError = { nameError = it },
                                onEmailError = { emailError = it },
                                onPassError = { passError = it },
                                onConfirmError = { confirmError = it },
                                onValid = { viewModel.register(name, email, password) },
                            )
                        }
                    ),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(6.dp))

                // ── API / server error ────────────────────────────────────────
                if (registerState is AuthUiState.Error) {
                    Text(
                        text      = (registerState as AuthUiState.Error).message,
                        color     = MaterialTheme.colorScheme.error,
                        style     = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier  = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    )
                } else {
                    Spacer(Modifier.height(20.dp))
                }

                // ── Register button ───────────────────────────────────────────
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        submitRegister(name, email, password, confirmPassword,
                            nameErr    = nameErrMsg,
                            emailErr   = emailErrMsg,
                            passErr    = passErrMsg,
                            confirmErr = confirmErrMsg,
                            onNameError    = { nameError    = it },
                            onEmailError   = { emailError   = it },
                            onPassError    = { passError    = it },
                            onConfirmError = { confirmError = it },
                            onValid        = { viewModel.register(name, email, password) },
                        )
                    },
                    enabled  = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape  = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor         = colors.primary,
                        disabledContainerColor = colors.primary.copy(alpha = 0.40f),
                    ),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier    = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color       = colors.onPrimary,
                        )
                    } else {
                        Text(
                            text  = stringResource(R.string.register_create_button),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onPrimary,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ── Sign-in link ──────────────────────────────────────────────
                TextButton(
                    onClick  = { navController.popBackStack() },
                    modifier = Modifier.padding(bottom = 24.dp),
                ) {
                    Row {
                        Text(
                            text  = "${stringResource(R.string.register_have_account)} ",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.subtitle,
                        )
                        Text(
                            text  = stringResource(R.string.register_sign_in_link),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primary,
                        )
                    }
                }
            }
        }
    }
}

// ── Validation helper ─────────────────────────────────────────────────────────

private fun submitRegister(
    name: String,
    email: String,
    password: String,
    confirmPassword: String,
    nameErr: String,
    emailErr: String,
    passErr: String,
    confirmErr: String,
    onNameError: (String?) -> Unit,
    onEmailError: (String?) -> Unit,
    onPassError: (String?) -> Unit,
    onConfirmError: (String?) -> Unit,
    onValid: () -> Unit,
) {
    var ok = true
    if (name.isBlank()) {
        onNameError(nameErr)
        ok = false
    }
    if (email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
        onEmailError(emailErr)
        ok = false
    }
    if (password.length < 8) {   // server minimum
        onPassError(passErr)
        ok = false
    }
    if (confirmPassword != password) {
        onConfirmError(confirmErr)
        ok = false
    }
    if (ok) onValid()
}
