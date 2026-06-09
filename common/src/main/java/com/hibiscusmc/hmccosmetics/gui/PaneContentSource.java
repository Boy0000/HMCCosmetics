package com.hibiscusmc.hmccosmetics.gui;

import org.jetbrains.annotations.NotNull;

/**
 * Supplies the content of a {@link MenuPane}. Resolved per render pass so sources
 * may react to per-view state (scroll offsets, search filters, navigation).
 */
public interface PaneContentSource {

    @NotNull
    PaneContent resolve(@NotNull MenuView view);
}
