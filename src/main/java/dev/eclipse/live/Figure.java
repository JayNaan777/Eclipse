package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.LayerDefinitions;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Quaternionf;

/** Somebody in a Diorama: a mob or a player with the model and the texture of the game, what they wear and hold, and how they move. */
final class Figure {
    enum Body {
        HUMAN(ModelLayers.PLAYER, 1.5f, 1.9f), SLIM(ModelLayers.PLAYER_SLIM, 1.5f, 1.9f), ZOMBIE(ModelLayers.ZOMBIE, 1.5f, 1.95f), SKELETON(ModelLayers.SKELETON, 1.5f, 1.95f), ENDERMAN(ModelLayers.ENDERMAN, 1.5f, 2.9f),
        CREEPER(ModelLayers.CREEPER, 1.5f, 1.6f), GOLEM(ModelLayers.IRON_GOLEM, 1.5f, 2.6f), WARDEN(ModelLayers.WARDEN, 1.5f, 2.9f), DRAGON(ModelLayers.ENDER_DRAGON, 1.5f, 3), MITE(ModelLayers.ENDERMITE, 1.5f, 0.35f),
        SLIME(ModelLayers.SLIME, 1.5f, 0.55f), MAGMA(ModelLayers.MAGMA_CUBE, 1.5f, 0.55f), WITHER(ModelLayers.WITHER, 1.5f, 2.6f), SHULKER(ModelLayers.SHULKER, 1.5f, 1), CART(ModelLayers.TNT_MINECART, 0.4f, 0.8f), CRYSTAL(ModelLayers.END_CRYSTAL, 1.5f, 2), CHICKEN(ModelLayers.CHICKEN, 1.5f, 0.9f), FROG(ModelLayers.FROG, 1.5f, 0.5f),
        WOLF(ModelLayers.WOLF, 1.5f, 0.95f), SPIDER(ModelLayers.SPIDER, 1.5f, 0.85f), COW(ModelLayers.COW, 1.5f, 1.45f), CAT(ModelLayers.CAT, 1.5f, 0.7f), GUARDIAN(ModelLayers.GUARDIAN, 1.5f, 0.9f), BLAZE(ModelLayers.BLAZE, 1.5f, 1.8f), GHAST(ModelLayers.GHAST, 1.5f, 4), PHANTOM(ModelLayers.PHANTOM, 0.2f, 0.5f),
        ILLAGER(ModelLayers.EVOKER, 1.5f, 1.95f), COPPER(ModelLayers.COPPER_GOLEM, 1.5f, 1), CREAKING(ModelLayers.CREAKING, 1.5f, 2.7f);

        final ModelLayerLocation model;
        /** How high the model stands over its feet, in its own blocks. */
        final float over;
        final float tall;

        Body(ModelLayerLocation model, float over, float tall) {
            this.model = model;
            this.over = over;
            this.tall = tall;
        }

        /** With two arms, two legs and a head, so that they hold and wear things. */
        boolean isHumanoid() {
            return ordinal() <= ENDERMAN.ordinal();
        }
    }

    /** The armour is a material such as "diamond", the weapon an item such as "item/iron_sword". Both can be empty. */
    record Look(Body body, String skin, int tint, float size, String armour, int dye, String weapon) {
        static Look mob(Body body, String skin, int tint, float size) {
            return new Look(body, skin, tint, size, "", -1, "");
        }

        Look wears(String armour, int dye, String weapon) {
            return new Look(body, skin, tint, size, armour, dye, weapon);
        }

        float tall() {
            return body.tall * size;
        }
    }

    /** Your own skin, once it is known. */
    static final String YOU = "you";
    static Diorama.Skin you;
    static boolean slim;

    private static final Map<ModelLayerLocation, ModelPart> MODELS = new HashMap<>();
    private static final List<String> LEGS = List.of("right_leg", "left_leg", "right_front_leg", "left_front_leg", "right_hind_leg", "left_hind_leg", "right_middle_front_leg", "left_middle_front_leg", "right_middle_hind_leg", "left_middle_hind_leg");
    private static final String[] LIMBS = {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"};

    // How they stand right now. All shares go from 0 to 1.
    float x;
    float y;
    float z;
    /** 0 looks along -Z, like the camera. */
    float yaw;
    /** Goes on while they walk. */
    float steps;
    float walks;
    float attack;
    Fighter.Move move = Fighter.Move.SLAM;
    /** Without legs they lie on the ground and pull themselves along. */
    boolean crawls;
    float hurt;
    float dead;
    float guards;
    /** Where the light shines through. */
    float glow;
    /** Parts of the model that are gone. */
    Set<String> lost = Set.of();
    /** A part to show in red, or null. */
    String marked;

    static ModelPart model(ModelLayerLocation layer) {
        return MODELS.computeIfAbsent(layer, key -> {
            Minecraft mc = Minecraft.getInstance();
            return mc != null ? mc.getEntityModels().bakeLayer(key) : LayerDefinitions.createRoots().get(key).bakeRoot();
        });
    }

    /** What you look like, or somebody else for as long as nobody knows. */
    static Diorama.Skin yours() {
        return skin(YOU);
    }

    private static Diorama.Skin skin(String name) {
        return !name.equals(YOU) ? Diorama.skin(name) : you != null ? you : Diorama.skin("entity/player/wide/steve");
    }

    void draw(Diorama picture, Look look, float time) {
        Body body = look.body == Body.HUMAN && look.skin.equals(YOU) && slim ? Body.SLIM : look.body;
        ModelPart root = model(body.model);
        root.getAllParts().forEach(part -> {
            part.resetPose();
            part.visible = true;
        });
        pose(body, root, time);
        PoseStack at = new PoseStack();
        at.translate(x, y, z);
        at.mulPose(new Quaternionf().rotateY(-yaw));
        if (dead > 0) at.mulPose(new Quaternionf().rotateX(1.5f * Stage.smooth(dead, 0, 0.6f)));
        if (crawls && dead == 0) {
            at.translate(0, 0.2f * look.size, 1.15f * look.size);
            at.mulPose(new Quaternionf().rotateX(-1.42f).rotateZ(0.12f * (float) Math.sin(steps) * walks));
        }
        // With the whole body into it.
        if (move == Fighter.Move.SLASH && attack > 0 && body != Body.DRAGON) at.mulPose(new Quaternionf().rotateY(0.7f * (float) Math.sin(Math.PI * 2 * Stage.smooth(attack, 0.1f, 1))));
        // Whoever strikes leaps a little.
        float leap = (float) Math.sin(Math.PI * attack);
        if (body != Body.DRAGON) at.translate(0, 0, -0.25f * leap);
        at.scale(look.size, look.size, look.size);
        at.scale(-1, -1, 1);
        at.translate(0, -body.over, 0);
        if (body == Body.SLIME || body == Body.MAGMA) {
            float squash = 0.12f * (float) Math.sin(time * 5 + x) + 0.3f * leap;
            at.translate(0, body.over, 0);
            at.scale(1 - squash / 2, 1 + squash, 1 - squash / 2);
            at.translate(0, -body.over, 0);
        }
        int tint = Stage.blend(look.tint, 0xFFFF5040, 0.75f * hurt);
        float shines = Math.max(glow, 0.35f * hurt);
        picture.look(skin(look.skin), tint, shines, false).model(at, root);
        if (marked != null) mark(picture, at, body, root, look, time);
        shine(picture, at, body, root, look);
        if (!body.isHumanoid()) return;
        if (!look.armour.isEmpty()) armour(picture, at, root, look, shines);
        if (!look.weapon.isEmpty() && root.getChild("right_arm").visible) weapon(picture, at, root, body, look.weapon);
    }

    private void pose(Body body, ModelPart root, float time) {
        float swing = (float) Math.sin(steps) * walks;
        float breath = (float) Math.sin(time * 2 + x * 3 + z);
        // Up over the head and then down in front.
        float raised = attack <= 0 ? 0 : attack < 0.4f ? Stage.smooth(attack, 0, 0.4f) * 2.6f : 2.6f - 2.2f * Stage.smooth(attack, 0.4f, 0.6f);
        if (attack > 0.8f) raised *= 1 - Stage.smooth(attack, 0.8f, 1);
        switch (body) {
            case HUMAN, SLIM, ZOMBIE, SKELETON, ENDERMAN, GOLEM, ILLAGER, COPPER, CREAKING -> {
                ModelPart chest = chest(body, root);
                ModelPart feet = feet(body, root);
                ModelPart right = chest.getChild("right_arm");
                ModelPart left = chest.getChild("left_arm");
                // The ones crossed in front of them.
                if (body == Body.ILLAGER) root.getChild("arms").visible = false;
                float legs = body == Body.GOLEM ? 0.6f : body == Body.ENDERMAN ? 0.5f : 0.9f;
                feet.getChild("right_leg").xRot = swing * legs;
                feet.getChild("left_leg").xRot = -swing * legs;
                float hang = body == Body.ZOMBIE ? -1.35f : 0;
                right.xRot = hang - swing * 0.7f * (body == Body.ZOMBIE ? 0.2f : 1) - raised;
                left.xRot = hang + swing * 0.7f * (body == Body.ZOMBIE ? 0.2f : 1) - (body == Body.ZOMBIE || body == Body.GOLEM ? raised : 0);
                right.zRot = 0.04f + 0.03f * breath;
                left.zRot = -0.04f - 0.03f * breath;
                if (guards > 0) {
                    right.xRot = Stage.mix(right.xRot, -1.1f, guards);
                    right.yRot = Stage.mix(right.yRot, -0.7f, guards);
                    left.xRot = Stage.mix(left.xRot, -1.1f, guards);
                    left.yRot = Stage.mix(left.yRot, 0.7f, guards);
                }
                chest.getChild("head").xRot = 0.05f * breath - 0.3f * hurt;
                if (attack > 0) strikes(right, left);
                if (crawls && dead == 0) {
                    root.getChild("head").xRot = -1.15f;
                    // One hand after the other reaches ahead and pulls.
                    float pull = (float) Math.sin(steps) * Math.max(0.15f, walks);
                    if (attack <= 0) right.xRot = -2.7f + 0.9f * pull;
                    left.xRot = -2.7f - 0.9f * pull;
                }
            }
            case WARDEN -> {
                ModelPart bone = root.getChild("bone");
                ModelPart chest = bone.getChild("body");
                bone.getChild("right_leg").xRot = swing * 0.6f;
                bone.getChild("left_leg").xRot = -swing * 0.6f;
                chest.getChild("right_arm").xRot = -swing * 0.4f - raised;
                chest.getChild("left_arm").xRot = swing * 0.4f - raised;
                chest.xRot = 0.04f * breath + 0.2f * raised / 2.6f;
                chest.getChild("head").xRot = 0.06f * breath;
                chest.getChild("head").getChild("right_tendril").xRot = 0.3f * breath;
                chest.getChild("head").getChild("left_tendril").xRot = -0.3f * breath;
            }
            case CREEPER -> {
                root.getChild("right_front_leg").xRot = root.getChild("left_hind_leg").xRot = swing;
                root.getChild("left_front_leg").xRot = root.getChild("right_hind_leg").xRot = -swing;
            }
            case WOLF, COW, CAT -> {
                root.getChild("right_front_leg").xRot = root.getChild("left_hind_leg").xRot = swing;
                root.getChild("left_front_leg").xRot = root.getChild("right_hind_leg").xRot = -swing;
                root.getChild("head").xRot = 0.05f * breath - 0.25f * raised + 0.3f * hurt;
                if (body == Body.WOLF) root.getChild("tail").yRot = 0.3f * (float) Math.sin(time * 5);
            }
            case SPIDER -> {
                for (int i = 2; i < LEGS.size(); i++) {
                    ModelPart leg = root.getChild(LEGS.get(i));
                    float step = (float) Math.sin(steps * 1.5f + i * 1.7f);
                    leg.yRot += 0.35f * step * walks + 0.04f * breath;
                    // The front ones go up before it strikes.
                    if (i < 4) leg.zRot += (i == 2 ? 1 : -1) * 0.35f * raised;
                }
                root.getChild("head").xRot = 0.05f * breath;
            }
            case GUARDIAN -> {
                float swims = 0.25f * (float) Math.sin(time * 3);
                ModelPart tail = root.getChild("head").getChild("tail0");
                tail.yRot = swims;
                tail.getChild("tail1").yRot = 1.6f * swims;
                tail.getChild("tail1").getChild("tail2").yRot = 2 * swims;
            }
            case BLAZE -> {
                // Three rings of four rods, as in the game.
                for (int i = 0; i < 12; i++) {
                    float turn = time * new float[] {-6.3f, 1.9f, -3.1f}[i / 4] + i % 4 * (float) Math.PI / 2;
                    ModelPart rod = root.getChild("part" + i);
                    float out = 9 - 2 * (i / 4);
                    rod.setPos(out * (float) Math.cos(turn), new float[] {-2, 2, 11}[i / 4] + (float) Math.cos(time * 5 + i * 2), out * (float) Math.sin(turn));
                }
            }
            case GHAST -> {
                for (int i = 0; i < 9; i++) root.getChild("tentacle" + i).xRot = 0.2f * (float) Math.sin(time * 2 + i) + 0.4f + 0.3f * (float) Math.sin(Math.PI * attack);
            }
            case PHANTOM -> {
                float flap = 0.3f * (float) Math.sin(time * 4 + x);
                ModelPart back = root.getChild("body");
                for (String side : new String[] {"left", "right"}) {
                    ModelPart wing = back.getChild(side + "_wing_base");
                    wing.zRot = wing.getChild(side + "_wing_tip").zRot = side.equals("left") ? flap : -flap;
                }
            }
            case MITE -> {
                for (int i = 0; i < 4; i++) root.getChild("segment" + i).x += 0.8f * (float) Math.sin(time * 9 + i);
            }
            case WITHER -> {
                root.getChild("ribcage").xRot = 0.2f + 0.05f * breath;
                root.getChild("tail").xRot = 0.8f + 0.1f * breath;
                root.getChild("right_head").yRot = 0.3f * breath;
                root.getChild("left_head").yRot = -0.3f * breath;
            }
            case MAGMA -> {
                for (int i = 0; i < 8; i++) root.getChild("cube" + i).y -= (4 - i) * 0.4f * Math.max(0, breath);
            }
            case SHULKER -> {
                root.getChild("lid").y -= 3 + 3 * breath + 5 * (float) Math.sin(Math.PI * attack);
                root.getChild("lid").yRot = time * 0.4f;
            }
            case CRYSTAL -> {
                ModelPart outer = root.getChild("outer_glass");
                outer.y -= 2 * breath;
                spin(outer, time);
                spin(outer.getChild("inner_glass"), time);
                spin(outer.getChild("inner_glass").getChild("cube"), time);
                root.getChild("base").visible = false;
            }
            case DRAGON -> dragon(root, time);
            default -> {}
        }
        for (String part : lost) for (ModelPart one : find(body, root, part)) one.visible = false;
    }

    private void strikes(ModelPart right, ModelPart left) {
        float out = Stage.smooth(attack, 0, 0.3f) * (1 - Stage.smooth(attack, 0.75f, 1));
        float go = Stage.smooth(attack, 0.38f, 0.56f);
        switch (move) {
            case SLASH, BLINK -> {
                right.xRot = Stage.mix(0, -1.5f, out);
                right.yRot = out * (0.9f - 1.9f * go);
            }
            case STAB -> right.xRot = Stage.mix(0, 0.8f - 2.35f * go, out);
            case SHOT -> {
                right.xRot = left.xRot = Stage.mix(0, -1.5f, out);
                left.yRot = 0.5f * out;
            }
            case CAST, BREATH -> {
                right.xRot = left.xRot = Stage.mix(0, -2.6f, out);
                right.zRot = 0.4f * out;
                left.zRot = -0.4f * out;
            }
            case DRINK -> {
                right.xRot = Stage.mix(0, -2, out);
                right.yRot = -0.5f * out;
            }
            default -> left.xRot = right.xRot;
        }
    }

    private static void spin(ModelPart part, float time) {
        part.rotateBy(new Quaternionf().setAngleAxis((float) Math.PI / 3, 0.7071f, 0, 0.7071f).rotateY(time * 1.2f));
    }

    /** The game's model comes in pieces that the game itself puts in a row, so that is done here. */
    private void dragon(ModelPart root, float time) {
        float flap = (float) Math.sin(time * 4);
        ModelPart body = root.getChild("body");
        for (String side : new String[] {"left", "right"}) {
            float way = side.equals("left") ? 1 : -1;
            ModelPart wing = body.getChild(side + "_wing");
            wing.xRot = 0.125f - flap * 0.2f;
            wing.yRot = -way * 0.25f;
            wing.zRot = -way * (flap * 0.6f + 0.25f);
            wing.getChild(side + "_wing_tip").zRot = way * (flap + 0.6f) * 0.6f;
        }
        for (int i = 0; i < 5; i++) {
            ModelPart neck = root.getChild("neck" + i);
            neck.setPos(0, 14 - 1.6f * i, -10 - 9.2f * i);
            neck.xRot = 0.12f;
            neck.yRot = 0.06f * (float) Math.sin(time * 1.5f + i);
        }
        ModelPart head = root.getChild("head");
        head.setPos(0, 6, -56 - 6 * (float) Math.sin(Math.PI * attack));
        head.xRot = 0.15f;
        head.getChild("jaw").xRot = 0.15f + 0.1f * flap + 0.7f * (float) Math.sin(Math.PI * attack);
        for (int i = 0; i < 12; i++) {
            ModelPart tail = root.getChild("tail" + i);
            tail.setPos(2.2f * i * (float) Math.sin(time * 1.4f + i * 0.35f) * 0.6f, 12 + 0.6f * i, 60 + 9 * i);
            tail.yRot = (float) Math.PI + 0.1f * (float) Math.sin(time * 1.4f + i * 0.35f);
        }
    }

    /** Where the head and the arms are. */
    private static ModelPart chest(Body body, ModelPart root) {
        return switch (body) {
            case WARDEN -> root.getChild("bone").getChild("body");
            case DRAGON, COPPER -> root.getChild("body");
            case CREAKING -> root.getChild("root").getChild("upper_body");
            default -> root;
        };
    }

    private static ModelPart feet(Body body, ModelPart root) {
        return body == Body.WARDEN ? root.getChild("bone") : body == Body.CREAKING ? root.getChild("root") : root;
    }

    /** The parts of the model behind one of "head", "body", "right_arm", "left_arm", "legs", "wings" and "tail". */
    private static ModelPart[] find(Body body, ModelPart root, String part) {
        ModelPart chest = chest(body, root);
        if (body == Body.WITHER) return new ModelPart[] {root.getChild(switch (part) {
            case "head" -> "center_head";
            case "right_arm" -> "right_head";
            case "left_arm" -> "left_head";
            default -> "ribcage";
        })};
        return switch (part) {
            case "legs" -> LEGS.stream().filter(feet(body, root)::hasChild).map(feet(body, root)::getChild).toArray(ModelPart[]::new);
            case "wings" -> new ModelPart[] {chest.getChild("right_wing"), chest.getChild("left_wing")};
            case "tail" -> root.getAllParts().stream().filter(one -> root.hasChild("tail0") && java.util.stream.IntStream.range(0, 12).anyMatch(i -> root.getChild("tail" + i) == one)).toArray(ModelPart[]::new);
            case "body" -> new ModelPart[] {body == Body.WARDEN || body == Body.DRAGON || body == Body.COPPER ? chest : chest.hasChild("body") ? chest.getChild("body") : root.hasChild("body1") ? root.getChild("body1") : root};
            case "head" -> new ModelPart[] {body == Body.DRAGON ? root.getChild("head") : chest.getChild("head")};
            default -> new ModelPart[] {chest.hasChild(part) ? chest.getChild(part) : root.getChild(part)};
        };
    }

    /** The marked part once more, a little bigger and red. */
    private void mark(Diorama picture, PoseStack at, Body body, ModelPart root, Look look, float time) {
        Map<ModelPart, Boolean> seen = new HashMap<>();
        root.getAllParts().forEach(part -> seen.put(part, part.skipDraw));
        root.getAllParts().forEach(part -> part.skipDraw = true);
        for (ModelPart part : find(body, root, marked)) part.getAllParts().forEach(one -> one.skipDraw = (body == Body.WARDEN || body == Body.COPPER) && marked.equals("body") && one != part);
        // Red glass, because the darkest mobs would hide any other colour.
        picture.look(Diorama.plain(-1), Stage.blend(0x70FF2020, 0xB0FF6060, 0.5f + 0.5f * (float) Math.sin(time * 8)), 1, true);
        at.pushPose();
        // Not at the same depth as the part below it.
        at.translate(0, 0, -0.002f);
        at.scale(1.004f, 1.004f, 1.004f);
        picture.model(at, root);
        at.popPose();
        seen.forEach((part, skipped) -> part.skipDraw = skipped);
    }

    private static final Map<Body, String> EYES = new EnumMap<>(Map.of(Body.ENDERMAN, "entity/enderman/enderman_eyes", Body.DRAGON, "entity/enderdragon/dragon_eyes", Body.WARDEN, "entity/warden/warden_bioluminescent_layer",
        Body.SPIDER, "entity/spider/spider_eyes", Body.PHANTOM, "entity/phantom/phantom_eyes", Body.CREAKING, "entity/creaking/creaking_eyes"));

    /** Eyes and spots that need no light. */
    private void shine(Diorama picture, PoseStack at, Body body, ModelPart root, Look look) {
        String eyes = EYES.get(body);
        if (eyes == null || dead > 0.5f) return;
        at.pushPose();
        at.scale(1.002f, 1.002f, 1.002f);
        at.translate(0, 0, -0.003f);
        picture.look(Diorama.skin(eyes), -1, 1, false).model(at, root);
        at.popPose();
    }

    private void armour(Diorama picture, PoseStack at, ModelPart root, Look look, float shines) {
        for (var piece : new ModelLayerLocation[] {ModelLayers.PLAYER_ARMOR.head(), ModelLayers.PLAYER_ARMOR.chest(), ModelLayers.PLAYER_ARMOR.legs(), ModelLayers.PLAYER_ARMOR.feet()}) {
            ModelPart model = model(piece);
            for (String limb : LIMBS) {
                ModelPart part = model.getChild(limb);
                ModelPart wears = root.getChild(limb);
                part.resetPose();
                part.setRotation(wears.xRot, wears.yRot, wears.zRot);
                part.visible = wears.visible;
            }
            boolean legs = piece == ModelLayers.PLAYER_ARMOR.legs();
            picture.look(Diorama.skin("entity/equipment/humanoid" + (legs ? "_leggings/" : "/") + look.armour), Stage.blend(look.dye, 0xFFFF5040, 0.6f * hurt), shines, false).model(at, model);
        }
    }

    private void weapon(Diorama picture, PoseStack at, ModelPart root, Body body, String weapon) {
        at.pushPose();
        root.getChild("right_arm").translateAndRotate(at);
        at.translate(-0.06f, body == Body.ENDERMAN ? 1.7f : 0.62f, 0);
        hold(picture, at, weapon);
        at.popPose();
    }

    /** From the fist, which is at 0, forward and a little up. */
    static void hold(Diorama picture, PoseStack at, String weapon) {
        boolean bow = weapon.endsWith("bow");
        // Swords are drawn from the lower left to the upper right.
        at.mulPose(new Quaternionf().rotateY((float) -Math.PI / 2).rotateZ((float) Math.PI * (bow ? 1.25f : 0.92f)));
        at.scale(0.95f, 0.95f, 0.95f);
        at.translate(bow ? -0.5f : -0.2f, bow ? -0.5f : -0.2f, 0);
        picture.look(null, -1, 0.15f, false).item(at.last(), Diorama.skin(weapon));
    }
}
