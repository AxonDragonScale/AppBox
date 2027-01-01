package com.axondragonscale.limitless

import android.app.Application
import com.axondragonscale.commons.AppInfo
import com.axondragonscale.limitless.di.LimitlessModule
import com.axondragonscale.limitless.widget.WidgetUpdater
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform

/**
 * Created by Ronak Harkhani on 30/10/24
 */
class LimitlessApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        AppInfo.init(this)
        startKoin {
            androidLogger()
            androidContext(this@LimitlessApplication)
            modules(LimitlessModule)
        }
        KoinPlatform.getKoin().get<WidgetUpdater>().scheduleNextMidnight()
    }

}
