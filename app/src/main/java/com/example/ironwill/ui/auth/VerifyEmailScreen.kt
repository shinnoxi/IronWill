package com.example.ironwill.ui.auth

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ironwill.IronWillApplication
import com.example.ironwill.R
import com.example.ironwill.ui.auth.components.AuthErrorMessage
import com.example.ironwill.ui.auth.components.AuthLoadingButton
import com.example.ironwill.ui.components.AppCard
import com.example.ironwill.ui.components.AppTextField
import com.example.ironwill.ui.components.PrimaryButton
import com.example.ironwill.ui.theme.Dimens
import com.example.ironwill.ui.theme.IronWillTheme

@Composable
fun VerifyEmailScreen(
    email: String,
    onContinueToLogin: (String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.provideFactory(
            (LocalContext.current.applicationContext as IronWillApplication).container.authRepository
        )
    ),
) {
    val context = LocalContext.current
    val verifyUiState by viewModel.verifyEmailUiState.collectAsState()
    val verifiedMsg = stringResource(R.string.email_verified_success)

    VerifyEmailContent(
        email = email,
        verifyUiState = verifyUiState,
        onVerifyCodeClick = { code ->
            viewModel.verifyEmailOtp(email, code) {
                Toast.makeText(context, verifiedMsg, Toast.LENGTH_LONG).show()
                onContinueToLogin(email)
            }
        },
        onResendClick = { viewModel.resendVerificationEmail(email) },
        onContinueToLogin = onContinueToLogin,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

@Composable
fun VerifyEmailContent(
    email: String,
    verifyUiState: VerifyEmailUiState,
    onVerifyCodeClick: (String) -> Unit,
    onResendClick: () -> Unit,
    onContinueToLogin: (String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var otpCode by remember { mutableStateOf("") }
    var otpError by remember { mutableStateOf<String?>(null) }
    val otpRequiredText = stringResource(R.string.otp_code_required)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingLarge),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            IconButton(
                onClick = onNavigateBack,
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
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.MarkEmailUnread,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Dimens.iconSizeExtraLarge)
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        Text(
            text = stringResource(R.string.verify_email_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMedium))

        Text(
            text = stringResource(R.string.verify_email_subtitle, email),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        if (verifyUiState.errorMessage != null) {
            AuthErrorMessage(message = verifyUiState.errorMessage)
            Spacer(modifier = Modifier.height(Dimens.spacingMedium))
        }

        if (verifyUiState.feedbackMessage != null) {
            AppCard(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)) {
                Text(
                    text = verifyUiState.feedbackMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(Dimens.spacingMedium))
        }

        AppTextField(
            value = otpCode,
            onValueChange = { input ->
                // Clean spaces, hyphens, and newlines automatically while retaining full code entry
                otpCode = input.replace(" ", "").replace("-", "").replace("\n", "").replace("\r", "")
                if (otpError != null) otpError = null
            },
            placeholder = stringResource(R.string.otp_code_placeholder),
            isError = otpError != null,
            errorMessage = otpError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMedium))

        AuthLoadingButton(
            text = stringResource(R.string.verify_code),
            onClick = {
                val sanitizedCode = otpCode.replace(" ", "").replace("-", "").replace("\n", "").replace("\r", "").trim()
                if (sanitizedCode.isEmpty()) {
                    otpError = otpRequiredText
                } else {
                    onVerifyCodeClick(sanitizedCode)
                }
            },
            isLoading = verifyUiState.isLoading,
            enabled = !verifyUiState.isLoading
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMedium))

        AuthLoadingButton(
            text = if (verifyUiState.cooldownSeconds > 0) {
                stringResource(R.string.resend_cooldown, verifyUiState.cooldownSeconds)
            } else {
                stringResource(R.string.resend_email)
            },
            onClick = onResendClick,
            isLoading = verifyUiState.isLoading,
            enabled = (verifyUiState.cooldownSeconds == 0) && !verifyUiState.isLoading
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMedium))

        PrimaryButton(
            onClick = { onContinueToLogin(email) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Text(
                text = stringResource(R.string.continue_to_login),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        Text(
            text = stringResource(R.string.change_email),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.clickable { onNavigateBack() }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun VerifyEmailScreenPreview() {
    IronWillTheme {
        VerifyEmailContent(
            email = "alex.morgan@example.com",
            verifyUiState = VerifyEmailUiState(),
            onVerifyCodeClick = {},
            onResendClick = {},
            onContinueToLogin = {},
            onNavigateBack = {}
        )
    }
}
