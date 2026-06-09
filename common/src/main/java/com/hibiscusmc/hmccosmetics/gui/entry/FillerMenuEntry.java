package com.hibiscusmc.hmccosmetics.gui.entry;

import com.hibiscusmc.hmccosmetics.gui.MenuEntry;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * A purely decorative entry with no click behavior, used to fill empty viewport
 * slots of scrollable panes.
 */
public class FillerMenuEntry implements MenuEntry {

    private final ItemStack item;

    public FillerMenuEntry(@NotNull ItemStack item) {
        this.item = item;
    }

    @Override
    @NotNull
    public ItemStack render(@NotNull MenuView view, int slot) {
        return item.clone();
    }

    @Override
    public void click(@NotNull MenuView view, int slot, ClickType clickType) {
        // decorative only
    }
}
