package com.yasliks.business.settings

enum class VpnCore {
    HIDDIFY,
    SING_BOX,
    ;

    val isSingBox: Boolean get() = this == SING_BOX
}
