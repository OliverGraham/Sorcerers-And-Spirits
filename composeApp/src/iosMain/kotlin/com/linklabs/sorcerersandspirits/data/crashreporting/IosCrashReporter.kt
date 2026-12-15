package com.linklabs.sorcerersandspirits.data.crashreporting

import co.touchlab.crashkios.crashlytics.CrashlyticsKotlin
import com.linklabs.sorcerersandspirits.domain.crashreporting.CrashReporter

class IosCrashReporter : CrashReporter {
    override fun setUserId(userId: String?) {
        CrashlyticsKotlin.setUserId(identifier = userId.orEmpty())
    }

    override fun log(message: String) {
        CrashlyticsKotlin.logMessage(message = message)
    }

    override fun recordException(throwable: Throwable) {
        CrashlyticsKotlin.sendHandledException(throwable = throwable)
    }
}
