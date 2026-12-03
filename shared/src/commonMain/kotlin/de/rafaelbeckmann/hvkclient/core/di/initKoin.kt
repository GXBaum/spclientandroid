package de.rafaelbeckmann.hvkclient.core.di

import org.koin.core.annotation.KoinApplication
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.includes
import org.koin.plugin.module.dsl.startKoin

@KoinApplication(
    modules = [
        AppModule::class,
        PlatformModule::class,
    ]
)
class AppConfig

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin<AppConfig> {
        includes(config)
    }
}