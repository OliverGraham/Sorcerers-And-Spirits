package com.linklabs.sorcerersandspirits.dependencyinjection

import com.linklabs.sorcerersandspirits.data.authentication.IosSocialSignInBridge
import com.linklabs.sorcerersandspirits.data.crashreporting.setupCrashReporting
import org.koin.core.context.startKoin
import org.koin.dsl.module

fun initializeKoin(
    socialSignInBridge: IosSocialSignInBridge,
) {
    setupCrashReporting()

    startKoin {
        modules(
            module {
                single { socialSignInBridge }
            },
            commonModule,
        )
    }
}
