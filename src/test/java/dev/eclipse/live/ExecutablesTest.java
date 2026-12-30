package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.eclipse.live.Executables.Rule;
import dev.eclipse.live.Executables.When;
import java.util.List;
import org.junit.jupiter.api.Test;

final class ExecutablesTest {
    @Test
    void savesAndReadsRules() {
        for (Rule rule : List.of(new Rule(When.CHAT, "Party > Sam: go > now", "p warp"), new Rule(When.HEALTH, "30%", "warp hub"))) assertEquals(rule, Rule.parse(rule.toString()));
        assertEquals(new Rule(When.DEATH, "Voidgloom", "pets"), Rule.of(When.DEATH, " Voidgloom ", "/pets "));
        for (String broken : List.of("", "Mob dies > /warp hub", "Mob dies > Voidgloom", "Mob dies > Voidgloom > /", "Mob flies > Voidgloom > /warp hub", "Health under % > low > /warp hub")) assertNull(Rule.parse(broken), broken);
    }

    @Test
    void runsWhenSomethingStartsToFit() {
        Executables executables = new Executables(new PhraseList("", List.of("I enter > crypts > /in", "I leave > Crypts > /out", "Health under % > 30 > /heal", "Chat says > boss slain! > /pets")));
        executables.read();
        // The first look only remembers.
        for (String area : List.of("The Crypts", "", "The Crypts", "Village", "Hub")) both(executables, area, 0);
        assertEquals(List.of("out"), executables.waiting());
        both(executables, "The Crypts", 100);
        for (String health : List.of("100.0", "31.0", "29.5", "12.0")) executables.turned(When.HEALTH, health, 200);
        assertEquals(List.of("out", "in", "heal"), executables.waiting());
        executables.chat("§a☠ NICE! SLAYER BOSS SLAIN!", 300);
        executables.chat("SLAYER BOSS SLAIN!", 3200);
        executables.chat("SLAYER BOSS SLAIN!", 3300);
        assertEquals(List.of("out", "in", "heal", "pets", "pets"), executables.waiting());
    }

    private static void both(Executables executables, String area, long now) {
        executables.turned(When.ENTER, area, now);
        executables.turned(When.LEAVE, area, now);
    }
}
