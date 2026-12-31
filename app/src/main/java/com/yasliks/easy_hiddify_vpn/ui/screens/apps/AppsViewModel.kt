package com.yasliks.easy_hiddify_vpn.ui.screens.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasliks.business.apps.AppRoutingMode
import com.yasliks.business.apps.AppsRepository
import com.yasliks.easy_hiddify_vpn.ui.screens.apps.model.AppsEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.apps.model.AppsFilter
import com.yasliks.easy_hiddify_vpn.ui.screens.apps.model.AppsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
internal class AppsViewModel @Inject constructor(
    private val repository: AppsRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val filter = MutableStateFlow(AppsFilter.ALL)
    private val showSystemApps = MutableStateFlow(false)

    val state = combine(
        repository.routingSelection,
        searchQuery,
        filter,
        repository.selectionLocked,
        showSystemApps,
    ) { selection, query, selectedFilter, selectionLocked, includeSystem ->
        val activeFilter = if (selection.mode == AppRoutingMode.ALL) AppsFilter.ALL else selectedFilter
        val visibleApps = selection.apps.filter { includeSystem || !it.isSystem }
        AppsUiState(
            apps = visibleApps.filter { app ->
                val matchesFilter = when (activeFilter) {
                    AppsFilter.ALL -> true
                    AppsFilter.ENABLED -> app.isSelected
                    AppsFilter.DISABLED -> !app.isSelected
                }
                matchesFilter && (app.name.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true))
            }.toImmutableList(),
            searchQuery = query,
            filter = activeFilter,
            allSelected = visibleApps.isNotEmpty() && visibleApps.all { it.isSelected },
            showSystemApps = includeSystem,
            selectionLocked = selectionLocked,
            routingMode = selection.mode,
            showRoutingModePicker = !selection.simpleMode,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = AppsUiState(
            selectionLocked = repository.isSelectionLocked(),
        ),
    )

    fun onEvent(event: AppsEvent) {
        when (event) {
            is AppsEvent.Search -> searchQuery.value = event.query
            is AppsEvent.Filter -> filter.value = event.filter
            is AppsEvent.ShowSystemApps -> showSystemApps.value = event.enabled
            is AppsEvent.ToggleApp -> viewModelScope.launch {
                repository.toggleApp(
                    id = event.id,
                    mode = event.mode,
                )
            }
            is AppsEvent.SetRoutingMode -> viewModelScope.launch { repository.setRoutingMode(mode = event.mode) }
            is AppsEvent.ToggleAll -> viewModelScope.launch {
                repository.toggleAll(
                    mode = event.mode,
                    includeSystem = showSystemApps.value,
                )
            }
        }
    }
}
