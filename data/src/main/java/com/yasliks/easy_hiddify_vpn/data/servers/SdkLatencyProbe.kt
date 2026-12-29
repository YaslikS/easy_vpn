package com.yasliks.easy_hiddify_vpn.data.servers

import android.content.Context
import androidx.datastore.core.DataStore
import com.yasliks.database.data.SettingsData
import com.yasliks.easy_hiddify_vpn.data.settings.toOutboundOptions
import com.yasliks.easy_hiddify_vpn.data.settings.toProbeOptions
import com.yasliks.easy_hiddify_vpn.data.settings.toPingSettings
import com.yasliks.easy_hiddify_vpn.data.settings.toSingBoxTuning
import com.yasliks.business.servers.LatencyProbe
import com.yasliks.business.servers.LatencyStatus
import com.yasliks.easy_hiddify_vpn.data.vpn.VpnCorePreference
import com.yasliks.hiddify_library_lib.EasyHiddify
import com.yasliks.hiddify_library_lib.utils.HiddifyLatencyTest
import com.yasliks.hiddify_library_lib.utils.LatencyResult
import com.yasliks.singbox.SingBox
import com.yasliks.singbox.model.SingBoxDnsOptions
import com.yasliks.singbox.model.SingBoxDnsStrategy
import com.yasliks.singbox.model.SingBoxLatencyResult
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.first

internal class SdkLatencyProbe @Inject constructor(
    @ApplicationContext context: Context,
    private val hiddify: EasyHiddify,
    private val core: VpnCorePreference,
    private val store: DataStore<SettingsData>,
) : LatencyProbe {
    private val singBox = SingBox.getInstance(context = context)
    override val maxBatchSize = HiddifyLatencyTest.MAX_BATCH_SIZE.coerceAtMost(
        maximumValue = SingBox.MAX_LATENCY_BATCH_SIZE,
    )

    override suspend fun measureBatch(
        configs: List<String>,
        onResult: suspend (Int, Long) -> Unit,
    ) {
        val settings = store.data.first()
        val ping = settings.toPingSettings()
        if (core.core.value.isSingBox) {
            val tuning = settings.toSingBoxTuning()
            singBox.measureLatencyBatch(
                profiles = configs,
                probeOptions = tuning.toProbeOptions().copy(url = ping.url),
                timeoutMillis = ping.timeoutSeconds * 1_000L,
                outboundOptions = tuning.toOutboundOptions(
                    multiplex = hiddify.settings.enableMux.value,
                    fragment = hiddify.settings.tlsFragmentation.value.enabled,
                ),
                dnsOptions = hiddify.settings.dnsOptions.value.let { options ->
                    SingBoxDnsOptions(
                        direct = options.direct,
                        directStrategy = SingBoxDnsStrategy.valueOf(options.directStrategy.name),
                    )
                },
            ) { index, result ->
                onResult(
                    index,
                    when (result) {
                        is SingBoxLatencyResult.Reachable -> result.milliseconds.toLong()
                        SingBoxLatencyResult.NoResponse -> LatencyStatus.NO_RESPONSE
                        SingBoxLatencyResult.Failed -> LatencyStatus.FAILED
                    },
                )
            }
            return
        }
        hiddify.latency.measureBatch(
            configs = configs,
            url = ping.url,
            timeoutMillis = ping.timeoutSeconds * 1_000L,
        ) { index, result ->
            onResult(
                index,
                when (result) {
                    is LatencyResult.Reachable -> result.milliseconds.toLong()
                    LatencyResult.NoResponse -> LatencyStatus.NO_RESPONSE
                    LatencyResult.Failed -> LatencyStatus.FAILED
                },
            )
        }
    }
}
