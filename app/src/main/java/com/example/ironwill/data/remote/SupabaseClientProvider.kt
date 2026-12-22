package com.example.ironwill.data.remote

import com.example.ironwill.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.android.Android

object SupabaseClientProvider {
    // Create Supabase client with Auth and Postgrest
    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY
        ) {
            httpEngine = Android.create()
            install(Auth) {
                scheme = "ironwill"
                host = "reset-password"
            }
            install(Postgrest) // Install Postgrest to handle database operations
        }
    }
}