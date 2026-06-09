package com.hibiscusmc.hmccosmetics.gui;

import com.hibiscusmc.hmccosmetics.gui.type.Type;
import me.lojosho.shaded.configurate.ConfigurationNode;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * @deprecated replaced by {@link MenuEntry}; config-declared items are now
 * {@link com.hibiscusmc.hmccosmetics.gui.entry.ConfigMenuEntry}.
 */
@Deprecated(forRemoval = true)
public record MenuItem(@NotNull List<Integer> slots, @NotNull ItemStack item,  Type type, int priority, ConfigurationNode itemConfig) {

}
