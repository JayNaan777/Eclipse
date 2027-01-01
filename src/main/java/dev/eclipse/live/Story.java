package dev.eclipse.live;

import static dev.eclipse.live.Stage.alpha;
import static dev.eclipse.live.Stage.blend;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** A film that many drops can have. How the drop gets to you is the story, and its look makes the film its own. */
abstract class Story extends StarfallScene {
    /** What runs over the drop: nothing, the colours of a dye, or the light of something enchanted. A head turns further than something flat, and you look into an open one from above. */
    enum Kind { HEAD, OPEN, ITEM, DYE, MAGIC }

    interface Take {
        DropScene of(Look look);
    }

    /** The title goes from the top colour to the bottom one. Paint is what flies around, and the colours of a dye. */
    record Look(String title, Kind kind, double size, Supplier<Voxels> model, int top, int bottom, int light, int ground, Supplier<SoundEvent> voice, int... paint) {
        /** Any of its colours. */
        int paint(int i) {
            return paint[Math.floorMod(i, paint.length)];
        }
    }

    protected final Look look;
    protected final Voxels item;
    /** When you have it. */
    protected final float got;

    Story(Look look, double got, Leave leave) {
        // You get many Fallen Stars, so they stay less long.
        this(look, got, got + (look.title.equals("Fallen Star") ? 2.4 : 4.1), leave);
    }

    private Story(Look look, double got, double out, Leave leave) {
        super(look.title.toUpperCase(java.util.Locale.ROOT), got + 0.35, out, out + 1.2, look.top, look.bottom, leave);
        this.look = look;
        this.got = (float) got;
        item = look.model.get();
        tilt = look.kind == Kind.OPEN ? 0.42f : 0;
    }

    /** The colour and light of the cube that is about to be drawn, as the drop has it. */
    protected void finish(Look look, float t) {
        switch (look.kind) {
            case DYE -> flow(t, look.paint);
            case MAGIC -> shimmer(Math.round(x + y), t);
            default -> glow = Math.max(glow, 0.38f);
        }
    }

    /** The night, the ground and the light behind everything. */
    protected void night(Stage stage, float t, float light) {
        stage.glow(stage.lightBehind, 0, 36, -50, 85, alpha(look.light, light * shown));
        sky(stage, t, look.light);
        floor(stage, look.ground);
    }

    /** The drop itself, before it is yours. */
    protected void item(Stage stage, float t, float px, float py, float pz, float yaw, float roll, float size, Move move) {
        stage.place(px, py, pz, yaw, 0, roll, size * (float) look.size);
        show(stage, item, 0.3f, i -> {
            finish(look, t);
            move.at(i);
            colour = alpha(colour, shown);
        });
        stage.still();
    }

    /** From here on it is yours. */
    protected void prize(Stage stage, float t) {
        stage.flash(alpha(blend(look.light, 0xFFFFFFFF, 0.6f), 0.5f * kick(t, got, 6)));
        shock(stage, t, got, 0.9f, 110, 13, look.light);
        prize(stage, item, t, got, 30, (float) look.size, (look.kind == Kind.HEAD || look.kind == Kind.OPEN ? 0.9f : 0.5f) * sin((t - got) * 1.5), look.light, i -> finish(look, t));
    }

    protected List<Cue> cues(Cue... own) {
        return Stream.concat(Stream.of(own), Stream.of(cue(got, SoundEvents.PLAYER_LEVELUP, 0.7, 1.2), cue(got + 0.15, look.voice.get(), 0.9, 1), cue(out + 0.1, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.2))).toList();
    }

    /** The same model with cubes that are so many times as big. */
    protected static Voxels coarse(Voxels model, int by) {
        Voxels small = new Voxels();
        for (int i = 0; i < model.size; i++) small.put(Math.floorDiv(model.x[i], by), Math.floorDiv(model.y[i], by), Math.floorDiv(model.z[i], by), model.colour[i]);
        return small.done();
    }
}
