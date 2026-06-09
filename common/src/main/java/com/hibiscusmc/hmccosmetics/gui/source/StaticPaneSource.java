package com.hibiscusmc.hmccosmetics.gui.source;

import com.hibiscusmc.hmccosmetics.gui.MenuEntry;
import com.hibiscusmc.hmccosmetics.gui.MenuPane;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.PaneContent;
import com.hibiscusmc.hmccosmetics.gui.PaneContentSource;
import com.hibiscusmc.hmccosmetics.gui.entry.ConfigMenuEntry;
import com.hibiscusmc.hmccosmetics.gui.type.Type;
import com.hibiscusmc.hmccosmetics.gui.type.Types;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.hibiscuscommons.config.serializer.ItemSerializer;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pane content declared inline in configuration (the {@code items:} block).
 * Parsed once at menu load; entries are positioned at fixed pane-local indices
 * with priority stacking per slot.
 */
public class StaticPaneSource implements PaneContentSource {

    private static final Comparator<MenuEntry> PRIORITY_ORDER = Comparator.comparing(MenuEntry::priority).reversed();

    private final Map<Integer, List<MenuEntry>> entries = new HashMap<>();

    public StaticPaneSource(@NotNull ConfigurationNode itemsNode) {
        for (ConfigurationNode config : itemsNode.childrenMap().values()) {
            List<String> slotString;
            try {
                slotString = config.node("slots").getList(String.class);
            } catch (SerializationException e) {
                continue;
            }
            if (slotString == null) {
                MessagesUtil.sendDebugMessages("Unable to get valid slot for " + config.key().toString());
                continue;
            }

            List<Integer> slots = MenuPane.parseSlots(slotString);
            if (slots.isEmpty()) {
                MessagesUtil.sendDebugMessages("Slot is empty for " + config.key().toString());
                continue;
            }

            ItemStack item;
            try {
                item = ItemSerializer.INSTANCE.deserialize(ItemStack.class, config.node("item"));
            } catch (SerializationException e) {
                MessagesUtil.sendDebugMessages("Unable to get valid item for " + config.key().toString() + " " + e.getMessage());
                continue;
            }

            if (item == null) {
                MessagesUtil.sendDebugMessages("Something went wrong with the item creation for " + config.key().toString());
                continue;
            }

            int priority = config.node("priority").getInt(1);

            Type type = Types.getDefaultType();
            if (!config.node("type").virtual()) {
                String typeId = config.node("type").getString("");
                if (Types.isType(typeId)) type = Types.getType(typeId);
            }

            ConfigMenuEntry entry = new ConfigMenuEntry(item, type, priority, config);
            for (Integer slot : slots) {
                List<MenuEntry> slotEntries = entries.computeIfAbsent(slot, s -> new ArrayList<>());
                slotEntries.add(entry);
                slotEntries.sort(PRIORITY_ORDER);
            }
        }
    }

    @Override
    @NotNull
    public PaneContent resolve(@NotNull MenuView view) {
        return PaneContent.positioned(entries);
    }
}
