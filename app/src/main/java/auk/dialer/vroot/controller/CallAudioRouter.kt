package auk.dialer.vroot.controller

import android.os.Build
import android.os.OutcomeReceiver
import android.os.SystemClock
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.CallEndpointException
import android.telecom.InCallService
import androidx.annotation.RequiresApi
import auk.dialer.vroot.controller.journal.Journal
import auk.dialer.vroot.controller.journal.routes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// A route denotes a class of device. Never arbitrarily pick one of several Bluetooth devices.
@Suppress("DEPRECATION")
@RequiresApi(34)
internal fun endpointType(route: Int): Int? = when (route) {
    CallAudioState.ROUTE_EARPIECE -> CallEndpoint.TYPE_EARPIECE
    CallAudioState.ROUTE_SPEAKER -> CallEndpoint.TYPE_SPEAKER
    CallAudioState.ROUTE_BLUETOOTH -> CallEndpoint.TYPE_BLUETOOTH
    CallAudioState.ROUTE_WIRED_HEADSET -> CallEndpoint.TYPE_WIRED_HEADSET
    else -> null
}

// An endpoint *change* is a confirmation. Do not infer success from a request or its return.
// The three-argument CallAudioState constructor cannot preserve a Bluetooth device list.
@Suppress("DEPRECATION")
@RequiresApi(34)
internal fun confirmedBuiltInRoute(pending: Int?, endpoint: Int, supported: Int): Int? {
    if (pending != CallAudioState.ROUTE_SPEAKER && pending != CallAudioState.ROUTE_EARPIECE) return null
    if (supported and CallAudioState.ROUTE_BLUETOOTH != 0 || supported and pending == 0) return null
    return pending.takeIf { endpointType(it) == endpoint }
}

/** Owned by a single InCallService. Telecom callbacks and requests all run on the main thread. */
internal class CallAudioRouter(
    private val service: InCallService,
    private val scope: CoroutineScope,
    private val showProgress: (Boolean) -> Unit
) {
    private class Request(val route: Int, val started: Long = SystemClock.elapsedRealtime()) {
        fun elapsed() = SystemClock.elapsedRealtime() - started
    }

    private var endpoints = emptyList<CallEndpoint>()
    private var pending: Request? = null
    private var timeout: Job? = null

    @RequiresApi(34)
    fun devicesChanged(devices: List<CallEndpoint>) {
        endpoints = devices.toList()
    }

    @Suppress("DEPRECATION")
    @RequiresApi(34)
    fun endpointChanged(endpoint: CallEndpoint, previous: CallAudioState?): CallAudioState? {
        val request = pending ?: return null
        val state = previous ?: return null
        val route = confirmedBuiltInRoute(request.route, endpoint.endpointType, state.supportedRouteMask)
            ?: return null
        Journal.note { "audio switch: endpoint changed after ${request.elapsed()} ms" }
        return CallAudioState(state.isMuted, route, state.supportedRouteMask)
    }

    fun switchTo(route: Int) {
        if (pending?.route == route) return
        val request = Request(route)
        pending = request
        showProgress(true)
        timeout?.cancel()
        timeout = scope.launch {
            // A missing vendor callback must never leave the audio button disabled.
            delay(4000)
            if (pending === request) {
                Journal.note { "audio switch: no confirmation after ${request.elapsed()} ms" }
                reset()
            }
        }
        if (Build.VERSION.SDK_INT >= 34 && requestEndpoint(request)) return
        requestLegacy(request)
    }

    @RequiresApi(34)
    private fun requestEndpoint(request: Request): Boolean {
        val type = endpointType(request.route) ?: return false
        val endpoint = endpoints.singleOrNull { it.endpointType == type } ?: return false
        return try {
            service.requestCallEndpointChange(
                endpoint, service.mainExecutor,
                object : OutcomeReceiver<Void, CallEndpointException> {
                    override fun onResult(result: Void?) {
                        // Wait for an actual device or audio-state callback before changing the UI.
                        Journal.note { "audio switch: endpoint accepted after ${request.elapsed()} ms" }
                    }

                    override fun onError(error: CallEndpointException) {
                        if (pending !== request) return
                        Journal.note { "audio switch: endpoint error ${error.code} after ${request.elapsed()} ms" }
                        if (error.code == CallEndpointException.ERROR_ANOTHER_REQUEST ||
                            error.code == CallEndpointException.ERROR_REQUEST_TIME_OUT
                        ) {
                            // A newer request may already be in progress. Do not switch it back.
                            reset()
                        } else {
                            requestLegacy(request)
                        }
                    }
                }
            )
            Journal.note { "audio switch: endpoint API returned in ${request.elapsed()} ms" }
            true
        } catch (e: RuntimeException) {
            Journal.failed(e) { "audio switch: endpoint request" }
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun requestLegacy(request: Request) {
        if (pending !== request) return
        try {
            service.setAudioRoute(request.route)
            Journal.note { "audio switch: route API returned in ${request.elapsed()} ms" }
        } catch (e: RuntimeException) {
            Journal.failed(e) { "audio switch: route request" }
            reset()
        }
    }

    fun confirmed(route: Int?) {
        val request = pending ?: return
        if (request.route != route) return
        Journal.note { "audio switch: ${routes(request.route)} confirmed after ${request.elapsed()} ms" }
        reset()
    }

    fun reset() {
        timeout?.cancel()
        timeout = null
        pending = null
        showProgress(false)
    }
}
