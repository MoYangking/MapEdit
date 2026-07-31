package com.mapeditor.ui.framework

import com.badlogic.gdx.utils.Disposable
import com.mapeditor.event.EventListener
import com.mapeditor.event.Events

/**
 * Tracks event-bus subscriptions and allows disposing/unsubscribing in one place.
 *
 * NOTE: This only supports class-based events (the common case in this repo).
 */
class EventSubscriptions : Disposable {
    private val disposers = mutableListOf<() -> Unit>()

    fun <T : Any> on(
        eventClass: Class<T>,
        priority: Int = Events.DEFAULT_PRIORITY,
        handler: (T) -> Unit
    ) {
        val listener = EventListener<T> { event -> handler(event) }
        Events.on(eventClass, listener, priority)
        disposers.add { Events.remove(eventClass, listener) }
    }

    inline fun <reified T : Any> on(
        priority: Int = Events.DEFAULT_PRIORITY,
        noinline handler: (T) -> Unit
    ) {
        on(T::class.java, priority, handler)
    }

    override fun dispose() {
        // Unsubscribe in reverse order to be safe w/ potential priority ties.
        for (i in disposers.size - 1 downTo 0) {
            try {
                disposers[i].invoke()
            } catch (_: Exception) {
                // Best-effort unsubscribe; never crash on dispose.
            }
        }
        disposers.clear()
    }
}
