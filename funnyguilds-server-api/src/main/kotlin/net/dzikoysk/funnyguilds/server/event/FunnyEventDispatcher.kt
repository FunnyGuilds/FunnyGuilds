package net.dzikoysk.funnyguilds.server.event

import kotlin.reflect.KClass

class FunnyEventDispatcher {

    private data class Listener(
        val type: KClass<out FunnyEvent>,
        val priority: FunnyEventPriority,
        val call: (FunnyEvent) -> Unit
    )

    private var listeners = emptyList<Listener>()

    fun <EVENT : FunnyEvent> register(type: KClass<EVENT>, priority: FunnyEventPriority, listener: (EVENT) -> Unit) {
        val registered = Listener(type, priority) {
            @Suppress("UNCHECKED_CAST")
            listener(it as EVENT)
        }
        listeners = (listeners + registered).sortedBy { it.priority }
    }

    fun <EVENT : FunnyEvent> call(event: EVENT): EVENT {
        for (listener in listeners) {
            if (listener.type.isInstance(event)) {
                listener.call(event)
            }
        }
        return event
    }

}
