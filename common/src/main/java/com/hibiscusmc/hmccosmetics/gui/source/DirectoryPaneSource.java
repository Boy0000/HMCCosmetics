package com.hibiscusmc.hmccosmetics.gui.source;

import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticCategories;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticCategories.CategoryNode;
import com.hibiscusmc.hmccosmetics.cosmetic.set.CosmeticSet;
import com.hibiscusmc.hmccosmetics.cosmetic.set.CosmeticSets;
import com.hibiscusmc.hmccosmetics.gui.MenuEntry;
import com.hibiscusmc.hmccosmetics.gui.MenuSorting;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.PaneContent;
import com.hibiscusmc.hmccosmetics.gui.PaneContentSource;
import com.hibiscusmc.hmccosmetics.gui.entry.CosmeticMenuEntry;
import com.hibiscusmc.hmccosmetics.gui.entry.DirectoryMenuEntry;
import com.hibiscusmc.hmccosmetics.gui.entry.SetMenuEntry;
import com.hibiscusmc.hmccosmetics.gui.search.MenuSearch;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.hibiscuscommons.config.serializer.ItemSerializer;
import me.lojosho.hibiscuscommons.util.AdventureUtils;
import me.lojosho.shaded.configurate.BasicConfigurationNode;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Browses the cosmetic category tree like a file manager: subcategories render as
 * navigable directory icons, cosmetics in the current category render as equippable
 * entries. Per-category display overrides live in the pane's {@code layout:} block,
 * the default folder icon in {@code directory-item:}.
 */
public class DirectoryPaneSource implements PaneContentSource {

    private final String paneId;
    private final ConfigurationNode paneConfig;
    private final String root;
    private final Comparator<Cosmetic> sort;
    private final boolean includeSets;
    private final Map<String, List<MenuEntry>> cache = new HashMap<>();

    public DirectoryPaneSource(@NotNull ConfigurationNode paneConfig) {
        this.paneId = paneConfig.key().toString();
        this.paneConfig = paneConfig;
        this.root = CosmeticCategories.normalize(paneConfig.node("root").getString(""));
        this.sort = MenuSorting.chain(MenuSorting.readTokens(paneConfig.node("sort")));
        this.includeSets = paneConfig.node("include-sets").getBoolean(false);
    }

    @Override
    @NotNull
    public PaneContent resolve(@NotNull MenuView view) {
        String path = view.getNavPath(paneId);
        if (path == null) path = root;

        // Search flattens: matching cosmetics from the whole subtree, no directories.
        String filter = view.getSearchFilter();
        if (!filter.isEmpty()) return PaneContent.flowing(buildSearchEntries(path, filter));

        return PaneContent.flowing(cache.computeIfAbsent(path, this::buildEntries));
    }

    @NotNull
    private List<MenuEntry> buildSearchEntries(@NotNull String path, @NotNull String filter) {
        CategoryNode node = CosmeticCategories.getNode(path);
        if (node == null) return List.of();

        List<Cosmetic> cosmetics = new ArrayList<>(node.getAllCosmetics());
        cosmetics.removeIf(cosmetic -> !MenuSearch.matches(filter, cosmetic));
        cosmetics.sort(sort);

        List<MenuEntry> entries = new ArrayList<>();
        for (Cosmetic cosmetic : cosmetics) {
            CosmeticMenuEntry entry = CosmeticEntryFactory.create(cosmetic, paneConfig);
            if (entry != null) entries.add(entry);
        }
        return entries;
    }

    @NotNull
    private List<MenuEntry> buildEntries(@NotNull String path) {
        CategoryNode node = CosmeticCategories.getNode(path);
        if (node == null) {
            MessagesUtil.sendDebugMessages("Unknown category path '" + path + "' for pane " + paneId);
            return List.of();
        }

        List<MenuEntry> entries = new ArrayList<>();

        List<CategoryNode> children = new ArrayList<>(node.getChildren().values());
        children.sort(Comparator.comparingInt((CategoryNode child) -> -layoutNode(child).node("weight").getInt(0))
                .thenComparing(CategoryNode::getName));
        for (CategoryNode child : children) {
            entries.add(new DirectoryMenuEntry(paneId, child.getPath(), buildDirectoryItem(child)));
        }

        // Sets with a matching explicit category: list before the loose cosmetics (opt-in).
        if (includeSets) {
            List<CosmeticSet> sets = new ArrayList<>();
            for (CosmeticSet set : CosmeticSets.values()) {
                String category = set.getCategory();
                if (category != null && CosmeticCategories.normalize(category).equals(path)) sets.add(set);
            }
            sets.sort(Comparator.comparing(set -> set.getId().toLowerCase(Locale.ROOT)));
            for (CosmeticSet set : sets) {
                SetMenuEntry entry = CosmeticEntryFactory.createSet(set, paneConfig);
                if (entry != null) entries.add(entry);
            }
        }

        List<Cosmetic> cosmetics = new ArrayList<>(node.getCosmetics());
        cosmetics.sort(sort);
        for (Cosmetic cosmetic : cosmetics) {
            CosmeticMenuEntry entry = CosmeticEntryFactory.create(cosmetic, paneConfig);
            if (entry != null) entries.add(entry);
        }

        return entries;
    }

    @NotNull
    private ConfigurationNode layoutNode(@NotNull CategoryNode category) {
        return paneConfig.node("layout", category.getPath());
    }

    @NotNull
    private ItemStack buildDirectoryItem(@NotNull CategoryNode category) {
        ConfigurationNode layout = layoutNode(category);
        String name = layout.node("name").getString(prettify(category.getName()));

        ConfigurationNode iconTemplate = layout.node("icon");
        if (iconTemplate.virtual()) iconTemplate = paneConfig.node("directory-item");

        ItemStack item = null;
        if (!iconTemplate.virtual() && !iconTemplate.empty()) {
            try {
                ConfigurationNode iconNode = BasicConfigurationNode.root();
                CosmeticEntryFactory.copySubstituted(iconTemplate, iconNode, Map.of(
                        "<directory_name>", name,
                        "<directory_path>", category.getPath()
                ));
                item = ItemSerializer.INSTANCE.deserialize(ItemStack.class, iconNode);
            } catch (SerializationException e) {
                MessagesUtil.sendDebugMessages("Invalid directory icon for category " + category.getPath() + ": " + e.getMessage());
            }
        }
        if (item == null) item = new ItemStack(Material.CHEST);

        ItemMeta meta = item.getItemMeta();
        if (meta != null && !meta.hasDisplayName()) {
            meta.displayName(AdventureUtils.MINI_MESSAGE.deserialize(name).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
            item.setItemMeta(meta);
        }
        return item;
    }

    /**
     * Turns a path segment into a display name: "event_hats" -> "Event Hats".
     */
    @NotNull
    private static String prettify(@NotNull String segment) {
        String[] words = segment.split("[_-]");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (!result.isEmpty()) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return result.isEmpty() ? segment : result.toString();
    }
}
