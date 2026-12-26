package dev.eclipse.live;

import java.util.Comparator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Plays another sound in the place of one. */
final class SoundSwaps {
    static final Swaps SWAPS = new Swaps(new PhraseList("swapped_sounds"), (from, to) -> find(to) != null);
    private static boolean swapping;

    private SoundSwaps() {}

    /** The shortest name with these letters in it, or null. */
    static Identifier find(String part) {
        String wanted = part.toLowerCase();
        return BuiltInRegistries.SOUND_EVENT.keySet().stream().filter(id -> id.getPath().contains(wanted))
            .min(Comparator.comparingInt((Identifier id) -> id.getPath().length()).thenComparing(Identifier::getPath)).orElse(null);
    }

    /** Whether it may play. When not, the other one plays already. */
    static boolean allow(Minecraft mc, SoundInstance sound) {
        // The new one may be on the list too.
        if (swapping || SWAPS.pairs().isEmpty() || !(sound instanceof AbstractSoundInstance)) return true;
        String name = sound.getIdentifier().getPath();
        for (Map.Entry<String, String> swap : SWAPS.pairs().entrySet()) {
            if (!name.contains(swap.getKey())) continue;
            var other = BuiltInRegistries.SOUND_EVENT.getValue(find(swap.getValue()));
            swapping = true;
            try {
                // getVolume() fails on a sound that has not started.
                mc.getSoundManager().play(new SimpleSoundInstance(other, sound.getSource(), (float) ServerText.read(AbstractSoundInstance.class, "volume", sound),
                    (float) ServerText.read(AbstractSoundInstance.class, "pitch", sound), SoundInstance.createUnseededRandom(), sound.getX(), sound.getY(), sound.getZ()));
            } finally {
                swapping = false;
            }
            return false;
        }
        return true;
    }
}
