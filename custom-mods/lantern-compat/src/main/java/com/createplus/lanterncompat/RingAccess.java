package com.createplus.lanterncompat;

import io.github.vidarrcrib.createlanterns.ring.RingService;
import io.github.vidarrcrib.createlanterns.ring.RingState;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class RingAccess {
    private static final String OBJECTIVE = "createplus_ring";
    private static final Component DENIED_MESSAGE = Component.literal("o anel abandonou voce...");

    private RingAccess() {
    }

    public static boolean blocked(Scoreboard scoreboard, UUID playerId) {
        Objective objective = scoreboard.getObjective(OBJECTIVE);
        if (objective == null) {
            return false;
        }
        ReadOnlyScoreInfo score = scoreboard.getPlayerScoreInfo(ScoreHolder.forNameOnly("#" + playerId), objective);
        return score != null && score.value() > 0;
    }

    public static boolean blocked(ServerPlayer player) {
        return blocked(player.server.getScoreboard(), player.getUUID());
    }

    public static void notifyDenied(ServerPlayer player) {
        player.displayClientMessage(DENIED_MESSAGE, true);
    }

    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            removeWornRings(player);
        }
    }

    static void beforeTick(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            removeWornRings(player);
        }
    }

    private static void removeWornRings(ServerPlayer player) {
        if (!blocked(player)) {
            return;
        }
        RingState worn = RingService.worn(player);
        if (worn != null) {
            if (worn.wearsTwo()) {
                RingService.stripOther(player);
            }
            RingService.strip(player);
        }
    }
}
