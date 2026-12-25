package net.dzikoysk.funnyguilds.feature.items;

import net.dzikoysk.funnyguilds.config.sections.items.GuildItemSet;
import net.dzikoysk.funnyguilds.config.sections.items.ItemsConfiguration;
import net.dzikoysk.funnyguilds.config.sections.items.ItemsSnapshot;
import org.bukkit.entity.Player;

public class GuildItemSetService {

    private final ItemsConfiguration config;

    public GuildItemSetService(ItemsConfiguration config) {
        this.config = config;
    }

    public ItemsSnapshot.ItemSet getSetForPlayer(Player player) {
        return getSetForPlayer(player, this.config.snapshot());
    }

    public ItemsSnapshot.ItemSet getSetForPlayer(Player player, ItemsSnapshot snapshot) {
        return snapshot.getSetsSortedByPriority().stream()
                .filter(set -> set.permission == null || player.hasPermission(set.permission))
                .findFirst()
                .orElseGet(() -> new ItemsSnapshot.ItemSet(new GuildItemSet()));
    }

    public String getNameForSet(ItemsSnapshot.ItemSet set) {
        return set.name;
    }

}
