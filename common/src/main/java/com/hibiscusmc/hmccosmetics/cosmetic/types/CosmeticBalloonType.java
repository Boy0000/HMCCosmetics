package com.hibiscusmc.hmccosmetics.cosmetic.types;

import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.behavior.CosmeticMovementBehavior;
import com.hibiscusmc.hmccosmetics.cosmetic.behavior.CosmeticUpdateBehavior;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import com.hibiscusmc.hmccosmetics.user.manager.UserBalloonManager;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import com.hibiscusmc.hmccosmetics.util.packets.HMCCPacketManager;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.WeakHashMap;

public class CosmeticBalloonType extends Cosmetic implements CosmeticUpdateBehavior, CosmeticMovementBehavior {

    // Leash association is sticky on the client; resending it on every move event is wasted netty
    // bandwidth. New viewers still receive the leash via dispatchUpdate; this just throttles the
    // packet-loss recovery resend for existing viewers.
    private static final long LEASH_RESEND_MS = 5_000L;

    private final String modelName;
    private List<String> dyeableParts;
    private final boolean showLead;
    private final Vector balloonOffset;
    private final WeakHashMap<java.util.UUID, Long> lastLeashResendMs = new WeakHashMap<>();

    public CosmeticBalloonType(String id, ConfigurationNode config) {
        super(id, config);

        String modelId = config.node("model").getString();
        showLead = config.node("showLead").getBoolean(Settings.isBalloonDefaultShowLead());

        ConfigurationNode balloonOffsetNode = config.node("balloonOffset");
        balloonOffset = balloonOffsetNode.virtual() ? Settings.getBalloonOffset() : Settings.loadVector(balloonOffsetNode);

        try {
            if (!config.node("dyeableParts").virtual()) {
                dyeableParts = config.node("dyeableParts").getList(String.class);
            }
        } catch (SerializationException e) {
            // Seriously?
            throw new RuntimeException(e);
        }
        if (modelId != null) modelId = modelId.toLowerCase(); // ME only accepts lowercase
        this.modelName = modelId;
    }

    @Override
    public void dispatchUpdate(@NotNull CosmeticUser user) {
        Entity entity = Bukkit.getEntity(user.getUniqueId());
        UserBalloonManager userBalloonManager = user.getBalloonManager();

        if (entity == null || userBalloonManager == null) return;
        if (user.isInWardrobe()) return;

        if (!userBalloonManager.getModelEntity().isValid()) {
            user.respawnBalloon();
            return;
        }

        Location newLocation = entity.getLocation();
        newLocation = newLocation.clone().add(getBalloonOffset());
        if (Settings.isBalloonHeadForward()) newLocation.setPitch(0);

        if (!user.isHidden() && showLead) {
            List<Player> sendTo = userBalloonManager.getPufferfish().refreshViewers(newLocation);
            if (sendTo.isEmpty()) return;
            user.getBalloonManager().getPufferfish().spawnPufferfish(newLocation, sendTo);
            HMCCPacketManager.sendLeashPacket(userBalloonManager.getPufferfishBalloonId(), entity.getEntityId(), sendTo);
        }
    }

    @Override
    public void dispatchMove(@NotNull CosmeticUser user, @NotNull Location from, @NotNull Location to) {
        Entity entity = Bukkit.getEntity(user.getUniqueId());
        UserBalloonManager userBalloonManager = user.getBalloonManager();

        if (entity == null || userBalloonManager == null) return;
        if (user.isInWardrobe()) return;

        if (!userBalloonManager.getModelEntity().isValid()) return;

        Location newLocation = entity.getLocation();
        Location currentLocation = user.getBalloonManager().getLocation();
        newLocation = newLocation.clone().add(getBalloonOffset());
        if (Settings.isBalloonHeadForward()) newLocation.setPitch(0);

        List<Player> viewers = HMCCPacketManager.getViewers(entity.getLocation());

        if (entity.getLocation().getWorld() != userBalloonManager.getLocation().getWorld()) {
            userBalloonManager.getModelEntity().teleport(newLocation);
            HMCCPacketManager.sendTeleportPacket(userBalloonManager.getPufferfishBalloonId(), newLocation, false, viewers);
            return;
        }

        //Vector velocity = newLocation.toVector().subtract(currentLocation.toVector());
        userBalloonManager.setLocation(newLocation);

        MessagesUtil.sendDebugMessages("Balloon Cosmetic Update for " + user.getEntity().getName());
        MessagesUtil.sendDebugMessages("Ballon previous location is " + currentLocation);
        MessagesUtil.sendDebugMessages("Balloon location set to " + newLocation);

        HMCCPacketManager.sendTeleportPacket(userBalloonManager.getPufferfishBalloonId(), newLocation, false, viewers);

        long now = System.currentTimeMillis();
        Long last = lastLeashResendMs.get(user.getUniqueId());
        if (last == null || now - last >= LEASH_RESEND_MS) {
            HMCCPacketManager.sendLeashPacket(userBalloonManager.getPufferfishBalloonId(), entity.getEntityId(), viewers);
            lastLeashResendMs.put(user.getUniqueId(), now);
        }
    }

    public boolean isDyeablePart(String name) {
        // If player does not define parts, dye whole model
        if (dyeableParts == null) return true;
        if (dyeableParts.isEmpty()) return true;
        return dyeableParts.contains(name);
    }

    public String getModelName() {
        return modelName;
    }

    public List<String> getDyeableParts() {
        return dyeableParts;
    }

    public boolean isShowLead() {
        return showLead;
    }

    public Vector getBalloonOffset() {
        return balloonOffset;
    }
}
