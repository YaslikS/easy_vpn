package com.yasliks.easy_hiddify_vpn.data.vpn

import com.yasliks.business.vpn.VpnLogEntry
import com.yasliks.business.vpn.VpnLogSource
import com.yasliks.hiddify_library_lib.EasyHiddify
import com.yasliks.hiddify_library_lib.model.VpnConnectionState
import com.yasliks.singbox.model.SingBoxLogEntry
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class SdkVpnLogSource @Inject constructor(
    hiddify: EasyHiddify,
    singBox: SingBoxConnection,
    core: VpnCorePreference,
) : VpnLogSource {
    private val hiddifyEntries = hiddify.logger.logs.map { logs ->
        logs.map { log ->
            VpnLogEntry(
                id = log.id,
                severity = when (log.level) {
                    3 -> VpnLogEntry.Severity.WARNING
                    in 0..2 -> VpnLogEntry.Severity.INFO
                    else -> VpnLogEntry.Severity.ERROR
                },
                message = log.message,
            )
        }.toImmutableList()
    }

    private val singBoxEntries = singBox.logs.map { logs ->
        logs.map { log ->
            VpnLogEntry(
                id = log.id,
                severity = when (log.severity) {
                    SingBoxLogEntry.Severity.INFO -> VpnLogEntry.Severity.INFO
                    SingBoxLogEntry.Severity.WARNING -> VpnLogEntry.Severity.WARNING
                    SingBoxLogEntry.Severity.ERROR -> VpnLogEntry.Severity.ERROR
                },
                message = log.message,
            )
        }.toImmutableList()
    }

    override val entries = combine(
        hiddifyEntries,
        singBoxEntries,
        hiddify.state.connectionState,
        singBox.status,
        core.core,
    ) { hiddifyLogs, singBoxLogs, hiddifyState, singBoxStatus, selectedCore ->
        when {
            singBoxStatus.connected || singBoxStatus.phase.isTransitioning -> singBoxLogs
            hiddifyState == VpnConnectionState.CONNECTED || hiddifyState.isTransitioning -> hiddifyLogs
            selectedCore.isSingBox -> singBoxLogs
            else -> hiddifyLogs
        }
    }
}
