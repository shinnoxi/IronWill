package com.example.ironwill

import android.app.Application
import com.example.ironwill.data.local.AppContainer

class IronWillApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
