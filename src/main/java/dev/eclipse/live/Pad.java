package dev.eclipse.live;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** What the games draw on. It remembers the buttons of the last picture, for the next click. */
final class Pad {
    static final int WIDTH = 200;
    static final int HEIGHT = 160;
    static final int GOOD = 0xFF4FBF5B;
    static final int BAD = 0xFFE05050;

    private record Spot(int x, int y, int width, int height, Runnable action) {}

    private final Minecraft mc;
    private final Font font;
    private final List<Spot> spots = new ArrayList<>();
    private GuiGraphicsExtractor g;
    private int mouseX;
    private int mouseY;
    Scheme scheme;

    Pad(Minecraft mc) {
        this.mc = mc;
        font = mc.font;
    }

    /** Before a picture. The mouse is where the pad thinks it is. */
    void begin(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        this.g = g;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        scheme = Scheme.now();
        spots.clear();
    }

    boolean over(int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    /** A place that can be clicked. */
    void spot(int x, int y, int width, int height, Runnable action) {
        spots.add(new Spot(x, y, width, height, action));
    }

    void button(String label, int x, int y, int width, boolean active, Runnable action) {
        plate(x, y, width, 14, active ? scheme.card : scheme.inner, active, false);
        middle(label, x + width / 2, y + 3, active ? scheme.text : Stage.blend(scheme.track, scheme.faint, 0.6f));
        if (active) spot(x, y, width, 14, () -> {
            play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1);
            action.run();
        });
    }

    /** Something to click, which lights up under the mouse. */
    void plate(int x, int y, int width, int height, int argb, boolean active, boolean chosen) {
        // Both pads can have a button in the same place.
        long key = Plate.key(x, y, width, height) ^ (long) System.identityHashCode(this) << 32;
        Plate.draw(g, x, y, x + width, y + height, scheme, argb, active ? Plate.glow(key, over(x, y, width, height)) : 0, chosen);
    }

    /** From the top to the bottom. */
    void fade(int x, int y, int width, int height, int top, int bottom) {
        g.fillGradient(x, y, x + width, y + height, top, bottom);
    }

    void outline(int x, int y, int width, int height, int argb) {
        g.outline(x, y, width, height, argb);
    }

    /** The one drawn last is on top. */
    void click(double x, double y) {
        for (Spot spot : spots.reversed()) {
            if (x < spot.x || x >= spot.x + spot.width || y < spot.y || y >= spot.y + spot.height) continue;
            spot.action.run();
            return;
        }
    }

    void play(SoundEvent sound, float volume, float pitch) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    void fill(int x, int y, int width, int height, int argb) {
        g.fill(x, y, x + width, y + height, argb);
    }

    void text(String text, int x, int y, int argb) {
        g.text(font, text, x, y, argb, scheme.shadow());
    }

    /** Without a shadow, for ink on paper. */
    void plain(String text, int x, int y, int argb) {
        g.text(font, text, x, y, argb, false);
    }

    int wide(String text) {
        return font.width(text);
    }

    void middle(String text, int x, int y, int argb) {
        text(text, x - font.width(text) / 2, y, argb);
    }

    void right(String text, int x, int y, int argb) {
        text(text, x - font.width(text), y, argb);
    }

    /** As many lines as it takes. Says where the next one would be. */
    int lines(String text, int x, int y, int width, int argb) {
        for (var line : font.split(net.minecraft.network.chat.Component.literal(text), width)) {
            g.text(font, line, x, y, argb);
            y += 10;
        }
        return y;
    }

    void big(String text, int x, int y, float size, int argb) {
        g.pose().pushMatrix();
        g.pose().translate(x, y).scale(size);
        middle(text, 0, 0, argb);
        g.pose().popMatrix();
    }

    void item(Item item, float x, float y, float size) {
        g.pose().pushMatrix();
        g.pose().translate(x, y).scale(size / 16);
        g.item(new ItemStack(item), 0, 0);
        g.pose().popMatrix();
    }

    /** A whole texture. */
    void picture(Identifier texture, int x, int y, int width, int height) {
        g.blit(texture, x, y, x + width, y + height, 0, 1, 0, 1);
    }

    /** Whether a key is down right now, for games in which you walk. */
    boolean held(int key) {
        return InputConstants.isKeyDown(mc.getWindow(), key);
    }

    /** A sound from beside you: right is from -1 to 1, and ahead below 0 behind you. */
    void playAt(SoundEvent sound, float volume, float pitch, float right, float ahead) {
        mc.getSoundManager().play(new SimpleSoundInstance(sound.location(), SoundSource.UI, volume, pitch, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, right, 0, -ahead, true));
    }

    /** Nothing is drawn outside of it until {@link #unclip}. */
    void clip(int x, int y, int width, int height) {
        g.enableScissor(x, y, x + width, y + height);
    }

    void unclip() {
        g.disableScissor();
    }

    /** Things on top of items. */
    void above() {
        g.nextStratum();
    }

    void bar(int x, int y, int width, double share, int argb) {
        fill(x, y, width, 5, scheme.track);
        fill(x, y, (int) Math.round(width * Math.clamp(share, 0, 1)), 5, argb);
    }

    /** A card from 0 to 51, or its back for -1. */
    void card(int card, int x, int y) {
        fill(x + 1, y + 2, 25, 34, 0x50000000);
        // Without its corners it looks round.
        fill(x, y - 1, 24, 36, 0xFF20202A);
        fill(x - 1, y, 26, 34, 0xFF20202A);
        fade(x, y, 24, 34, card < 0 ? 0xFF9A4FF0 : 0xFFFFFFFF, card < 0 ? 0xFF5A1FA0 : 0xFFE6DFCE);
        if (card < 0) {
            fill(x + 3, y + 3, 18, 28, 0xFF4A1A8A);
            return;
        }
        int argb = Cards.isRed(card) ? 0xFFC02020 : 0xFF181820;
        g.text(font, Cards.rank(card), x + 3, y + 3, argb, false);
        g.pose().pushMatrix();
        g.pose().translate(x + 9, y + 14).scale(1.75f);
        g.text(font, Cards.suit(card), 0, 0, argb, false);
        g.pose().popMatrix();
    }
}
