import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.block.model.ItemTransform;
import org.joml.Vector3f;
import com.tacz.guns.api.client.animation.Animations;
import com.tacz.guns.client.model.BedrockAnimatedModel;
import com.tacz.guns.client.resource.pojo.animation.bedrock.AnimationKeyframes;
import com.tacz.guns.client.resource.pojo.animation.bedrock.BedrockAnimationFile;
import com.tacz.guns.client.resource.pojo.model.BedrockModelPOJO;
import com.tacz.guns.client.resource.pojo.model.BedrockVersion;
import com.tacz.guns.client.resource.pojo.model.CubesItem;
import com.tacz.guns.client.resource.serialize.AnimationKeyframesSerializer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipFile;

class TaczRelicAssetsCheck {
    public static void main(String[] args) throws Exception {
        var gson = new GsonBuilder()
            .registerTypeAdapter(CubesItem.class, new CubesItem.Deserializer())
            .registerTypeAdapter(AnimationKeyframes.class, new AnimationKeyframesSerializer())
            .create();
        checkAbilityCatalog();
        checkFirstPersonPlacement();
        try (var jar = new ZipFile(Path.of(args[0]).toFile())) {
            checkThirdPersonPlacement(jar, gson);
            check(jar, gson);
        }
    }

    private static void checkAbilityCatalog() throws Exception {
        var stoneClass = Class.forName("com.createplus.infinity.StoneType");
        var abilityClass = Class.forName("com.createplus.infinity.StoneAbility");
        var abilityList = abilityClass.getMethod("forStone", stoneClass);
        var resolve = abilityClass.getMethod("resolve", stoneClass, String.class);
        for (Object stone : stoneClass.getEnumConstants()) {
            var choices = (java.util.List<?>) abilityList.invoke(null, stone);
            int count = stone.toString().equals("SNAP") ? 1 : 3;
            if (choices.size() != count) throw new AssertionError(stone + " expected " + count + " abilities");
            for (Object ability : choices) {
                if (resolve.invoke(null, stone, ability.toString()) != ability) {
                    throw new AssertionError(stone + " rejected " + ability);
                }
                for (Object other : stoneClass.getEnumConstants()) {
                    if (other != stone && resolve.invoke(null, other, ability.toString()) != null) {
                        throw new AssertionError(other + " accepted ability from " + stone);
                    }
                }
            }
            if (resolve.invoke(null, stone, "unknown") != null) throw new AssertionError("Unknown ability accepted");
        }
        System.out.println("Ability catalog verified for all six stones and Snap");
    }

    private static void checkFirstPersonPlacement() throws Exception {
        var renderer = Class.forName("com.createplus.infinity.client.TaczRelicRenderer");
        var transform = renderer.getDeclaredMethod("position", PoseStack.class, boolean.class, boolean.class, float.class);
        transform.setAccessible(true);
        for (boolean gauntlet : new boolean[]{false, true}) {
            for (boolean right : new boolean[]{false, true}) {
                var pose = new PoseStack();
                transform.invoke(null, pose, gauntlet, right, 0.0f);
                var matrix = pose.last().pose();
                var root = matrix.transformPosition(new Vector3f(0, 1.5f, 0));
                var expected = new Vector3f(right ? 0.49f : -0.49f, -0.38f, -0.91f);
                if (root.distance(expected) > 0.001f) {
                    throw new AssertionError("Relic origin outside its first-person hand: " + root);
                }
                if (gauntlet) {
                    var thumb = matrix.transformDirection(new Vector3f(1, 0, 0));
                    var fingers = matrix.transformDirection(new Vector3f(0, -1, 0));
                    if (right == (thumb.x > 0) || fingers.y <= 0) {
                        throw new AssertionError("Gauntlet palm is inverted for hand " + right);
                    }
                }
            }
        }
        System.out.println("TACZ first-person origin and thumb direction verified for both hands");
    }

    private static void checkThirdPersonPlacement(ZipFile jar, com.google.gson.Gson gson) throws Exception {
        var display = gson.fromJson(read(jar, "models/item/infinity_gauntlet.json"), JsonObject.class)
            .getAsJsonObject("display");
        var constructor = Class.forName(ItemTransform.class.getName() + "$Deserializer").getDeclaredConstructor();
        constructor.setAccessible(true);
        var transforms = new GsonBuilder().registerTypeAdapter(ItemTransform.class, constructor.newInstance()).create();
        for (boolean left : new boolean[]{false, true}) {
            var item = transforms.fromJson(display.get(left ? "thirdperson_lefthand" : "thirdperson_righthand"),
                ItemTransform.class);
            var pose = new PoseStack();
            // Minecraft's held-item layer starts at the arm pivot. GeckoLib recenters the item model.
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate((left ? -1 : 1) / 16f, 0.125f, -0.625f);
            item.apply(left, pose);
            pose.translate(-0.5f, -0.5f, -0.5f);
            pose.translate(0.5f, 0.51f, 0.5f);
            var matrix = pose.last().pose();
            var fingers = matrix.transformDirection(new Vector3f(0, 1, 0));
            var backOfHand = matrix.transformDirection(new Vector3f(0, 0, 1));
            var thumb = matrix.transformDirection(new Vector3f(-1, 0, 0));
            var palm = matrix.transformPosition(new Vector3f(0, 5.5f / 16, 0));
            if (fingers.y < 0.5f || backOfHand.z > -0.7f || (left ? thumb.x >= 0 : thumb.x <= 0)) {
                throw new AssertionError("Third-person gauntlet points away from its arm for left=" + left);
            }
            if (Math.abs(palm.x) > 0.01f || Math.abs(palm.z) > 0.01f || palm.y < 0.5f || palm.y > 0.6f) {
                throw new AssertionError("Third-person gauntlet palm outside wrist: " + palm);
            }
        }
        System.out.println("Third-person gauntlet aligned at the wrist for both arms");
    }

    private static String read(ZipFile jar, String path) throws Exception {
        return new String(jar.getInputStream(jar.getEntry("assets/createplus_infinity/" + path)).readAllBytes(),
            StandardCharsets.UTF_8);
    }

    private static void check(ZipFile jar, com.google.gson.Gson gson) throws Exception {
        for (var name : new String[]{"infinity_gauntlet", "infinity_stone"}) {
            var geometry = read(jar, "geo/item/" + name + ".geo.json");
            var model = new BedrockAnimatedModel(gson.fromJson(geometry, BedrockModelPOJO.class), BedrockVersion.NEW);
            var json = read(jar, "animations/item/" + name + ".animation.json");
            Set<String> clips = new HashSet<>();
            for (var animation : Animations.createAnimationFromBedrock(gson.fromJson(json, BedrockAnimationFile.class))) {
                clips.add(animation.name);
                animation.applyAnimationListeners(model);
                model.cleanAnimationTransform();
                model.cleanCameraAnimationTransform();
                animation.update(false, animation.getMaxEndTimeS() * 250_000_000f);
                for (var bone : animation.getChannels().keySet()) {
                    if (model.getNode(bone) == null) throw new AssertionError(name + " missing bone " + bone);
                }
                if (animation.name.equals("snap") && Math.abs(model.getCameraAnimationObject().rotationQuaternion.w) > 0.99999f) {
                    throw new AssertionError("Snap must move the real TACZ camera");
                }
            }
            var required = name.equals("infinity_gauntlet")
                ? Set.of("idle", "switch_stone", "cast_fist", "snap")
                : Set.of("idle", "cast_space", "cast_power", "cast_time", "cast_reality", "cast_soul", "cast_mind");
            if (!clips.containsAll(required)) throw new AssertionError("Missing clips: " + clips + " expected " + required);
            if (model.getNode("hand_anchor") == null) throw new AssertionError(name + " missing player arm anchor");
            System.out.println(name + " TACZ loaded " + clips.size() + " clips");
        }
    }
}
