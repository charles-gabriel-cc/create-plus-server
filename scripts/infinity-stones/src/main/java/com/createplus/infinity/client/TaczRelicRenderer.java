package com.createplus.infinity.client;

import com.createplus.infinity.GauntletSockets;
import com.createplus.infinity.InfinityGauntletItem;
import com.createplus.infinity.InfinityMod;
import com.createplus.infinity.InfinityNetwork.RelicAnimationPayload;
import com.createplus.infinity.InfinityStoneItem;
import com.createplus.infinity.StoneType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacz.guns.api.client.animation.Animations;
import com.tacz.guns.api.client.animation.ObjectAnimation;
import com.tacz.guns.api.client.animation.ObjectAnimationRunner;
import com.tacz.guns.client.model.BedrockAnimatedModel;
import com.tacz.guns.client.model.IFunctionalRenderer;
import com.tacz.guns.client.model.functional.LeftHandRender;
import com.tacz.guns.client.model.functional.RightHandRender;
import com.tacz.guns.client.resource.ClientAssetsManager;
import com.tacz.guns.client.resource.pojo.animation.bedrock.BedrockAnimationFile;
import com.tacz.guns.client.resource.pojo.model.BedrockModelPOJO;
import com.tacz.guns.client.resource.pojo.model.BedrockVersion;
import java.io.IOException;
import java.io.Reader;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class TaczRelicRenderer {
    private static final Logger LOGGER = LoggerFactory.getLogger(TaczRelicRenderer.class);
    private static final Map<InteractionHand, HeldRelic> HANDS = new EnumMap<>(InteractionHand.class);

    private TaczRelicRenderer() {
    }

    static void clear() {
        HANDS.clear();
    }

    static void play(RelicAnimationPayload cue) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ItemStack stack = player.getItemInHand(cue.hand());
        if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(cue.itemId())) {
            return;
        }
        HeldRelic visual = hand(cue.hand(), player, stack);
        if (visual != null && visual.clips.containsKey(cue.clip())) {
            visual.play(cue.clip());
        }
    }

    static void render(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        InteractionHand opposite = event.getHand() == InteractionHand.MAIN_HAND
            ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        HeldRelic otherRelic = HANDS.get(opposite);
        if (otherRelic != null && otherRelic.fitting != null
            && player.getItemInHand(opposite).getItem() == otherRelic.item) {
            event.setCanceled(true);
            return;
        }
        HeldRelic relic = hand(event.getHand(), player, event.getItemStack());
        if (relic == null || relic.model == null) {
            return;
        }
        relic.update();
        if (relic.gauntlet) {
            relic.model.updateSockets(GauntletSockets.installedMask(event.getItemStack()), relic.fitting);
        }
        event.setCanceled(true);

        boolean right = relic.arm == HumanoidArm.RIGHT;
        ItemDisplayContext context = right
            ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        try {
            position(pose, relic.gauntlet, right, event.getEquipProgress());
            relic.model.renderHand = true;
            relic.model.render(pose, context, RenderType.entityCutoutNoCull(relic.texture),
                event.getPackedLight(), OverlayTexture.NO_OVERLAY, event.getMultiBufferSource());
            relic.model.renderHand = false;
            relic.model.render(pose, context, RenderType.eyes(relic.glow),
                event.getPackedLight(), OverlayTexture.NO_OVERLAY, event.getMultiBufferSource());
        } finally {
            pose.popPose();
        }
    }

    static void position(PoseStack pose, boolean gauntlet, boolean right, float equipProgress) {
        float side = right ? 1.0f : -1.0f;
        pose.translate(side * 0.49f, -0.38f - equipProgress * 0.42f, -0.91f);
        if (gauntlet) {
            pose.scale(side, 1.0f, 1.0f);
            pose.mulPose(Axis.YP.rotationDegrees(-18.0f));
            pose.mulPose(Axis.XP.rotationDegrees(-49.0f));
            pose.mulPose(Axis.ZP.rotationDegrees(155.0f));
        } else {
            pose.mulPose(Axis.ZP.rotationDegrees(180.0f));
        }
        // TACZ places root bones 24 model units above their Bedrock origin.
        pose.translate(0.0f, -1.5f, 0.0f);
    }

    static void applyCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (player == null || !game.options.getCameraType().isFirstPerson() || game.getCameraEntity() != player) {
            return;
        }
        HeldRelic relic = hand(InteractionHand.MAIN_HAND, player, player.getMainHandItem());
        if (relic == null) {
            relic = hand(InteractionHand.OFF_HAND, player, player.getOffhandItem());
        }
        if (relic == null || relic.model == null) {
            return;
        }
        relic.update();
        Quaternionf rotation = relic.model.getCameraAnimationObject().rotationQuaternion;
        Vector3f angles = rotation.getEulerAnglesYXZ(new Vector3f());
        float side = relic.arm == HumanoidArm.RIGHT ? 1.0f : -1.0f;
        event.setPitch(event.getPitch() + (float) Math.toDegrees(angles.x));
        event.setYaw(event.getYaw() + side * (float) Math.toDegrees(angles.y));
        event.setRoll(event.getRoll() + side * (float) Math.toDegrees(angles.z));
    }

    private static HeldRelic hand(InteractionHand hand, LocalPlayer player, ItemStack stack) {
        Item item = stack.getItem();
        if (!(item instanceof InfinityGauntletItem) && !(item instanceof InfinityStoneItem)) {
            HANDS.remove(hand);
            return null;
        }
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        HeldRelic relic = HANDS.get(hand);
        if (relic == null || relic.item != item || relic.arm != arm) {
            relic = new HeldRelic(item, arm);
            HANDS.put(hand, relic);
        }
        return relic;
    }

    private static ResourceLocation resource(String path) {
        return ResourceLocation.fromNamespaceAndPath(InfinityMod.MOD_ID, path);
    }

    private static final class HandModel extends BedrockAnimatedModel {
        private boolean renderHand;
        private StoneType fitting;

        HandModel(BedrockModelPOJO model, HumanoidArm arm) {
            super(model, BedrockVersion.NEW);
            IFunctionalRenderer heldArm = arm == HumanoidArm.RIGHT ? new RightHandRender(this) : new LeftHandRender(this);
            IFunctionalRenderer freeArm = arm == HumanoidArm.RIGHT ? new LeftHandRender(this) : new RightHandRender(this);
            setFunctionalRenderer("hand_anchor", bone -> heldArm);
            for (StoneType stone : GauntletSockets.GEMS) {
                if (getNode(GauntletSockets.installHandBone(stone)) != null) {
                    setFunctionalRenderer(GauntletSockets.installHandBone(stone), bone ->
                        fitting == stone && renderHand ? freeArm : null);
                }
            }
        }

        void updateSockets(int installed, StoneType animatedGem) {
            fitting = animatedGem;
            for (StoneType stone : GauntletSockets.GEMS) {
                var gem = getNode(GauntletSockets.gemBone(stone));
                if (gem != null) {
                    gem.visible = GauntletSockets.allows(installed, stone) || fitting == stone;
                }
            }
        }

        @Override
        public boolean getRenderHand() {
            return renderHand;
        }
    }

    private static final class HeldRelic {
        final Item item;
        final HumanoidArm arm;
        final boolean gauntlet;
        final ResourceLocation texture;
        final ResourceLocation glow;
        final Map<String, ObjectAnimation> clips = new HashMap<>();
        HandModel model;
        ObjectAnimationRunner runner;
        StoneType fitting;

        HeldRelic(Item item, HumanoidArm arm) {
            this.item = item;
            this.arm = arm;
            gauntlet = item instanceof InfinityGauntletItem;
            String name = gauntlet ? "infinity_gauntlet" : "infinity_stone";
            String textureName = item instanceof InfinityStoneItem stone ? stone.stoneType().id + "_stone" : name;
            texture = resource("textures/item/" + textureName + ".png");
            glow = resource("textures/item/" + textureName + "_glowmask.png");
            ResourceManager resources = Minecraft.getInstance().getResourceManager();
            try (Reader geometry = resources.openAsReader(resource("geo/item/" + name + ".geo.json"));
                 Reader animation = resources.openAsReader(resource("animations/item/" + name + ".animation.json"))) {
                HandModel loadedModel = new HandModel(ClientAssetsManager.GSON.fromJson(geometry, BedrockModelPOJO.class), arm);
                var file = ClientAssetsManager.GSON.fromJson(animation, BedrockAnimationFile.class);
                for (ObjectAnimation clip : Animations.createAnimationFromBedrock(file)) {
                    clip.applyAnimationListeners(loadedModel);
                    clips.put(clip.name, clip);
                }
                if (!clips.containsKey("idle")) {
                    throw new IllegalArgumentException("Missing idle animation");
                }
                model = loadedModel;
                play("idle");
            } catch (IOException | RuntimeException error) {
                LOGGER.error("Could not load TACZ animations for {}", name, error);
                clips.clear();
            }
        }

        void play(String clip) {
            fitting = GauntletSockets.fittingStone(clip);
            runner = new ObjectAnimationRunner(clips.get(clip));
            runner.run();
        }

        void update() {
            model.cleanAnimationTransform();
            model.cleanCameraAnimationTransform();
            runner.update(false);
            if (!runner.isRunning()) {
                play("idle");
                model.cleanAnimationTransform();
                model.cleanCameraAnimationTransform();
                runner.update(false);
            }
        }
    }
}
