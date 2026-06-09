package com.hibiscusmc.hmccosmetics.gui.entry;

import com.hibiscusmc.hmccosmetics.gui.MenuEntry;
import com.hibiscusmc.hmccosmetics.gui.MenuEntryContext;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.ShadeProfile;
import com.hibiscusmc.hmccosmetics.gui.type.Type;
import me.lojosho.shaded.configurate.ConfigurationNode;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A menu entry declared in configuration: a fixed item rendered and clicked through
 * a {@link Type}. This is the adapter that keeps the legacy {@code items:} schema
 * (and third-party registered types) working on top of the entry/pane model.
 */
public class ConfigMenuEntry implements MenuEntry {

    private final ItemStack item;
    private final Type type;
    private final int priority;
    private final ConfigurationNode config;

    public ConfigMenuEntry(@NotNull ItemStack item, Type type, int priority, @NotNull ConfigurationNode config) {
        this.item = item;
        this.type = type;
        this.priority = priority;
        this.config = config;
    }

    @Override
    @Nullable
    public ItemStack render(@NotNull MenuView view, int slot) {
        ItemStack itemStack = item.clone();
        if (!itemStack.hasItemMeta()) return itemStack;
        if (type == null) return itemStack;
        return type.setItem(new MenuEntryContext(view, config, null, slot), itemStack);
    }

    @Override
    public void click(@NotNull MenuView view, int slot, ClickType clickType) {
        if (type != null) type.run(new MenuEntryContext(view, config, null, slot), clickType);
    }

    @Override
    public int priority() {
        return priority;
    }

    @Override
    @Nullable
    public ShadeProfile shadeProfile(@NotNull MenuView view) {
        if (type == null) return null;
        return type.shadeProfile(new MenuEntryContext(view, config, null, -1));
    }

    public Type getType() {
        return type;
    }

    @NotNull
    public ConfigurationNode getConfig() {
        return config;
    }
}
