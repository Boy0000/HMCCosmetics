package com.hibiscusmc.hmccosmetics.gui.search;

import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Entry point for the menu search feature. The actual dialog lives in the version
 * isolated {@code dialog} module and is only classloaded on servers with the
 * Minecraft 1.21.6+ Dialog API.
 */
public final class MenuSearch {

    private static final String PROVIDER_CLASS = "com.hibiscusmc.hmccosmetics.dialog.DialogMenuSearchProvider";

    private static Provider provider;
    private static boolean attempted;

    /**
     * Implemented by the dialog module; opens the search input for a view.
     */
    public interface Provider {
        void openSearchDialog(@NotNull MenuView view);
    }

    public static boolean isAvailable() {
        return resolveProvider() != null;
    }

    /**
     * Opens the search dialog for the view. Returns false when the server does not
     * support dialogs (callers should send the {@code searchUnavailable} message).
     */
    public static boolean open(@NotNull MenuView view) {
        Provider resolved = resolveProvider();
        if (resolved == null) return false;
        resolved.openSearchDialog(view);
        return true;
    }

    /**
     * Whether a cosmetic matches a search filter: case-insensitive contains on the
     * cosmetic id and on the plain text of its display item name.
     */
    public static boolean matches(@NotNull String filter, @NotNull Cosmetic cosmetic) {
        String lowered = filter.toLowerCase(Locale.ROOT);
        if (cosmetic.getId().toLowerCase(Locale.ROOT).contains(lowered)) return true;

        ItemStack item = cosmetic.getItem();
        if (item == null) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) return false;
        Component displayName = meta.displayName();
        if (displayName == null) return false;
        return PlainTextComponentSerializer.plainText().serialize(displayName).toLowerCase(Locale.ROOT).contains(lowered);
    }

    @Nullable
    private static Provider resolveProvider() {
        if (!attempted) {
            attempted = true;
            try {
                // Dialog API exists since 1.21.6; below that the provider class must never load.
                Class.forName("io.papermc.paper.dialog.Dialog");
                provider = (Provider) Class.forName(PROVIDER_CLASS).getDeclaredConstructor().newInstance();
            } catch (Throwable t) {
                MessagesUtil.sendDebugMessages("Menu search dialogs unavailable: " + t.getMessage());
                provider = null;
            }
        }
        return provider;
    }

    private MenuSearch() {
    }
}
