package com.yasliks.easy_hiddify_vpn.utils

import androidx.annotation.RestrictTo
import com.yasliks.business.servers.DeleteServer
import com.yasliks.business.servers.LatencyProbe
import com.yasliks.business.servers.MeasureServerLatency
import com.yasliks.business.servers.ServerPreferences
import com.yasliks.business.servers.ServerRepository
import com.yasliks.business.subscriptions.SubscriptionImport
import com.yasliks.business.subscriptions.SubscriptionRepository
import com.yasliks.business.vpn.QuickConnect
import com.yasliks.business.vpn.StartSubscriptionServer
import com.yasliks.business.vpn.VpnConnection
import com.yasliks.easy_hiddify_vpn.data.subscriptions.AndroidSubscriptionDeviceProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP_PREFIX)
@Module
@InstallIn(SingletonComponent::class)
object ProviderObject {

    @Provides
    @Singleton
    fun provideQuickConnect(vpn: VpnConnection): QuickConnect = QuickConnect(vpn = vpn)

    @Provides
    fun provideStartSubscriptionServer(
        vpn: VpnConnection,
        servers: ServerRepository,
        preferences: ServerPreferences,
    ): StartSubscriptionServer = StartSubscriptionServer(
        vpn = vpn,
        servers = servers,
        preferences = preferences,
    )

    @Provides
    fun provideSubscriptionImport(
        repository: SubscriptionRepository,
        deviceProvider: AndroidSubscriptionDeviceProvider,
    ): SubscriptionImport = SubscriptionImport(
        repository = repository,
        deviceProvider = deviceProvider,
    )

    @Provides
    fun provideDeleteServer(
        servers: ServerRepository,
        preferences: ServerPreferences,
        vpn: VpnConnection,
    ): DeleteServer = DeleteServer(
        servers = servers,
        preferences = preferences,
        vpn = vpn,
    )

    @Provides
    fun provideMeasureServerLatency(
        servers: ServerRepository,
        probe: LatencyProbe,
    ): MeasureServerLatency = MeasureServerLatency(
        servers = servers,
        probe = probe,
    )
}
