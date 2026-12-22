package com.example.ironwill.ui.auth

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ironwill.IronWillApplication
import com.example.ironwill.R
import com.example.ironwill.ui.auth.components.AuthErrorMessage
import com.example.ironwill.ui.auth.components.AuthLoadingButton
import com.example.ironwill.ui.auth.components.AuthPasswordField
import com.example.ironwill.ui.components.AppTextField
import com.example.ironwill.ui.theme.Dimens
import com.example.ironwill.ui.theme.IronWillTheme

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToSignUp: () -> Unit,
    onForgotPasswordClick: () -> Unit = {},
    viewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.provideFactory(
            (LocalContext.current.applicationContext as IronWillApplication).container.authRepository
        )
    )
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var showForgotPasswordDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) {
            viewModel.resetUiState()
            onLoginSuccess()
        }
    }

    LoginContent(
        uiState = uiState,
        onSignInClick = { email, password -> viewModel.signIn(email, password, context) },
        onNavigateToSignUp = onNavigateToSignUp,
        onGoogleSignInClick = { viewModel.signInWithGoogle(context) },
        onForgotPasswordClick = {
            showForgotPasswordDialog = true
            onForgotPasswordClick()
        },
        onClearError = viewModel::resetUiState
    )

    if (showForgotPasswordDialog) {
        ForgotPasswordDialog(
            onSendReset = { targetEmail, onComplete ->
                viewModel.resetPassword(targetEmail) { result ->
                    result.onSuccess {
                        Toast.makeText(
                            context,
                            context.getString(R.string.reset_password_sent),
                            Toast.LENGTH_LONG
                        ).show()
                        showForgotPasswordDialog = false
                    }.onFailure { err ->
                        onComplete(err.message ?: "Failed to send reset link")
                    }
                }
            },
            onDismiss = { showForgotPasswordDialog = false }
        )
    }
}

@Composable
private fun ForgotPasswordDialog(
    onSendReset: (email: String, onError: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var resetEmail by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isSending by remember { mutableStateOf(false) }

    val emailRequiredText = stringResource(R.string.email_required)
    val invalidEmailText = stringResource(R.string.invalid_email)

    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(
                text = stringResource(R.string.reset_password_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)) {
                Text(
                    text = stringResource(R.string.reset_password_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppTextField(
                    value = resetEmail,
                    onValueChange = {
                        resetEmail = it
                        if (errorText != null) errorText = null
                    },
                    placeholder = stringResource(R.string.email_placeholder),
                    label = stringResource(R.string.email_label),
                    isError = errorText != null,
                    errorMessage = errorText,
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSending,
                onClick = {
                    val trimmed = resetEmail.trim()
                    if (trimmed.isEmpty()) {
                        errorText = emailRequiredText
                    } else if (!Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
                        errorText = invalidEmailText
                    } else {
                        isSending = true
                        onSendReset(trimmed) { msg ->
                            isSending = false
                            errorText = msg
                        }
                    }
                }
            ) {
                Text(stringResource(R.string.send_reset_link))
            }
        },
        dismissButton = {
            TextButton(enabled = !isSending, onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun LoginContent(
    uiState: AuthUiState,
    onSignInClick: (String, String) -> Unit,
    onNavigateToSignUp: () -> Unit,
    onGoogleSignInClick: () -> Unit = {},
    onForgotPasswordClick: () -> Unit = {},
    onClearError: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    val emailRequiredText = stringResource(R.string.email_required)
    val invalidEmailText = stringResource(R.string.invalid_email)
    val passwordRequiredText = stringResource(R.string.password_required)
    val passwordLengthText = stringResource(R.string.password_length_error)

    val isLoading = uiState is AuthUiState.Loading

    fun validateAndSubmit() {
        var isValid = true
        val trimmedEmail = email.trim()

        if (trimmedEmail.isEmpty()) {
            emailError = emailRequiredText
            isValid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            emailError = invalidEmailText
            isValid = false
        } else {
            emailError = null
        }

        if (password.isEmpty()) {
            passwordError = passwordRequiredText
            isValid = false
        } else if (password.length < 6) {
            passwordError = passwordLengthText
            isValid = false
        } else {
            passwordError = null
        }

        if (isValid) {
            onSignInClick(trimmedEmail, password)
        }
    }
      //center the content
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingExtraLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Brand logo
        Image(
            painter = painterResource(id = R.drawable.ic_ironwill_logo),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier
                .size(Dimens.iconSizeExtraLarge)
                .clip(RoundedCornerShape(Dimens.cornerRadiusMedium))
        )
        // space between logo and other content
        Spacer(modifier = Modifier.height(Dimens.spacingLarge))
        // App name with active green dot
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.width(Dimens.spacingSmall))
            Box(
                modifier = Modifier
                    .size(Dimens.spacingSmall)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary)
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingMedium))

        Text(
            text = stringResource(R.string.welcome_back),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(Dimens.spacingExtraSmall))

        Text(
            text = stringResource(R.string.login_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        // Google sign-in button
        Button(
            onClick = onGoogleSignInClick,
            enabled = !isLoading,
            shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.buttonHeightStandard)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_google),
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSizeMedium)
            )
            Spacer(modifier = Modifier.width(Dimens.spacingMedium))
            Text(
                text = stringResource(R.string.continue_with_google),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        // OR divider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            )
            Text(
                text = stringResource(R.string.or_divider),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Dimens.paddingMedium)
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        // Display Auth Server Error Message if present
        if (uiState is AuthUiState.Error) {
            AuthErrorMessage(message = uiState.message)
            Spacer(modifier = Modifier.height(Dimens.spacingMedium))
        }

        // Email input
        AppTextField(
            value = email,
            onValueChange = {
                email = it
                if (emailError != null) emailError = null
                if (uiState is AuthUiState.Error) onClearError()
            },
            placeholder = stringResource(R.string.email_placeholder),
            leadingIcon = {
                Icon(imageVector = Icons.Outlined.Email, contentDescription = stringResource(R.string.email_label))
            },
            isError = emailError != null,
            errorMessage = emailError
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMedium))

        // Password input
        AuthPasswordField(
            value = password,
            onValueChange = {
                password = it
                if (passwordError != null) passwordError = null
                if (uiState is AuthUiState.Error) onClearError()
            },
            placeholder = stringResource(R.string.password_placeholder),
            isError = passwordError != null,
            errorMessage = passwordError
        )

        Spacer(modifier = Modifier.height(Dimens.spacingSmall))

        // Forgot password link
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = stringResource(R.string.forgot_password),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .clickable { onForgotPasswordClick() } // no navigation
                    .padding(vertical = Dimens.spacingExtraSmall)
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        // Primary login button
        AuthLoadingButton(
            text = stringResource(R.string.log_in),
            onClick = { validateAndSubmit() },
            isLoading = isLoading
        )

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        // Sign up navigation link
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.dont_have_account),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.sign_up),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.clickable { onNavigateToSignUp() }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    IronWillTheme {
        LoginContent(
            uiState = AuthUiState.Idle,
            onSignInClick = { _, _ -> },
            onNavigateToSignUp = {}
        )
    }
}
