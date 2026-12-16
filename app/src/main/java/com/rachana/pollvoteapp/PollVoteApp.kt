package com.rachana.pollvoteapp

import android.app.Application
import com.rachana.pollvoteapp.di.AppContainer

/**
 * Application class. Firebase is initialised automatically by the google-services
 * plugin's content provider; this class only owns the dependency container.
 */
class PollVoteApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
