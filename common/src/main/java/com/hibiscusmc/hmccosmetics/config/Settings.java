package com.hibiscusmc.hmccosmetics.config;

import com.hibiscusmc.hmccosmetics.HMCCosmeticsPlugin;
import com.hibiscusmc.hmccosmetics.config.section.SlotOptionConfig;
import com.hibiscusmc.hmccosmetics.gui.DefaultMenuType;
import com.hibiscusmc.hmccosmetics.gui.type.ShadingType;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import com.hibiscusmc.hmccosmetics.util.search.PlayerSearchManager;
import me.lojosho.shaded.configurate.ConfigurationNode;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.logging.Level;

public class Settings {

    // General Settings
    private static final String DEFAULT_MENU = "defaultMenu";
    private static final String CONFIG_VERSION = "configVersion";
    private static final String COSMETIC_SETTINGS_PATH = "cosmeticSettings";
    private static final String BALLOON_OFFSET = "balloonOffset";
    private static final String VIEW_DISTANCE_PATH = "viewDistance";
    private static final String DYE_MENU_PATH = "dyeMenu";
    private static final String DYE_MENU_NAME = "title";
    private static final String DYE_MENU_INPUT_SLOT = "inputSlot";
    private static final String DYE_MENU_OUTPUT_SLOT = "outputSlot";
    private static final String DEBUG_ENABLE_PETH = "debugMode";
    private static final String TICK_PERIOD_PATH = "tickPeriod";
    private static final String UNAPPLY_DEATH_PATH = "unapplyOnDeath";
    private static final String FORCE_PERMISSION_JOIN_PATH = "forcePermissionJoin";
    private static final String FORCE_SHOW_COSMETICS_PATH = "forceShowJoin";
    private static final String ITEM_PROCESSING_PATH = "itemProcessing";
    private static final String ITEM_PROCESS_DISPLAY_NAME_PATH = "displayName";
    private static final String ITEM_PROCESS_LORE_PATH = "lore";
    private static final String DISABLED_GAMEMODE_PATH = "disabledGamemode";
    private static final String DISABLED_GAMEMODE_GAMEMODES_PATH = "gamemodes";
    private static final String HOOK_SETTING_PATH = "hookSettings";
    private static final String HOOK_ITEMADDER_PATH = "itemsadder";
    private static final String HOOK_NEXO_PATH = "nexo";
    private static final String HOOK_RELOAD_CHANGE_PATH = "reloadOnChange";
    private static final String HOOK_WORLDGUARD_PATH = "worldguard";
    private static final String HOOK_WG_MOVE_CHECK_PATH = "playerMoveCheck";
    private static final String HOOK_WG_MOVE_CHECK_PATH_LEGACY = "player_move_check";
    private static final String COSMETIC_DISABLED_WORLDS_PATH = "disabledWorlds";
    private static final String COSMETIC_BACKPACK_FORCE_RIDING_PACKET_PATH = "backpackForceRidingPacket";
    private static final String COSMETIC_BACKPACK_INTERCEPT_PASSENGER_PACKET_PATH = "backpackInterceptPassengerPackets";
    private static final String COSMETIC_DESTROY_LOOSE_COSMETIC_PATH = "destroyLooseCosmetics";
    private static final String COSMETIC_BALLOON_HEAD_FORWARD_PATH = "balloonHeadForward";
    private static final String COSMETIC_BALLOON_DEFAULT_SHOW_LEAD_PATH = "balloonLeadDefault";
    private static final String COSMETIC_OFFHAND_PREVENT_SWAPPING = "offhandPreventSwapping";
    private static final String MENU_SETTINGS_PATH = "menuSettings";
    private static final String MENU_CLICK_COOLDOWN_PATH = "clickCooldown";
    private static final String MENU_CLICK_COOLDOWN_TIME_PATH = "time";
    private static final String DEFAULT_MENU_TYPE_PATH = "defaultMenuType";
    private static final String DEFAULT_MENU_ROWS_PATH = "defaultRows";
    private static final String DEFAULT_MENU_TITLE_PATH = "defaultTitle";
    private static final String COSMETIC_TYPE_SETTINGS_PATH = "cosmeticType";
    private static final String EQUIP_CLICK_TYPE = "equipClick";
    private static final String UNEQUIP_CLICK_TYPE = "unequipClick";
    private static final String DYE_CLICK_TYPE = "dyeClick";
    private static final String SHADING_PATH = "shading";
    private static final String TYPE = "type";
    private static final String FIRST_ROW_SHIFT_PATH = "firstRowShift";
    private static final String SEQUENT_ROW_SHIFT_PATH = "sequentRowShift";
    private static final String INDIVIDUAL_COLUMN_SHIFT_PATH = "individualColumnShift";
    private static final String BACKGROUND_PATH = "background";
    private static final String CLEAR_BACKGROUND_PATH = "clearBackground";
    private static final String EQUIPPED_COSMETIC_COLOR_PATH = "equippedCosmeticColor";
    private static final String EQUIPABLE_COSMETIC_COLOR_PATH = "equipableCosmeticColor";
    private static final String LOCKED_COSMETIC_COLOR_PATH = "lockedCosmeticColor";
    private static final String ENABLED_PATH = "enabled";
    private static final String SLOT_OPTIONS_PATH = "slotOptions";
    private static final String BACKPACK_PREVENT_DARKNESS_PATH = "backpackPreventDarkness";
    private static final String BETTER_HUD_PATH = "betterhud";
    private static final String BETTER_HUD_HIDE_IN_WARDROBE_PATH = "wardrobeHide";
    private static final String HOOK_HMCCOLOR_PATH = "hmccolor";
    private static final String HMCCOLOR_PREFER_DYE_MENU = "preferHmccolorMenu";
    private static final String PLAYER_SEARCH_IMPLEMENTATION = "playerSearchImplmentation";
    private static final String VULCAN_HOOK_PATH = "vulcan";
    private static final String VULCAN_IGNORE_CHECKS_IN_WARDROBE_PATH = "exemptChecksInWardrobe";

    private static String defaultMenu;
    private static String dyeMenuName;
    private static int dyeMenuInputSlot;
    private static int dyeMenuOutputSlot;
    private static int configVersion;
    private static boolean debugMode;
    private static boolean unapplyOnDeath;
    private static boolean forcePermissionJoin;
    private static boolean forceShowOnJoin;
    private static boolean itemProcessingDisplayName;
    private static boolean itemProcessingLore;
    private static boolean itemsAdderChangeReload;
    private static boolean nexoChangeReload;
    private static boolean worldGuardMoveCheck;
    private static final HashMap<EquipmentSlot, SlotOptionConfig> slotOptions = new HashMap<>();
    private static boolean destroyLooseCosmetics;
    private static boolean preventOffhandSwapping;
    private static boolean backpackForceRidingEnabled;
    private static boolean backpackInterceptPassengerPacket;
    private static boolean disabledGamemodesEnabled;
    private static boolean balloonHeadForward;
    private static boolean balloonDefaultShowLead;
    private static boolean backpackPreventDarkness;
    private static boolean preferHMCColorDyeMenu;
    private static List<String> disabledGamemodes;
    private static List<String> disabledWorlds;
    private static int viewDistance;
    private static int tickPeriod;
    private static Long defaultMenuCooldown;
    private static boolean menuClickCooldown;
    private static DefaultMenuType defaultMenuType;
    private static int defaultMenuRows;
    private static String defaultMenuTitle;
    private static Vector balloonOffset;
    private static String cosmeticEquipClickType;
    private static String cosmeticUnEquipClickType;
    private static String cosmeticDyeClickType;
    private static ShadingType shadingType;
    private static String firstRowShift;
    private static String sequentRowShift;
    private static String individualColumnShift;
    private static String background;
    private static String clearBackground;
    private static String equippedCosmeticColor;
    private static String equipableCosmeticColor;
    private static String lockedCosmeticColor;
    private static boolean allPlayersHidden;
    private static boolean wardrobeHideHud;
    private static boolean vulcanIgnoreViolationInWardrobe;
    private static boolean dyeMenuEnabled;
    private static PlayerSearchManager.SearchEngine engine;

    public static void load(ConfigurationNode source) {

        debugMode = source.node(DEBUG_ENABLE_PETH).getBoolean(false);
        defaultMenu = source.node(DEFAULT_MENU).getString();
        configVersion = source.node(CONFIG_VERSION).getInt(0);
        if (configVersion == 0) {
            HMCCosmeticsPlugin plugin = HMCCosmeticsPlugin.getInstance();
            plugin.getLogger().severe("");
            plugin.getLogger().severe("");
            plugin.getLogger().severe("Improper Configuration Found (Config Version Does Not Exist!)");
            plugin.getLogger().severe("Problems will happen with the plugin! Delete and regenerate a new one!");
            plugin.getLogger().severe("");
            plugin.getLogger().severe("");
        }

        ConfigurationNode cosmeticSettings = source.node(COSMETIC_SETTINGS_PATH);

        ConfigurationNode disabledGamemodeSettings = cosmeticSettings.node(DISABLED_GAMEMODE_PATH);
        disabledGamemodesEnabled = disabledGamemodeSettings.node(ENABLED_PATH).getBoolean(true);
        try {
            disabledGamemodes = disabledGamemodeSettings.node(DISABLED_GAMEMODE_GAMEMODES_PATH).getList(String.class);
            disabledWorlds = cosmeticSettings.node(COSMETIC_DISABLED_WORLDS_PATH).getList(String.class);
        } catch (Exception e) {
            disabledGamemodes = new ArrayList<>();
            disabledWorlds = new ArrayList<>();
        }

        ConfigurationNode itemProcessingSettings = cosmeticSettings.node(ITEM_PROCESSING_PATH);
        itemProcessingDisplayName = itemProcessingSettings.node(ITEM_PROCESS_DISPLAY_NAME_PATH).getBoolean(true);
        itemProcessingLore = itemProcessingSettings.node(ITEM_PROCESS_LORE_PATH).getBoolean(true);

        unapplyOnDeath = cosmeticSettings.node(UNAPPLY_DEATH_PATH).getBoolean(false);
        forcePermissionJoin = cosmeticSettings.node(FORCE_PERMISSION_JOIN_PATH).getBoolean(false);
        forceShowOnJoin = cosmeticSettings.node(FORCE_SHOW_COSMETICS_PATH).getBoolean(false);
        destroyLooseCosmetics = cosmeticSettings.node(COSMETIC_DESTROY_LOOSE_COSMETIC_PATH).getBoolean(false);
        backpackForceRidingEnabled = cosmeticSettings.node(COSMETIC_BACKPACK_FORCE_RIDING_PACKET_PATH).getBoolean(false);
        backpackInterceptPassengerPacket = cosmeticSettings.node(COSMETIC_BACKPACK_INTERCEPT_PASSENGER_PACKET_PATH).getBoolean(true);
        preventOffhandSwapping = cosmeticSettings.node(COSMETIC_OFFHAND_PREVENT_SWAPPING).getBoolean(false);

        cosmeticSettings.node(SLOT_OPTIONS_PATH).childrenMap().forEach((key, value) -> {
            EquipmentSlot slot = convertConfigToEquipment(key.toString().toLowerCase());
            if (slot == null) {
                MessagesUtil.sendDebugMessages("Invalid slot option: " + key, Level.WARNING);
                return;
            }
            boolean addEnchantments = value.node("addEnchantments").getBoolean(false);
            boolean requireEmpty = value.node("requireEmpty").getBoolean(false);
            boolean addElytraComponent = value.node("addElytraComponnt").getBoolean(true);
            boolean attemptDamagePassthrough = value.node("passthroughDamage").getBoolean(true);
            slotOptions.put(slot, new SlotOptionConfig(slot, addEnchantments, requireEmpty, addElytraComponent, attemptDamagePassthrough));
        });

        tickPeriod = cosmeticSettings.node(TICK_PERIOD_PATH).getInt(-1);
        engine = PlayerSearchManager.SearchEngine.valueOf(cosmeticSettings.node(PLAYER_SEARCH_IMPLEMENTATION).getString("BUKKIT").toUpperCase());
        viewDistance = cosmeticSettings.node(VIEW_DISTANCE_PATH).getInt(-3);
        balloonHeadForward = cosmeticSettings.node(COSMETIC_BALLOON_HEAD_FORWARD_PATH).getBoolean(false);
        balloonDefaultShowLead = cosmeticSettings.node(COSMETIC_BALLOON_DEFAULT_SHOW_LEAD_PATH).getBoolean(true);
        backpackPreventDarkness = cosmeticSettings.node(BACKPACK_PREVENT_DARKNESS_PATH).getBoolean(true);

        ConfigurationNode menuSettings = source.node(MENU_SETTINGS_PATH);

        defaultMenuType = DefaultMenuType.fromString(menuSettings.node(DEFAULT_MENU_TYPE_PATH).getString(""));
        defaultMenuRows = Math.max(1, Math.min(6, menuSettings.node(DEFAULT_MENU_ROWS_PATH).getInt(6)));
        defaultMenuTitle = menuSettings.node(DEFAULT_MENU_TITLE_PATH).getString("<white>Cosmetics");

        ConfigurationNode clickCooldownSettings = menuSettings.node(MENU_CLICK_COOLDOWN_PATH);
        menuClickCooldown = clickCooldownSettings.node(ENABLED_PATH).getBoolean(true);
        defaultMenuCooldown = clickCooldownSettings.node(MENU_CLICK_COOLDOWN_TIME_PATH).getLong(1000L);

        ConfigurationNode shadingSettings = menuSettings.node(SHADING_PATH);
        // Honour the legacy "enabled" boolean as a fallback for configs that predate the "type" key:
        // enabled: true -> TEXT (the old shading behaviour), enabled/absent: false -> NONE.
        // MODERN is opt-in only and must be selected explicitly via "type", so upgrading servers
        // never get switched onto it silently.
        ShadingType defaultShadingType = shadingSettings.node(ENABLED_PATH).getBoolean(false) ? ShadingType.TEXT : ShadingType.NONE;
        shadingType = ShadingType.fromString(shadingSettings.node(TYPE).getString(""), defaultShadingType);
        firstRowShift = shadingSettings.node(FIRST_ROW_SHIFT_PATH).getString();
        sequentRowShift = shadingSettings.node(SEQUENT_ROW_SHIFT_PATH).getString();
        individualColumnShift = shadingSettings.node(INDIVIDUAL_COLUMN_SHIFT_PATH).getString();
        background = shadingSettings.node(BACKGROUND_PATH).getString();
        clearBackground = shadingSettings.node(CLEAR_BACKGROUND_PATH).getString();
        equippedCosmeticColor = shadingSettings.node(EQUIPPED_COSMETIC_COLOR_PATH).getString();
        equipableCosmeticColor = shadingSettings.node(EQUIPABLE_COSMETIC_COLOR_PATH).getString();
        lockedCosmeticColor = shadingSettings.node(LOCKED_COSMETIC_COLOR_PATH).getString();

        ConfigurationNode cosmeticTypeSettings = menuSettings.node(COSMETIC_TYPE_SETTINGS_PATH);
        cosmeticEquipClickType = cosmeticTypeSettings.node(EQUIP_CLICK_TYPE).getString("ANY");
        cosmeticUnEquipClickType = cosmeticTypeSettings.node(UNEQUIP_CLICK_TYPE).getString("ANY");
        cosmeticDyeClickType = cosmeticTypeSettings.node(DYE_CLICK_TYPE).getString("ANY");

        final var balloonSection = cosmeticSettings.node(BALLOON_OFFSET);
        balloonOffset = loadVector(balloonSection);

        ConfigurationNode dyeMenuSettings = source.node(DYE_MENU_PATH);

        dyeMenuName = dyeMenuSettings.node(DYE_MENU_NAME).getString("Dye Menu");
        dyeMenuInputSlot = dyeMenuSettings.node(DYE_MENU_INPUT_SLOT).getInt(19);
        dyeMenuOutputSlot = dyeMenuSettings.node(DYE_MENU_OUTPUT_SLOT).getInt(25);
        dyeMenuEnabled = dyeMenuSettings.node(ENABLED_PATH).getBoolean(true);

        ConfigurationNode hookSettings = source.node(HOOK_SETTING_PATH);

        ConfigurationNode itemsAdderSettings = hookSettings.node(HOOK_ITEMADDER_PATH);
        itemsAdderChangeReload = itemsAdderSettings.node(HOOK_RELOAD_CHANGE_PATH).getBoolean(false);

        ConfigurationNode nexoSettings = hookSettings.node(HOOK_NEXO_PATH);
        nexoChangeReload = nexoSettings.node(HOOK_RELOAD_CHANGE_PATH).getBoolean(true);

        ConfigurationNode betterHudSettings = hookSettings.node(BETTER_HUD_PATH);
        wardrobeHideHud = betterHudSettings.node(BETTER_HUD_HIDE_IN_WARDROBE_PATH).getBoolean(true);

        ConfigurationNode hmccolorSettings = hookSettings.node(HOOK_HMCCOLOR_PATH);
        preferHMCColorDyeMenu = hmccolorSettings.node(HMCCOLOR_PREFER_DYE_MENU).getBoolean(false);

        ConfigurationNode vulcanSettings = hookSettings.node(VULCAN_HOOK_PATH);
        vulcanIgnoreViolationInWardrobe = vulcanSettings.node(VULCAN_IGNORE_CHECKS_IN_WARDROBE_PATH).getBoolean(false);

        ConfigurationNode worldGuardSettings = hookSettings.node(HOOK_WORLDGUARD_PATH);
        worldGuardMoveCheck = worldGuardSettings.node(HOOK_WG_MOVE_CHECK_PATH).getBoolean(true);
    }

    public static Vector loadVector(final ConfigurationNode config) {
        return new Vector(config.node("x").getDouble(), config.node("y").getDouble(), config.node("z").getDouble());
    }

    public static SlotOptionConfig getSlotOption(EquipmentSlot slot) {
        if (!slotOptions.containsKey(slot)) slotOptions.put(slot, new SlotOptionConfig(slot, false, false, false, false));
        return slotOptions.get(slot);
    }

    public static void setDebugMode(boolean newSetting) {
        debugMode = newSetting;

        HMCCosmeticsPlugin plugin = HMCCosmeticsPlugin.getInstance();

        plugin.getConfig().set("debugMode", newSetting);

        plugin.saveConfig();
    }

    public static String getDefaultMenu() {
        return defaultMenu;
    }

    public static String getDyeMenuName() {
        return dyeMenuName;
    }

    public static int getDyeMenuInputSlot() {
        return dyeMenuInputSlot;
    }

    public static int getDyeMenuOutputSlot() {
        return dyeMenuOutputSlot;
    }

    public static int getConfigVersion() {
        return configVersion;
    }

    public static boolean isDebugMode() {
        return debugMode;
    }

    public static boolean isUnapplyOnDeath() {
        return unapplyOnDeath;
    }

    public static boolean isForcePermissionJoin() {
        return forcePermissionJoin;
    }

    public static boolean isForceShowOnJoin() {
        return forceShowOnJoin;
    }

    public static boolean isItemProcessingDisplayName() {
        return itemProcessingDisplayName;
    }

    public static boolean isItemProcessingLore() {
        return itemProcessingLore;
    }

    public static boolean isItemsAdderChangeReload() {
        return itemsAdderChangeReload;
    }

    public static boolean isNexoChangeReload() {
        return nexoChangeReload;
    }

    public static boolean isWorldGuardMoveCheck() {
        return worldGuardMoveCheck;
    }

    public static boolean isDestroyLooseCosmetics() {
        return destroyLooseCosmetics;
    }

    public static boolean isPreventOffhandSwapping() {
        return preventOffhandSwapping;
    }

    public static boolean isBackpackForceRidingEnabled() {
        return backpackForceRidingEnabled;
    }

    public static boolean isBackpackInterceptPassengerPacket() {
        return backpackInterceptPassengerPacket;
    }

    public static boolean isDisabledGamemodesEnabled() {
        return disabledGamemodesEnabled;
    }

    public static boolean isBalloonHeadForward() {
        return balloonHeadForward;
    }

    public static boolean isBalloonDefaultShowLead() {
        return balloonDefaultShowLead;
    }

    public static boolean isBackpackPreventDarkness() {
        return backpackPreventDarkness;
    }

    public static boolean isPreferHMCColorDyeMenu() {
        return preferHMCColorDyeMenu;
    }

    public static List<String> getDisabledGamemodes() {
        return disabledGamemodes;
    }

    public static List<String> getDisabledWorlds() {
        return disabledWorlds;
    }

    public static int getViewDistance() {
        return viewDistance;
    }

    public static int getTickPeriod() {
        return tickPeriod;
    }

    public static Long getDefaultMenuCooldown() {
        return defaultMenuCooldown;
    }

    public static boolean isMenuClickCooldown() {
        return menuClickCooldown;
    }

    public static DefaultMenuType getDefaultMenuType() {
        return defaultMenuType;
    }

    /** Global default for menu rows; per-menu {@code rows:} overrides. */
    public static int getDefaultMenuRows() {
        return defaultMenuRows;
    }

    /** Global default for menu titles; per-menu {@code title:} overrides. */
    public static String getDefaultMenuTitle() {
        return defaultMenuTitle;
    }

    public static Vector getBalloonOffset() {
        return balloonOffset;
    }

    public static String getCosmeticEquipClickType() {
        return cosmeticEquipClickType;
    }

    public static String getCosmeticUnEquipClickType() {
        return cosmeticUnEquipClickType;
    }

    public static String getCosmeticDyeClickType() {
        return cosmeticDyeClickType;
    }

    public static ShadingType getShadingType() {
        return shadingType;
    }

    public static String getFirstRowShift() {
        return firstRowShift;
    }

    public static String getSequentRowShift() {
        return sequentRowShift;
    }

    public static String getIndividualColumnShift() {
        return individualColumnShift;
    }

    public static String getBackground() {
        return background;
    }

    public static String getClearBackground() {
        return clearBackground;
    }

    public static String getEquippedCosmeticColor() {
        return equippedCosmeticColor;
    }

    public static String getEquipableCosmeticColor() {
        return equipableCosmeticColor;
    }

    public static String getLockedCosmeticColor() {
        return lockedCosmeticColor;
    }

    public static boolean isAllPlayersHidden() {
        return allPlayersHidden;
    }

    public static void setAllPlayersHidden(boolean allPlayersHidden) {
        Settings.allPlayersHidden = allPlayersHidden;
    }

    public static boolean isWardrobeHideHud() {
        return wardrobeHideHud;
    }

    public static boolean isVulcanIgnoreViolationInWardrobe() {
        return vulcanIgnoreViolationInWardrobe;
    }

    public static boolean isDyeMenuEnabled() {
        return dyeMenuEnabled;
    }

    public static PlayerSearchManager.SearchEngine getEngine() {
        return engine;
    }

    private static EquipmentSlot convertConfigToEquipment(String slot) {
        return switch (slot) {
            case "helmet" -> EquipmentSlot.HEAD;
            case "chestplate" -> EquipmentSlot.CHEST;
            case "leggings" -> EquipmentSlot.LEGS;
            case "boots" -> EquipmentSlot.FEET;
            case "offhand" -> EquipmentSlot.OFF_HAND;
            case "mainhand" -> EquipmentSlot.HAND;
            default -> null;
        };
    }
}
