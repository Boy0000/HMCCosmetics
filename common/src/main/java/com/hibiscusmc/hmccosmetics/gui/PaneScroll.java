package com.hibiscusmc.hmccosmetics.gui;

import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.hibiscuscommons.config.serializer.ItemSerializer;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Scroll behavior of a {@link MenuPane}.
 *
 * @param mode PAGINATED steps a whole viewport at a time, LINE steps one row/column
 * @param direction the axis content flows along: VERTICAL fills row-by-row and scrolls
 *                  rows, HORIZONTAL fills column-by-column and scrolls columns
 * @param filler item rendered in viewport slots left empty by the current window, or null
 */
public record PaneScroll(@NotNull Mode mode, @NotNull Direction direction, @Nullable ItemStack filler) {

    public enum Mode {
        PAGINATED,
        LINE
    }

    public enum Direction {
        HORIZONTAL,
        VERTICAL
    }

    @Nullable
    public static PaneScroll parse(@NotNull ConfigurationNode scrollNode) {
        if (scrollNode.virtual()) return null;

        Mode mode = parseEnum(Mode.class, scrollNode.node("mode").getString(""), Mode.PAGINATED);
        Direction direction = parseEnum(Direction.class, scrollNode.node("direction").getString(""), Direction.VERTICAL);

        ItemStack filler = null;
        ConfigurationNode fillerNode = scrollNode.node("filler");
        if (!fillerNode.virtual()) {
            try {
                filler = ItemSerializer.INSTANCE.deserialize(ItemStack.class, fillerNode);
            } catch (SerializationException e) {
                MessagesUtil.sendDebugMessages("Invalid scroll filler item at " + fillerNode.path() + ": " + e.getMessage());
            }
        }

        return new PaneScroll(mode, direction, filler);
    }

    private static <T extends Enum<T>> T parseEnum(Class<T> type, String value, T fallback) {
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
