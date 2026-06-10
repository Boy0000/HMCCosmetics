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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Level;

/**
 * Builds the baked-in default menu when no menu file claims the {@code default} id.
 * The plugin ships no premade menu files; the default is generated from the loaded
 * cosmetics per {@link DefaultMenuType}:
 * <ul>
 *   <li>{@code COSMETIC} - a main menu with one button per cosmetic slot in use,
 *       each opening a generated {@code default_<slot>} submenu.</li>
 *   <li>{@code FILE} - a single directory menu browsing the cosmetics folder
 *       structure (categories).</li>
 * </ul>
 */
public final class DefaultMenus {

    public static final String DEFAULT_MENU_ID = "default";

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
     * COSMETIC mode: main menu of slot buttons plus one generated submenu per slot.
     */
    private static void registerCosmeticMenus() throws SerializationException {
        Map<String, List<Cosmetic>> bySlot = new TreeMap<>();
        for (Cosmetic cosmetic : Cosmetics.values()) {
            bySlot.computeIfAbsent(cosmetic.getSlot().getName(), slot -> new ArrayList<>()).add(cosmetic);
        }

        ConfigurationNode root = BasicConfigurationNode.root();
        root.node("title").set(Settings.getDefaultMenuTitle());
        root.node("rows").set(Math.max(1, Math.min(6, Math.ceilDiv(Math.max(1, bySlot.size()), 9))));
        ConfigurationNode items = root.node("panes", "main", "items");

        int index = 0;
        for (Map.Entry<String, List<Cosmetic>> entry : bySlot.entrySet()) {
            String slotName = entry.getKey();
            String submenuId = DEFAULT_MENU_ID + "_" + slotName.toLowerCase(Locale.ROOT);

            ConfigurationNode button = items.node(slotName.toLowerCase(Locale.ROOT));
            button.node("slots").set(String.valueOf(index++));
            button.node("item", "material").set(iconMaterial(entry.getValue()));
            button.node("item", "name").set("<blue>" + prettify(slotName) + " Cosmetics");
            button.node("type").set("empty");
            button.node("actions", "any").set("[MENU] " + submenuId);

            registerSlotSubmenu(submenuId, slotName);
        }

        new Menu(DEFAULT_MENU_ID, root);
    }

    private static void registerSlotSubmenu(@NotNull String id, @NotNull String slotName) throws SerializationException {
        int rows = Math.max(2, Settings.getDefaultMenuRows());

        ConfigurationNode root = BasicConfigurationNode.root();
        root.node("title").set(Settings.getDefaultMenuTitle());
        root.node("rows").set(rows);

        ConfigurationNode content = root.node("panes", "content");
        content.node("slots").set("0-" + (rows * 9 - 10));
        content.node("source").set("cosmetics");
        content.node("filter", "slot").set(slotName);
        content.node("sort").set("weight");
        content.node("scroll", "mode").set("PAGINATED");
        content.node("scroll", "direction").set("VERTICAL");
        content.node("itemTemplate", "lore").setList(String.class, TEMPLATE_LORE);

        ConfigurationNode footer = root.node("panes", "footer");
        footer.node("slots").set((rows * 9 - 9) + "-" + (rows * 9 - 1));
        addFooterControls(footer.node("items"), "[MENU] " + DEFAULT_MENU_ID);

        new Menu(id, root);
    }

    /**
     * FILE mode: one directory menu browsing the category tree.
     */
    private static void registerFileMenu() throws SerializationException {
        int rows = Math.max(2, Settings.getDefaultMenuRows());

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
        addFooterControls(footer.node("items"), "[BACK] content");

        new Menu(DEFAULT_MENU_ID, root);
    }

    private static void addFooterControls(@NotNull ConfigurationNode items, @NotNull String backAction) throws SerializationException {
        ConfigurationNode back = items.node("back");
        back.node("slots").set("0");
        back.node("item", "material").set("ARROW");
        back.node("item", "name").set("<gray>Back");
        back.node("type").set("empty");
        back.node("actions", "any").set(backAction);

        ConfigurationNode previous = items.node("previous_page");
        previous.node("slots").set("3");
        previous.node("item", "material").set("ARROW");
        previous.node("item", "name").set("<gray>Previous Page");
        previous.node("type").set("control");
        previous.node("pane").set("content");
        previous.node("control").set("previous");
        previous.node("hideWhenUnusable").set(true);

        ConfigurationNode next = items.node("next_page");
        next.node("slots").set("5");
        next.node("item", "material").set("ARROW");
        next.node("item", "name").set("<gray>Next Page");
        next.node("type").set("control");
        next.node("pane").set("content");
        next.node("control").set("next");
        next.node("hideWhenUnusable").set(true);

        ConfigurationNode search = items.node("search");
        search.node("slots").set("8");
        search.node("item", "material").set("COMPASS");
        search.node("item", "name").set("<aqua>Search");
        search.node("type").set("empty");
        search.node("actions", "any").set("[SEARCH]");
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
