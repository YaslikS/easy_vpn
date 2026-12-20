package com.yasliks.business.vpn

sealed interface StartVpnResult {
    data object Requested : StartVpnResult
    data object NoServers : StartVpnResult
    data object NoResponsiveServers : StartVpnResult
    data object NoSelectedApps : StartVpnResult
    data object LocalNetworkPermissionRequired : StartVpnResult
    data object ProxyModeRequiresServerLink : StartVpnResult
    data object Busy : StartVpnResult
    data object Failed : StartVpnResult
}
