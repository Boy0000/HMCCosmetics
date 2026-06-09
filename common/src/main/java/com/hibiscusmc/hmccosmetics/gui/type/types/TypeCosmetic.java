package com.hibiscusmc.hmccosmetics.gui.type.types;

import com.hibiscusmc.hmccosmetics.HMCCosmeticsPlugin;
import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetics;
import com.hibiscusmc.hmccosmetics.cosmetic.types.CosmeticArmorType;
import com.hibiscusmc.hmccosmetics.gui.MenuEntryContext;
import com.hibiscusmc.hmccosmetics.gui.ShadeProfile;
import com.hibiscusmc.hmccosmetics.gui.ShadeState;
import com.hibiscusmc.hmccosmetics.gui.action.Actions;
import com.hibiscusmc.hmccosmetics.gui.special.DyeMenuProvider;
import com.hibiscusmc.hmccosmetics.gui.type.Type;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import com.hibiscusmc.hmccosmetics.util.scheduler.HMCCScheduler;
import me.lojosho.hibiscuscommons.config.serializer.ItemSerializer;
import me.lojosho.hibiscuscommons.hooks.Hooks;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class TypeCosmetic extends Type {

    public TypeCosmetic(String id) {
        super(id);
    }

    public TypeCosmetic() {
        super("cosmetic");
    }

    @Override
    public void run(Player viewer, CosmeticHolder cosmeticHolder, ConfigurationNode config, ClickType clickType) {
        MessagesUtil.sendDebugMessages("Running Cosmetic Click Type");
        if (config.node("cosmetic").virtual()) {
            MessagesUtil.sendDebugMessages("Cosmetic Config Field Virtual");
            return;
        }
        final String cosmeticName = config.node("cosmetic").getString();
        final Cosmetic cosmetic = Cosmetics.getCosmetic(cosmeticName);
        if (cosmetic == null) {
            MessagesUtil.sendDebugMessages("No Cosmetic Found");
            MessagesUtil.sendMessage(viewer, "invalidCosmetic");
            return;
        }

        final List<String> actionStrings = new ArrayList<>();
        final ConfigurationNode actionConfig = config.node("actions");

        if (!cosmeticHolder.canEquipCosmetic(cosmetic)) {
            MessagesUtil.sendDebugMessages("No Cosmetic Permission");
            MessagesUtil.sendMessage(viewer, "noCosmeticPermission");
            try {
                if (!actionConfig.node("noPermission").virtual()) actionStrings.addAll(actionConfig.node("noPermission").getList(String.class));
                Actions.runActions(viewer, cosmeticHolder, actionStrings);
            } catch (SerializationException e) {
                e.printStackTrace();
            }
            return;
        }

        boolean isUnEquippingCosmetic = cosmeticHolder.getCosmetic(cosmetic.getSlot()) == cosmetic;

        String dyeClick = Settings.getCosmeticDyeClickType();
        String requiredClick;
        if (isUnEquippingCosmetic) requiredClick = Settings.getCosmeticUnEquipClickType();
        else requiredClick = Settings.getCosmeticEquipClickType();

        MessagesUtil.sendDebugMessages("Required click type: " + requiredClick);
        MessagesUtil.sendDebugMessages("Click type: " + clickType.name());

        final boolean isRequiredClick = requiredClick.equalsIgnoreCase("ANY") || requiredClick.equalsIgnoreCase(clickType.name());
        final boolean isDyeClick = dyeClick.equalsIgnoreCase("ANY") || dyeClick.equalsIgnoreCase(clickType.name());

        if (!isRequiredClick) isUnEquippingCosmetic = false;

        MessagesUtil.sendDebugMessages("Running Actions - Handling Cosmetic");

        try {
            if (!actionConfig.node("any").virtual()) actionStrings.addAll(actionConfig.node("any").getList(String.class));

            if (clickType != null) {
                if (clickType.isLeftClick()) {
                    if (!actionConfig.node("leftClick").virtual()) actionStrings.addAll(actionConfig.node("leftClick").getList(String.class));
                }
                if (clickType.isRightClick()) {
                    if (!actionConfig.node("rightClick").virtual()) actionStrings.addAll(actionConfig.node("rightClick").getList(String.class));
                }
                if (clickType.equals(ClickType.SHIFT_LEFT)) {
                    if (!actionConfig.node("shiftLeftClick").virtual()) actionStrings.addAll(actionConfig.node("shiftLeftClick").getList(String.class));
                }
                if (clickType.equals(ClickType.SHIFT_RIGHT)) {
                    if (!actionConfig.node("shiftRightClick").virtual()) actionStrings.addAll(actionConfig.node("shiftRightClick").getList(String.class));
                }
            }

            if (isUnEquippingCosmetic) {
                if (!actionConfig.node("onUnequip").virtual()) actionStrings.addAll(actionConfig.node("onUnequip").getList(String.class));
                MessagesUtil.sendDebugMessages("onUnequip");
                cosmeticHolder.removeCosmeticSlot(cosmetic);
            } else {
                if (!actionConfig.node("onEquip").virtual()) actionStrings.addAll(actionConfig.node("onEquip").getList(String.class));
                MessagesUtil.sendDebugMessages("onEquip");
                MessagesUtil.sendDebugMessages("Preparing for onEquip with the following checks:");
                MessagesUtil.sendDebugMessages("CosmeticDyeable? " + cosmetic.isDyeable() + " / isDyeClick? " + isDyeClick + " / isHMCColorActive? " + Hooks.isActiveHook("HMCColor"));
                // TODO: Redo this
                if (cosmetic.isDyeable() && isDyeClick && DyeMenuProvider.canOpenDyeMenu()) {
                    DyeMenuProvider.openMenu(viewer, cosmeticHolder, cosmetic);
                } else if (isRequiredClick) {
                    cosmeticHolder.addCosmetic(cosmetic);
                }
            }

            Actions.runActions(viewer, cosmeticHolder, actionStrings);

        } catch (SerializationException e) {
            e.printStackTrace();
        }
        // Fixes issue with offhand cosmetics not appearing. Yes, I know this is dumb
        Runnable run = () -> cosmeticHolder.updateCosmetic(cosmetic.getSlot());
        if (cosmetic instanceof CosmeticArmorType) {
            if (((CosmeticArmorType) cosmetic).getEquipSlot().equals(EquipmentSlot.OFF_HAND)) {
                HMCCScheduler.runEntityLater(viewer, run, 1);
            }
        }
        run.run();
        MessagesUtil.sendDebugMessages("Finished Type Click Run");
    }

    @Override
    @Nullable
    public ShadeProfile shadeProfile(@NotNull MenuEntryContext context) {
        Cosmetic cosmetic = context.cosmetic();
        if (cosmetic == null) cosmetic = Cosmetics.getCosmetic(context.configOrEmpty().node("cosmetic").getString(""));
        if (cosmetic == null) return null;

        CosmeticHolder holder = context.holder();
        ShadeState state;
        if (holder.hasCosmeticInSlot(cosmetic)) state = ShadeState.EQUIPPED;
        else if (holder.canEquipCosmetic(cosmetic, true)) state = ShadeState.EQUIPPABLE;
        else state = ShadeState.LOCKED;

        return new ShadeProfile(state, Key.key("hmccosmetics", cosmetic.getId() + "_shading"));
    }

    @Override
    public ItemStack setItem(@NotNull Player viewer, @NotNull CosmeticHolder cosmeticHolder, @NotNull ConfigurationNode config, @NotNull ItemStack itemStack, int slot) {
        if (itemStack.hasItemMeta()) itemStack.setItemMeta(processItemMeta(viewer, itemStack.getItemMeta()));
        else MessagesUtil.sendDebugMessages("ItemStack has no ItemMeta?");

        if (config.node("cosmetic").virtual()) {
            return itemStack;
        }
        String cosmeticName = config.node("cosmetic").getString();
        Cosmetic cosmetic = Cosmetics.getCosmetic(cosmeticName);
        if (cosmetic == null) {
            return itemStack;
        }

        if (cosmeticHolder.hasCosmeticInSlot(cosmetic) && !config.node("equippedItem").virtual()) {
            MessagesUtil.sendDebugMessages("GUI Equipped Item");
            ConfigurationNode equippedItem = config.node("equippedItem");

            // If not defined, use the item defined in the regular item
            try {
                if (equippedItem.node("material").virtual()) equippedItem.node("material").set(config.node("item", "material").getString());
            } catch (SerializationException e) {
                e.printStackTrace();
            }

            try {
                itemStack = ItemSerializer.INSTANCE.deserialize(ItemStack.class, equippedItem);
            } catch (SerializationException e) {
                throw new RuntimeException(e);
            }
            MessagesUtil.sendDebugMessages("Equipped Item: " + itemStack);
            if (itemStack.hasItemMeta()) itemStack.setItemMeta(processItemMeta(viewer, itemStack.getItemMeta()));
            else MessagesUtil.sendDebugMessages("ItemStack has no ItemMeta in equipped item?");
            return itemStack;
        }

        if (!cosmeticHolder.canEquipCosmetic(cosmetic, true) && !config.node("lockedItem").virtual()) {
            MessagesUtil.sendDebugMessages("GUI Locked Item");
            ConfigurationNode lockedItem = config.node("lockedItem");

            // If not defined, use the item defined in the regular item
            try {
                if (lockedItem.node("material").virtual()) lockedItem.node("material").set(config.node("item", "material").getString());
            } catch (SerializationException e) {
                e.printStackTrace();
            }

            try {
                itemStack = ItemSerializer.INSTANCE.deserialize(ItemStack.class, lockedItem);
            } catch (SerializationException e) {
                throw new RuntimeException(e);
            }
            if (itemStack.hasItemMeta()) itemStack.setItemMeta(processItemMeta(viewer, itemStack.getItemMeta()));
            else MessagesUtil.sendDebugMessages("ItemStack has no ItemMeta in locked item?");
            return itemStack;
        }
        return itemStack;
    }
}
