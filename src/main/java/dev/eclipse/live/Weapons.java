package dev.eclipse.live;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Your weapons look, sound and shoot like others. Only you see it: no click is made or changed, and nothing is sent. */
final class Weapons {
    static final String KEY = "weapons";
    /** Where each weapon was moved to before every item got its own place, with its name behind it. */
    static final String AT = KEY + ".at.";
    static final List<String> MOVED = List.of(".x", ".y", ".z", ".tilt", ".turn", ".roll", ".size");
    static final List<String> BUTTONS = List.of("Both", "Right click", "Left click", "Never");
    static final List<String> COLOURS = Stream.concat(Stream.of("Weapon"), Shade.NAMES.stream()).toList();
    static final Range VOLUME = new Range(0, 200, 5);
    /** How fast they move, all of them and each one on top of that. */
    static final String SPEED = "weapon_speed";
    static final Range KICK = new Range(0, 300, 10);
    static final Range TRACER = new Range(0, 500, 10);
    /** The choice that keeps one item out. */
    static final String NONE = "None";

    private static final Identifier MODEL = Identifier.fromNamespaceAndPath("eclipse", "weapon");
    private static final Field MODELS = field();
    private static final long FLASH = 70;
    private static final long KICKS = 150;
    private static final double REACH = 80;

    /** Which one an item gets while it has none of its own, always the same for the same name. */
    private static final Weapon[] SWORDS = {Weapon.KATANA, Weapon.LONGSWORD, Weapon.GREATSWORD, Weapon.SCIMITAR, Weapon.ENERGY_SWORD, Weapon.RAPIER, Weapon.MACHETE, Weapon.KARAMBIT, Weapon.SCISSOR, Weapon.BUTTERFLY, Weapon.CHAINSAW, Weapon.WAR_HAMMER};
    private static final Weapon[] BOWS = {Weapon.ASSAULT_RIFLE, Weapon.SMG, Weapon.SNIPER, Weapon.SHOTGUN, Weapon.PISTOL, Weapon.MACHINE_PISTOL, Weapon.RAY_BLASTER, Weapon.RAILGUN, Weapon.BULLPUP, Weapon.REVOLVER, Weapon.MINIGUN, Weapon.PLASMA_RIFLE};
    private static final Weapon[] AXES = {Weapon.BATTLE_AXE, Weapon.DOUBLE_AXE, Weapon.HALBERD};
    private static final Weapon[] WANDS = {Weapon.STAFF, Weapon.CRYSTAL_STAFF, Weapon.WAND, Weapon.THUNDER_CANNON};

    /** A weapon in its paint. */
    record Arm(Weapon weapon, Finish finish) {
        /** As it is saved, without the word before it. */
        String text() {
            return weapon.label + "/" + finish.label;
        }

        int glow() {
            return finish.glow == 0 ? weapon.glow : finish.glow;
        }
    }

    /** The turn of the flash at its end, or -1 without one. Only what your own hand holds has one, and tells where its end is. */
    private record Drawn(Arm arm, boolean mine, Chain chain, int flash, int kills, ItemStackRenderState charm, String place) {}

    private record Tracer(Vec3 eye, Vec3 to, long at, int colour, boolean thick) {}

    private static final Shape SPARK = new Shape();

    static {
        SPARK.sword(Shape.Part.GLOW, 0.5, 0, -0.8, 0, 0.8, 2, -0.5, 2, 0.5, 6, -0.05, 6, 0.05);
        for (int i = 0; i < 5; i++) SPARK.sword(Shape.Part.GLOW, 0.4, 0.6, -0.5, 0.6, 0.5, (i % 2 == 0 ? 1.4 : 2.6) * Math.cos(i * 1.257), (i % 2 == 0 ? 3.4 : 2.4) * Math.sin(i * 1.257), (i % 2 == 0 ? 1.4 : 2.6) * Math.cos(i * 1.257) + 0.1, (i % 2 == 0 ? 3.4 : 2.4) * Math.sin(i * 1.257) + 0.1);
    }

    private static long fired = -1000;
    private static int shots;
    /** In ms, until the next one. */
    private static int busy;
    private long acted = -10_000;
    private int actedWith;
    private static float kick;
    /** How fast the weapon of the last shot moves. */
    private static float firedAt = 1;
    /** The end of what your hand holds as last drawn, seen from the camera. Null when your hand is not on the screen. */
    private static Vector3f muzzle;
    /** Where the hands are drawn from, before anything moved them. */
    private static final Matrix4f BEFORE = new Matrix4f();

    private final Looks looks;
    private final List<Tracer> tracers = new ArrayList<>();
    /** In ticks, for the two shots of a Thundergun and what it takes to load it. */
    private static final int LOADS = 50;
    private static final int BLAST = 480;
    private static final double BLAST_REACH = 16;
    private final List<Tracer> blasts = new ArrayList<>();
    private boolean loads;
    private String settings = "";
    private int wait;

    Weapons(Looks looks) {
        this.looks = looks;
    }

    private static Field field() {
        try {
            Field field = ModelManager.class.getDeclaredField("bakedItemStackModels");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    static boolean punchy() {
        return FabricLoader.getInstance().isModLoaded("punchy");
    }

    static boolean on() {
        return Eclipse.CONFIG.on(KEY, false);
    }

    /** "Katana/Gold", or null when there is no such thing. */
    static Arm read(String text) {
        String[] parts = text.split("/", -1);
        Weapon weapon = Weapon.named(parts[0].strip());
        Finish finish = parts.length == 1 ? Finish.NORMAL : Finish.named(parts[1].strip());
        return weapon == null || finish == null || parts.length > 2 ? null : new Arm(weapon, finish);
    }

    /** What a weapon without a choice looks like: as its name says, such as a scythe, or else one that fits its kind. Null for tools and armour. */
    static Arm standard(String name, Runes.Kind kind) {
        if (kind == null) return null;
        Weapon[] some = switch (kind) {
            case SWORD -> SWORDS;
            case BOW -> BOWS;
            case AXE -> AXES;
            case WAND -> WANDS;
            default -> null;
        };
        if (some == null) return null;
        // A bow shoots, even one that is called after something else.
        Weapon said = Arrays.stream(Weapon.values()).filter(weapon -> weapon.isGun() == (kind == Runes.Kind.BOW) && Text.hasWords(name, weapon.label)).max(Comparator.comparingInt(weapon -> weapon.label.length())).orElse(null);
        // Without the reforge before it and the stars behind it.
        List<String> words = Arrays.stream(name.split("[^A-Za-z']+")).filter(word -> !word.isEmpty()).toList();
        return new Arm(said != null ? said : some[Math.floorMod(words.subList(Math.max(0, words.size() - 2), words.size()).hashCode(), some.length)], Finish.NORMAL);
    }

    /** The item with the picture of a weapon. */
    static ItemStack dress(ItemStack stack, Arm arm) {
        ItemStack look = stack.copy();
        Identifier own = stack.get(DataComponents.ITEM_MODEL);
        look.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(arm.weapon.name(), arm.finish.name(), own == null ? "" : own.toString()), List.of()));
        look.set(DataComponents.ITEM_MODEL, MODEL);
        return look;
    }

    /** The dressed item with something on its chain, or with nothing for an empty text. */
    static ItemStack hang(ItemStack look, String charm) {
        ItemStack with = look.copy();
        List<String> texts = new ArrayList<>(look.get(DataComponents.CUSTOM_MODEL_DATA).strings().subList(0, 3));
        texts.add(charm);
        with.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), texts, List.of()));
        return with;
    }

    /** The weapon alone, for a list. */
    static ItemStack picture(Arm arm) {
        ItemStack stack = new ItemStack(Items.STICK);
        stack.remove(DataComponents.ITEM_MODEL);
        return dress(stack, arm);
    }

    static boolean isDressed(ItemStack stack) {
        return MODEL.equals(stack.get(DataComponents.ITEM_MODEL));
    }

    /** What an item was dressed as, or null. */
    static Arm arm(ItemStack look) {
        if (!isDressed(look)) return null;
        CustomModelData data = look.get(DataComponents.CUSTOM_MODEL_DATA);
        return new Arm(Weapon.valueOf(data.getString(0)), Finish.valueOf(data.getString(1)));
    }

    /** The game makes all its models anew with each change of the resource packs, and a live update brings a new one of these. */
    @SuppressWarnings("unchecked")
    static void register(Minecraft mc) {
        ModelManager manager = mc.getModelManager();
        if (manager.getItemModel(MODEL) instanceof Model) return;
        try {
            Map<Identifier, ItemModel> all = new HashMap<>((Map<Identifier, ItemModel>) MODELS.get(manager));
            all.put(MODEL, new Model());
            MODELS.set(manager, all);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    void tick(Minecraft mc) {
        // While the game starts there are no models yet.
        if (mc.level != null) register(mc);
        String now = on() + Eclipse.CONFIG.get(KEY + ".all", "On");
        if (now.equals(settings)) return;
        settings = now;
        looks.changed();
    }

    /** Before the game uses up the clicks, which are only looked at. */
    void beforeKeys(Minecraft mc) {
        if (wait > 0) wait--;
        if (loads && wait == LOADS * 2 / 3) tell(mc, SoundEvents.IRON_TRAPDOOR_OPEN, 0.7f, 0.8f);
        if (loads && wait == LOADS / 3) {
            tell(mc, SoundEvents.IRON_TRAPDOOR_CLOSE, 0.8f, 0.6f);
            tell(mc, SoundEvents.BEACON_ACTIVATE, 0.5f, 1.8f);
            loads = false;
        }
        long now = System.nanoTime() / 1_000_000;
        blasts.removeIf(blast -> now - blast.at > BLAST);
        tracers.removeIf(tracer -> now - tracer.at > TRACER.most());
        if (!on() || mc.player == null || mc.screen != null) return;
        String buttons = Eclipse.CONFIG.get(KEY + ".buttons", "Both");
        boolean right = buttons.equals("Both") || buttons.equals("Right click");
        boolean left = buttons.equals("Both") || buttons.equals("Left click");
        boolean held = right && mc.options.keyUse.isDown() || left && mc.options.keyAttack.isDown();
        boolean clicked = right && clicked(mc.options.keyUse) || left && clicked(mc.options.keyAttack);
        if (wait > 0 || !held && !clicked) return;
        Arm arm = arm(looks.look(mc.player.getMainHandItem()));
        if (arm == null || !clicked && !arm.weapon.auto) return;
        fire(mc, arm, now);
    }

    void act(Minecraft mc) {
        acted = System.nanoTime() / 1_000_000;
        actedWith = mc.player.getInventory().getSelectedSlot();
    }

    /** The game lowers your hand until the next full blow, and nobody would see this one. */
    boolean acts(Minecraft mc) {
        return on() && mc.player != null && System.nanoTime() / 1_000_000 - acted < 1500 && mc.player.getInventory().getSelectedSlot() == actedWith;
    }

    private static boolean clicked(KeyMapping key) {
        return (int) ServerText.read(KeyMapping.class, "clickCount", key) > 0;
    }

    private void fire(Minecraft mc, Arm arm, long now) {
        wait = arm.weapon.delay;
        act(mc);
        float pitch = 0.95f + 0.1f * mc.player.getRandom().nextFloat();
        arm.weapon.shot.play((sound, volume, tone) -> tell(mc, sound, volume, tone * pitch));
        // What you swing is moved by the game.
        if (!arm.weapon.shot.shoots) return;
        fired = now;
        shots++;
        kick = arm.weapon.recoil;
        firedAt = speed(arm.weapon);
        loads = arm.weapon == Weapon.THUNDERGUN && shots % 2 == 0;
        if (loads) wait = LOADS;
        busy = wait * 50;
        HitResult aimed = mc.hitResult instanceof EntityHitResult ? mc.hitResult : mc.player.pick(REACH, 1, false);
        String wanted = Eclipse.CONFIG.get(KEY + ".colour", "Weapon");
        if (arm.weapon.shot == Weapon.Shot.AIR) {
            blast(mc, now, wanted.equals("Weapon") ? 0xE6F6FF : Shade.named(wanted).from);
            return;
        }
        tracers.add(new Tracer(mc.player.getEyePosition(), aimed.getLocation(), now, wanted.equals("Weapon") ? arm.glow() : Shade.named(wanted).from, arm.weapon.shot == Weapon.Shot.LASER || arm.weapon.shot == Weapon.Shot.THUNDER));
    }

    private static void tell(Minecraft mc, SoundEvent sound, float volume, float pitch) {
        float loud = Settings.number(KEY + ".volume", 60) / 100;
        if (loud > 0) mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume * loud));
    }

    /** No bullet, only air that pushes everything away. */
    private void blast(Minecraft mc, long now, int colour) {
        if (Settings.number(KEY + ".tracer", 90) == 0) return;
        Vec3 eye = mc.player.getEyePosition();
        Vec3 way = mc.player.getViewVector(1);
        blasts.add(new Tracer(eye, eye.add(way), now, colour, true));
        var random = mc.player.getRandom();
        for (int i = 0; i < 24; i++) {
            Vec3 at = eye.add(way.scale(1.5 + random.nextDouble() * 2)).add(random.nextGaussian() * 0.3, random.nextGaussian() * 0.3 - 0.2, random.nextGaussian() * 0.3);
            Vec3 speed = way.scale(0.5 + random.nextDouble() * 0.9).add(random.nextGaussian() * 0.12, random.nextGaussian() * 0.12, random.nextGaussian() * 0.12);
            mc.level.addParticle(ParticleTypes.POOF, at.x, at.y, at.z, speed.x, speed.y, speed.z);
        }
        Vec3 gust = eye.add(way.scale(4));
        mc.level.addParticle(ParticleTypes.GUST, gust.x, gust.y, gust.z, 0, 0, 0);
    }

    /** Rings of pressed air, one behind the other, wider the farther they are. */
    private void waves(long now) {
        for (Tracer blast : blasts) {
            Vec3 way = blast.to.subtract(blast.eye);
            Vec3 side = ScytheBeam.side(way);
            Vec3 up = side.cross(way);
            for (int ring = 0; ring < 5; ring++) {
                double share = (now - blast.at) / (double) BLAST - ring * 0.07;
                int alpha = (int) (105 * (1 - share) * (1 - ring * 0.15));
                if (share <= 0 || share >= 1 || alpha < 6) continue;
                double far = 1.4 + Math.sqrt(share) * BLAST_REACH;
                double wide = 0.25 + far * 0.24;
                Vec3 middle = blast.eye.add(way.scale(far)).add(0, -0.25 * (1 - share), 0);
                GizmoStyle style = GizmoStyle.fill(alpha << 24 | blast.colour & 0xFFFFFF);
                for (int i = 0; i < 24; i++) {
                    Vec3 one = side.scale(Math.cos(i * Math.PI / 12)).add(up.scale(Math.sin(i * Math.PI / 12)));
                    Vec3 two = side.scale(Math.cos((i + 1) * Math.PI / 12)).add(up.scale(Math.sin((i + 1) * Math.PI / 12)));
                    // Seen from the front and from behind.
                    Vec3 a = middle.add(one.scale(wide));
                    Vec3 b = middle.add(two.scale(wide));
                    Vec3 back = way.scale(-0.35);
                    Vec3 d = middle.add(one.scale(wide * 0.8)).add(back);
                    Vec3 e = middle.add(two.scale(wide * 0.8)).add(back);
                    Gizmos.rect(a, b, e, d, style);
                    Gizmos.rect(d, e, b, a, style);
                }
            }
        }
    }

    /** From 1 at the shot down to 0. */
    static float left(long since, long all) {
        float rest = since < 0 || since >= all ? 0 : 1 - since / (float) all;
        return rest * rest;
    }

    /** Around both hands, so it goes with the viewmodel, the animations and other mods that draw the hands. */
    static void hands(PoseStack pose) {
        BEFORE.set(pose.last().pose());
        muzzle = null;
        float back = kick * left((long) ((System.nanoTime() / 1_000_000 - fired) * firedAt), KICKS) * Settings.number(KEY + ".recoil", 100) / 100;
        if (back == 0) return;
        pose.translate(0, 0.01f * back, 0.07f * back);
        pose.mulPose(new Quaternionf().rotateX(0.05f * back));
    }

    /** The game turns a bow to its side while you draw it, which would point a gun at the wall. */
    void hand(Minecraft mc, PoseStack pose, boolean left) {
        if (of(mc.player.getMainHandItem()) == null || !mc.player.isUsingItem() || left != (mc.player.getMainArm() == HumanoidArm.LEFT) || punchy()) return;
        // Where the game holds an item at rest.
        Matrix4f rest = new Matrix4f(steady).translate(left ? -0.56f : 0.56f, -0.52f, -0.72f);
        pose.mulPose(new Matrix4f(pose.last().pose()).invert().mul(rest));
    }

    /** What an item is a picture of, or null. */
    Arm of(ItemStack stack) {
        return on() ? arm(looks.look(stack)) : null;
    }

    /** A weapon moves in its own way, whatever the animations of other items are. */
    SwingAnimationType swing(boolean left, float progress) {
        // Every new swing is another blow.
        if (progress < swung) blow++;
        swung = progress;
        return SwingAnimationType.NONE;
    }

    /** How far your swing is, and how many there were. */
    private float swung;
    private int blow;

    int ticks(Arm arm, int normal) {
        return arm.weapon.isGun() ? normal : Swings.ticks(Math.round(normal * Motion.slower(arm.weapon)), 100 * speed(arm.weapon));
    }

    /** 1 is as it was made. Null is for an item that is no weapon. */
    static float speed(Weapon weapon) {
        return weapon == null || !Eclipse.CONFIG.on(SPEED, true) ? 1 : Settings.number(SPEED + ".all", 100) * Settings.number(speedKey(weapon), 100) / 10_000;
    }

    static String speedKey(Weapon weapon) {
        return SPEED + "." + weapon.name().toLowerCase(Locale.ROOT);
    }

    /** The blow itself, after the game has put the hand to its place. */
    void strike(Minecraft mc, PoseStack pose, boolean left) {
        if (left == (mc.player.getMainArm() == HumanoidArm.LEFT) && of(mc.player.getMainHandItem()) instanceof Arm gun && gun.weapon.isGun()) {
            shoot(gun.weapon, pose, left);
            return;
        }
        HumanoidArm swings = mc.player.swingingArm == InteractionHand.OFF_HAND ? mc.player.getMainArm().getOpposite() : mc.player.getMainArm();
        if (swung == 0 || mc.player.isUsingItem() || left != (swings == HumanoidArm.LEFT)) return;
        Arm arm = of(mc.player.getItemInHand(mc.player.swingingArm == null ? InteractionHand.MAIN_HAND : mc.player.swingingArm));
        List<Motion> blows = arm == null ? List.of() : Moves.of(arm.weapon).blows();
        if (!blows.isEmpty()) blows.get(Math.floorMod(blow, blows.size())).move(pose, left, swung);
    }

    private static void shoot(Weapon gun, PoseStack pose, boolean left) {
        List<Motion> some = Moves.of(gun).shots();
        Motion shot = some.get(Math.floorMod(shots, some.size()));
        // Done before the next one.
        float time = (System.nanoTime() / 1_000_000 - fired) * firedAt / Math.min(shot.millis, busy);
        if (time >= 1) return;
        float[] at = shot.at(time);
        for (int i = 0; i < at.length; i++) at[i] *= Settings.number(KEY + ".recoil", 100) / 100;
        Motion.place(pose, left, at);
    }

    /** Where a point of a weapon is, seen from where your own hands hold it. */
    static Vector3f hold(Weapon weapon, boolean left, double x, double y) {
        PoseStack pose = new PoseStack();
        // A gun stays as the game holds it, and everything else is held as others see it.
        place(weapon, weapon.isGun() ? left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : Hands.third(left), 0).apply(left, pose.last());
        pose.translate(0.5f, 0.5f, 0.5f);
        return new Vector3f((float) x / 16, (float) y / 16, 0).mulPosition(pose.last().pose());
    }

    /** The hands after all that moves them as a whole. */
    private final Matrix4f steady = new Matrix4f();

    void moved(PoseStack pose) {
        steady.set(pose.last().pose());
    }

    /** Whoever holds a gun aims it. */
    void aim(EntityRenderState drawn) {
        if (!on() || !(drawn instanceof HumanoidRenderState state)) return;
        ItemStack held = state.getMainHandItemStack();
        if (!held.isEmpty() && arm(looks.look(held)) instanceof Arm arm && arm.weapon.isGun()) aimed(state);
    }

    private static void aimed(ArmedEntityRenderState state) {
        if (state.mainArm == HumanoidArm.LEFT) state.leftArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
        else state.rightArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
    }

    /** On the page of the looks, where the item is not in your hand yet. */
    static void tried(ArmedEntityRenderState state, ItemStack look) {
        if (arm(look) instanceof Arm arm && arm.weapon.isGun()) aimed(state);
    }

    void draw(Minecraft mc) {
        float shown = Settings.number(KEY + ".tracer", 90);
        if (tracers.isEmpty() && blasts.isEmpty() || shown == 0) return;
        long now = System.nanoTime() / 1_000_000;
        var camera = mc.gameRenderer.getMainCamera();
        boolean own = mc.options.getCameraType().isFirstPerson();
        try (var drawing = mc.levelRenderer.collectPerFrameGizmos()) {
            waves(now);
            for (Tracer tracer : tracers) {
                int alpha = (int) (230 * left(now - tracer.at, (long) shown));
                if (alpha < 8) continue;
                Vec3 way = tracer.to.subtract(tracer.eye).normalize();
                Vec3 from = own && muzzle != null ? camera.position().add(new Vec3(new Vector3f(muzzle).rotate(camera.rotation()))) : tracer.eye.add(way.scale(1.5)).add(0, -0.25, 0);
                ScytheBeam.beam(from, tracer.to, tracer.thick ? 0.03 : 0.012, tracer.thick ? 0.03 : 0.012, GizmoStyle.fill(alpha << 24 | tracer.colour & 0xFFFFFF));
            }
        }
    }

    /** What the game asks for the picture of every item that was dressed. */
    private static final class Model implements ItemModel {
        private static final Renderer RENDERER = new Renderer();

        @Override
        public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context, ClientLevel level, ItemOwner owner, int seed) {
            Arm arm = arm(stack);
            if (arm == null) return;
            Minecraft mc = Minecraft.getInstance();
            String own = stack.get(DataComponents.CUSTOM_MODEL_DATA).getString(2);
            if (context == ItemDisplayContext.GUI && !own.isEmpty() && Eclipse.CONFIG.get(KEY + ".menus", "On").equals("Off")) {
                mc.getModelManager().getItemModel(Identifier.parse(own)).update(state, stack, resolver, context, level, owner, seed);
                return;
            }
            // Punchy draws your arm as others see it. You yourself are not in the world while you look through your own eyes.
            boolean byArm = !context.firstPerson() && context != ItemDisplayContext.GUI && owner != null && mc.player != null && owner.asLivingEntity() == mc.player && (mc.screen == null || mc.screen instanceof MenuScreen || Hands.drawing) && mc.options.getCameraType().isFirstPerson();
            boolean mine = (context.firstPerson() || byArm) && mc.player != null && context.leftHand() == (mc.player.getMainArm() == HumanoidArm.LEFT);
            long since = System.nanoTime() / 1_000_000 - fired;
            String hangs = stack.get(DataComponents.CUSTOM_MODEL_DATA).getString(3);
            // Yours are on your own weapon, and not on one with the same name.
            ItemStackRenderState charm = hangs != null && context != ItemDisplayContext.GUI && owner != null && mc.player != null && owner.asLivingEntity() == mc.player ? Charm.picture(hangs) : null;
            boolean swings = Chain.of(arm.weapon) != null && (mine || context.firstPerson() || outside(mc, context, owner));
            Chain chain = swings ? CHAINS.computeIfAbsent(new Held(arm.weapon, context, mine || context.firstPerson()), held -> new Chain(Chain.of(held.weapon), held.first)) : null;
            Drawn drawn = new Drawn(arm, mine, chain, mine && arm.weapon.shot.shoots && since < FLASH && Eclipse.CONFIG.get(KEY + ".flash", "On").equals("On") ? (int) (fired % 360) : -1, mine ? Widget.KILL_COUNTER.of(stack) : -1, charm, mine ? ItemMoves.of(stack) : null);
            state.appendModelIdentityElement(drawn);
            if (arm.finish.moves()) state.setAnimated();
            ItemStackRenderState.LayerRenderState layer = state.newLayer();
            layer.setUsesBlockLight(true);
            // It raises its arm, but not while it draws a bow.
            layer.setItemTransform(place(arm.weapon, context, byArm && !mc.player.isUsingItem() ? -35 : 0));
            layer.setExtents(() -> corners(arm.weapon.shape()));
            layer.setupSpecialModel(RENDERER, drawn);
        }
    }

    private record Held(Weapon weapon, ItemDisplayContext context, boolean first) {}

    // Of your own weapons, one for each hand and view.
    private static final Map<Held, Chain> CHAINS = new HashMap<>();

    /** Your own hand as you see it from behind. Pictures of you in menus have no time to swing. */
    private static boolean outside(Minecraft mc, ItemDisplayContext context, ItemOwner owner) {
        boolean hand = context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        return hand && mc.player != null && owner != null && owner.asLivingEntity() == mc.player && (mc.screen == null || mc.screen instanceof ChatScreen);
    }

    private static Vector3fc[] corners(Shape shape) {
        Vector3fc[] corners = new Vector3fc[8];
        for (int i = 0; i < 8; i++) corners[i] = new Vector3f((i & 1) == 0 ? shape.least.x : shape.most.x, (i & 2) == 0 ? shape.least.y : shape.most.y, (i & 4) == 0 ? shape.least.z : shape.most.z).div(16).add(0.5f, 0.5f, 0.5f);
        return corners;
    }

    static ItemTransform place(Weapon weapon, ItemDisplayContext context, double lower) {
        // What is held at its end, a little above it is the middle of what the game holds.
        Vector3f hold = new Vector3f(0, weapon.isGun() ? 0 : Math.clamp(weapon.shape().most.y - 9, 2, 6), 0);
        boolean gun = weapon.isGun();
        return switch (context) {
            case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> gun ? place(context, 0, 92, 2, 0, 3.4, 1, 0.62, hold) : place(context, 0, 90, -18, 1.13, 3.2, 1.13, 0.68, hold);
            case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> gun ? place(context, lower, 90, 0, 0, -1.5, -1, 0.8, hold) : place(context, 0, 90, -10, 0, 4, 0.5, 0.85, hold);
            case GUI -> middle(weapon, gun ? 20 : -45, gun ? -12 : 0, 15.5f);
            case FIXED, ON_SHELF -> middle(weapon, gun ? 0 : -45, 0, 15.5f);
            case HEAD -> place(context, 0, 90, 0, 0, 13, 0, 1, hold);
            default -> middle(weapon, gun ? 0 : -45, 0, 10);
        };
    }

    /** Degrees around each side, where the held place is, in pixels, and its size. The left hand is a mirror, but the weapon in it is not. */
    private static ItemTransform place(ItemDisplayContext context, double turnX, double turnY, double turnZ, double x, double y, double z, double size, Vector3f hold) {
        Vector3f off = new Vector3f(hold).mul((float) size).rotate(turn(turnX, turnY, turnZ));
        boolean left = context.leftHand();
        return new ItemTransform(new Vector3f((float) turnX, (float) (left ? -turnY : turnY), (float) (left ? -turnZ : turnZ)), new Vector3f((float) (left ? x + off.x : x - off.x), (float) y - off.y, (float) z - off.z).div(16), new Vector3f((float) size));
    }

    /** As large as fits into a slot, in its middle. */
    private static ItemTransform middle(Weapon weapon, double turnZ, double turnY, float room) {
        Quaternionf turn = turn(0, turnY, turnZ);
        Vector3f least = new Vector3f(Float.MAX_VALUE);
        Vector3f most = new Vector3f(-Float.MAX_VALUE);
        for (Shape.Quad quad : weapon.quads()) for (Vector3f corner : quad.at()) {
            Vector3f at = new Vector3f(corner).rotate(turn);
            least.min(at);
            most.max(at);
        }
        float size = room / Math.max(most.x - least.x, most.y - least.y);
        Vector3f middle = least.add(most).div(2);
        return new ItemTransform(new Vector3f(0, (float) turnY, (float) turnZ), middle.mul(-size / 16), new Vector3f(size));
    }

    private static Quaternionf turn(double x, double y, double z) {
        return new Quaternionf().rotationXYZ((float) Math.toRadians(x), (float) Math.toRadians(y), (float) Math.toRadians(z));
    }

    /** Moves the weapon as you see it, and turns and sizes it around its grip. Your hands stay. */
    private static void move(Weapon weapon, String key, PoseStack pose) {
        float[] by = by(key);
        if (by == null) return;
        boolean left = Minecraft.getInstance().player.getMainArm() == HumanoidArm.LEFT;
        pose.mulPose(moved(by, Hands.turned(weapon, left), pose.last().pose().getScale(new Vector3f()).x, weapon.isGun() ? new Vector3f(-1, -2.4f, 0) : new Vector3f(), left));
    }

    /** How far these settings move something, or null when they do not. */
    static float[] by(String key) {
        if (key == null) return null;
        float[] by = new float[MOVED.size()];
        for (int i = 0; i < by.length; i++) by[i] = Settings.number(key + MOVED.get(i), i == 6 ? 100 : 0);
        return Arrays.equals(by, new float[] {0, 0, 0, 0, 0, 0, 100}) ? null : by;
    }

    /** In the pixels of a weapon that is turned and sized like this on the screen. The left hand is a mirror. */
    static Matrix4f moved(float[] by, Quaternionf turned, float size, Vector3f grip, boolean left) {
        int side = left ? -1 : 1;
        Vector3f way = new Vector3f(side * by[0], by[1], -by[2]).div(100 * size);
        return new Matrix4f().translate(grip).rotate(new Quaternionf(turned).conjugate()).translate(way)
            .rotateX((float) Math.toRadians(by[3])).rotateY((float) Math.toRadians(side * by[4])).rotateZ((float) Math.toRadians(side * by[5]))
            .rotate(turned).scale(by[6] / 100).translate(new Vector3f(grip).negate());
    }

    /** Where the number of kills is: in front of your hand, in the middle of the weapon and just above its side. */
    private static final Map<Weapon, Vector3f> PLATES = new EnumMap<>(Weapon.class);

    private static final int PLATE = 0xFF14141A;
    /** About how far above the hand the middle of a gun is. */
    private static final float BARREL = 3.8f;

    static Vector3f plate(Weapon weapon) {
        boolean gun = weapon.isGun();
        float along = gun ? 1.5f : Chain.of(weapon) instanceof Chain.Make chain ? Math.min(7, chain.top() - 2) : 7;
        // Not what hangs below a gun.
        float[] part = part(weapon, along, 1, gun ? 1 : -99, gun ? BARREL : 0);
        float middle = (part[0] + part[1]) / 2;
        return gun ? new Vector3f(along, middle, part[2] + 0.05f) : new Vector3f(middle, along, part[2] + 0.05f);
    }

    private static final Map<Weapon, Vector3f> HOOKS = new EnumMap<>(Weapon.class);

    /** Where a charm hangs: under the end of a barrel, and beside a blade. */
    static Vector3f hook(Weapon weapon) {
        // The chain swings, and its handle does not.
        if (Chain.of(weapon) instanceof Chain.Make chain) return new Vector3f(1, chain.top() - 1.5f, 0);
        boolean gun = weapon.isGun();
        float along = gun ? weapon.muzzle.x - 0.8f : Math.min(17, weapon.shape().most.y - 2);
        float[] part = part(weapon, along, 0, -99, gun ? weapon.muzzle.y : 0);
        // The end of some barrels is only light.
        for (; part[2] == 0 && along > 1; along -= 0.5f) part = part(weapon, along - 0.5f, 0, -99, gun ? weapon.muzzle.y : 0);
        return gun ? new Vector3f(along, part[0], 0) : new Vector3f(part[1], along, 0);
    }

    /** What is that far along a weapon, and the closest to a line: from where to where it goes across, and how far out its side is. */
    private static float[] part(Weapon weapon, float along, float around, float least, float line) {
        boolean gun = weapon.isGun();
        List<float[]> across = new ArrayList<>();
        for (float there : new float[] {along - around, along, along + around}) for (Shape.Quad quad : weapon.quads()) {
            float[] cut = {Float.MAX_VALUE, -Float.MAX_VALUE, 0};
            for (int i = 0; i < 4; i++) {
                Vector3f one = quad.at()[i];
                Vector3f other = quad.at()[(i + 1) % 4];
                float from = (gun ? one.x : one.y) - there;
                float to = (gun ? other.x : other.y) - there;
                if (from * to > 0 || from == to) continue;
                Vector3f at = new Vector3f(one).lerp(other, from / (from - to));
                cut[0] = Math.min(cut[0], gun ? at.y : at.x);
                cut[1] = Math.max(cut[1], gun ? at.y : at.x);
                cut[2] = Math.max(cut[2], at.z);
            }
            if (cut[0] <= cut[1] && cut[0] >= least) across.add(cut);
        }
        across.sort(Comparator.comparingDouble(side -> side[0]));
        // What is beside it, such as the ball of a flail, is another part.
        List<float[]> parts = new ArrayList<>();
        for (float[] side : across) {
            float[] last = parts.isEmpty() ? null : parts.getLast();
            if (last == null || side[0] > last[1] + 0.1f) {
                parts.add(side);
                continue;
            }
            last[1] = Math.max(last[1], side[1]);
            last[2] = Math.max(last[2], side[2]);
        }
        return parts.stream().min(Comparator.comparingDouble(one -> Math.abs((one[0] + one[1]) / 2 - line))).orElse(new float[3]);
    }

    static void put(List<Shape.Quad> quads, PoseStack.Pose at, com.mojang.blaze3d.vertex.VertexConsumer buffer, int light, int overlay, int tone, int glow) {
        Vector3f normal = new Vector3f();
        for (Shape.Quad quad : quads) {
            boolean shines = quad.part() == Shape.Part.GLOW;
            int colour = shines ? glow : Stage.bright(quad.part() == Shape.Part.BODY ? tone : -1, Math.min(1, quad.shade()));
            // What glows has no dark side.
            if (shines) normal.set(0, 1, 0);
            else at.transformNormal(quad.normal(), normal);
            float left = quad.part().ordinal() % 2 * 0.5f;
            float top = quad.part().ordinal() / 2 * 0.5f;
            for (int i = 0; i < 4; i++) buffer.addVertex(at, quad.at()[i]).setColor(colour).setUv(left + quad.u()[i] / 2, top + quad.v()[i] / 2).setOverlay(overlay).setLight(shines ? LightCoordsUtil.FULL_BRIGHT : light).setNormal(normal.x, normal.y, normal.z);
        }
    }

    private static final class Renderer implements SpecialModelRenderer<Drawn> {
        @Override
        public void submit(Drawn drawn, PoseStack pose, SubmitNodeCollector nodes, int light, int overlay, boolean foil, int outline) {
            Arm arm = drawn.arm;
            pose.pushPose();
            pose.translate(0.5f, 0.5f, 0.5f);
            pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
            // Punchy draws the hand, so only the weapon in it can turn.
            if (drawn.mine && punchy()) {
                PoseStack turned = new PoseStack();
                Vector3f at = pose.last().pose().getTranslation(new Vector3f());
                turned.translate(at.x, at.y, at.z);
                boolean left = Minecraft.getInstance().player.getMainArm() == HumanoidArm.LEFT;
                if (!Inspect.move(Minecraft.getInstance(), turned, left) && arm.weapon.isGun()) shoot(arm.weapon, turned, left);
                turned.translate(-at.x, -at.y, -at.z);
                Matrix4f was = new Matrix4f(pose.last().pose());
                pose.setIdentity();
                pose.mulPose(turned.last().pose());
                pose.mulPose(was);
            }
            if (drawn.mine) {
                move(arm.weapon, drawn.place, pose);
                var camera = Minecraft.getInstance().gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
                // The hand has its own field of view.
                float zoom = (float) (1 / (camera.projectionMatrix.m11() * Math.tan(Math.toRadians(camera.hudFov) / 2)));
                muzzle = ScytheBeam.inWorld(new Vector3f(arm.weapon.muzzle).mulPosition(pose.last().pose()), camera.viewRotationMatrix, BEFORE, zoom);
            }
            boolean plain = arm.finish == Finish.NORMAL;
            Identifier paint = arm.finish.texture();
            BiConsumer<List<Shape.Quad>, PoseStack> draws = (quads, there) -> nodes.submitCustomGeometry(there, RenderTypes.entityCutout(paint), (at, buffer) -> put(quads, at, buffer, light, overlay, plain ? arm.weapon.tone : -1, plain ? arm.weapon.glow : -1));
            if (drawn.chain == null) draws.accept(arm.weapon.quads(), pose);
            else drawn.chain.draw(pose, draws);
            if (drawn.charm != null) Charm.draw(drawn.charm, HOOKS.computeIfAbsent(arm.weapon, Weapons::hook), drawn.mine, pose, nodes, light, overlay, outline);
            if (drawn.kills >= 0) count(arm.weapon, drawn.kills, pose, nodes);
            if (drawn.flash >= 0) {
                Vector3f end = arm.weapon.muzzle;
                pose.translate(end.x, end.y, end.z);
                // A spark looks the way the weapon does.
                if (!arm.weapon.isGun()) pose.mulPose(new Quaternionf().rotateZ((float) Math.PI / 2));
                pose.mulPose(new Quaternionf().rotateX((float) Math.toRadians(drawn.flash)));
                float size = 0.7f + 0.25f * arm.weapon.recoil;
                pose.scale(size, size, size);
                nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(Finish.NORMAL.texture()), (at, buffer) -> put(SPARK.quads(), at, buffer, light, overlay, -1, Stage.blend(arm.glow(), 0xFFFFFFFF, 0.5f)));
            }
            pose.popPose();
        }

        /** On both sides, along the barrel or the blade. */
        private static void count(Weapon weapon, int kills, PoseStack pose, SubmitNodeCollector nodes) {
            String colour = Eclipse.CONFIG.get(KillCounter.KEY + ".colour", "By kills");
            if (colour.equals("Off")) return;
            Vector3f at = PLATES.computeIfAbsent(weapon, Weapons::plate);
            var text = Component.literal("%,d".formatted(kills)).getVisualOrderText();
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.translate(at.x, at.y, side * at.z);
                if (side < 0) pose.mulPose(new Quaternionf().rotateY((float) Math.PI));
                if (!weapon.isGun()) pose.mulPose(new Quaternionf().rotateZ((float) Math.PI / 2));
                pose.scale(0.19f, -0.19f, 0.19f);
                float left = -Minecraft.getInstance().font.width(text) / 2f;
                // Its plate first, because behind the number itself it would show through.
                nodes.submitText(pose, left, -3.5f, text, false, Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT, PLATE, PLATE, 0);
                pose.translate(0, 0, 0.5f);
                nodes.submitText(pose, left, -3.5f, text, false, Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT, colour.equals("White") ? -1 : KillCounter.colour(kills), 0, 0);
                pose.popPose();
            }
        }

        @Override
        public void getExtents(Consumer<Vector3fc> corners) {}

        @Override
        public Drawn extractArgument(ItemStack stack) {
            Arm arm = arm(stack);
            return arm == null ? null : new Drawn(arm, false, null, -1, -1, null, null);
        }
    }
}
