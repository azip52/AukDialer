package auk.dialer.vroot.controller

import android.provider.CallLog
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import auk.dialer.vroot.modal.repository.callHistoryProjection
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallHandlingTest {
    @Test
    fun historyUsesStandardAccountFieldsWithoutTheVendorLabel() {
        val columns = callHistoryProjection().toList()
        assertFalse("phone_account_label" in columns)
        assertTrue(CallLog.Calls.PHONE_ACCOUNT_COMPONENT_NAME in columns)
        assertTrue(CallLog.Calls.PHONE_ACCOUNT_ID in columns)
        assertTrue(CallLog.Calls.NUMBER_PRESENTATION in columns)
        assertEquals(columns.size, columns.distinct().size)
    }

    @Test
    @Suppress("DEPRECATION")
    fun endpointTypesCoverTheAudioPickerAndRejectAmbiguousRoutes() {
        assertEquals(CallEndpoint.TYPE_EARPIECE, endpointType(CallAudioState.ROUTE_EARPIECE))
        assertEquals(CallEndpoint.TYPE_SPEAKER, endpointType(CallAudioState.ROUTE_SPEAKER))
        assertEquals(CallEndpoint.TYPE_WIRED_HEADSET, endpointType(CallAudioState.ROUTE_WIRED_HEADSET))
        assertEquals(CallEndpoint.TYPE_BLUETOOTH, endpointType(CallAudioState.ROUTE_BLUETOOTH))
        assertNull(endpointType(CallAudioState.ROUTE_WIRED_OR_EARPIECE))
        assertNull(endpointType(0))
    }

    @Test
    @Suppress("DEPRECATION")
    fun onlyConfirmedBuiltInDevicesCanCompleteAHandsetSwitchEarly() {
        val speaker = CallAudioState.ROUTE_SPEAKER
        val ear = CallAudioState.ROUTE_EARPIECE
        val mask = speaker or ear
        assertEquals(speaker, confirmedBuiltInRoute(speaker, CallEndpoint.TYPE_SPEAKER, mask))
        assertEquals(ear, confirmedBuiltInRoute(ear, CallEndpoint.TYPE_EARPIECE, mask))
        assertNull(confirmedBuiltInRoute(null, CallEndpoint.TYPE_SPEAKER, mask))
        assertNull(confirmedBuiltInRoute(speaker, CallEndpoint.TYPE_EARPIECE, mask))
        assertNull(confirmedBuiltInRoute(ear, CallEndpoint.TYPE_EARPIECE, speaker))
        assertNull(confirmedBuiltInRoute(speaker, CallEndpoint.TYPE_SPEAKER, mask or CallAudioState.ROUTE_BLUETOOTH))
        assertNull(confirmedBuiltInRoute(CallAudioState.ROUTE_WIRED_HEADSET, CallEndpoint.TYPE_WIRED_HEADSET, mask))
    }

    @Test
    fun repeatedAudioAndNotificationUpdatesReuseOneBackgroundLookup() = runBlocking {
        val owner = Thread.currentThread()
        val ready = CompletableDeferred<Unit>()
        val lookup = NotificationLookup<String, String>(this)
        val load = {
            assertTrue(Thread.currentThread() !== owner)
            "caller"
        }
        assertNull(lookup.getOrLoad("a", load) { ready.complete(Unit) })
        assertNull(lookup.getOrLoad("a", { error("duplicate lookup") }) {})
        withTimeout(5000) { ready.await() }
        assertEquals("caller", lookup.getOrLoad("a", { error("unexpected reload") }) {})
        lookup.clear()
    }

    @Test
    fun anOldLookupCannotReplaceANewCallerOrRefreshAfterHangup() = runBlocking {
        val lookup = NotificationLookup<String, String>(this)
        val started = CompletableDeferred<Unit>()
        val release = CountDownLatch(1)
        val ready = CompletableDeferred<Unit>()
        val updates = mutableListOf<String>()
        lookup.getOrLoad("first", {
            started.complete(Unit)
            release.await(5, TimeUnit.SECONDS)
            "old"
        }) { updates.add("stale") }
        try {
            withTimeout(5000) { started.await() }
            assertNull(lookup.getOrLoad("next", { "new" }) {
                updates.add("new")
                ready.complete(Unit)
            })
            withTimeout(5000) { ready.await() }
        } finally {
            release.countDown()
        }
        assertEquals("new", lookup.getOrLoad("next", { error("reload") }) {})
        lookup.clear()
        assertNull(lookup.getOrLoad("next", { "another call" }) { updates.add("late") })
        lookup.clear()
        coroutineContext[kotlinx.coroutines.Job]!!.children.toList().forEach { it.join() }
        assertEquals(listOf("new"), updates)
    }
}
