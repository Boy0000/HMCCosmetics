package com.hibiscusmc.hmccosmetics.config.section;

import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.io.File;

public class Wardrobe {

    private final String id;
    private int distance;
    @Nullable
    private String permission;
    private WardrobeLocation location;
    @Nullable
    private String defaultMenu;
    @Nullable
    private final File wardrobeFile;

    /**
     * This creates a Wardrobe object with all the information that a user will need when entering.
     * @param id The id of the wardrobe
     * @param location The 3 locations of the Wardrobe, if any of these 3 locations are null, the wardrobe will not work
     * @param permission The permission required to enter the wardrobe, if null, no permission is required
     * @param distance The distance from the wardrobe that the player can be to enter, if -1, the player can enter from any distance
     * @param defaultMenu The default menu that the player will open when entering the wardrobe.
     */
    public Wardrobe(@NotNull String id, @NotNull WardrobeLocation location, @Nullable String permission, int distance, @Nullable String defaultMenu, @Nullable File wardrobeFile) {
        this.id = id;
        this.location = location;
        this.distance = distance;
        this.permission = permission;
        this.defaultMenu = defaultMenu;
        this.wardrobeFile = wardrobeFile;
    }

    /**
     * This checks if the wardrobe has a permission. If it's null, no permission is required and will return false. If it's not null, it will return true.
     * @return if the wardrobe has a permission
     */
    public boolean hasPermission() {
        return permission != null;
    }

    /**
     * Calculates if a player can enter a wardrobe. Will return true if the player can enter, else false.
     * @param user The user that is trying to enter the wardrobe
     * @return if the player can enter the wardrobe
     */
    public boolean canEnter(@NotNull CosmeticUser user) {
        Location wardrobeLocation = location.getNpcLocation();
        Location location = user.getEntity().getLocation();
        if (wardrobeLocation == null) return false;
        if (distance <= 0) return true;
        if (!wardrobeLocation.getWorld().equals(location.getWorld())) return false;
        return wardrobeLocation.distanceSquared(location) <= distance * distance;
    }

    public String getId() {
        return id;
    }

    public int getDistance() {
        return distance;
    }

    public void setDistance(int distance) {
        this.distance = distance;
    }

    @Nullable
    public String getPermission() {
        return permission;
    }

    public void setPermission(@Nullable String permission) {
        this.permission = permission;
    }

    public WardrobeLocation getLocation() {
        return location;
    }

    public void setLocation(WardrobeLocation location) {
        this.location = location;
    }

    @Nullable
    public String getDefaultMenu() {
        return defaultMenu;
    }

    public void setDefaultMenu(@Nullable String defaultMenu) {
        this.defaultMenu = defaultMenu;
    }

    @Nullable
    public File getWardrobeFile() {
        return wardrobeFile;
    }
}
