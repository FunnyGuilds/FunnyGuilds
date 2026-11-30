package net.dzikoysk.funnyguilds

import com.dzikoysk.sqiffy.SqiffyDatabase
import com.dzikoysk.sqiffy.migrator.SqiffyMigrator
import net.dzikoysk.funnyguilds.server.ServerContext
import net.dzikoysk.funnyguilds.server.ServerPlugin
import kotlin.reflect.KClass

class FunnyGuilds(
    val database: SqiffyDatabase<*>,
    val modules: List<FunnyModule> = emptyList()
) {

    private val components: MutableMap<KClass<out FunnyComponent>, FunnyComponent> = mutableMapOf()

    fun registerComponent(component: FunnyComponent) {
        require(component::class !in components.keys) { "Component ${component::class} is already registered!" }
        components[component::class] = component
    }

    @Suppress("UNCHECKED_CAST")
    fun <C : FunnyComponent> getComponent(componentClass: KClass<C>): C =
        components[componentClass] as? C? ?: throw IllegalStateException("Component $componentClass is not registered!")

    inline fun <reified T : FunnyComponent> getComponent(): T =
        getComponent(T::class)

    private val serverPlugin = object : ServerPlugin {

        override fun onLoad(context: ServerContext) {
            try {
                val initContext = InitContext()
                modules.forEach { it.onLoad(initContext) }

                val changeLog = database.generateChangeLog(tables = initContext.definitions.map { it::class })
                database.runMigrations(SqiffyMigrator(changeLog = changeLog))
            } catch (failure: Exception) {
                database.close()
                throw failure
            }
        }

        override fun onEnable(context: ServerContext) {
            modules.forEach {
                it.onEnable(context, this@FunnyGuilds)
            }
        }

        override fun onDisable(context: ServerContext) {
            try {
                modules.forEach { it.onDisable(context, this@FunnyGuilds) }
            } finally {
                database.close()
            }
        }

    }

    fun getServerPlugin(): ServerPlugin =
        serverPlugin

}
