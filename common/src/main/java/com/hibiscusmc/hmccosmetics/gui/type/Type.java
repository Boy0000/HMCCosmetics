package com.hibiscusmc.hmccosmetics.gui.type;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.gui.MenuEntryContext;
import com.hibiscusmc.hmccosmetics.gui.ShadeProfile;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import me.lojosho.hibiscuscommons.hooks.Hooks;
import me.lojosho.shaded.configurate.ConfigurationNode;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public abstract class Type {

    private final String id;

    public Type(String id) {
        this.id = id;
        Types.addType(this);
    }

    public String getId() {
        return this.id;
    }

    public void run(Player viewer, CosmeticHolder cosmeticHolder, ConfigurationNode config) {
        run(viewer, cosmeticHolder, config, null);
    }

    public abstract void run(Player viewer, CosmeticHolder cosmeticHolder, ConfigurationNode config, ClickType clickType);

    public void run(CosmeticUser user, ConfigurationNode config) {
        final var player = user.getPlayer();
        if (player == null) return;
        run(player, user, config, null);
    }

    /**
     * Context-based click handling for entries that may not be backed by a configuration
     * node (generated entries). Defaults to delegating to the node-based method.
     */
    public void run(@NotNull MenuEntryContext context, ClickType clickType) {
        run(context.viewer(), context.holder(), context.configOrEmpty(), clickType);
    }

    public abstract ItemStack setItem(Player viewer, CosmeticHolder cosmeticHolder, ConfigurationNode config, ItemStack itemStack, int slot);

    /**
     * Context-based item rendering for entries that may not be backed by a configuration
     * node (generated entries). Defaults to delegating to the node-based method.
     */
    public ItemStack setItem(@NotNull MenuEntryContext context, ItemStack itemStack) {
        return setItem(context.viewer(), context.holder(), context.configOrEmpty(), itemStack, context.slot());
    }

    /**
     * The shading profile this type gives an entry, used by the TEXT and MODERN
     * shading systems. Null means the entry is not shadeable.
     */
    @Nullable
    public ShadeProfile shadeProfile(@NotNull MenuEntryContext context) {
        return null;
    }

    @Contract("_, _ -> param2")
    @NotNull
    protected ItemMeta processItemMeta(Player viewer, @NotNull ItemMeta itemMeta) {
        List<Component> processedLore = new ArrayList<>();
        if (itemMeta.hasDisplayName()) {
            String displayName = MiniMessage.miniMessage().serialize(itemMeta.displayName());
            displayName = Hooks.processPlaceholders(viewer, displayName);
            itemMeta.displayName(MiniMessage.miniMessage().deserialize(displayName).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        }

        if (itemMeta.hasLore()) {
            for (Component loreLine : itemMeta.lore()) {
                String loreStringLine = MiniMessage.miniMessage().serialize(loreLine);
                loreStringLine = Hooks.processPlaceholders(viewer, loreStringLine);
                processedLore.add(MiniMessage.miniMessage().deserialize(loreStringLine).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
            }
        }

        if (itemMeta instanceof SkullMeta skullMeta) {
            PlayerProfile profile = skullMeta.getPlayerProfile();
            if (profile != null && profile.getName() != null) {
                String processedName = Hooks.processPlaceholders(viewer, profile.getName());
                if (!processedName.equals(profile.getName())) {
                    skullMeta.setPlayerProfile(Bukkit.createProfile(processedName));
                }
            }
        }

        itemMeta.lore(processedLore);
        return itemMeta;
    }
}
