package com.hibiscusmc.hmccosmetics.gui.entry;

import com.hibiscusmc.hmccosmetics.gui.MenuEntry;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * A generated entry representing a cosmetic category. Clicking navigates the owning
 * directory pane into that category.
 */
public class DirectoryMenuEntry implements MenuEntry {

    private final String paneId;
    private final String path;
    private final ItemStack item;

    public DirectoryMenuEntry(@NotNull String paneId, @NotNull String path, @NotNull ItemStack item) {
        this.paneId = paneId;
        this.path = path;
        this.item = item;
    }

    @Override
    @NotNull
    public ItemStack render(@NotNull MenuView view, int slot) {
        return item.clone();
    }

    @Override
    public void click(@NotNull MenuView view, int slot, ClickType clickType) {
        view.navigateInto(paneId, path);
    }

    @NotNull
    public String getPath() {
        return path;
    }
}
