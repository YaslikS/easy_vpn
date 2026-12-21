package com.yasliks.easy_hiddify_vpn.data.vpn

import com.yasliks.hiddify_library_lib.model.BuiltInRoutingRule
import com.yasliks.hiddify_library_lib.model.RoutingRegion
import com.yasliks.hiddify_library_lib.utils.HiddifySettingsUtils
import com.yasliks.singbox.model.SingBoxRoutingAction
import com.yasliks.singbox.model.SingBoxRoutingMatch
import com.yasliks.singbox.model.SingBoxRoutingOptions
import com.yasliks.singbox.model.SingBoxRoutingRule

private const val GEOSITE_ROOT = "https://raw.githubusercontent.com/SagerNet/sing-geosite/rule-set"
private const val COUNTRY_RULES_ROOT = "https://raw.githubusercontent.com/hiddify/hiddify-geo/rule-set/country"

internal fun HiddifySettingsUtils.toSingBoxRoutingOptions(): SingBoxRoutingOptions {
    val custom = routingRules.value.filter { it.enabled }.associateBy { it.id }
    val builtIn = BuiltInRoutingRule.entries.associateBy { it.id }
    return SingBoxRoutingOptions(
        rules = orderedRoutingIds().flatMap { id ->
            builtIn[id]?.let { singBoxRules(rule = it) } ?: custom[id]?.let { rule ->
                listOf(SingBoxRoutingRule(
                    match = SingBoxRoutingMatch.valueOf(rule.match.name),
                    values = listOf(rule.value),
                    action = SingBoxRoutingAction.valueOf(rule.action.name),
                ))
            }.orEmpty()
        },
        resolveDestination = resolveDestination.value,
    )
}

private fun HiddifySettingsUtils.singBoxRules(rule: BuiltInRoutingRule): List<SingBoxRoutingRule> = when (rule) {
    BuiltInRoutingRule.AD_BLOCK -> if (enableAdBlock.value) {
        listOf(SingBoxRoutingRule(
            match = SingBoxRoutingMatch.RULE_SET_URL,
            values = listOf("$GEOSITE_ROOT/geosite-category-ads-all.srs"),
            action = SingBoxRoutingAction.BLOCK,
        ))
    } else {
        emptyList()
    }
    BuiltInRoutingRule.DIRECT_DOMAINS -> if (directDomainsEnabled.value) {
        customDirectDomains.value.split(",")
            .map { it.trim().removePrefix("*.") }
            .filter { it.isNotEmpty() }
            .takeIf { it.isNotEmpty() }
            ?.let {
                listOf(SingBoxRoutingRule(
                    match = SingBoxRoutingMatch.DOMAIN_SUFFIX,
                    values = it,
                    action = SingBoxRoutingAction.DIRECT,
                ))
            }.orEmpty()
    } else {
        emptyList()
    }
    BuiltInRoutingRule.BYPASS_LAN -> if (bypassLan.value) {
        listOf(SingBoxRoutingRule(
            match = SingBoxRoutingMatch.IP_CIDR,
            values = listOf(
                "192.168.0.0/16",
                "10.0.0.0/8",
                "172.16.0.0/12",
                "fc00::/7",
                "fe80::/10",
            ),
            action = SingBoxRoutingAction.DIRECT,
        ))
    } else {
        emptyList()
    }
    BuiltInRoutingRule.ANDROID_SERVICES -> if (androidServices.value) {
        listOf(
            SingBoxRoutingRule(
                match = SingBoxRoutingMatch.RULE_SET_URL,
                values = listOf("$GEOSITE_ROOT/geosite-android.srs", "$GEOSITE_ROOT/geosite-googlefcm.srs"),
                action = SingBoxRoutingAction.DIRECT,
            ),
            SingBoxRoutingRule(
                match = SingBoxRoutingMatch.DOMAIN_SUFFIX,
                values = listOf("android.com", "mtalk.google.com"),
                action = SingBoxRoutingAction.DIRECT,
            ),
        )
    } else {
        emptyList()
    }
    BuiltInRoutingRule.BYPASS_REGION -> if (bypassRegion.value && routingRegion.value != RoutingRegion.NONE) {
        val code = routingRegion.value.code
        listOf(SingBoxRoutingRule(
            match = SingBoxRoutingMatch.RULE_SET_URL,
            values = listOf("$COUNTRY_RULES_ROOT/geosite-$code.srs", "$COUNTRY_RULES_ROOT/geoip-$code.srs"),
            action = SingBoxRoutingAction.DIRECT,
        ))
    } else {
        emptyList()
    }
}
