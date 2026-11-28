package io.github.guimc233.oplusprivacyguard

import android.app.Application
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Application class binding to libxposed service (API 102), Shizuku state, and persisted hit stats.
 */
class App : Application(), XposedServiceHelper.OnServiceListener {

    override fun onCreate() {
        super.onCreate()
        HitCountStore.reload(this)
        ShizukuHelper.init()
        XposedServiceHelper.registerListener(this)
    }

    override fun onServiceBind(service: XposedService) {
        _serviceFlow.value = service
    }

    override fun onServiceDied(service: XposedService) {
        if (_serviceFlow.value == service) {
            _serviceFlow.value = null
        }
    }

    companion object {
        private val _serviceFlow = MutableStateFlow<XposedService?>(null)
        val serviceFlow: StateFlow<XposedService?> = _serviceFlow.asStateFlow()
    }
}
