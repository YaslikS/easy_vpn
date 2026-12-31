package com.yasliks.easy_hiddify_vpn.base

import android.app.Application
import android.content.Context
import android.app.ActivityManager
import android.os.Build
import android.os.Process
import androidx.core.content.getSystemService
import androidx.appcompat.app.AppCompatDelegate
import com.yasliks.easy_hiddify_vpn.prefs.AppTheme
import com.yasliks.easy_hiddify_vpn.data.apps.InstalledAppsSync
import com.yasliks.easy_hiddify_vpn.widget.VpnWidgetUpdater
import com.yasliks.easy_hiddify_vpn.service.SubscriptionWifiMonitor
import com.yasliks.easy_hiddify_vpn.ui.screens.subscription.SubscriptionRefreshScheduler
import dagger.Lazy
import com.yasliks.hiddify_library_lib.EasyHiddify
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MainApplication : Application() {

    @Inject
    lateinit var installedApps: Lazy<InstalledAppsSync>

    @Inject
    lateinit var widgetUpdater: Lazy<VpnWidgetUpdater>

    @Inject
    internal lateinit var subscriptionWifiMonitor: Lazy<SubscriptionWifiMonitor>

    @Inject
    internal lateinit var subscriptionRefreshScheduler: Lazy<SubscriptionRefreshScheduler>

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        application = this
    }

    override fun onCreate() {
        super.onCreate()

        val processName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            getProcessName()
        } else {
            getSystemService<ActivityManager>()?.runningAppProcesses
                ?.firstOrNull { it.pid == Process.myPid() }
                ?.processName
        }
        if (processName == "$packageName:singbox" || processName == "$packageName:singbox_probe") return
        EasyHiddify.init(this)
        if (processName == packageName) {
            AppCompatDelegate.setDefaultNightMode(AppTheme.read(context = this).nightMode)
            installedApps.get()
            widgetUpdater.get().start()
            subscriptionWifiMonitor.get().start()
            subscriptionRefreshScheduler.get().start()
        }
    }

    companion object {
        lateinit var application: MainApplication
    }

}
