package com.hibiscusmc.hmccosmetics.gui;

import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import me.lojosho.shaded.configurate.BasicConfigurationNode;
import me.lojosho.shaded.configurate.ConfigurationNode;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Context handed to a {@link com.hibiscusmc.hmccosmetics.gui.type.Type} when an entry
 * is rendered or clicked. Generated entries (scrolling, directories, search results)
 * may not be backed by a configuration node; {@link #configOrEmpty()} provides a safe
 * empty node for code paths that require one.
 *
 * @param view the open menu view
 * @param config the configuration node backing the entry, or null for generated entries
 * @param cosmetic the cosmetic the entry represents, if already resolved
 * @param slot the absolute inventory slot of the entry
 */
public record MenuEntryContext(
        @NotNull MenuView view,
        @Nullable ConfigurationNode config,
        @Nullable Cosmetic cosmetic,
        int slot
) {

    public Player viewer() {
        return view.getViewer();
    }

    public CosmeticHolder holder() {
        return view.getHolder();
    }

    @NotNull
    public ConfigurationNode configOrEmpty() {
        return config != null ? config : BasicConfigurationNode.root();
    }
}
