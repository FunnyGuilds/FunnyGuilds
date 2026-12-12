package net.dzikoysk.funnyguilds.server.event

interface FunnyEvent

interface CancellableEvent : FunnyEvent {
    var cancelled: Boolean
}

/** Register callbacks during dispatch. They run on the thread that completes the enclosing transaction. */
interface TransactionalEvent : FunnyEvent {

    /** Runs only after the transaction has committed. */
    fun onCommit(action: () -> Unit)

    /** Runs only after the transaction has rolled back. */
    fun onRollback(action: () -> Unit)

}

enum class FunnyEventPriority {
    LOWEST,
    LOW,
    NORMAL,
    HIGH,
    HIGHEST,
    MONITOR
}
