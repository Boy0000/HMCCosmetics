package com.hibiscusmc.hmccosmetics.gui;

import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * How the built-in default menu groups cosmetics when no custom default menu is
 * configured.
 */
public enum DefaultMenuType {
    /** One submenu per {@link com.hibiscusmc.hmccosmetics.cosmetic.CosmeticSlot} in use. */
    COSMETIC,
    /** Browse cosmetics by their file/folder structure (category directory). */
    FILE;

    @NotNull
    public static DefaultMenuType fromString(@NotNull String value) {
        try {
            return valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return COSMETIC;
        }
    }
}
