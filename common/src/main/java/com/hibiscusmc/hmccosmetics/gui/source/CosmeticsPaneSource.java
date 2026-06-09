package com.hibiscusmc.hmccosmetics.gui.source;

import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetics;
import com.hibiscusmc.hmccosmetics.gui.MenuEntry;
import com.hibiscusmc.hmccosmetics.gui.MenuSorting;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.PaneContent;
import com.hibiscusmc.hmccosmetics.gui.PaneContentSource;
import com.hibiscusmc.hmccosmetics.gui.entry.CosmeticMenuEntry;
import com.hibiscusmc.hmccosmetics.gui.search.MenuSearch;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Auto-populates a pane from the cosmetic registry with declarative filters, a
 * configurable {@code sort:} chain and an optional item template, removing the need
 * to declare one menu item per cosmetic.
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
        cosmetics.sort(MenuSorting.chain(MenuSorting.readTokens(paneConfig.node("sort"))));

        for (Cosmetic cosmetic : cosmetics) {
            String id = cosmetic.getId().toLowerCase(Locale.ROOT);
            if (!slotFilter.isEmpty() && !slotFilter.contains(cosmetic.getSlot().getName())) continue;
            if (dyeableFilter != null && cosmetic.isDyeable() != dyeableFilter) continue;
            if (!include.isEmpty() && !include.contains(id)) continue;
            if (exclude.contains(id)) continue;

            CosmeticMenuEntry entry = CosmeticEntryFactory.create(cosmetic, paneConfig);
            if (entry != null) entries.add(entry);
        }
    }

    @Override
    @NotNull
    public PaneContent resolve(@NotNull MenuView view) {
        String filter = view.getSearchFilter();
        if (!permissionOnly && filter.isEmpty()) return PaneContent.flowing(entries);
        return PaneContent.flowing(entries.stream()
                .map(CosmeticMenuEntry.class::cast)
                .filter(entry -> !permissionOnly || view.getHolder().canEquipCosmetic(entry.getCosmetic(), true))
                .filter(entry -> filter.isEmpty() || MenuSearch.matches(filter, entry.getCosmetic()))
                .toList());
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
