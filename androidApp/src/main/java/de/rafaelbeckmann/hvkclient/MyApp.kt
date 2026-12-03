package de.rafaelbeckmann.hvkclient

import android.app.Application
import de.rafaelbeckmann.hvkclient.core.di.AppModule
import de.rafaelbeckmann.hvkclient.core.di.PlatformModule
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.annotation.KoinApplication
import org.koin.plugin.module.dsl.startKoin

@KoinApplication(
    modules = [
        AppModule::class,
        PlatformModule::class,
        AndroidWorkerModule::class,
    ]
)
class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin<MyApp> {
            androidContext(this@MyApp)
            workManagerFactory()
        }
    }
}