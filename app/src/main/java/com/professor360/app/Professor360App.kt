package com.professor360.app

import android.app.Application
import com.professor360.app.core.network.ConnectivityObserver
import com.professor360.app.core.network.NetworkModule
import com.professor360.app.core.network.Professor360Api
import com.professor360.app.core.network.SampleResilientProfessor360Api
import com.professor360.app.core.network.TokenManager

class AppContainer(application: Application) {
    val tokenManager = TokenManager(application)
    val resilientApi = SampleResilientProfessor360Api(NetworkModule.createApi(tokenManager))
    val api: Professor360Api = resilientApi
    val connectivityObserver = ConnectivityObserver(application)
}

class Professor360App : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
