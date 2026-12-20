package app.lawnchair.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.annotation.Discouraged
import androidx.compose.runtime.Composable
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import app.lawnchair.LawnchairApp
import app.lawnchair.preferences2.PreferenceManager2
import com.patrykmichalik.opto.core.PreferenceImpl
import com.patrykmichalik.opto.core.getFromPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

@Discouraged("This is a blocking read, use firstCached() for non-blocking reads or equivalent where possible")
fun <T> Flow<T>.firstBlocking() = runBlocking { first() }

@Composable
fun <T> Flow<T>.collectAsStateBlocking() = collectAsStateWithLifecycle(initialValue = firstBlocking())

fun <C, S> PreferenceImpl<C, S>.firstCached(
    prefs2: PreferenceManager2 = PreferenceManager2.getInstance(LawnchairApp.instance),
): C = getFromPreferences(prefs2.getCachedPreferences())

fun broadcastReceiverFlow(context: Context, filter: IntentFilter) = callbackFlow {
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            trySend(intent)
        }
    }
    context.registerReceiver(receiver, filter)
    awaitClose { context.unregisterReceiver(receiver) }
}

/** Observe the actual interactive state, including a process started with the screen off. */
fun interactiveScreenFlow(context: Context): Flow<Boolean> = callbackFlow {
    val appContext = context.applicationContext
    val powerManager = appContext.getSystemService(PowerManager::class.java)
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            trySend(powerManager?.isInteractive == true)
        }
    }
    val filter = IntentFilter().apply {
        addAction(Intent.ACTION_SCREEN_ON)
        addAction(Intent.ACTION_SCREEN_OFF)
    }
    // These are system broadcasts. Register before sampling to avoid missing a transition.
    appContext.registerReceiver(receiver, filter)
    trySend(powerManager?.isInteractive == true)
    awaitClose { appContext.unregisterReceiver(receiver) }
}.distinctUntilChanged()

fun <T> Flow<T>.dropWhileBusy(): Flow<T> = channelFlow {
    collect { trySend(it) }
}.buffer(0)

fun <T> Flow<T>.subscribeBlocking(
    scope: CoroutineScope,
    block: (T) -> Unit,
) {
    var previous = firstBlocking()
    block(previous)
    this
        .distinctUntilChanged()
        .onEach {
            if (it != previous) {
                previous = it
                block(it)
            }
        }
        .launchIn(scope = scope)
}

fun <T> Flow<T>.observeOnce(
    lifecycleOwner: LifecycleOwner,
    collector: kotlinx.coroutines.flow.FlowCollector<T>,
) {
    lifecycleOwner.lifecycleScope.launch {
        collect(collector = collector)
    }
}
