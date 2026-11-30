package net.dzikoysk.funnyguilds.server.event

import kotlin.reflect.KClass

class FunnyEventDispatcher {

    private data class Listener(
        val type: KClass<out FunnyEvent>,
        val priority: FunnyEventPriority,
        val call: (FunnyEvent) -> Unit
    )

    private val listeners = mutableListOf<Listener>()

    fun <EVENT : FunnyEvent> register(type: KClass<EVENT>, priority: FunnyEventPriority, listener: (EVENT) -> Unit) {
        listeners.add(Listener(type, priority) {
            @Suppress("UNCHECKED_CAST")
            listener(it as EVENT)
        })
    }

    fun call(event: FunnyEvent) {
        listeners.filter { it.type.isInstance(event) }
            .sortedBy { it.priority }
            .forEach { it.call(event) }
    }

}
