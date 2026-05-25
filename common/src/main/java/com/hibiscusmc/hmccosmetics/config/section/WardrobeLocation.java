package com.hibiscusmc.hmccosmetics.config.section;

import org.bukkit.Location;
import org.jetbrains.annotations.Nullable;

public class WardrobeLocation {

    private Location npcLocation;
    private Location viewerLocation;
    private Location leaveLocation;

    /**
     * This creates a WardrobeLocation object with the 3 locations that are required for a wardrobe to work
     * @param npcLocation The location of the NPC
     * @param viewerLocation The location of the viewer
     * @param leaveLocation The location that the player will be teleported to when they leave the wardrobe if return-last-location in the config is false
     */
    public WardrobeLocation(@Nullable Location npcLocation, @Nullable Location viewerLocation, @Nullable Location leaveLocation) {
        this.npcLocation = npcLocation;
        this.viewerLocation = viewerLocation;
        this.leaveLocation = leaveLocation;
    }

    /**
     * Checks if any of the locations are null
     * @return true if all locations are not null, else false
     */
    public boolean hasAllLocations() {
        return npcLocation != null && viewerLocation != null && leaveLocation != null;
    }

    public Location getNpcLocation() {
        return npcLocation;
    }

    public void setNpcLocation(Location npcLocation) {
        this.npcLocation = npcLocation;
    }

    public Location getViewerLocation() {
        return viewerLocation;
    }

    public void setViewerLocation(Location viewerLocation) {
        this.viewerLocation = viewerLocation;
    }

    public Location getLeaveLocation() {
        return leaveLocation;
    }

    public void setLeaveLocation(Location leaveLocation) {
        this.leaveLocation = leaveLocation;
    }
}
