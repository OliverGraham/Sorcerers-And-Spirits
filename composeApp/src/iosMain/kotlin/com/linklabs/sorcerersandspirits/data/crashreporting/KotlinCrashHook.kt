package com.linklabs.sorcerersandspirits.data.crashreporting

import co.touchlab.crashkios.crashlytics.enableCrashlytics
import co.touchlab.crashkios.crashlytics.setCrashlyticsUnhandledExceptionHook

fun setupCrashReporting() {
    enableCrashlytics()
    setCrashlyticsUnhandledExceptionHook()
}
