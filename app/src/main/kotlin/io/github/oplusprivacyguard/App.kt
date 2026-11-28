package io.github.oplusprivacyguard

import android.app.Application
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Application class binding to libxposed service (API 102) and exposing reactive service state.
 */
class App : Application(), XposedServiceHelper.OnServiceListener {

    override fun onCreate() {
        super.onCreate()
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
