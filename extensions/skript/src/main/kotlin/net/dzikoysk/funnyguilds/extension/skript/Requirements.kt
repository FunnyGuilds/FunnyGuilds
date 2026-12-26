package net.dzikoysk.funnyguilds.extension.skript

import net.dzikoysk.funnyguilds.config.sections.items.GuildItemSet
import net.dzikoysk.funnyguilds.config.sections.items.ItemsConfiguration
import net.dzikoysk.funnyguilds.shared.bukkit.ItemUtils
import org.bukkit.inventory.ItemStack

/** Legacy VIP means the highest-priority permissioned set, independent of the current player. */
internal fun ItemsConfiguration.creationSet(vip: Boolean): GuildItemSet {
    val sets = setsSortedByPriority
    if (vip) sets.firstOrNull { it.permission != null }?.let { return it }
    return sets.firstOrNull { it.permission == null } ?: GuildItemSet()
}

internal fun Syntax.requirements() {
    for (vip in listOf(false, true)) {
        val target = "(to create|for) guild" + if (vip) " [(for|with)] vip" else ""
        value<Number>("[required] (exp|experience) $target") { plugin.itemsConfiguration.creationSet(vip).requiredLevel }
        value<Number>("[required] money $target") { plugin.itemsConfiguration.creationSet(vip).requiredMoney }
        values<ItemStack>("[required] items $target") {
            val config = plugin.itemsConfiguration
            ItemUtils.buildRequiredItems(config.creationSet(vip), config).map(ItemStack::clone)
        }
    }
    values<ItemStack>("[required] items (to|for) enlarge guild") { plugin.pluginConfiguration.enlargeItems.map(ItemStack::clone) }
    values<ItemStack>("[required] items (to|for) join guild") { plugin.pluginConfiguration.joinItems.map(ItemStack::clone) }
    values<ItemStack>("[required] items (to|for) extension [of] [guild] validity") { plugin.pluginConfiguration.validityItems.map(ItemStack::clone) }
    values<ItemStack>("[required] items (to|for) teleport guild[( |-)(home|base)]") { plugin.pluginConfiguration.baseItems.map(ItemStack::clone) }
}
