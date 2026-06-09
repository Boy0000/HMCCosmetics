package com.hibiscusmc.hmccosmetics.gui.source;

import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.set.CosmeticSet;
import com.hibiscusmc.hmccosmetics.gui.entry.CosmeticMenuEntry;
import com.hibiscusmc.hmccosmetics.gui.entry.SetMenuEntry;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.hibiscuscommons.config.serializer.ItemSerializer;
import me.lojosho.shaded.configurate.BasicConfigurationNode;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Builds generated cosmetic entries from a pane's templates. Shared by every
 * auto-populating pane source.
 */
public final class CosmeticEntryFactory {

    /**
     * Creates an entry for a cosmetic, applying the pane's {@code item-template},
     * {@code equipped-item-template}, {@code locked-item-template} and {@code actions}
     * blocks with {@code <cosmetic_id>} substituted.
     */
    @Nullable
    public static CosmeticMenuEntry create(@NotNull Cosmetic cosmetic, @NotNull ConfigurationNode paneConfig) {
        ConfigurationNode config = BasicConfigurationNode.root();
        ItemStack displayItem = null;
        Map<String, String> placeholders = Map.of("<cosmetic_id>", cosmetic.getId());
        try {
            config.node("cosmetic").set(cosmetic.getId());

            ConfigurationNode template = paneConfig.node("item-template");
            if (!template.virtual() && !template.empty()) {
                ConfigurationNode itemNode = config.node("item");
                copySubstituted(template, itemNode, placeholders);
                if (itemNode.node("material").virtual() && cosmetic.getMaterial() != null) {
                    itemNode.node("material").set(cosmetic.getMaterial());
                }
                displayItem = ItemSerializer.INSTANCE.deserialize(ItemStack.class, itemNode);
            }

            copyTemplateBlock(paneConfig.node("equipped-item-template"), config.node("equippedItem"), placeholders);
            copyTemplateBlock(paneConfig.node("locked-item-template"), config.node("lockedItem"), placeholders);
            copyTemplateBlock(paneConfig.node("actions"), config.node("actions"), placeholders);
        } catch (SerializationException e) {
            MessagesUtil.sendDebugMessages("Failed to build menu entry for cosmetic " + cosmetic.getId() + ": " + e.getMessage());
            return null;
        }
        return new CosmeticMenuEntry(cosmetic, config, displayItem);
    }

    /**
     * Creates an entry for a cosmetic set, applying the pane's templates with
     * {@code <set_id>} substituted. Without an {@code item-template} the set's own
     * display item is used.
     */
    @Nullable
    public static SetMenuEntry createSet(@NotNull CosmeticSet set, @NotNull ConfigurationNode paneConfig) {
        ConfigurationNode config = BasicConfigurationNode.root();
        ItemStack displayItem = null;
        Map<String, String> placeholders = Map.of("<set_id>", set.getId());
        try {
            config.node("set").set(set.getId());

            ConfigurationNode template = paneConfig.node("item-template");
            if (!template.virtual() && !template.empty()) {
                ConfigurationNode itemNode = config.node("item");
                copySubstituted(template, itemNode, placeholders);
                if (!itemNode.node("material").virtual()) {
                    displayItem = ItemSerializer.INSTANCE.deserialize(ItemStack.class, itemNode);
                }
            }

            copyTemplateBlock(paneConfig.node("equipped-item-template"), config.node("equippedItem"), placeholders);
            copyTemplateBlock(paneConfig.node("locked-item-template"), config.node("lockedItem"), placeholders);
            copyTemplateBlock(paneConfig.node("actions"), config.node("actions"), placeholders);
        } catch (SerializationException e) {
            MessagesUtil.sendDebugMessages("Failed to build menu entry for set " + set.getId() + ": " + e.getMessage());
            return null;
        }
        return new SetMenuEntry(set, config, displayItem);
    }

    public static void copyTemplateBlock(@NotNull ConfigurationNode template, @NotNull ConfigurationNode target, @NotNull Map<String, String> placeholders) throws SerializationException {
        if (template.virtual() || template.empty()) return;
        copySubstituted(template, target, placeholders);
    }

    /**
     * Deep-copies a configuration node, replacing the given placeholders in every string value.
     */
    public static void copySubstituted(@NotNull ConfigurationNode from, @NotNull ConfigurationNode to, @NotNull Map<String, String> placeholders) throws SerializationException {
        if (from.isMap()) {
            for (var child : from.childrenMap().entrySet()) {
                copySubstituted(child.getValue(), to.node(child.getKey()), placeholders);
            }
        } else if (from.isList()) {
            for (ConfigurationNode child : from.childrenList()) {
                copySubstituted(child, to.appendListNode(), placeholders);
            }
        } else {
            Object raw = from.raw();
            if (raw instanceof String string) {
                for (Map.Entry<String, String> placeholder : placeholders.entrySet()) {
                    string = string.replace(placeholder.getKey(), placeholder.getValue());
                }
                to.set(string);
            } else {
                to.set(raw);
            }
        }
    }

    private CosmeticEntryFactory() {
    }
}
