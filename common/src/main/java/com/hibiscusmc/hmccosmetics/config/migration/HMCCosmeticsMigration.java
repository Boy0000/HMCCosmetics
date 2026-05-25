package com.hibiscusmc.hmccosmetics.config.migration;

import com.hibiscusmc.hmccosmetics.HMCCosmeticsPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

public class HMCCosmeticsMigration {

    private static final Map<String, String> KEY_RENAMES = new HashMap<>();

    static {
        // Root level
        KEY_RENAMES.put("config-version", "configVersion");
        KEY_RENAMES.put("default-menu", "defaultMenu");
        KEY_RENAMES.put("debug-mode", "debugMode");
        KEY_RENAMES.put("database-settings", "databaseSettings");
        KEY_RENAMES.put("cosmetic-settings", "cosmeticSettings");
        KEY_RENAMES.put("menu-settings", "menuSettings");
        KEY_RENAMES.put("dye-menu", "dyeMenu");
        KEY_RENAMES.put("hook-settings", "hookSettings");

        // Cosmetic settings
        KEY_RENAMES.put("tick-period", "tickPeriod");
        KEY_RENAMES.put("player-search-implmentation", "playerSearchImplmentation");
        KEY_RENAMES.put("unapply-on-death", "unapplyOnDeath");
        KEY_RENAMES.put("force-permission-join", "forcePermissionJoin");
        KEY_RENAMES.put("force-show-join", "forceShowJoin");
        KEY_RENAMES.put("item-processing", "itemProcessing");
        KEY_RENAMES.put("display-name", "displayName");
        KEY_RENAMES.put("offhand-prevent-swapping", "offhandPreventSwapping");
        KEY_RENAMES.put("disabled-worlds", "disabledWorlds");
        KEY_RENAMES.put("disabled-gamemode", "disabledGamemode");
        KEY_RENAMES.put("backpack-force-riding-packet", "backpackForceRidingPacket");
        KEY_RENAMES.put("backpack-prevent-darkness", "backpackPreventDarkness");
        KEY_RENAMES.put("backpack-intercept-passenger-packets", "backpackInterceptPassengerPackets");
        KEY_RENAMES.put("slot-options", "slotOptions");
        KEY_RENAMES.put("add-enchantments", "addEnchantments");
        KEY_RENAMES.put("require-empty", "requireEmpty");
        KEY_RENAMES.put("add-elytra-componnt", "addElytraComponnt");
        KEY_RENAMES.put("passthrough-damage", "passthroughDamage");
        KEY_RENAMES.put("destroy-loose-cosmetics", "destroyLooseCosmetics");
        KEY_RENAMES.put("view-distance", "viewDistance");
        KEY_RENAMES.put("balloon-head-unmoving", "balloonHeadUnmoving");
        KEY_RENAMES.put("balloon-lead-default", "balloonLeadDefault");
        KEY_RENAMES.put("balloon-offset", "balloonOffset");

        // Menu settings
        KEY_RENAMES.put("click-cooldown", "clickCooldown");
        KEY_RENAMES.put("first-row-shift", "firstRowShift");
        KEY_RENAMES.put("sequent-row-shift", "sequentRowShift");
        KEY_RENAMES.put("individual-column-shift", "individualColumnShift");
        KEY_RENAMES.put("clear-background", "clearBackground");
        KEY_RENAMES.put("equipped-cosmetic-color", "equippedCosmeticColor");
        KEY_RENAMES.put("equipable-cosmetic-color", "equipableCosmeticColor");
        KEY_RENAMES.put("locked-cosmetic-color", "lockedCosmeticColor");
        KEY_RENAMES.put("cosmetic-type", "cosmeticType");
        KEY_RENAMES.put("equip-click", "equipClick");
        KEY_RENAMES.put("unequip-click", "unequipClick");
        KEY_RENAMES.put("dye-click", "dyeClick");

        // Dye menu
        KEY_RENAMES.put("input-slot", "inputSlot");
        KEY_RENAMES.put("output-slot", "outputSlot");
        KEY_RENAMES.put("primary-color-item", "primaryColorItem");
        KEY_RENAMES.put("secondary-color-item", "secondaryColorItem");

        // Hook settings
        KEY_RENAMES.put("reload-on-change", "reloadOnChange");
        KEY_RENAMES.put("player-move-check", "playerMoveCheck");
        KEY_RENAMES.put("player_move_check", "playerMoveCheck");
        KEY_RENAMES.put("wardrobe-hide", "wardrobeHide");
        KEY_RENAMES.put("prefer-hmccolor-menu", "preferHmccolorMenu");
        KEY_RENAMES.put("exempt-checks-in-wardrobe", "exemptChecksInWardrobe");

        // Wardrobe
        KEY_RENAMES.put("rotation-speed", "rotationSpeed");
        KEY_RENAMES.put("equip-pumpkin", "equipPumpkin");
        KEY_RENAMES.put("return-last-location", "returnLastLocation");
        KEY_RENAMES.put("unchecked-wardrobe-cosmetics", "uncheckedWardrobeCosmetics");
        KEY_RENAMES.put("prevent-damage", "preventDamage");
        KEY_RENAMES.put("damage-kicked", "damageKicked");
        KEY_RENAMES.put("menu-options", "menuOptions");
        KEY_RENAMES.put("enter-open-menu", "enterOpenMenu");
        KEY_RENAMES.put("gamemode-options", "gamemodeOptions");
        KEY_RENAMES.put("exit-gamemode-enabled", "exitGamemodeEnabled");
        KEY_RENAMES.put("exit-gamemode", "exitGamemode");
        KEY_RENAMES.put("title-fade-in", "titleFadeIn");
        KEY_RENAMES.put("title-stay", "titleStay");
        KEY_RENAMES.put("title-fade-out", "titleFadeOut");

        // Wardrobe files
        KEY_RENAMES.put("npc-location", "npcLocation");
        KEY_RENAMES.put("viewer-location", "viewerLocation");
        KEY_RENAMES.put("leave-location", "leaveLocation");

        // Cosmetic / item / menu fields
        KEY_RENAMES.put("model-data", "customModelData");
        KEY_RENAMES.put("firstperson-item", "firstPersonItem");
    }

    public static void migrate2_0Setup(@NotNull HMCCosmeticsPlugin instance) {
        File dataFolder = instance.getDataFolder();
        if (!dataFolder.exists()) return;

        migrateFile(instance, new File(dataFolder, "config.yml"));
        migrateDirectory(instance, new File(dataFolder, "cosmetics"));
        migrateDirectory(instance, new File(dataFolder, "menus"));
        migrateDirectory(instance, new File(dataFolder, "wardrobes"));
    }

    private static void migrateDirectory(@NotNull HMCCosmeticsPlugin instance, @NotNull File dir) {
        if (!dir.exists() || !dir.isDirectory()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (file.isDirectory()) {
                migrateDirectory(instance, file);
            } else {
                String name = file.getName().toLowerCase();
                if (name.endsWith(".yml") || name.endsWith(".yaml")) {
                    migrateFile(instance, file);
                }
            }
        }
    }

    private static void migrateFile(@NotNull HMCCosmeticsPlugin instance, @NotNull File file) {
        if (!file.exists()) return;
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        if (!renameKeys(config)) return;
        try {
            config.save(file);
            instance.getLogger().info("Migrated legacy config keys in " + file.getName());
        } catch (IOException e) {
            instance.getLogger().warning("Failed to save migrated config " + file.getName() + ": " + e.getMessage());
        }
    }

    private static boolean renameKeys(@NotNull ConfigurationSection section) {
        boolean changed = false;
        for (String oldKey : new ArrayList<>(section.getKeys(false))) {
            String newKey = KEY_RENAMES.get(oldKey);
            if (newKey != null && !newKey.equals(oldKey) && !section.contains(newKey)) {
                Object value = section.get(oldKey);
                section.set(oldKey, null);
                section.set(newKey, value);
                changed = true;
            } else if (newKey != null && section.contains(newKey)) {
                section.set(oldKey, null);
                changed = true;
            }
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection sub = section.getConfigurationSection(key);
            if (sub != null && renameKeys(sub)) changed = true;
        }
        return changed;
    }
}
