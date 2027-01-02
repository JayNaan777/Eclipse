package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.eclipse.live.Executables.Aim;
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

    @Test
    void readsMobsWithMore() {
        assertEquals(new Aim("voidgloom seraph", "50%"), new Rule(When.MOB_HEALTH, "Voidgloom Seraph under 50%", "a").mob());
        assertEquals(new Aim("zealot", "2m"), new Rule(When.MOB_HEALTH, "Zealot 2M", "a").mob());
        assertEquals(new Aim("zealot", "6"), new Rule(When.MOB_NEAR, "Zealot 6 blocks", "a").mob());
        assertEquals(new Aim("voidgloom", "hits"), new Rule(When.MOB_SAYS, "Voidgloom: Hits", "a").mob());
        for (When when : List.of(When.MOB_HEALTH, When.MOB_NEAR, When.MOB_SAYS)) assertNull(Rule.of(when, "Voidgloom", "/a"), when.label);
        for (When when : When.values()) if (when != When.MOB_HEALTH) assertEquals(Rule.of(when, when.example, "/a"), Rule.parse(when.label + " > " + when.example + " > /a"));
    }

    @Test
    void knowsWhenAMobIsLow() {
        Executables.Known mob = new Executables.Known();
        assertEquals(false, mob.under("7.5B/15B❤", null, "50%"));
        assertEquals(true, mob.under("7.4B/15B, 30 Hits", null, "50%"));
        assertEquals(false, mob.under("7.4B/15B", null, "2m"));
        assertEquals(true, mob.under("1.9M/15B", null, "2m"));
        // Without the most, it is as much as it had at most.
        Executables.Known other = new Executables.Known();
        for (String health : List.of("10M❤", "5M❤", "")) assertEquals(false, other.under(health, null, "50%"), health);
        assertEquals(true, other.under("4.9M❤", null, "50%"));
    }

    @Test
    void comparesWhatYouHave() {
        Rule worn = new Rule(When.WEAR, "Necron Helmet, necron boots", "a");
        assertEquals(true, worn.fits(" §6Ancient Necron Helmet\nNecron Chestplate\n§6Necron Boots"));
        assertEquals(false, worn.fits(" Necron Helmet"));
        assertEquals(true, new Rule(When.WARDROBE, "1", "a").fits(" 1"));
        assertEquals(false, new Rule(When.WARDROBE, "1", "a").fits(" 12"));
        assertEquals(true, new Rule(When.MINE, "any", "a").fits(" Obsidian"));
        assertEquals(false, new Rule(When.MINE, "any", "a").fits(" "));
        List<Rule> rules = List.of(new Rule(When.MINE, "obsidian", "Mining"), new Rule(When.WARDROBE, "3", "Bosses"));
        assertEquals("Mining", Profiles.ruled(rules, when -> when == When.MINE ? " Crying Obsidian" : " 3"));
        assertEquals("Bosses", Profiles.ruled(rules, when -> when == When.MINE ? " " : " 3"));
        assertNull(Profiles.ruled(rules, when -> " "));
    }

    @Test
    void takesTheNameOutOfATag() {
        assertEquals("Sven Follower", MarkedMobs.bare("[Lv260] Sven Follower 1.2M❤"));
        assertEquals("Voidgloom Seraph", MarkedMobs.bare("☠ Voidgloom Seraph 7.5B/15B❤"));
        for (String other : List.of("", "Auction Master", "CLICK")) assertEquals("", MarkedMobs.bare(other));
    }

    @Test
    void tellsBannersFromCommands() {
        Rule banner = Rule.of(When.MOB_HEALTH, "Voidgloom 50%", "! Use your /pets now");
        assertEquals("! Use your /pets now", banner.typed());
        assertEquals(banner, Rule.parse(banner.toString()));
        assertEquals("/pets", Rule.parse("Chat says > hey > !you > /pets").typed());
        for (String broken : List.of("!", "! a > /b")) assertNull(Rule.of(When.CHAT, "hey", broken), broken);
    }

    private static void both(Executables executables, String area, long now) {
        executables.turned(When.ENTER, area, now);
        executables.turned(When.LEAVE, area, now);
    }
}
