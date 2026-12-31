package com.yasliks.easy_hiddify_vpn.ui.navigation

import kotlinx.serialization.Serializable

internal sealed interface AppRoute {
    @Serializable
    data object Main : AppRoute

    @Serializable
    data object Apps : AppRoute

    @Serializable
    data object SettingsGraph : AppRoute

    @Serializable
    data object Settings : AppRoute

    @Serializable
    data object ApplicationSettings : AppRoute

    @Serializable
    data object SingBoxTuning : AppRoute

    @Serializable
    data object Dns : AppRoute

    @Serializable
    data object RoutingRules : AppRoute

    @Serializable
    data object Inbound : AppRoute

    @Serializable
    data object Tls : AppRoute

    @Serializable
    data object Logs : AppRoute

    @Serializable
    data object About : AppRoute

    @Serializable
    data object DeepLinks : AppRoute

    @Serializable
    data object Ping : AppRoute

    @Serializable
    data object BackgroundActivity : AppRoute

    @Serializable
    data class SubscriptionSettings(val url: String) : AppRoute

    @Serializable
    data object ManualServerSettings : AppRoute

    @Serializable
    data object SimpleServerGroups : AppRoute

    @Serializable
    data class SimpleServers(val subscriptionUrl: String? = null) : AppRoute
}
