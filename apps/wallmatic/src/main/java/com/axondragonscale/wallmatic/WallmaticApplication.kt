package com.axondragonscale.wallmatic

import android.app.Application
import com.axondragonscale.commons.Logger
import com.axondragonscale.wallmatic.devtools.installDevTools
import com.axondragonscale.wallmatic.di.WallmaticModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

/**
 * Created by Ronak Harkhani on 27 January 2026.
 */
class WallmaticApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        Logger.isLoggingEnabled = BuildConfig.DEBUG || BuildConfig.DEV_TOOLS
        installDevTools(this)
        initKoin()
    }

    private fun initKoin() {
        startKoin {
            androidLogger(if (BuildConfig.DEBUG || BuildConfig.DEV_TOOLS) Level.DEBUG else Level.ERROR)
            androidContext(this@WallmaticApplication)
            workManagerFactory()
            modules(WallmaticModule)
        }
    }
}
