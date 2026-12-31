package dev.eclipse.live;

import java.util.List;
import net.minecraft.sounds.SoundEvent;

/** A short film for one very rare drop. A frame depends on the time alone. */
interface DropScene {
    record Cue(float at, SoundEvent sound, float volume, float pitch) {}

    /** In seconds. */
    float length();

    /** When it looks best on a picture, with the title there and nothing faded. */
    default float picture() {
        return length() - 2.8f;
    }

    /** The label is what the server called the drop, such as "PET DROP!". */
    void draw(Stage stage, String label, float t);

    List<Cue> cues();
}
