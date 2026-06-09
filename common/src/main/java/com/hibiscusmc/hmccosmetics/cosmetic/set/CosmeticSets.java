package com.hibiscusmc.hmccosmetics.cosmetic.set;

import com.hibiscusmc.hmccosmetics.HMCCosmeticsPlugin;
import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.shaded.configurate.CommentedConfigurationNode;
import me.lojosho.shaded.configurate.ConfigurateException;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.yaml.YamlConfigurationLoader;
import org.bukkit.permissions.Permission;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * Registry of cosmetic sets, loaded from the {@code sets/} folder. Must be set up
 * after {@link com.hibiscusmc.hmccosmetics.cosmetic.Cosmetics#setup()} so members resolve.
 */
public class CosmeticSets {

    private static final HashMap<String, CosmeticSet> SETS = new HashMap<>();

    public static void addSet(@NotNull CosmeticSet set) {
        SETS.put(set.getId().toUpperCase(), set);
    }

    @Nullable
    public static CosmeticSet getSet(@NotNull String id) {
        return SETS.get(id.toUpperCase());
    }

    public static boolean hasSet(@NotNull String id) {
        return SETS.containsKey(id.toUpperCase());
    }

    @NotNull
    public static Collection<CosmeticSet> values() {
        return SETS.values();
    }

    public static void setup() {
        SETS.clear();

        File setsFolder = new File(HMCCosmeticsPlugin.getInstance().getDataFolder() + "/sets");
        if (!setsFolder.exists()) setsFolder.mkdir();

        try (Stream<Path> walkStream = Files.walk(setsFolder.toPath())) {
            walkStream.filter(p -> p.toFile().isFile()).forEach(child -> {
                if (child.toString().endsWith("yml") || child.toString().endsWith("yaml")) {
                    MessagesUtil.sendDebugMessages("Scanning " + child);
                    YamlConfigurationLoader loader = YamlConfigurationLoader.builder().path(child).build();
                    CommentedConfigurationNode root;
                    try {
                        root = loader.load();
                    } catch (ConfigurateException e) {
                        throw new RuntimeException(e);
                    }
                    for (ConfigurationNode setConfig : root.childrenMap().values()) {
                        String id = setConfig.key().toString();
                        try {
                            addSet(new CosmeticSet(id, setConfig));
                        } catch (Exception e) {
                            MessagesUtil.sendDebugMessages("Unable to create set " + id + " in " + child.getFileName(), Level.WARNING);
                            if (Settings.isDebugMode()) e.printStackTrace();
                        }
                    }
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }

        refreshPermissions();
    }

    public static void refreshPermissions() {
        final HMCCosmeticsPlugin instance = HMCCosmeticsPlugin.getInstance();
        for (CosmeticSet set : SETS.values()) {
            String permission = set.getPermission();
            if (permission == null || permission.isEmpty()) continue;
            if (instance.getServer().getPluginManager().getPermission(permission) != null) continue;
            instance.getServer().getPluginManager().addPermission(new Permission(permission));
        }
    }
}
