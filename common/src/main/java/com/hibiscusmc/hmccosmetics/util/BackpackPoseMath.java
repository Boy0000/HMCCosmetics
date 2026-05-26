package com.hibiscusmc.hmccosmetics.util;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Pose;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;

/**
 * Maps a player's {@link Pose} to the quaternion that should be applied to a
 * backpack {@link org.bukkit.entity.ItemDisplay}'s {@code leftRotation} so the
 * model tracks the player's body orientation.
 *
 * <p>The model is authored upright; {@link Pose#STANDING} therefore maps to
 * the identity rotation. Smoothness is delegated to the client via the
 * display entity's interpolation duration, so callers only need to emit a
 * new rotation when {@link #rotationFor(Pose)} returns a value different from
 * what was last sent.
 */
public final class BackpackPoseMath {

    private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);

    private static final float LYING_FLAT_X_DEG = -90f;
    private static final float SNEAK_TILT_X_DEG = 25f;
    private static final float SLEEPING_FLIP_Z_DEG = 180f;

    private BackpackPoseMath() {}

    public static @NotNull Quaternionf rotationFor(@NotNull LivingEntity entity) {
        return rotationFor(entity.getPose());
    }

    public static @NotNull Quaternionf rotationFor(@NotNull Pose pose) {
        return switch (pose) {
            case SWIMMING, FALL_FLYING, SPIN_ATTACK ->
                    new Quaternionf().rotateX(LYING_FLAT_X_DEG * DEG_TO_RAD);
            case SLEEPING ->
                    new Quaternionf()
                            .rotateX(LYING_FLAT_X_DEG * DEG_TO_RAD)
                            .rotateZ(SLEEPING_FLIP_Z_DEG * DEG_TO_RAD);
            case SNEAKING ->
                    new Quaternionf().rotateX(SNEAK_TILT_X_DEG * DEG_TO_RAD);
            default -> new Quaternionf();
        };
    }
}
