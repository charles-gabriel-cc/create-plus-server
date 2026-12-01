package com.compat.punchysable;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;

public final class SableRelativeMotion {
    private static final double MAX_SPEED_SQR = 64.0;

    private SableRelativeMotion() {
    }

    /**
     * Computes the player's tick displacement in the local space of the Sable SubLevel
     * they are currently tracking (standing on / riding), or {@code null} if the player
     * is not tracking a Sable SubLevel.
     */
    public static Vec3 relativeLocalDelta(AbstractClientPlayer player) {
        if (player == null) {
            return null;
        }
        SubLevel subLevel = Sable.HELPER.getTrackingSubLevel(player);
        if (subLevel == null) {
            return null;
        }
        Pose3dc pose = subLevel.logicalPose();
        Pose3dc lastPose = subLevel.lastPose();
        if (pose == null || lastPose == null) {
            return null;
        }

        Vec3 nowPos = player.position();
        Vec3 oldPos = new Vec3(player.xo, player.yo, player.zo);

        Vec3 localNow = pose.transformPositionInverse(nowPos);
        Vec3 localOld = lastPose.transformPositionInverse(oldPos);
        Vec3 localDelta = localNow.subtract(localOld);

        if (!isValidDelta(localDelta)) {
            return Vec3.ZERO;
        }
        return localDelta;
    }

    /**
     * Computes the player's tick displacement relative to their tracking Sable SubLevel,
     * rotated back into world orientation so Punchy Moves' forward/strafe direction
     * matches the player's world yaw, or {@code null} if not on a SubLevel.
     */
    public static Vec3 relativeWorldVelocity(AbstractClientPlayer player) {
        if (player == null) {
            return null;
        }
        SubLevel subLevel = Sable.HELPER.getTrackingSubLevel(player);
        if (subLevel == null) {
            return null;
        }
        Pose3dc pose = subLevel.logicalPose();
        Pose3dc lastPose = subLevel.lastPose();
        if (pose == null || lastPose == null) {
            return null;
        }

        Vec3 nowPos = player.position();
        Vec3 oldPos = new Vec3(player.xo, player.yo, player.zo);

        Vec3 localNow = pose.transformPositionInverse(nowPos);
        Vec3 localOld = lastPose.transformPositionInverse(oldPos);
        Vec3 localDelta = localNow.subtract(localOld);
        Vec3 worldRelative = pose.transformNormal(localDelta);

        if (!isValidDelta(worldRelative)) {
            return Vec3.ZERO;
        }
        return worldRelative;
    }

    private static boolean isValidDelta(Vec3 v) {
        return Double.isFinite(v.x)
                && Double.isFinite(v.y)
                && Double.isFinite(v.z)
                && v.lengthSqr() <= MAX_SPEED_SQR;
    }
}
