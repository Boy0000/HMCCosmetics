package com.hibiscusmc.hmccosmetics.gui;

import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Describes how a menu entry should be shaded.
 *
 * @param state the shade state of the entry for the current holder
 * @param itemModel the item model key used by the MODERN shading type, or null to leave the item model untouched
 */
public record ShadeProfile(@NotNull ShadeState state, @Nullable Key itemModel) {
}
