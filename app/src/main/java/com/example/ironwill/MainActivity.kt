package com.example.ironwill

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ironwill.data.remote.SupabaseClientProvider
import com.example.ironwill.ui.navigation.AppNavigation
import com.example.ironwill.ui.theme.IronWillTheme
import io.github.jan.supabase.auth.handleDeeplinks

class MainActivity : ComponentActivity() {
    private var isPasswordResetPending by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLinkIntent(intent)
        setContent {
            IronWillTheme {
                AppNavigation(
                    isPasswordResetPending = isPasswordResetPending,
                    onPasswordResetHandled = { isPasswordResetPending = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        if (intent == null) return
        val data = intent.data
        if (data?.scheme == "ironwill" && data.host == "reset-password") {
            // Lock UI to password-reset flow immediately before the session import emits Authenticated
            isPasswordResetPending = true
            SupabaseClientProvider.client.handleDeeplinks(intent)
        }
    }
}
