package com.createplus.infinity;

import com.createplus.infinity.InfinityNetwork.VfxKind;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class InfinityPowers {
    private record Anchor(ResourceKey<Level> dimension, Vec3 pos) {}
    private record TimeSnapshot(ResourceKey<Level> dimension, Vec3 pos, float health, float yaw, float pitch) {}
    private static final class ActiveDome {
        final ResourceKey<Level> dimension;
        final UUID ownerId;
        final Vec3 center;
        final double radius;
        int ticksRemaining;

        ActiveDome(ResourceKey<Level> dimension, UUID ownerId, Vec3 center, double radius, int ticksRemaining) {
            this.dimension = dimension;
            this.ownerId = ownerId;
            this.center = center;
            this.radius = radius;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final Map<UUID, Anchor> SPACE_ANCHORS = new HashMap<>();
    private static final Map<UUID, Deque<TimeSnapshot>> TIME_HISTORY = new HashMap<>();
    private static final Map<UUID, Long> SOUL_REVIVE_COOLDOWN = new HashMap<>();
    private static final List<ActiveDome> ACTIVE_DOMES = new ArrayList<>();

    private InfinityPowers() {
    }

    public static boolean activate(ServerPlayer player, StoneType stone, StoneAbility choice, boolean sneaking, boolean fromGauntlet) {
        if (choice != null && choice.stone == stone) {
            return castSelected(player, choice, fromGauntlet);
        }
        return switch (stone) {
            case SPACE -> castSpace(player, sneaking);
            case POWER -> castPower(player, fromGauntlet);
            case TIME -> castTime(player, sneaking);
            case REALITY -> castReality(player);
            case SOUL -> castSoul(player);
            case MIND -> castMind(player);
            case SNAP -> castSnap(player);
        };
    }

    private static boolean castSelected(ServerPlayer player, StoneAbility choice, boolean fromGauntlet) {
        return switch (choice) {
            case PORTAL -> castSpace(player, false);
            case MARK_ANCHOR -> markAnchor(player);
            case RETURN_ANCHOR -> returnAnchor(player);
            case BEAM -> castPower(player, fromGauntlet);
            case BURST -> powerBurst(player, fromGauntlet);
            case OVERCHARGE -> selfBuff(player, choice,
                new MobEffectInstance(MobEffects.DAMAGE_BOOST, 180, 2),
                new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 0));
            case DOME -> castTime(player, false);
            case REWIND -> castTime(player, true);
            case ACCELERATE -> selfBuff(player, choice,
                new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 2),
                new MobEffectInstance(MobEffects.DIG_SPEED, 240, 2));
            case DISTORT -> castReality(player);
            case RUBY_SHIELD -> selfBuff(player, choice,
                new MobEffectInstance(MobEffects.ABSORPTION, 240, 2),
                new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 180, 1));
            case PHASE -> selfBuff(player, choice,
                new MobEffectInstance(MobEffects.INVISIBILITY, 140, 0),
                new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 1));
            case DRAIN -> castSoul(player);
            case RESTORE -> restoreAllies(player);
            case GUARD_SOUL -> selfBuff(player, choice,
                new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0),
                new MobEffectInstance(MobEffects.REGENERATION, 160, 1),
                new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
            case CONTROL -> castMind(player);
            case LIFT -> liftTarget(player);
            case REVEAL -> revealEnemies(player);
            case SNAP -> castSnap(player);
        };
    }

    private static boolean markAnchor(ServerPlayer player) {
        SPACE_ANCHORS.put(player.getUUID(), new Anchor(player.level().dimension(), player.position()));
        pulse(player, StoneType.SPACE, VfxKind.PORTAL, 2.5f);
        player.displayClientMessage(Component.literal("Âncora espacial salva."), true);
        return true;
    }

    private static boolean returnAnchor(ServerPlayer player) {
        Anchor anchor = SPACE_ANCHORS.get(player.getUUID());
        if (anchor == null || !anchor.dimension.equals(player.level().dimension())) {
            player.displayClientMessage(Component.literal("Marque uma âncora nesta dimensão primeiro."), true);
            return false;
        }
        pulse(player, StoneType.SPACE, VfxKind.PORTAL, 2.5f);
        player.teleportTo(player.serverLevel(), anchor.pos.x, anchor.pos.y, anchor.pos.z, player.getYRot(), player.getXRot());
        player.resetFallDistance();
        pulse(player, StoneType.SPACE, VfxKind.PORTAL, 2.5f);
        return true;
    }

    private static boolean selfBuff(ServerPlayer player, StoneAbility ability, MobEffectInstance... effects) {
        for (MobEffectInstance effect : effects) {
            player.addEffect(effect);
        }
        pulse(player, ability.stone, VfxKind.SHOCKWAVE, 4.0f);
        return true;
    }

    private static boolean powerBurst(ServerPlayer player, boolean fromGauntlet) {
        float radius = fromGauntlet ? 9.0f : 7.0f;
        Vec3 center = player.position();
        ServerLevel level = player.serverLevel();
        for (LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
            target -> target instanceof Enemy && target.isAlive() && target.distanceToSqr(center) <= radius * radius)) {
            enemy.hurt(level.damageSources().indirectMagic(player, player), fromGauntlet ? 14.0f : 10.0f);
            Vec3 away = enemy.position().subtract(center);
            Vec3 push = new Vec3(away.x, 0, away.z).normalize().scale(1.5);
            enemy.push(push.x, 0.55, push.z);
            enemy.hurtMarked = true;
        }
        pulse(player, StoneType.POWER, VfxKind.SHOCKWAVE, radius);
        return true;
    }

    private static boolean restoreAllies(ServerPlayer player) {
        player.heal(8.0f);
        for (LivingEntity ally : player.serverLevel().getEntitiesOfClass(
            LivingEntity.class, player.getBoundingBox().inflate(9.0),
            target -> target != player && target.isAlive()
                && (player.isAlliedTo(target) || target instanceof TamableAnimal pet && pet.isOwnedBy(player)))) {
            ally.heal(6.0f);
        }
        pulse(player, StoneType.SOUL, VfxKind.SHOCKWAVE, 9.0f);
        return true;
    }

    private static boolean liftTarget(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(18));
        LivingEntity nearest = null;
        double distance = 18.0 * 18.0;
        for (LivingEntity target : player.serverLevel().getEntitiesOfClass(
            LivingEntity.class, new AABB(eye, end).inflate(0.5), target -> target != player && target.isAlive())) {
            var hit = target.getBoundingBox().inflate(0.35).clip(eye, end);
            if (hit.isPresent() && eye.distanceToSqr(hit.get()) < distance && player.hasLineOfSight(target)) {
                nearest = target;
                distance = eye.distanceToSqr(hit.get());
            }
        }
        if (nearest == null) {
            player.displayClientMessage(Component.literal("Mire em uma criatura para levitar."), true);
            return false;
        }
        nearest.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 1));
        nearest.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 140, 0));
        pulse(player, StoneType.MIND, VfxKind.MIND_WAVE, 8.0f);
        return true;
    }

    private static boolean revealEnemies(ServerPlayer player) {
        for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24.0),
            target -> target instanceof Enemy && target.isAlive() && target.distanceToSqr(player) <= 24 * 24)) {
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0, false, false));
        }
        pulse(player, StoneType.MIND, VfxKind.MIND_WAVE, 24.0f);
        return true;
    }

    private static void pulse(ServerPlayer player, StoneType stone, VfxKind effect, float radius) {
        InfinityNetwork.broadcastVfx(player.serverLevel(), player, effect, player.getX(), player.getY() + 0.9,
            player.getZ(), 0, 1, 0, stone.colorRgb, radius, 24, 0.28f, 0.12f);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.PLAYERS, 0.8f, 0.9f + stone.ordinal() * 0.09f);
    }

    private static boolean castSpace(ServerPlayer player, boolean sneaking) {
        ServerLevel level = player.serverLevel();
        Vec3 start = player.position();
        Vec3 target;

        if (sneaking) {
            Anchor existing = SPACE_ANCHORS.get(player.getUUID());
            if (existing == null || !existing.dimension.equals(level.dimension()) || existing.pos.distanceToSqr(start) < 9.0) {
                SPACE_ANCHORS.put(player.getUUID(), new Anchor(level.dimension(), start));
                InfinityNetwork.broadcastVfx(
                    level, player, VfxKind.PORTAL,
                    start.x, start.y + 1.2, start.z,
                    player.getLookAngle().x, player.getLookAngle().y, player.getLookAngle().z,
                    StoneType.SPACE.colorRgb, 1.8f, 35, 0.25f, 0.12f
                );
                level.playSound(null, start.x, start.y, start.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.5f);
                player.displayClientMessage(Component.literal("✦ Âncora Espacial salva!").withStyle(Style.EMPTY.withColor(StoneType.SPACE.colorRgb)), true);
                return true;
            }
            target = existing.pos;
        } else {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            Vec3 end = eye.add(look.scale(40.0));
            BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            target = hit.getType() == HitResult.Type.MISS
                ? end
                : hit.getLocation().subtract(look.scale(0.8));
        }

        Vec3 look = player.getLookAngle();
        InfinityNetwork.broadcastVfx(
            level, player, VfxKind.PORTAL,
            start.x, start.y + 1.1, start.z,
            look.x, look.y, look.z,
            StoneType.SPACE.colorRgb, 2.1f, 32, 0.45f, 0.22f
        );
        player.teleportTo(level, target.x, target.y, target.z, player.getYRot(), player.getXRot());
        player.resetFallDistance();
        InfinityNetwork.broadcastVfx(
            level, player, VfxKind.PORTAL,
            target.x, target.y + 1.1, target.z,
            look.x, look.y, look.z,
            StoneType.SPACE.colorRgb, 2.3f, 36, 0.55f, 0.28f
        );
        level.playSound(null, target.x, target.y, target.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.1f, 0.7f);
        level.playSound(null, target.x, target.y, target.z, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.7f, 1.6f);
        return true;
    }

    private static boolean castPower(ServerPlayer player, boolean fromGauntlet) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = eye.add(look.scale(0.6)).add(0, -0.18, 0);
        double range = fromGauntlet ? 34.0 : 28.0;
        Vec3 end = eye.add(look.scale(range));

        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 impact = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();

        double beamDist = start.distanceTo(impact);
        AABB box = new AABB(start, impact).inflate(2.5);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive());
        float damage = fromGauntlet ? 26.0f : 20.0f;

        for (LivingEntity target : targets) {
            Vec3 toTarget = target.getEyePosition().subtract(start);
            double proj = toTarget.dot(look);
            if (proj >= 0.0 && proj <= beamDist + 2.0) {
                Vec3 closest = start.add(look.scale(Math.min(proj, beamDist)));
                if (closest.distanceTo(target.getEyePosition()) <= 2.4) {
                    target.hurt(level.damageSources().indirectMagic(player, player), damage);
                    Vec3 kb = look.scale(1.8).add(0, 0.65, 0);
                    target.push(kb.x, kb.y, kb.z);
                    target.hurtMarked = true;
                }
            }
        }

        // Impact shockwave AOE
        AABB shockBox = new AABB(impact, impact).inflate(6.5);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, shockBox, e -> e != player && e.isAlive())) {
            double dist = target.position().distanceTo(impact);
            if (dist <= 6.5) {
                float aoeDamage = (float) ((fromGauntlet ? 14.0 : 10.0) * (1.0 - dist / 8.0));
                target.hurt(level.damageSources().indirectMagic(player, player), aoeDamage);
                Vec3 away = target.position().subtract(impact).normalize().scale(1.3).add(0, 0.55, 0);
                target.push(away.x, away.y, away.z);
                target.hurtMarked = true;
            }
        }

        InfinityNetwork.broadcastVfx(
            level, player, VfxKind.POWER_BEAM,
            start.x, start.y, start.z,
            impact.x, impact.y, impact.z,
            StoneType.POWER.colorRgb, 0.65f, 18, 0.9f, 0.20f
        );
        InfinityNetwork.broadcastVfx(
            level, player, VfxKind.SHOCKWAVE,
            impact.x, impact.y + 0.2, impact.z,
            0, 1, 0,
            StoneType.POWER.colorRgb, 7.0f, 22, 0.8f, 0.15f
        );
        level.playSound(null, start.x, start.y, start.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.0f, 1.35f);
        level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9f, 0.8f);
        return true;
    }

    private static boolean castTime(ServerPlayer player, boolean sneaking) {
        ServerLevel level = player.serverLevel();
        if (sneaking) {
            Deque<TimeSnapshot> hist = TIME_HISTORY.get(player.getUUID());
            if (hist == null || hist.isEmpty()) {
                player.displayClientMessage(Component.literal("Sem histórico temporal ainda...").withStyle(ChatFormatting.GREEN), true);
                return false;
            }
            TimeSnapshot snap = hist.peekFirst();
            if (!snap.dimension.equals(level.dimension())) {
                return false;
            }
            Vec3 oldPos = player.position();
            InfinityNetwork.broadcastVfx(
                level, player, VfxKind.SHOCKWAVE,
                oldPos.x, oldPos.y + 0.9, oldPos.z,
                0, 1, 0,
                StoneType.TIME.colorRgb, 4.5f, 24, 0.5f, 0.30f
            );
            player.teleportTo(level, snap.pos.x, snap.pos.y, snap.pos.z, snap.yaw, snap.pitch);
            player.setHealth(Math.max(player.getHealth(), snap.health));
            player.resetFallDistance();
            InfinityNetwork.broadcastVfx(
                level, player, VfxKind.SHOCKWAVE,
                snap.pos.x, snap.pos.y + 0.9, snap.pos.z,
                0, 1, 0,
                StoneType.TIME.colorRgb, 5.0f, 26, 0.4f, 0.25f
            );
            level.playSound(null, snap.pos.x, snap.pos.y, snap.pos.z, SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.8f);
            player.displayClientMessage(Component.literal("✦ Tempo rebobinado!").withStyle(Style.EMPTY.withColor(StoneType.TIME.colorRgb)), true);
            return true;
        }

        Vec3 center = player.position();
        double radius = 12.0;
        int duration = 160; // 8 seconds
        ACTIVE_DOMES.add(new ActiveDome(level.dimension(), player.getUUID(), center, radius, duration));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 2, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, duration, 2, false, false));

        InfinityNetwork.broadcastVfx(
            level, player, VfxKind.TIME_DOME,
            center.x, center.y, center.z,
            0, 0, 0,
            StoneType.TIME.colorRgb, (float) radius, duration, 0.55f, 0.22f
        );
        level.playSound(null, center.x, center.y, center.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, 0.65f);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 0.55f);
        return true;
    }

    private static boolean castReality(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position();
        double radius = 16.0;
        AABB box = new AABB(center, center).inflate(radius);

        int dissolved = 0;
        for (Projectile proj : level.getEntitiesOfClass(Projectile.class, box)) {
            if (proj.getOwner() != player) {
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, proj.getX(), proj.getY(), proj.getZ(), 10, 0.2, 0.2, 0.2, 0.05);
                proj.discard();
                dissolved++;
            }
        }
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
            if (entity instanceof Enemy || entity instanceof Mob) {
                entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            }
        }

        // Cleanse negative effects and shield player
        List<MobEffectInstance> toRemove = new ArrayList<>();
        for (MobEffectInstance inst : player.getActiveEffects()) {
            if (!inst.getEffect().value().isBeneficial()) {
                toRemove.add(inst);
            }
        }
        for (MobEffectInstance inst : toRemove) {
            player.removeEffect(inst.getEffect());
        }
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 2, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1, false, false));

        InfinityNetwork.broadcastVfx(
            level, player, VfxKind.REALITY_WAVE,
            center.x, center.y + 1.0, center.z,
            0, 1, 0,
            StoneType.REALITY.colorRgb, (float) radius, 28, 0.6f, 0.25f
        );
        level.playSound(null, center.x, center.y, center.z, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.1f, 0.75f);
        if (dissolved > 0) {
            player.displayClientMessage(Component.literal("✦ Realidade reescrita (" + dissolved + " projéteis dissolvidos)").withStyle(Style.EMPTY.withColor(StoneType.REALITY.colorRgb)), true);
        }
        return true;
    }

    private static boolean castSoul(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position();
        double radius = 14.0;
        AABB box = new AABB(center, center).inflate(radius);
        float totalHealed = 0.0f;

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
            if (target instanceof Player) {
                target.heal(6.0f);
                continue;
            }
            target.hurt(level.damageSources().magic(), 10.0f);
            totalHealed += 3.0f;
            InfinityNetwork.broadcastVfx(
                level, null, VfxKind.SOUL_TETHER,
                target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                player.getX(), player.getY() + 1.1, player.getZ(),
                StoneType.SOUL.colorRgb, 0.35f, 22, 0.0f, 0.0f
            );
        }

        player.heal(Math.max(6.0f, Math.min(20.0f, totalHealed)));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0, false, false));
        InfinityNetwork.broadcastVfx(
            level, player, VfxKind.SHOCKWAVE,
            center.x, center.y + 0.8, center.z,
            0, 1, 0,
            StoneType.SOUL.colorRgb, (float) radius, 26, 0.5f, 0.22f
        );
        level.playSound(null, center.x, center.y, center.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2f, 0.8f);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.8f, 1.2f);
        return true;
    }

    private static boolean castMind(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 center = player.position();

        // Telekinesis on looked-at entity
        AABB lookBox = new AABB(eye, eye.add(look.scale(18.0))).inflate(2.0);
        LivingEntity focused = null;
        double bestDot = 0.92;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, lookBox, e -> e != player && e.isAlive())) {
            Vec3 to = entity.getEyePosition().subtract(eye).normalize();
            double dot = to.dot(look);
            if (dot > bestDot) {
                bestDot = dot;
                focused = entity;
            }
        }
        if (focused != null) {
            Vec3 impulse = look.scale(2.1).add(0, 0.9, 0);
            focused.setDeltaMovement(impulse);
            focused.hurtMarked = true;
            InfinityNetwork.broadcastVfx(
                level, null, VfxKind.SOUL_TETHER,
                player.getX(), player.getY() + 1.2, player.getZ(),
                focused.getX(), focused.getY() + focused.getBbHeight() * 0.5, focused.getZ(),
                StoneType.MIND.colorRgb, 0.4f, 18, 0.0f, 0.0f
            );
        }

        // Frenzy: make nearby hostile mobs fight each other + highlight
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class, new AABB(center, center).inflate(16.0), e -> e.isAlive() && e instanceof Enemy);
        for (Mob mob : mobs) {
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
            if (mobs.size() >= 2) {
                Mob other = mobs.get((mobs.indexOf(mob) + 1) % mobs.size());
                if (other != mob) {
                    mob.setTarget(other);
                }
            }
        }

        InfinityNetwork.broadcastVfx(
            level, player, VfxKind.MIND_WAVE,
            center.x, center.y + 1.2, center.z,
            0, 1, 0,
            StoneType.MIND.colorRgb, 16.0f, 26, 0.4f, 0.18f
        );
        level.playSound(null, center.x, center.y, center.z, SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0f, 1.3f);
        return true;
    }

    private static boolean castSnap(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position();
        double radius = 40.0;
        List<LivingEntity> hostiles = new ArrayList<>(
            level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                e -> e != player && e.isAlive() && e instanceof Enemy)
        );
        Collections.shuffle(hostiles);
        int toDust = hostiles.isEmpty() ? 0 : Math.max(1, (hostiles.size() + 1) / 2);

        for (int i = 0; i < toDust; i++) {
            LivingEntity victim = hostiles.get(i);
            level.sendParticles(ParticleTypes.ASH, victim.getX(), victim.getY() + 1.0, victim.getZ(), 40, 0.45, 0.8, 0.45, 0.06);
            level.sendParticles(ParticleTypes.END_ROD, victim.getX(), victim.getY() + 1.0, victim.getZ(), 12, 0.3, 0.6, 0.3, 0.08);
            victim.hurt(level.damageSources().magic(), 500.0f);
        }

        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 3, false, false));

        InfinityNetwork.broadcastVfx(
            level, player, VfxKind.SNAP_BLAST,
            center.x, center.y + 1.1, center.z,
            0, 1, 0,
            StoneType.SNAP.colorRgb, (float) radius, 45, 1.6f, 0.92f
        );
        level.playSound(null, center.x, center.y, center.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.6f);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.4f, 0.55f);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0f, 1.2f);
        player.displayClientMessage(
            Component.literal("✦ ESTALO DO INFINITO — " + toDust + " inimigos desintegrados em cinzas!")
                .withStyle(Style.EMPTY.withColor(0xFFF2B2).withBold(true)),
            true
        );
        return true;
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        long gameTime = player.level().getGameTime();

        // Record 5-second Time Rewind history (1 snapshot every 10 ticks, keep 10 = 5 seconds)
        if (gameTime % 10 == 0) {
            Deque<TimeSnapshot> hist = TIME_HISTORY.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
            hist.addLast(new TimeSnapshot(player.level().dimension(), player.position(), player.getHealth(), player.getYRot(), player.getXRot()));
            while (hist.size() > 10) {
                hist.removeFirst();
            }
        }

        // Passive buffs every second when holding stone or gauntlet
        if (gameTime % 20 == 0) {
            if (isHolding(player, StoneType.POWER)) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1, true, false));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60, 1, true, false));
            }
            if (isHolding(player, StoneType.MIND)) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
            }
            if (isHolding(player, StoneType.SOUL)) {
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
            }
        }
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Iterator<ActiveDome> it = ACTIVE_DOMES.iterator();
        while (it.hasNext()) {
            ActiveDome dome = it.next();
            if (!dome.dimension.equals(level.dimension())) {
                continue;
            }
            dome.ticksRemaining--;
            AABB box = new AABB(dome.center, dome.center).inflate(dome.radius);
            for (Entity entity : level.getEntities((Entity) null, box, Entity::isAlive)) {
                if (entity.getUUID().equals(dome.ownerId)) {
                    continue;
                }
                if (entity.position().distanceTo(dome.center) > dome.radius) {
                    continue;
                }
                if (entity instanceof Projectile proj) {
                    proj.setDeltaMovement(Vec3.ZERO);
                    proj.setNoGravity(true);
                    proj.hurtMarked = true;
                } else if (entity instanceof Mob mob) {
                    mob.setDeltaMovement(Vec3.ZERO);
                    mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 10, false, false));
                    mob.hurtMarked = true;
                }
            }
            if (dome.ticksRemaining <= 0) {
                for (Projectile proj : level.getEntitiesOfClass(Projectile.class, box)) {
                    proj.setNoGravity(false);
                }
                it.remove();
            }
        }
    }

    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isHolding(player, StoneType.SPACE)) {
            event.setCanceled(true);
        }
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!hasInInventory(player, StoneType.SOUL)) {
            return;
        }
        long now = player.level().getGameTime();
        long readyAt = SOUL_REVIVE_COOLDOWN.getOrDefault(player.getUUID(), 0L);
        if (now < readyAt) {
            return;
        }
        SOUL_REVIVE_COOLDOWN.put(player.getUUID(), now + 1200L); // 60s cooldown
        event.setCanceled(true);
        player.setHealth(player.getMaxHealth() * 0.7f);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 2));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 2));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));

        ServerLevel level = player.serverLevel();
        Vec3 pos = player.position();
        for (LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(10.0), e -> e != player && e.isAlive())) {
            Vec3 away = enemy.position().subtract(pos).normalize().scale(1.6).add(0, 0.7, 0);
            enemy.push(away.x, away.y, away.z);
            enemy.hurtMarked = true;
        }
        InfinityNetwork.broadcastVfx(
            level, player, VfxKind.SHOCKWAVE,
            pos.x, pos.y + 1.0, pos.z,
            0, 1, 0,
            StoneType.SOUL.colorRgb, 12.0f, 34, 1.0f, 0.65f
        );
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.1f);
        player.displayClientMessage(Component.literal("✦ A Joia da Alma salvou sua vida!").withStyle(Style.EMPTY.withColor(StoneType.SOUL.colorRgb).withBold(true)), true);
    }

    private static boolean isHolding(ServerPlayer player, StoneType stone) {
        return matches(player.getMainHandItem(), stone) || matches(player.getOffhandItem(), stone);
    }

    private static boolean hasInInventory(ServerPlayer player, StoneType stone) {
        if (isHolding(player, stone)) {
            return true;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (matches(player.getInventory().getItem(i), stone)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matches(ItemStack stack, StoneType stone) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof InfinityGauntletItem) {
            return GauntletSockets.allows(GauntletSockets.installedMask(stack), stone);
        }
        return stack.getItem() instanceof InfinityStoneItem stoneItem && stoneItem.stoneType() == stone;
    }
}
