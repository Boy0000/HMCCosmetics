package com.hibiscusmc.hmccosmetics.cosmetic;

import com.google.common.collect.HashBiMap;
import com.hibiscusmc.hmccosmetics.HMCCosmeticsPlugin;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.shaded.configurate.CommentedConfigurationNode;
import me.lojosho.shaded.configurate.ConfigurateException;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.yaml.YamlConfigurationLoader;
import org.bukkit.permissions.Permission;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.logging.Level;
import java.util.stream.Stream;

public class Cosmetics {
    private static final HashBiMap<String, Cosmetic> COSMETICS = HashBiMap.create();

    private static CosmeticProvider PROVIDER = CosmeticProvider.Default.INSTANCE;

    public static void addCosmetic(Cosmetic cosmetic) {
        COSMETICS.put(cosmetic.getId(), cosmetic);
    }

    public static void removeCosmetic(String id) {
        COSMETICS.remove(id);
    }

    public static void removeCosmetic(Cosmetic cosmetic) {
        COSMETICS.remove(cosmetic.getId());
    }

    @Nullable
    public static Cosmetic getCosmetic(String id) {
        return COSMETICS.get(id);
    }

    @Contract(pure = true)
    @NotNull
    public static Set<Cosmetic> values() {
        return COSMETICS.values();
    }

    @Contract(pure = true)
    @NotNull
    public static Set<String> keys() {
        return COSMETICS.keySet();
    }

    public static boolean hasCosmetic(String id) {
        return COSMETICS.containsKey(id);
    }

    public static boolean hasCosmetic(Cosmetic cosmetic) {
        return COSMETICS.containsValue(cosmetic);
    }

    public static void setup() {
        COSMETICS.clear();

        File cosmeticFolder = new File(HMCCosmeticsPlugin.getInstance().getDataFolder() + "/cosmetics");
        if (!cosmeticFolder.exists()) cosmeticFolder.mkdir();

        File[] directoryListing = cosmeticFolder.listFiles();
        if (directoryListing == null) return;

        try (Stream<Path> walkStream = Files.walk(cosmeticFolder.toPath())) {
            walkStream.filter(p -> p.toFile().isFile()).forEach(child -> {
                if (child.toString().contains(".yml") || child.toString().contains(".yaml")) {
                    MessagesUtil.sendDebugMessages("Scanning " + child);
                    // Loads file
                    YamlConfigurationLoader loader = YamlConfigurationLoader.builder().path(child).build();
                    CommentedConfigurationNode root;
                    try {
                        root = loader.load();
                    } catch (ConfigurateException e) {
                        throw new RuntimeException(e);
                    }
                    setupCosmetics(root, cosmeticFolder.toPath().relativize(child));
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }

        CosmeticCategories.rebuild();
        refreshPermissions();
    }

    /**
     * Register a custom {@link CosmeticProvider} to provide your own user implementation to
     * be used and queried.
     * @param provider the provider to register
     * @throws IllegalArgumentException if the provider is already registered by another plugin
     */
    public static void registerProvider(final CosmeticProvider provider) {
        if(PROVIDER != CosmeticProvider.Default.INSTANCE) {
            throw new IllegalArgumentException("CosmeticProvider already registered by %s, this conflicts with %s attempting to register their own.".formatted(
                PROVIDER.getProviderPlugin().getName(),
                provider.getProviderPlugin().getName()
            ));
        }

        PROVIDER = provider;
    }

    /**
     * Fetch the current {@link CosmeticProvider} being used.
     * @return the current {@link CosmeticProvider} being used
     */
    public static CosmeticProvider getProvider() {
        return PROVIDER;
    }

    private static void setupCosmetics(@NotNull CommentedConfigurationNode config, @NotNull Path relativePath) {
        for (ConfigurationNode cosmeticConfig : config.childrenMap().values()) {
            String id = cosmeticConfig.key().toString();
            MessagesUtil.sendDebugMessages("Attempting to add " + id);
            ConfigurationNode slotNode = cosmeticConfig.node("slot");
            if (slotNode.virtual()) {
                MessagesUtil.sendDebugMessages("Unable to create " + id + " because there is no slot defined!", Level.WARNING);
                continue;
            }
            String slot = slotNode.getString("");
            CosmeticSlot cosmeticSlot = CosmeticSlot.valueOf(slot);
            if (cosmeticSlot == null) {
                MessagesUtil.sendDebugMessages("Unable to create " + id + " because " + slotNode.getString() + " is not a valid slot!", Level.WARNING);
                continue;
            }

            try {
                Cosmetic cosmetic = PROVIDER.createCosmetic(id, cosmeticConfig, cosmeticSlot);
                cosmetic.setSourcePath(CosmeticCategories.normalize(relativePath.toString()));
                if (cosmetic.getCategory() == null) {
                    Path parent = relativePath.getParent();
                    cosmetic.setCategory(parent == null ? "" : CosmeticCategories.normalize(parent.toString()));
                }
                addCosmetic(cosmetic);
            } catch(Exception ex) {
                HMCCosmeticsPlugin.getInstance().getLogger().log(Level.SEVERE, "Unable to construct cosmetic for " + id + ", skipping processing it.", ex);
            }
        }
    }

    public static void refreshPermissions() {
        final HMCCosmeticsPlugin instance = HMCCosmeticsPlugin.getInstance();
        for (Cosmetic cosmetic : Cosmetics.values()) {
            if (cosmetic.getPermission() == null) continue;
            if (instance.getServer().getPluginManager().getPermission(cosmetic.getPermission()) != null) continue;
            instance.getServer().getPluginManager().addPermission(new Permission(cosmetic.getPermission()));
        }
    }
}