package com.axondragonscale.respire

import android.app.Application
import com.axondragonscale.commons.AppInfo
import com.axondragonscale.respire.devtools.installDevTools
import com.axondragonscale.respire.di.RespireModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class RespireApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        installDevTools(this)
        AppInfo.init(this)
        startKoin {
            androidLogger()
            androidContext(this@RespireApplication)
            modules(RespireModule)
        }
    }
}
