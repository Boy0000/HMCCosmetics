package com.hibiscusmc.hmccosmetics.gui;

import com.hibiscusmc.hmccosmetics.gui.source.CosmeticsPaneSource;
import com.hibiscusmc.hmccosmetics.gui.source.DirectoryPaneSource;
import com.hibiscusmc.hmccosmetics.gui.source.SetsPaneSource;
import com.hibiscusmc.hmccosmetics.gui.source.StaticPaneSource;
import me.lojosho.shaded.configurate.ConfigurationNode;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;

/**
 * Registry of pane content source types, keyed by the {@code source:} id used in
 * menu configs. Plugins may register their own factories, mirroring
 * {@link com.hibiscusmc.hmccosmetics.gui.type.Types} and
 * {@link com.hibiscusmc.hmccosmetics.gui.action.Actions}.
 */
@ApiStatus.Experimental
public class PaneContentSources {

    private static final HashMap<String, Factory> SOURCES = new HashMap<>();

    static {
        register("static", (menu, paneConfig) -> new StaticPaneSource(paneConfig.node("items")));
        register("cosmetics", (menu, paneConfig) -> new CosmeticsPaneSource(paneConfig));
        register("directory", (menu, paneConfig) -> new DirectoryPaneSource(paneConfig));
        register("sets", (menu, paneConfig) -> new SetsPaneSource(paneConfig));
    }

    public interface Factory {
        @NotNull
        PaneContentSource create(@NotNull Menu menu, @NotNull ConfigurationNode paneConfig);
    }

    public static boolean register(@NotNull String id, @NotNull Factory factory) {
        return SOURCES.putIfAbsent(id.toUpperCase(), factory) == null;
    }

    @Nullable
    public static Factory get(@NotNull String id) {
        return SOURCES.get(id.toUpperCase());
    }

    public static boolean isSource(@NotNull String id) {
        return SOURCES.containsKey(id.toUpperCase());
    }
}
