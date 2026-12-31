package com.yasliks.easy_hiddify_vpn.data.apps

import androidx.datastore.core.DataStore
import com.yas.database.repo.AppsRepo
import com.yasliks.business.apps.AppRoutingMode
import com.yasliks.business.apps.AppRoutingSelection
import com.yasliks.database.data.SettingsData
import com.yasliks.business.apps.AppSelectionGate
import com.yasliks.easy_hiddify_vpn.data.vpn.SingBoxConnection
import com.yasliks.business.apps.AppsRepository
import com.yasliks.business.apps.InstalledApp
import com.yasliks.hiddify_library_lib.EasyHiddify
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

internal class AndroidAppsRepository @Inject constructor(
    private val appsRepo: AppsRepo,
    private val settings: DataStore<SettingsData>,
    private val installedApps: InstalledAppsSync,
    private val gate: AppSelectionGate,
    private val singBox: SingBoxConnection,
    hiddify: EasyHiddify,
) : AppsRepository {
    private val vpn = hiddify.state

    override val routingSelection = combine(
        appsRepo.getAllFlow().onStart { installedApps.awaitInitialSync() },
        settings.data,
        installedApps.systemAppPackages,
    ) { apps, stored, systemPackages ->
        val mode = stored.routingMode()
        val bypassed = stored.bypassedAppPackagesList.toSet()
        AppRoutingSelection(
            simpleMode = stored.simpleSettingsMode,
            mode = mode,
            apps = apps.map { app ->
                InstalledApp(
                    id = app.id,
                    packageName = app.packageName,
                    name = app.name,
                    isSelected = when (mode) {
                        AppRoutingMode.ALL -> true
                        AppRoutingMode.ONLY_SELECTED -> app.isSelected
                        AppRoutingMode.BYPASS_SELECTED -> app.packageName in bypassed
                    },
                    iconPath = app.iconPath,
                    isSystem = app.packageName in systemPackages,
                )
            }.toImmutableList(),
        )
    }.distinctUntilChanged()

    override val selectionLocked = combine(
        vpn.connected,
        vpn.connectionState,
        singBox.status,
    ) { connected, phase, singBoxStatus ->
        connected || phase.isTransitioning || singBoxStatus.connected || singBoxStatus.phase.isTransitioning
    }.distinctUntilChanged()

    override fun isSelectionLocked(): Boolean =
        vpn.connected.value || vpn.connectionState.value.isTransitioning || singBox.active

    override suspend fun setRoutingMode(mode: AppRoutingMode) = gate.update(isLocked = ::isSelectionLocked) {
        settings.updateData { stored ->
            if (stored.simpleSettingsMode) stored else stored.toBuilder().setAppRoutingMode(mode.toStoredMode()).build()
        }
    }

    override suspend fun toggleApp(
        id: Int,
        mode: AppRoutingMode,
    ) = gate.update(isLocked = ::isSelectionLocked) {
        if (settings.data.first().routingMode() != mode) return@update
        when (mode) {
            AppRoutingMode.ALL -> Unit
            AppRoutingMode.ONLY_SELECTED -> installedApps.toggleApp(id = id)
            AppRoutingMode.BYPASS_SELECTED -> {
                val packageName = appsRepo.getAll().firstOrNull { it.id == id }?.packageName ?: return@update
                updateBypassedApps { if (packageName in it) it - packageName else it + packageName }
            }
        }
    }

    override suspend fun toggleAll(
        mode: AppRoutingMode,
        includeSystem: Boolean,
    ) = gate.update(isLocked = ::isSelectionLocked) {
        if (settings.data.first().routingMode() != mode) return@update
        when (mode) {
            AppRoutingMode.ALL -> Unit
            AppRoutingMode.ONLY_SELECTED -> installedApps.toggleAll(includeSystem = includeSystem)
            AppRoutingMode.BYPASS_SELECTED -> {
                val systemPackages = installedApps.systemAppPackages.value
                val packages = appsRepo.getAll().map { it.packageName }
                    .filter { includeSystem || it !in systemPackages }.toSet()
                if (packages.isNotEmpty()) {
                    updateBypassedApps { if (it.containsAll(packages)) it - packages else it + packages }
                }
            }
        }
    }

    private suspend fun updateBypassedApps(transform: (Set<String>) -> Set<String>) {
        settings.updateData { current ->
            current.toBuilder()
                .clearBypassedAppPackages()
                .addAllBypassedAppPackages(transform(current.bypassedAppPackagesList.toSet()))
                .build()
        }
    }
}
