package com.hibiscusmc.hmccosmetics.util.search;

import com.hibiscusmc.hmccosmetics.HMCCosmeticsPlugin;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class PlayerSearchManager {

    private final HMCCosmeticsPlugin plugin;
    private final PlayerSearchEngine engine;

    public PlayerSearchManager(@NotNull SearchEngine engineType, @NotNull HMCCosmeticsPlugin plugin) {
        this.plugin = plugin;

        // Choose Octree if set, otherwise just default to Bukkit
        this.engine = engineType == SearchEngine.OCTREE ? new OctreePlayerSearchEngine(plugin) : new BukkitPlayerSearchEngine(plugin);
    }

    public @NotNull List<Player> getPlayersInRange(@NotNull Location location, double range) {
        return engine.getPlayersInRange(location, range);
    }

    public HMCCosmeticsPlugin getPlugin() {
        return plugin;
    }

    public PlayerSearchEngine getEngine() {
        return engine;
    }

    public enum SearchEngine {
        BUKKIT,
        OCTREE
    }
}