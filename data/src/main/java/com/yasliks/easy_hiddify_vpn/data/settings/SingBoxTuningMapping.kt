package com.yasliks.easy_hiddify_vpn.data.settings

import com.yasliks.business.settings.SingBoxTuning
import com.yasliks.business.settings.PingSettings
import com.yasliks.database.data.SettingsData
import com.yasliks.database.data.SingBoxTuningData
import com.yasliks.singbox.model.SingBoxOutboundOptions
import com.yasliks.singbox.model.SingBoxProbeOptions

internal fun SettingsData.toPingSettings(): PingSettings = PingSettings(
    url = pingUrl.ifBlank { toSingBoxTuning().probeUrl },
    timeoutSeconds = pingTimeoutSeconds.takeIf { it in 5..15 } ?: 5,
).takeIf { it.isValid } ?: PingSettings()

internal fun SettingsData.toSingBoxTuning(): SingBoxTuning {
    if (!hasSingBoxTuning()) return SingBoxTuning()
    return singBoxTuning.let {
        SingBoxTuning(
            muxProtocol = it.muxProtocol,
            maxConnections = it.maxConnections,
            minStreams = it.minStreams,
            maxStreams = it.maxStreams,
            minTlsVersion = it.minTlsVersion,
            maxTlsVersion = it.maxTlsVersion,
            cipherSuites = it.cipherSuites,
            probeUrl = it.probeUrl,
            probeIntervalSeconds = it.probeIntervalSeconds,
        )
    }.takeIf { it.isValid } ?: SingBoxTuning()
}

internal fun SingBoxTuning.toStorage(): SingBoxTuningData = SingBoxTuningData.newBuilder()
    .setMuxProtocol(muxProtocol)
    .setMaxConnections(maxConnections)
    .setMinStreams(minStreams)
    .setMaxStreams(maxStreams)
    .setMinTlsVersion(minTlsVersion)
    .setMaxTlsVersion(maxTlsVersion)
    .setCipherSuites(cipherSuites)
    .setProbeUrl(probeUrl)
    .setProbeIntervalSeconds(probeIntervalSeconds)
    .build()

internal fun SingBoxTuning.toOutboundOptions(
    multiplex: Boolean,
    fragment: Boolean,
): SingBoxOutboundOptions = SingBoxOutboundOptions(
    multiplex = multiplex,
    tlsFragmentation = fragment,
    muxProtocol = muxProtocol,
    maxConnections = maxConnections,
    minStreams = minStreams,
    maxStreams = maxStreams,
    minTlsVersion = minTlsVersion,
    maxTlsVersion = maxTlsVersion,
    cipherSuites = cipherSuiteNames,
)

internal fun SingBoxTuning.toProbeOptions(): SingBoxProbeOptions = SingBoxProbeOptions(
    url = probeUrl,
    intervalSeconds = probeIntervalSeconds,
)
