package com.hibiscusmc.hmccosmetics.gui.type.types;

import com.hibiscusmc.hmccosmetics.gui.MenuEntryContext;
import me.lojosho.shaded.configurate.ConfigurationNode;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * A scroll/page control button. Behaves like {@code empty} (runs its actions block),
 * but when {@code pane:} and {@code control:} are set it also steps that pane, and
 * with {@code hide-when-unusable: true} it renders as air when the step would go
 * out of bounds.
 *
 * <pre>
 * type: control
 * pane: content
 * control: next            # next | previous | first | last (or up/down/left/right)
 * hide-when-unusable: true
 * </pre>
 */
public class TypeControl extends TypeEmpty {

    public TypeControl() {
        super("control");
    }

    @Override
    public void run(@NotNull MenuEntryContext context, ClickType clickType) {
        ConfigurationNode config = context.configOrEmpty();
        String pane = config.node("pane").getString();
        String control = config.node("control").getString("");
        if (pane != null && !control.isEmpty()) {
            switch (control.toLowerCase(Locale.ROOT)) {
                case "first" -> context.view().setOffset(pane, 0);
                case "last" -> context.view().setOffset(pane, Integer.MAX_VALUE);
                default -> {
                    Integer delta = stepDelta(control);
                    if (delta != null) context.view().step(pane, delta);
                }
            }
        }
        super.run(context.viewer(), context.holder(), config, clickType);
    }

    @Override
    public ItemStack setItem(@NotNull MenuEntryContext context, ItemStack itemStack) {
        ConfigurationNode config = context.configOrEmpty();
        itemStack = super.setItem(context.viewer(), context.holder(), config, itemStack, context.slot());

        if (config.node("hide-when-unusable").getBoolean(false)) {
            String pane = config.node("pane").getString();
            Integer delta = stepDelta(config.node("control").getString(""));
            if (pane != null && delta != null && !context.view().canStep(pane, delta)) {
                return new ItemStack(Material.AIR);
            }
        }
        return itemStack;
    }

    private static Integer stepDelta(@NotNull String control) {
        return switch (control.toLowerCase(Locale.ROOT)) {
            case "next", "down", "right" -> 1;
            case "previous", "prev", "up", "left" -> -1;
            default -> null;
        };
    }
}
