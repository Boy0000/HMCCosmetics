package com.hibiscusmc.hmccosmetics.gui;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A named region of a menu. The viewport is an ordered list of absolute inventory
 * slots; the {@link PaneContentSource} decides what fills it.
 */
public class MenuPane {

    private final String id;
    private final List<Integer> slots;
    private final PaneContentSource source;
    private final PaneScroll scroll;

    public MenuPane(@NotNull String id, @NotNull List<Integer> slots, @NotNull PaneContentSource source) {
        this(id, slots, source, null);
    }

    public MenuPane(@NotNull String id, @NotNull List<Integer> slots, @NotNull PaneContentSource source, @Nullable PaneScroll scroll) {
        this.id = id;
        this.slots = List.copyOf(slots);
        this.source = source;
        this.scroll = scroll;
    }

    @Nullable
    public PaneScroll getScroll() {
        return scroll;
    }

    @NotNull
    public String getId() {
        return id;
    }

    /**
     * The viewport of this pane: absolute inventory slots in fill order.
     */
    @NotNull
    public List<Integer> getSlots() {
        return slots;
    }

    @NotNull
    public PaneContentSource getSource() {
        return source;
    }

    /**
     * Parses the slot list syntax used in menu configs: plain numbers and
     * inclusive ranges ("9-17").
     */
    @NotNull
    public static List<Integer> parseSlots(@NotNull List<String> slotStrings) {
        List<Integer> slots = new ArrayList<>();
        for (String entry : slotStrings) {
            if (entry.contains("-")) {
                String[] split = entry.split("-");
                int min = Integer.parseInt(split[0].trim());
                int max = Integer.parseInt(split[1].trim());
                slots.addAll(range(min, max));
            } else {
                slots.add(Integer.valueOf(entry.trim()));
            }
        }
        return slots;
    }

    @NotNull
    public static List<Integer> range(int min, int max) {
        List<Integer> slots = new ArrayList<>();
        for (int i = min; i <= max; i++) slots.add(i);
        return slots;
    }
}
