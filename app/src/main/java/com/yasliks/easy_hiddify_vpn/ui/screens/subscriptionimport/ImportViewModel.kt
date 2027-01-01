package com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasliks.business.subscriptions.SubscriptionImport
import com.yasliks.business.servers.LatencyProbe
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.yasliks.business.subscriptions.domain.ImportKind
import com.yasliks.business.subscriptions.domain.ImportRequest
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.model.ImportError
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.model.ImportEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.model.ImportState
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.model.ImportUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.SocketTimeoutException
import javax.inject.Inject
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

@HiltViewModel
internal class ImportViewModel @Inject constructor(
    private val subscriptionImport: SubscriptionImport,
    private val subscriptionRepository: com.yasliks.business.subscriptions.SubscriptionRepository,
    private val probe: LatencyProbe,
) : ViewModel() {
    private val _state = MutableStateFlow<ImportState?>(null)
    private val _deleteFailures = Channel<Unit>(capacity = Channel.CONFLATED)
    private var operation: Job? = null
    private val pendingImports = ArrayDeque<ImportRequest>()
    private var autoPreviewQueue = false
    private var usePendingPreviews = false

    internal fun openDeepLink(requests: List<ImportRequest>) {
        openQueue(requests = requests)
    }

    private fun openQueue(requests: List<ImportRequest>) {
        val first = requests.firstOrNull() ?: return
        if (_state.value?.busy == true) return
        open(request = first)
        pendingImports.addAll(requests.drop(1))
        _state.value = _state.value?.copy(remainingImports = pendingImports.size)
    }
    internal val state = combine(
        _state,
        subscriptionImport.subscriptions.onStart { emit(persistentListOf()) },
    ) { draft, subscriptions ->
        ImportUiState(
            draft = draft,
            subscriptions = subscriptions,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = ImportUiState(),
    )
    internal val deleteFailures = _deleteFailures.receiveAsFlow()

    internal fun onEvent(event: ImportEvent) {
        when (event) {
            is ImportEvent.Open -> open(request = event.request)
            is ImportEvent.EditInput -> _state.value?.request?.let {
                if (_state.value?.busy != true) {
                    _state.value = _state.value?.copy(
                        request = it.copy(input = event.input),
                        error = ImportError.NONE,
                    )
                }
            }
            is ImportEvent.EditName -> _state.value?.let {
                if (!it.busy && it.preview == null) {
                    _state.value = it.copy(request = it.request.copy(name = event.name))
                }
            }
            is ImportEvent.Refresh -> refreshSubscription(url = event.url)
            is ImportEvent.RefreshAll -> refreshSubscriptions(urls = event.urls)
            is ImportEvent.Delete -> perform(stage = "delete subscription") { current ->
                subscriptionImport.delete(url = event.url)
                current
            }
            is ImportEvent.DeleteFromMain -> deleteSubscriptionFromMain(url = event.url)
            ImportEvent.Close -> close()
            ImportEvent.Preview -> preview()
            ImportEvent.CancelPreview -> cancelPreview()
            ImportEvent.Save -> save()
            ImportEvent.Ping -> ping()
            is ImportEvent.SaveWorkingOnly -> _state.value?.let {
                if (!it.busy && it.latency != null) {
                    _state.value = it.copy(saveWorkingOnly = event.enabled)
                }
            }
        }
    }

    internal fun openPreview(
        url: String,
        preview: com.yasliks.business.subscriptions.domain.ImportPreview,
    ): Boolean {
        if (_state.value != null) return false
        _state.value = ImportState(
            request = ImportRequest(
                input = url,
                kind = ImportKind.SUBSCRIPTION,
            ),
            preview = preview,
        )
        return true
    }

    private fun open(request: ImportRequest) {
        if (_state.value?.busy != true) {
            pendingImports.clear()
            autoPreviewQueue = false
            usePendingPreviews = false
            _state.value = ImportState(request = request)
        }
    }

    private fun close() {
        if (_state.value?.busy != true) {
            pendingImports.clear()
            autoPreviewQueue = false
            usePendingPreviews = false
            _state.value = null
        }
    }

    private fun preview() {
        val request = _state.value?.request ?: return
        perform(stage = "download or parse preview", canCancel = true) { draft ->
            val requests = request.individualRequests()
            val first = requests.first()
            val pending = if (usePendingPreviews) subscriptionRepository.getPendingPreview(url = first.input) else null
            val result = pending ?: subscriptionImport.preview(request = first)
            currentCoroutineContext().ensureActive()
            if (requests.size > 1) {
                pendingImports.addAll(requests.drop(1))
                autoPreviewQueue = true
            }
            draft.copy(
                request = first,
                preview = result,
                remainingImports = pendingImports.size,
            )
        }
    }

    private fun cancelPreview() {
        val current = _state.value ?: return
        if (!current.canCancel) return
        operation?.cancel()
        _state.value = current.copy(
            busy = false,
            canCancel = false,
            isPinging = false,
        )
    }

    private fun ping() {
        val preview = _state.value?.preview ?: return
        if (preview.subscription == null) return
        perform(stage = "check preview latency", canCancel = true, pinging = true) { draft ->
            var results = persistentMapOf<String, Long>()
            val (json, links) = preview.servers.map { it.config }
                .partition { it.trimStart().startsWith(char = '{') }
            for (batch in links.chunked(size = probe.maxBatchSize) + json.map { listOf(it) }) {
                probe.measureBatch(configs = batch) { index, pingMs ->
                    withContext(context = Dispatchers.Main.immediate) {
                        ensureActive()
                        results = results.putting(key = batch[index], value = pingMs)
                        _state.value = _state.value?.copy(latency = results)
                    }
                }
            }
            draft.copy(latency = results)
        }
    }

    private fun save() {
        if (_state.value?.let { it.saveWorkingOnly && it.workingCount == 0 } == true) return
        perform(stage = "save confirmed preview", onSuccess = {
            if (_state.value == null) autoPreviewQueue = false
            if (autoPreviewQueue) preview()
        }) { current ->
            val preview = requireNotNull(value = current.preview)
            subscriptionImport.save(
                preview = preview,
                selectedConfigs = if (current.saveWorkingOnly) {
                    current.latency.orEmpty().keys.filter { current.isWorking(config = it) }.toSet()
                } else {
                    null
                },
            )
            pendingImports.removeFirstOrNull()?.let { request ->
                ImportState(request = request, remainingImports = pendingImports.size)
            }
        }
    }

    private fun refreshSubscription(url: String) {
        if (_state.value?.busy == true) return
        open(
            request = ImportRequest(
                input = url,
                kind = ImportKind.SUBSCRIPTION,
            ),
        )
        preview()
    }

    private fun refreshSubscriptions(urls: List<String>) {
        if (_state.value != null || urls.isEmpty()) return
        openQueue(requests = urls.distinct().map { url ->
            ImportRequest(input = url, kind = ImportKind.SUBSCRIPTION)
        })
        autoPreviewQueue = true
        usePendingPreviews = true
        preview()
    }

    private fun deleteSubscriptionFromMain(url: String) {
        viewModelScope.launch {
            try {
                subscriptionImport.delete(url = url)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w("EasyVpnImport", "Could not delete subscription (${failure.javaClass.simpleName})")
                _deleteFailures.trySend(Unit)
            }
        }
    }

    private fun perform(
        stage: String,
        canCancel: Boolean = false,
        pinging: Boolean = false,
        onSuccess: () -> Unit = {},
        action: suspend (ImportState) -> ImportState?,
    ) {
        val current = _state.value ?: return
        if (current.busy) return
        val draft = current.copy(
            error = ImportError.NONE,
            saveWorkingOnly = !pinging && current.saveWorkingOnly,
        )
        _state.value = draft.copy(
            busy = true,
            canCancel = canCancel,
            isPinging = pinging,
            latency = if (pinging) null else draft.latency,
        )
        operation = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val result = action(draft)
                ensureActive()
                _state.value = result
                onSuccess()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: SocketTimeoutException) {
                ensureActive()
                Log.w("EasyVpnImport", "Timed out: $stage (${draft.request.kind})")
                _state.value = draft.copy(
                    error = ImportError.TIMEOUT,
                    latency = if (pinging) _state.value?.latency else draft.latency,
                )
            } catch (failure: Exception) {
                ensureActive()
                Log.w("EasyVpnImport", "Failed to $stage (${draft.request.kind}, ${failure.javaClass.simpleName})")
                _state.value = draft.copy(
                    error = ImportError.FAILED,
                    latency = if (pinging) _state.value?.latency else draft.latency,
                )
            } finally {
                if (operation == coroutineContext.job) operation = null
            }
        }
        operation?.start()
    }
}
