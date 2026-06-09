package com.hibiscusmc.hmccosmetics.gui.source;

import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetics;
import com.hibiscusmc.hmccosmetics.gui.MenuEntry;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.PaneContent;
import com.hibiscusmc.hmccosmetics.gui.PaneContentSource;
import com.hibiscusmc.hmccosmetics.gui.entry.CosmeticMenuEntry;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.hibiscuscommons.config.serializer.ItemSerializer;
import me.lojosho.shaded.configurate.BasicConfigurationNode;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Auto-populates a pane from the cosmetic registry with declarative filters and an
 * optional item template, removing the need to declare one menu item per cosmetic.
 * <p>
 * Template strings support the {@code <cosmetic_id>} placeholder. A template without
 * a {@code material} inherits the cosmetic's own material. Pane-level
 * {@code equipped-item-template}, {@code locked-item-template} and {@code actions}
 * blocks are applied per cosmetic, matching the legacy per-item config keys.
 */
public class CosmeticsPaneSource implements PaneContentSource {

    private final boolean permissionOnly;
    private final List<MenuEntry> entries = new ArrayList<>();

    public CosmeticsPaneSource(@NotNull ConfigurationNode paneConfig) {
        ConfigurationNode filter = paneConfig.node("filter");
        permissionOnly = filter.node("permission-only").getBoolean(false);

        Set<String> slotFilter = readStringSet(filter.node("slot"), s -> s.toUpperCase(Locale.ROOT));
        Boolean dyeableFilter = filter.node("dyeable").virtual() ? null : filter.node("dyeable").getBoolean(false);
        Set<String> include = readStringSet(filter.node("include"), s -> s.toLowerCase(Locale.ROOT));
        Set<String> exclude = readStringSet(filter.node("exclude"), s -> s.toLowerCase(Locale.ROOT));

        List<Cosmetic> cosmetics = new ArrayList<>(Cosmetics.values());
        cosmetics.sort(Comparator.comparing(cosmetic -> cosmetic.getId().toLowerCase(Locale.ROOT)));

        for (Cosmetic cosmetic : cosmetics) {
            String id = cosmetic.getId().toLowerCase(Locale.ROOT);
            if (!slotFilter.isEmpty() && !slotFilter.contains(cosmetic.getSlot().getName())) continue;
            if (dyeableFilter != null && cosmetic.isDyeable() != dyeableFilter) continue;
            if (!include.isEmpty() && !include.contains(id)) continue;
            if (exclude.contains(id)) continue;

            CosmeticMenuEntry entry = createEntry(cosmetic, paneConfig);
            if (entry != null) entries.add(entry);
        }
    }

    @Override
    @NotNull
    public PaneContent resolve(@NotNull MenuView view) {
        if (!permissionOnly) return PaneContent.flowing(entries);
        return PaneContent.flowing(entries.stream()
                .filter(entry -> view.getHolder().canEquipCosmetic(((CosmeticMenuEntry) entry).getCosmetic(), true))
                .toList());
    }

    private CosmeticMenuEntry createEntry(@NotNull Cosmetic cosmetic, @NotNull ConfigurationNode paneConfig) {
        ConfigurationNode config = BasicConfigurationNode.root();
        ItemStack displayItem = null;
        try {
            config.node("cosmetic").set(cosmetic.getId());

            ConfigurationNode template = paneConfig.node("item-template");
            if (!template.virtual() && !template.empty()) {
                ConfigurationNode itemNode = config.node("item");
                copySubstituted(template, itemNode, cosmetic.getId());
                if (itemNode.node("material").virtual() && cosmetic.getMaterial() != null) {
                    itemNode.node("material").set(cosmetic.getMaterial());
                }
                displayItem = ItemSerializer.INSTANCE.deserialize(ItemStack.class, itemNode);
            }

            copyTemplateBlock(paneConfig.node("equipped-item-template"), config.node("equippedItem"), cosmetic);
            copyTemplateBlock(paneConfig.node("locked-item-template"), config.node("lockedItem"), cosmetic);
            copyTemplateBlock(paneConfig.node("actions"), config.node("actions"), cosmetic);
        } catch (SerializationException e) {
            MessagesUtil.sendDebugMessages("Failed to build menu entry for cosmetic " + cosmetic.getId() + ": " + e.getMessage());
            return null;
        }
        return new CosmeticMenuEntry(cosmetic, config, displayItem);
    }

    private static void copyTemplateBlock(@NotNull ConfigurationNode template, @NotNull ConfigurationNode target, @NotNull Cosmetic cosmetic) throws SerializationException {
        if (template.virtual() || template.empty()) return;
        copySubstituted(template, target, cosmetic.getId());
    }

    /**
     * Deep-copies a configuration node, replacing {@code <cosmetic_id>} in every string value.
     */
    private static void copySubstituted(@NotNull ConfigurationNode from, @NotNull ConfigurationNode to, @NotNull String cosmeticId) throws SerializationException {
        if (from.isMap()) {
            for (var child : from.childrenMap().entrySet()) {
                copySubstituted(child.getValue(), to.node(child.getKey()), cosmeticId);
            }
        } else if (from.isList()) {
            for (ConfigurationNode child : from.childrenList()) {
                copySubstituted(child, to.appendListNode(), cosmeticId);
            }
        } else {
            Object raw = from.raw();
            if (raw instanceof String string) {
                to.set(string.replace("<cosmetic_id>", cosmeticId));
            } else {
                to.set(raw);
            }
        }
    }

    private interface StringMapper {
        String map(String input);
    }

    @NotNull
    private static Set<String> readStringSet(@NotNull ConfigurationNode node, @NotNull StringMapper mapper) {
        Set<String> values = new HashSet<>();
        if (node.virtual()) return values;
        try {
            if (node.isList()) {
                List<String> list = node.getList(String.class);
                if (list != null) for (String value : list) values.add(mapper.map(value));
            } else {
                String value = node.getString();
                if (value != null) values.add(mapper.map(value));
            }
        } catch (SerializationException e) {
            MessagesUtil.sendDebugMessages("Invalid filter list at " + node.path() + ": " + e.getMessage());
        }
        return values;
    }
}
