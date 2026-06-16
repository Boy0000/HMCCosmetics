package com.hibiscusmc.hmccosmetics.gui;

import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetics;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.shaded.configurate.BasicConfigurationNode;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

/**
 * Builds the baked-in default menu when no menu file claims the {@code default} id.
 * The plugin ships no premade menu files; the default is generated from the loaded
 * cosmetics per {@link DefaultMenuType}:
 * <ul>
 *   <li>{@code COSMETIC} - one submenu per cosmetic slot in use, each laid out like
 *       the classic default menu: a left-column sidebar with the current type at the
 *       top and the remaining types below it, and the content area auto-populated
 *       with that slot's cosmetics. The first slot's submenu is the {@code default}
 *       menu; the rest are {@code default_<slot>}.</li>
 *   <li>{@code FILE} - a single directory menu browsing the cosmetics folder
 *       structure (categories).</li>
 * </ul>
 */
public final class DefaultMenus {

    public static final String DEFAULT_MENU_ID = "default";

    /** Preferred sidebar ordering; slots not listed here are appended alphabetically. */
    private static final List<String> SLOT_ORDER = List.of(
            "HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "MAINHAND", "OFFHAND", "BACKPACK", "BALLOON"
    );

    private static final List<String> TEMPLATE_LORE = List.of(
            "",
            "<gray>Enabled: <#6D9DC5>%HMCCosmetics_equipped_<cosmetic_id>%",
            "<gray>Allowed: <#6D9DC5>%HMCCosmetics_unlocked_<cosmetic_id>%"
    );

    public static void register() {
        // A menus/ file named default.yml takes precedence over the generated menu.
        if (Menus.hasMenu(DEFAULT_MENU_ID)) return;
        try {
            switch (Settings.getDefaultMenuType()) {
                case FILE -> registerFileMenu();
                case COSMETIC -> registerCosmeticMenus();
            }
        } catch (SerializationException e) {
            MessagesUtil.sendDebugMessages("Failed to build the built-in default menu: " + e.getMessage(), Level.WARNING);
        }
    }

    /**
     * COSMETIC mode: one sidebar submenu per slot in use, auto-populated with that
     * slot's cosmetics. The first slot is the {@code default} menu.
     */
    private static void registerCosmeticMenus() throws SerializationException {
        Map<String, List<Cosmetic>> bySlot = new HashMap<>();
        for (Cosmetic cosmetic : Cosmetics.values()) {
            bySlot.computeIfAbsent(cosmetic.getSlot().getName(), slot -> new ArrayList<>()).add(cosmetic);
        }
        if (bySlot.isEmpty()) return;

        List<String> slots = orderedSlots(bySlot.keySet());
        for (int i = 0; i < slots.size(); i++) {
            registerSlotMenu(slots, i, bySlot);
        }
    }

    /**
     * Builds the submenu for the slot at {@code currentIndex}: a left-column sidebar
     * (current type at the top, the rest in rotation below) plus an auto-populated
     * content pane and pagination footer.
     */
    private static void registerSlotMenu(@NotNull List<String> slots, int currentIndex, @NotNull Map<String, List<Cosmetic>> bySlot) throws SerializationException {
        int rows = Math.max(2, Math.min(6, Settings.getDefaultMenuRows()));
        String currentSlot = slots.get(currentIndex);
        String id = menuId(slots, currentIndex);

        ConfigurationNode root = BasicConfigurationNode.root();
        root.node("title").set(Settings.getDefaultMenuTitle());
        root.node("rows").set(rows);

        // Sidebar: the left column. Current type at the top, others rotate below it.
        ConfigurationNode sidebar = root.node("panes", "sidebar");
        sidebar.node("slots").setList(String.class, columnSlots(rows));
        ConfigurationNode sidebarItems = sidebar.node("items");
        addTypeButton(sidebarItems.node("current"), 0, currentSlot, bySlot.get(currentSlot), id);

        List<Integer> targets = sidebarTargets(rows, slots.size() - 1);
        for (int k = 1; k < slots.size() && (k - 1) < targets.size(); k++) {
            String otherSlot = slots.get((currentIndex + k) % slots.size());
            addTypeButton(sidebarItems.node("type_" + otherSlot.toLowerCase(Locale.ROOT)), targets.get(k - 1), otherSlot, bySlot.get(otherSlot), menuId(slots, slots.indexOf(otherSlot)));
        }

        // Content: columns 1-8 of every row but the last, auto-populated with this slot's cosmetics.
        ConfigurationNode content = root.node("panes", "content");
        content.node("slots").setList(String.class, contentSlots(rows));
        content.node("source").set("cosmetics");
        content.node("filter", "slot").set(currentSlot);
        content.node("sort").set("weight");
        content.node("scroll", "mode").set("PAGINATED");
        content.node("scroll", "direction").set("VERTICAL");
        content.node("itemTemplate", "lore").setList(String.class, TEMPLATE_LORE);

        // Footer: pagination + search along the bottom row, beside the sidebar.
        ConfigurationNode footer = root.node("panes", "footer");
        footer.node("slots").set(((rows - 1) * 9 + 1) + "-" + ((rows - 1) * 9 + 8));
        addContentControls(footer.node("items"));

        new Menu(id, root);
    }

    /**
     * FILE mode: one directory menu browsing the category tree.
     */
    private static void registerFileMenu() throws SerializationException {
        int rows = Math.max(2, Math.min(6, Settings.getDefaultMenuRows()));

        ConfigurationNode root = BasicConfigurationNode.root();
        root.node("title").set(Settings.getDefaultMenuTitle());
        root.node("rows").set(rows);

        ConfigurationNode content = root.node("panes", "content");
        content.node("slots").set("0-" + (rows * 9 - 10));
        content.node("source").set("directory");
        content.node("root").set("");
        content.node("includeSets").set(true);
        content.node("sort").setList(String.class, List.of("weight", "name"));
        content.node("scroll", "mode").set("PAGINATED");
        content.node("scroll", "direction").set("VERTICAL");
        content.node("directoryItem", "material").set("CHEST");
        content.node("directoryItem", "name").set("<yellow><directory_name>");
        content.node("itemTemplate", "lore").setList(String.class, TEMPLATE_LORE);

        ConfigurationNode footer = root.node("panes", "footer");
        footer.node("slots").set((rows * 9 - 9) + "-" + (rows * 9 - 1));
        ConfigurationNode footerItems = footer.node("items");

        ConfigurationNode back = footerItems.node("back");
        back.node("slots").set("0");
        back.node("item", "material").set("ARROW");
        back.node("item", "name").set("<gray>Back");
        back.node("type").set("empty");
        back.node("actions", "any").set("[BACK] content");
        addContentControls(footerItems);

        new Menu(DEFAULT_MENU_ID, root);
    }

    /**
     * Adds a sidebar button (pane-local index) that opens the given slot's submenu.
     */
    private static void addTypeButton(@NotNull ConfigurationNode button, int paneIndex, @NotNull String slotName, @NotNull List<Cosmetic> cosmetics, @NotNull String targetMenuId) throws SerializationException {
        button.node("slots").set(String.valueOf(paneIndex));
        button.node("item", "material").set(iconMaterial(cosmetics));
        button.node("item", "name").set("<blue>" + prettify(slotName) + " Cosmetics");
        button.node("type").set("empty");
        button.node("actions", "any").setList(String.class, List.of(
                "[MENU] " + targetMenuId,
                "[SOUND] minecraft:ui.button.click 1 1"
        ));
    }

    /**
     * Adds previous-page / next-page / search controls (pane-local indices) to a footer.
     */
    private static void addContentControls(@NotNull ConfigurationNode items) throws SerializationException {
        ConfigurationNode previous = items.node("previous_page");
        previous.node("slots").set("2");
        previous.node("item", "material").set("ARROW");
        previous.node("item", "name").set("<gray>Previous Page");
        previous.node("type").set("control");
        previous.node("pane").set("content");
        previous.node("control").set("previous");
        previous.node("hideWhenUnusable").set(true);

        ConfigurationNode next = items.node("next_page");
        next.node("slots").set("4");
        next.node("item", "material").set("ARROW");
        next.node("item", "name").set("<gray>Next Page");
        next.node("type").set("control");
        next.node("pane").set("content");
        next.node("control").set("next");
        next.node("hideWhenUnusable").set(true);

        ConfigurationNode search = items.node("search");
        search.node("slots").set("7");
        search.node("item", "material").set("COMPASS");
        search.node("item", "name").set("<aqua>Search");
        search.node("type").set("empty");
        search.node("actions", "any").set("[SEARCH]");
    }

    /**
     * The menu id for the slot at the given index: the first slot is the
     * {@code default} menu, the rest are {@code default_<slot>}.
     */
    @NotNull
    private static String menuId(@NotNull List<String> slots, int index) {
        return index == 0 ? DEFAULT_MENU_ID : DEFAULT_MENU_ID + "_" + slots.get(index).toLowerCase(Locale.ROOT);
    }

    /**
     * Orders the in-use slots by {@link #SLOT_ORDER}, appending unknown slots
     * alphabetically.
     */
    @NotNull
    private static List<String> orderedSlots(@NotNull java.util.Set<String> used) {
        List<String> ordered = new ArrayList<>(used);
        ordered.sort(Comparator
                .comparingInt((String slot) -> {
                    int index = SLOT_ORDER.indexOf(slot.toUpperCase(Locale.ROOT));
                    return index < 0 ? Integer.MAX_VALUE : index;
                })
                .thenComparing(slot -> slot.toLowerCase(Locale.ROOT)));
        return ordered;
    }

    /**
     * The left-column slots for a menu of the given height: 0, 9, 18, ...
     */
    @NotNull
    private static List<String> columnSlots(int rows) {
        List<String> column = new ArrayList<>(rows);
        for (int r = 0; r < rows; r++) column.add(String.valueOf(r * 9));
        return column;
    }

    /**
     * Sidebar pane-local indices for the non-current types. A blank row is left
     * below the current type (the classic look) when there is room for it.
     */
    @NotNull
    private static List<Integer> sidebarTargets(int rows, int otherCount) {
        List<Integer> targets = new ArrayList<>();
        int start = otherCount <= rows - 2 ? 2 : 1; // leave a gap below the current type when it fits
        for (int index = start; index < rows; index++) targets.add(index);
        return targets;
    }

    /**
     * Content viewport ranges: columns 1-8 of every row except the footer row.
     */
    @NotNull
    private static List<String> contentSlots(int rows) {
        List<String> content = new ArrayList<>();
        for (int r = 0; r < rows - 1; r++) {
            int base = r * 9;
            content.add((base + 1) + "-" + (base + 8));
        }
        return content;
    }

    /**
     * Picks a representative icon material for a slot button: the first cosmetic
     * (by id) that has a material, falling back to a chest.
     */
    @NotNull
    private static String iconMaterial(@NotNull List<Cosmetic> cosmetics) {
        return cosmetics.stream()
                .sorted(Comparator.comparing(cosmetic -> cosmetic.getId().toLowerCase(Locale.ROOT)))
                .map(Cosmetic::getMaterial)
                .filter(material -> material != null && !material.isEmpty())
                .findFirst()
                .orElse("CHEST");
    }

    /**
     * Turns a slot name into a display name: "HELMET" -> "Helmet".
     */
    @NotNull
    private static String prettify(@NotNull String name) {
        String[] words = name.split("[_-]");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (!result.isEmpty()) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return result.isEmpty() ? name : result.toString();
    }

    private DefaultMenus() {
    }
}
