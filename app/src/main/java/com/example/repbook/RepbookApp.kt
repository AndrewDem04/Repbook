package com.example.repbook

import android.app.Application
import com.example.repbook.core.timer.RestAlarm
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class RepbookApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        RestAlarm.createChannel(this)
        // Add or update the programs that ship with the app.
        MainScope().launch { container.programRepository.syncBundled() }
    }
}
