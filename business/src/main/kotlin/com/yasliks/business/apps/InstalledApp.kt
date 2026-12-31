package com.yasliks.business.apps

data class InstalledApp(
    val id: Int,
    val packageName: String,
    val name: String,
    val isSelected: Boolean,
    val iconPath: String?,
    val isSystem: Boolean = false,
) {
    val iconPathNotNull: String get() = iconPath.orEmpty()
}
