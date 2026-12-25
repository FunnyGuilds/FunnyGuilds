package net.dzikoysk.funnyguilds.feature.items.gui

import net.dzikoysk.funnyguilds.config.sections.items.GuildItemDefinition
import net.dzikoysk.funnyguilds.config.sections.items.ItemDisplayConfig
import net.dzikoysk.funnyguilds.config.sections.items.ItemsSnapshot
import net.dzikoysk.funnyguilds.feature.items.ItemRequirementResult.ItemCountResult
import net.dzikoysk.funnyguilds.shared.bukkit.ItemUtils
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockConstruction
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import kotlin.test.assertEquals

class GuiItemBuilderTest {

    @Test
    fun `rendering uses captured material and keeps blank lines in item and display lore`() {
        val source = GuildItemDefinition("DIAMOND").apply {
            name = "Fee"
            lore = arrayListOf(null, "Cost")
            resolve("item")
            material = "EMERALD"
        }
        val item = ItemsSnapshot.ItemDefinition(source)
        val display = ItemsSnapshot.DisplayConfig(ItemDisplayConfig().apply {
            additionalLore = arrayListOf(null, "Missing: {MISSING}")
        })
        val meta = mock(ItemMeta::class.java)
        mockConstruction(ItemStack::class.java) { stack, context ->
            assertEquals(Material.EMERALD, context.arguments()[0])
            `when`(stack.itemMeta).thenReturn(meta)
        }.use {
            GuiItemBuilder.buildWithDisplay(item, display, ItemCountResult(4, 1, 0))
        }

        verify(meta).lore(listOf(
            Component.empty(), ItemUtils.coloredWithoutItalics("Cost"),
            Component.empty(), ItemUtils.coloredWithoutItalics("Missing: 3")
        ))
    }
}
