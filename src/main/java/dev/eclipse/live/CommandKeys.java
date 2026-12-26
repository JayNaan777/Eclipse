package dev.eclipse.live;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;

/** Keys the player gives a command. One press sends it once. */
final class CommandKeys implements TextList {
    record Bind(int key, String command) {}

    private final PhraseList saved;
    private final Set<Integer> held = new HashSet<>();
    private List<Bind> binds;

    CommandKeys(PhraseList saved) {
        this.saved = saved;
        read();
    }

    // shortcut: looks once per tick, so a tap shorter than a twentieth of a second can be missed
    void tick(Minecraft mc) {
        for (Bind bind : binds) {
            if (!InputConstants.isKeyDown(mc.getWindow(), bind.key)) held.remove(bind.key);
            // Marked as held in menus too, so typing there never sends anything afterwards.
            else if (held.add(bind.key) && mc.screen == null && mc.player != null) mc.player.connection.sendCommand(bind.command);
        }
    }

    @Override
    public List<String> phrases() {
        return saved.phrases();
    }

    /** A key that already has a command gets the new one. */
    @Override
    public boolean add(String text) {
        Bind bind = parse(text);
        if (bind == null) return false;
        for (String old : phrases()) if (parse(old) instanceof Bind other && other.key == bind.key) saved.remove(old);
        saved.add(text);
        read();
        return true;
    }

    @Override
    public void remove(String text) {
        saved.remove(text);
        read();
    }

    private void read() {
        binds = phrases().stream().map(CommandKeys::parse).filter(bind -> bind != null).toList();
    }

    /** "k /warp hub", or null when the key or the command is missing. */
    static Bind parse(String text) {
        String[] parts = text.strip().split("\\s+", 2);
        if (parts.length < 2 || !parts[1].matches("/\\S.*")) return null;
        int key = Keys.code(parts[0]);
        return key == -1 ? null : new Bind(key, parts[1].substring(1));
    }
}
