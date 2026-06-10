package com.hibiscusmc.hmccosmetics.util;

import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Helpers for reading configuration nodes.
 */
public final class ConfigUtil {

    /**
     * Reads a node as a list of strings, accepting both a single scalar and a list:
     * {@code slots: 1} and {@code slots: [1, 2, 3]} are equivalent. Returns an empty
     * list for virtual or unreadable nodes.
     */
    @NotNull
    public static List<String> stringList(@NotNull ConfigurationNode node) {
        List<String> values = new ArrayList<>();
        if (node.virtual()) return values;
        try {
            if (node.isList()) {
                List<String> list = node.getList(String.class);
                if (list != null) values.addAll(list);
            } else {
                String value = node.getString();
                if (value != null) values.add(value);
            }
        } catch (SerializationException e) {
            MessagesUtil.sendDebugMessages("Unable to read list at " + node.path() + ": " + e.getMessage());
        }
        return values;
    }

    private ConfigUtil() {
    }
}
