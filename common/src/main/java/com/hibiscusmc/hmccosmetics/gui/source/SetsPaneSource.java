package com.hibiscusmc.hmccosmetics.gui.source;

import com.hibiscusmc.hmccosmetics.cosmetic.set.CosmeticSet;
import com.hibiscusmc.hmccosmetics.cosmetic.set.CosmeticSets;
import com.hibiscusmc.hmccosmetics.gui.MenuEntry;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.PaneContent;
import com.hibiscusmc.hmccosmetics.gui.PaneContentSource;
import com.hibiscusmc.hmccosmetics.gui.entry.SetMenuEntry;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Auto-populates a pane with cosmetic sets. Sets without a usable display item
 * (neither a pane {@code item-template} with a material nor a set {@code item:})
 * are skipped at render time.
 */
public class SetsPaneSource implements PaneContentSource {

    private final boolean permissionOnly;
    private final List<MenuEntry> entries = new ArrayList<>();

    public SetsPaneSource(@NotNull ConfigurationNode paneConfig) {
        ConfigurationNode filter = paneConfig.node("filter");
        permissionOnly = filter.node("permission-only").getBoolean(false);

        Set<String> include = readStringSet(filter.node("include"));
        Set<String> exclude = readStringSet(filter.node("exclude"));

        List<CosmeticSet> sets = new ArrayList<>(CosmeticSets.values());
        sets.sort(Comparator.comparing(set -> set.getId().toLowerCase(Locale.ROOT)));

        for (CosmeticSet set : sets) {
            String id = set.getId().toLowerCase(Locale.ROOT);
            if (!include.isEmpty() && !include.contains(id)) continue;
            if (exclude.contains(id)) continue;

            SetMenuEntry entry = CosmeticEntryFactory.createSet(set, paneConfig);
            if (entry != null) entries.add(entry);
        }
    }

    @Override
    @NotNull
    public PaneContent resolve(@NotNull MenuView view) {
        String filter = view.getSearchFilter().toLowerCase(Locale.ROOT);
        if (!permissionOnly && filter.isEmpty()) return PaneContent.flowing(entries);
        return PaneContent.flowing(entries.stream()
                .map(SetMenuEntry.class::cast)
                .filter(entry -> !permissionOnly || entry.getSet().canEquip(view.getViewer(), view.getHolder(), true))
                .filter(entry -> filter.isEmpty() || entry.getSet().getId().toLowerCase(Locale.ROOT).contains(filter))
                .toList());
    }

    @NotNull
    private static Set<String> readStringSet(@NotNull ConfigurationNode node) {
        Set<String> values = new HashSet<>();
        if (node.virtual()) return values;
        try {
            if (node.isList()) {
                List<String> list = node.getList(String.class);
                if (list != null) for (String value : list) values.add(value.toLowerCase(Locale.ROOT));
            } else {
                String value = node.getString();
                if (value != null) values.add(value.toLowerCase(Locale.ROOT));
            }
        } catch (SerializationException e) {
            MessagesUtil.sendDebugMessages("Invalid filter list at " + node.path() + ": " + e.getMessage());
        }
        return values;
    }
}
