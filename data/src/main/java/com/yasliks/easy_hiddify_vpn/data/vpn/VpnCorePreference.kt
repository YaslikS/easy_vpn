package com.yasliks.easy_hiddify_vpn.data.vpn

import android.content.Context
import com.yasliks.business.settings.VpnCore
import com.yasliks.singbox.SingBox
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class VpnCorePreference @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val preferences = context.getSharedPreferences("vpn_core", Context.MODE_PRIVATE)
    val singBoxAvailable = SingBox.isSupported
    private val selected = MutableStateFlow(
        if (singBoxAvailable && preferences.getBoolean("sing_box", false)) VpnCore.SING_BOX else VpnCore.HIDDIFY,
    )
    val core = selected.asStateFlow()

    fun set(core: VpnCore) {
        if (core.isSingBox && !singBoxAvailable) return
        preferences.edit().putBoolean("sing_box", core.isSingBox).apply()
        selected.value = core
    }
}
