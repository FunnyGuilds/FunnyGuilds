package net.dzikoysk.funnyguilds.server.command

import net.dzikoysk.funnyguilds.server.entity.FunnyPlayer

interface FunnyCommandContext {

    val entry: FunnyCommandEntry
    val caller: FunnyPlayer?
    val args: List<String>

    fun sendMessage(message: String)

    fun getArgumentOrNull(name: String): String? =
        args.getOrNull(entry.parameters.indexOf(name))

    fun getArgument(name: String): String =
        requireNotNull(getArgumentOrNull(name)) { "Argument $name not found!" }

}

fun interface FunnyCommand {
    fun execute(context: FunnyCommandContext)
}

data class FunnyCommandEntry(
    val pattern: String,
    val permission: String,
    val command: FunnyCommand,
    val aliases: List<String> = emptyList()
) {

    val name: String = pattern.substringBefore(" ")
    internal val parameters: List<String>
    private val requiredParameters: Int

    init {
        val arguments = pattern.split(" ").drop(1)
        parameters = arguments.map { it.trim('{', '}', '[', ']') }
        requiredParameters = arguments.count { it.startsWith("{") }
    }

    constructor(
        pattern: String,
        permission: String,
        aliases: List<String> = emptyList(),
        command: FunnyCommandContext.() -> Unit
    ) : this(
        pattern,
        permission,
        { ctx -> command(ctx) },
        aliases
    )

    fun execute(context: FunnyCommandContext) {
        if (context.args.size !in requiredParameters..parameters.size) {
            context.sendMessage("Usage: /$pattern")
            return
        }
        command.execute(context)
    }

}

fun interface FunnyCommandFactory {
    fun create(): FunnyCommandEntry
}
