package com.example.ironwill.ui.auth

import android.util.Patterns
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ironwill.IronWillApplication
import com.example.ironwill.R
import com.example.ironwill.ui.auth.components.AuthErrorMessage
import com.example.ironwill.ui.auth.components.AuthLoadingButton
import com.example.ironwill.ui.auth.components.AuthPasswordField
import com.example.ironwill.ui.auth.components.evaluatePasswordStrength
import com.example.ironwill.ui.components.AppTextField
import com.example.ironwill.ui.theme.Dimens
import com.example.ironwill.ui.theme.IronWillTheme

@Composable
fun SignUpScreen(
    onSignUpSuccess: () -> Unit,
    onSignUpPendingVerification: (email: String) -> Unit,
    onNavigateToLogin: () -> Unit,
    viewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.provideFactory(
            (LocalContext.current.applicationContext as IronWillApplication).container.authRepository
        )
    )
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is AuthUiState.Success -> {
                viewModel.resetUiState()
                onSignUpSuccess()
            }
            is AuthUiState.PendingVerification -> {
                val email = state.email
                viewModel.resetUiState()
                onSignUpPendingVerification(email)
            }
            else -> {}
        }
    }

    SignUpContent(
        uiState = uiState,
        onSignUpClick = viewModel::signUp,
        onNavigateToLogin = onNavigateToLogin,
        onGoogleSignUpClick = { viewModel.signInWithGoogle(context) },
        onClearError = viewModel::resetUiState
    )
}

@Composable
fun SignUpContent(
    uiState: AuthUiState,
    onSignUpClick: (String, String, String) -> Unit,
    onNavigateToLogin: () -> Unit,
    onGoogleSignUpClick: () -> Unit = {},
    onClearError: () -> Unit = {}
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }

    val emailRequiredText = stringResource(R.string.email_required)
    val invalidEmailText = stringResource(R.string.invalid_email)
    val passwordRequiredText = stringResource(R.string.password_required)
    val passwordLengthText = stringResource(R.string.password_strong_length_error)
    val passwordLetterText = stringResource(R.string.password_letter_error)
    val passwordSymbolText = stringResource(R.string.password_symbol_error)
    val confirmPasswordRequiredText = stringResource(R.string.confirm_password_required)
    val passwordsDoNotMatchText = stringResource(R.string.passwords_do_not_match)

    val isLoading = uiState is AuthUiState.Loading
    val passwordStrength = evaluatePasswordStrength(password)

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

        val strength = evaluatePasswordStrength(password)
        when {
            password.isEmpty() -> {
                passwordError = passwordRequiredText
                isValid = false
            }
            !strength.hasMinLength -> {
                passwordError = passwordLengthText
                isValid = false
            }
            !strength.hasLetter -> {
                passwordError = passwordLetterText
                isValid = false
            }
            !strength.hasSymbol -> {
                passwordError = passwordSymbolText
                isValid = false
            }
            else -> {
                passwordError = null
            }
        }

        if (confirmPassword.isEmpty()) {
            confirmPasswordError = confirmPasswordRequiredText
            isValid = false
        } else if (confirmPassword != password) {
            confirmPasswordError = passwordsDoNotMatchText
            isValid = false
        } else {
            confirmPasswordError = null
        }

        if (isValid) {
            onSignUpClick(fullName.trim(), trimmedEmail, password)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingLarge)
    ) {
        // Back button
        IconButton(
            onClick = onNavigateToLogin,
            modifier = Modifier
                .size(Dimens.buttonHeightSmall)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        // Header
        Text(
            text = stringResource(R.string.create_account_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(Dimens.spacingSmall))

        Text(
            text = stringResource(R.string.signup_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        // Google sign-up button
        Button(
            onClick = onGoogleSignUpClick,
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

        // Full name input
        AppTextField(
            value = fullName,
            onValueChange = {
                fullName = it
                if (uiState is AuthUiState.Error) onClearError()
            },
            placeholder = stringResource(R.string.full_name_label),
            leadingIcon = {
                Icon(imageVector = Icons.Outlined.Person, contentDescription = stringResource(R.string.full_name_label))
            }
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMedium))

        // Email address input
        AppTextField(
            value = email,
            onValueChange = {
                email = it
                if (emailError != null) emailError = null
                if (uiState is AuthUiState.Error) onClearError()
            },
            placeholder = stringResource(R.string.email_label),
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
                if (confirmPasswordError != null && confirmPassword == it) confirmPasswordError = null
                if (uiState is AuthUiState.Error) onClearError()
            },
            placeholder = stringResource(R.string.password_placeholder),
            isError = passwordError != null,
            errorMessage = passwordError
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMedium))

        // Confirm password input
        AuthPasswordField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                if (confirmPasswordError != null) confirmPasswordError = null
                if (uiState is AuthUiState.Error) onClearError()
            },
            placeholder = stringResource(R.string.confirm_password_placeholder),
            isError = confirmPasswordError != null,
            errorMessage = confirmPasswordError
        )

        Spacer(modifier = Modifier.height(Dimens.spacingSmall))

        // Password requirement hint
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Dimens.iconSizeSmall)
                )
                Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                Text(
                    text = stringResource(R.string.password_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingExtraSmall)) {
                repeat(3) { index ->
                    val dotColor = when {
                        passwordStrength.isStrong -> MaterialTheme.colorScheme.tertiary
                        index < passwordStrength.metCount -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                    Box(
                        modifier = Modifier
                            .size(Dimens.spacingSmall)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        // Terms and Privacy Policy text
        val termsPrefix = stringResource(R.string.terms_prefix)
        val termsLink = stringResource(R.string.terms_link)
        val termsAnd = stringResource(R.string.terms_and)
        val privacyLink = stringResource(R.string.privacy_link)

        val secondaryColor = MaterialTheme.colorScheme.secondary
        val termsText = remember(termsPrefix, termsLink, termsAnd, privacyLink, secondaryColor) {
            buildAnnotatedString {
                append(termsPrefix)
                withStyle(SpanStyle(color = secondaryColor, fontWeight = FontWeight.Medium)) {
                    append(termsLink)
                }
                append(termsAnd)
                withStyle(SpanStyle(color = secondaryColor, fontWeight = FontWeight.Medium)) {
                    append(privacyLink)
                }
            }
        }
        Text(
            text = termsText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        // Primary create account button
        AuthLoadingButton(
            text = stringResource(R.string.create_account_title),
            onClick = { validateAndSubmit() },
            isLoading = isLoading
        )

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        // Log in navigation link
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.already_have_account),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.log_in),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.clickable { onNavigateToLogin() }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SignUpScreenPreview() {
    IronWillTheme {
        SignUpContent(
            uiState = AuthUiState.Idle,
            onSignUpClick = { _, _, _ -> },
            onNavigateToLogin = {}
        )
    }
}
