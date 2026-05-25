package com.hibiscusmc.hmccosmetics.config.section;

import org.bukkit.inventory.EquipmentSlot;

public record SlotOptionConfig(EquipmentSlot slot, boolean addEnchantments, boolean requireEmpty, boolean addElytraComponent, boolean itemDamagePassThrough) {
}
