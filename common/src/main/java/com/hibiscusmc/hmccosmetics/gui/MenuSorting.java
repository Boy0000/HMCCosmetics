package com.hibiscusmc.hmccosmetics.gui;

import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/**
 * Registry of cosmetic comparators usable in pane {@code sort:} chains. Plugins may
 * register their own tokens (e.g. price, rarity).
 */
@ApiStatus.Experimental
public class MenuSorting {

    private static final HashMap<String, Comparator<Cosmetic>> COMPARATORS = new HashMap<>();

    static {
        register("name", Comparator.comparing(cosmetic -> cosmetic.getId().toLowerCase(Locale.ROOT)));
        register("slot", Comparator.comparing(cosmetic -> cosmetic.getSlot().getName()));
        register("category", Comparator.comparing(cosmetic -> cosmetic.getCategory() == null ? "" : cosmetic.getCategory()));
        // Higher weights sort first, matching menu item priority semantics.
        register("weight", Comparator.comparingInt(Cosmetic::getMenuWeight).reversed());
    }

    public static boolean register(@NotNull String id, @NotNull Comparator<Cosmetic> comparator) {
        return COMPARATORS.putIfAbsent(id.toLowerCase(Locale.ROOT), comparator) == null;
    }

    public static boolean isRegistered(@NotNull String id) {
        return COMPARATORS.containsKey(id.toLowerCase(Locale.ROOT));
    }

    /**
     * Builds a comparator from a chain of sort tokens, ignoring unknown tokens.
     * Falls back to name order when no valid token is given.
     */
    @NotNull
    public static Comparator<Cosmetic> chain(@NotNull List<String> tokens) {
        Comparator<Cosmetic> result = null;
        for (String token : tokens) {
            Comparator<Cosmetic> comparator = COMPARATORS.get(token.toLowerCase(Locale.ROOT));
            if (comparator == null) {
                MessagesUtil.sendDebugMessages("Unknown sort token '" + token + "', skipping");
                continue;
            }
            result = result == null ? comparator : result.thenComparing(comparator);
        }
        return result != null ? result : COMPARATORS.get("name");
    }

    /**
     * Reads sort tokens from a config node accepting both a single string and a list.
     */
    @NotNull
    public static List<String> readTokens(@NotNull ConfigurationNode node) {
        List<String> tokens = new ArrayList<>();
        if (node.virtual()) return tokens;
        try {
            if (node.isList()) {
                List<String> list = node.getList(String.class);
                if (list != null) tokens.addAll(list);
            } else {
                String value = node.getString();
                if (value != null) tokens.add(value);
            }
        } catch (SerializationException e) {
            MessagesUtil.sendDebugMessages("Invalid sort list at " + node.path() + ": " + e.getMessage());
        }
        return tokens;
    }
}
