package net.dzikoysk.funnyguilds.feature.panel

import net.dzikoysk.funnyguilds.config.sections.PanelConfiguration
import net.dzikoysk.funnyguilds.config.sections.items.GuildItemDefinition
import net.dzikoysk.funnyguilds.feature.items.gui.GuiItemBuilder
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mockConstruction
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class GuildPanelIconTest {

    @Test
    fun `role and territory icon defaults resolve and both chain names select the same item`() {
        val screens = PanelConfiguration().screens
        val materials = screens.permissionMaterials.values + screens.expansionMaterials.values
        materials.forEach { assertNotNull(GuiItemBuilder.matchIconMaterial(it), it) }

        val chain = assertNotNull(GuiItemBuilder.matchIconMaterial("CHAIN"))
        assertSame(chain, GuiItemBuilder.matchIconMaterial("IRON_CHAIN"))
        assertSame(chain, GuiItemBuilder.matchIconMaterial("minecraft:iron_chain"))
        assertNull(GuiItemBuilder.matchIconMaterial("NONEXISTENT_ICON"))
    }

    @Test
    fun `an override constructs the final item directly and an unknown override keeps the template material`() {
        val definition = GuildItemDefinition("PAPER").apply {
            name = "{NAME}"
            lore = listOf("{STATE}")
        }
        mockConstruction(ItemStack::class.java) { stack, context ->
            `when`(stack.type).thenReturn(context.arguments()[0] as Material)
        }.use {
            val chain = assertNotNull(GuiItemBuilder.matchIconMaterial("IRON_CHAIN"))
            for (name in listOf("CHAIN", "IRON_CHAIN", "minecraft:iron_chain")) {
                assertSame(chain, GuiItemBuilder.buildSimple(GuildItemDefinition(name), null).type)
            }

            val bucket = GuiItemBuilder.buildSimple(definition, "LAVA_BUCKET")
            assertSame(Material.LAVA_BUCKET, bucket.type)
            verify(bucket, never()).setType(Material.LAVA_BUCKET)
            assertSame(Material.PAPER, GuiItemBuilder.buildSimple(definition, "NONEXISTENT_ICON").type)
        }

        assertEquals("PAPER", definition.material)
    }
}
