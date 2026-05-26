package com.hibiscusmc.hmccosmetics.user.manager;

import com.hibiscusmc.hmccosmetics.HMCCosmeticsPlugin;
import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import com.hibiscusmc.hmccosmetics.user.CosmeticUsers;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import com.hibiscusmc.hmccosmetics.util.packets.HMCCPacketManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class UserEntity {

    private UUID owner;
    private final Set<UUID> viewerIds = ConcurrentHashMap.newKeySet();
    private Long viewerLastUpdate = 0L;
    private Long lastPositionUpdate = 0L;
    private List<Integer> ids = new ArrayList<>();
    private Location location;

    public UserEntity(UUID owner) {
        this.owner = owner;
    }

    public List<Player> refreshViewers() {
        return refreshViewers(location);
    }

    public List<Player> refreshViewers(Location location) {
        Entity ownerPlayer = Bukkit.getEntity(owner);
        if (ownerPlayer == null) {
            MessagesUtil.sendDebugMessages("Owner is null (refreshViewers), returning empty list");
            return List.of();
        }

        final List<Player> players = HMCCosmeticsPlugin.getInstance()
            .getPlayerSearchManager()
            .getPlayersInRange(location, Settings.getViewDistance());

        final Set<UUID> nearbyIds = new HashSet<>(players.size());
        for (Player p : players) nearbyIds.add(p.getUniqueId());

        final ArrayList<UUID> newPlayerIds = new ArrayList<>();
        final ArrayList<UUID> removePlayerIds = new ArrayList<>();

        // Go through all nearby players, check if they are new to the viewers list.
        for (Player player : players) {
            CosmeticUser user = CosmeticUsers.getUser(player);
            if(
                user != null
                && owner != user.getUniqueId()
                && user.isInWardrobe()
                // Fixes issue where players in wardrobe would see other players cosmetics if they were not in wardrobe
                && !player.canSee(ownerPlayer)
            ) {
                removePlayerIds.add(player.getUniqueId());
                continue;
            }

            if (viewerIds.add(player.getUniqueId())) {
                newPlayerIds.add(player.getUniqueId());
            }
        }
        // Players currently tracked but no longer nearby (or offline) need a destroy packet.
        for (UUID viewerId : viewerIds) {
            if (!nearbyIds.contains(viewerId)) {
                removePlayerIds.add(viewerId);
            }
        }

        if (!removePlayerIds.isEmpty()) {
            final List<Player> removePlayers = removePlayerIds.stream()
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .filter(Player::isOnline)
                .toList();

            if (!removePlayers.isEmpty()) {
                HMCCPacketManager.sendEntityDestroyPacket(ids, removePlayers);
            }
            removePlayerIds.forEach(viewerIds::remove);
        }

        this.setViewerLastUpdate(System.currentTimeMillis());
        return newPlayerIds.stream()
            .map(Bukkit::getPlayer)
            .filter(Objects::nonNull)
            .filter(Player::isOnline)
            .toList();
    }

    public void teleport(Location location) {
        if (this.getLocation() != null && this.getLocation().getWorld() == location.getWorld()) {
            // Was thinking about using schedulers to just send the packet later... but that would be a lot of tasks and
            // would probably cause more lag. Furthermore, the server "ticks" the cosmetics every second by defualt. So it's fine like this.
            //if (System.currentTimeMillis() - getLastPositionUpdate() <= Settings.getPacketEntityTeleportCooldown()) return;
        }
        this.location = location;
        for (Integer entity : ids) {
            HMCCPacketManager.sendTeleportPacket(entity, location, false, getViewers());
        }
        setLastPositionUpdate(System.currentTimeMillis());
    }

    public void setRotation(int yaw) {
        setRotation(yaw, false);
    }

    public void setRotation(int yaw, boolean additonalPacket) {
        location.setYaw(yaw);
        for (Integer entity : ids) {
            // First person backpacks need both packets to rotate properly, otherwise they look off
            // Regular backpacks just need the look packet
            if (additonalPacket) HMCCPacketManager.sendRotationPacket(entity, yaw, false, getViewers());
            HMCCPacketManager.sendRotateHeadPacket(entity, location, getViewers());
        }
    }

    public UUID getOwner() {
        return owner;
    }

    public List<Player> getViewers() {
        List<Player> result = new ArrayList<>(viewerIds.size());
        for (UUID id : viewerIds) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline()) result.add(p);
        }
        return result;
    }

    public Set<UUID> getViewerIds() {
        return viewerIds;
    }

    public void removeViewer(UUID uuid) {
        viewerIds.remove(uuid);
    }

    public void clearViewers() {
        viewerIds.clear();
    }

    public Long getViewerLastUpdate() {
        return viewerLastUpdate;
    }

    public void setViewerLastUpdate(Long viewerLastUpdate) {
        this.viewerLastUpdate = viewerLastUpdate;
    }

    public Long getLastPositionUpdate() {
        return lastPositionUpdate;
    }

    public void setLastPositionUpdate(Long lastPositionUpdate) {
        this.lastPositionUpdate = lastPositionUpdate;
    }

    public List<Integer> getIds() {
        return ids;
    }

    public void setIds(List<Integer> ids) {
        this.ids = ids;
    }

    public Location getLocation() {
        return location;
    }
}
