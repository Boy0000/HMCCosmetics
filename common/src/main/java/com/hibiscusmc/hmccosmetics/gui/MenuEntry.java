package com.hibiscusmc.hmccosmetics.gui;

import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A single renderable, clickable unit inside a menu. Entries are produced by a
 * {@link PaneContentSource} and rendered per {@link MenuView}.
 */
public interface MenuEntry {

    /**
     * Renders the item shown in the menu for this entry. Returning null or an air
     * item passes rendering to the next entry in the slot (priority stacking).
     *
     * @param view the open menu view
     * @param slot the absolute inventory slot being rendered
     * @return the rendered item, or null to skip this entry
     */
    @Nullable
    ItemStack render(@NotNull MenuView view, int slot);

    /**
     * Handles a click on this entry. The view re-renders itself after this returns.
     *
     * @param view the open menu view
     * @param slot the absolute inventory slot that was clicked
     * @param clickType the type of click
     */
    void click(@NotNull MenuView view, int slot, ClickType clickType);

    /**
     * Priority for stacked entries in the same slot; highest priority renders first.
     */
    default int priority() {
        return 1;
    }

    /**
     * The shading profile of this entry, or null if the entry is not shadeable
     * (rendered with the clear background by the TEXT shading type).
     */
    @Nullable
    default ShadeProfile shadeProfile(@NotNull MenuView view) {
        return null;
    }
}
