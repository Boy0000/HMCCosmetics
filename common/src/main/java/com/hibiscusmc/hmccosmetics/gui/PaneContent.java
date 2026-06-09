package com.hibiscusmc.hmccosmetics.gui;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * The resolved content of a {@link MenuPane} for one render pass.
 * <p>
 * Positioned entries are keyed by pane-local viewport index (index into
 * {@link MenuPane#getSlots()}), each holding a priority-sorted stack of entries.
 * Flowing entries have no fixed position and are laid onto the remaining
 * viewport slots in order (windowed when the pane scrolls).
 */
public final class PaneContent {

    private static final PaneContent EMPTY = new PaneContent(Map.of(), List.of());

    private final Map<Integer, List<MenuEntry>> positioned;
    private final List<MenuEntry> flowing;

    private PaneContent(@NotNull Map<Integer, List<MenuEntry>> positioned, @NotNull List<MenuEntry> flowing) {
        this.positioned = positioned;
        this.flowing = flowing;
    }

    @NotNull
    public static PaneContent positioned(@NotNull Map<Integer, List<MenuEntry>> positioned) {
        return new PaneContent(positioned, List.of());
    }

    @NotNull
    public static PaneContent flowing(@NotNull List<? extends MenuEntry> flowing) {
        return new PaneContent(Map.of(), List.copyOf(flowing));
    }

    @NotNull
    public static PaneContent of(@NotNull Map<Integer, List<MenuEntry>> positioned, @NotNull List<MenuEntry> flowing) {
        return new PaneContent(positioned, flowing);
    }

    @NotNull
    public static PaneContent empty() {
        return EMPTY;
    }

    @NotNull
    public Map<Integer, List<MenuEntry>> getPositioned() {
        return positioned;
    }

    @NotNull
    public List<MenuEntry> getFlowing() {
        return flowing;
    }
}
