package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

class DropScenesTest {
    @Test
    void knowsWhichDropHasAScene() {
        assertEquals("Phoenix", film("PET DROP! Phoenix"));
        assertEquals("Phoenix", film("\u00a76\u00a7lPET DROP! \u00a77(\u00a76[Lvl 1] Phoenix\u00a77) \u00a7b(+120% Magic Find)"));
        assertEquals("Warden Heart", film("INSANE DROP! 2x Warden Heart (+50% Magic Find)"));
        assertEquals("Necron's Handle", film("RARE DROP! (Necrons Handle) (\u272f 239%)"));
        assertEquals("Shard of the Shredded", film("RARE DROP! Shards of the Shredded x2"));
        assertEquals("Implosion Scroll", film("EPIC DROP! (Implosion)"));
        assertEquals("Judgement Core", film("RARE DROP! Judgment Core"));
        assertEquals("", film("RARE DROP! (Null Ovoid)"));
        assertEquals("", film("PET DROP! Phoenixling"));
        assertEquals("", film("RARE DROP! Ender Dragon Fragment"));
        assertEquals("PET DROP!", DropScenes.label("\u00a76PET DROP! \u00a77Phoenix", "RARE DROP!"));
        assertEquals("CRAZY RARE DROP!", DropScenes.label("Crazy rare drop! (Phoenix)", "PET DROP!"));
        assertEquals("PET DROP!", DropScenes.label("WOW! Steve found a Bal Pet", "PET DROP!"));
        // Every film knows its own name.
        for (var film : DropScenes.FILMS) assertEquals(film.title(), film("RARE DROP! (" + film.title() + ")"));
    }

    @Test
    void knowsWhatAStarDropped() {
        assertEquals("Eye of Typhon", film("STARFALL DROP! Eye of Typhon (+653% \u272f Magic Find)"));
        assertEquals("Fang of Lerna", film("\u00a7d\u00a7lCRAZY RARE DROP! \u00a7dFang of Lerna \u00a77(guaranteed)"));
        assertEquals("Fallen Star", film("STARFALL DROP! Fallen Star (+120% \u272f Magic Find)"));
        // Only the drop, not every star that you mine.
        for (String line : new String[] {"\u2726 Fallen Star 3/7", "\u2726 Star 3/7 - 24m away", "\u2726 The star cracks open: Typhon!", "OPHION DROP! Sam found Fallen Star"}) assertEquals("", film(line), line);
        // What a star holds every time.
        for (String item : new String[] {"Storm Core", "Pythian Laurel", "Heart of Draco", "Chimeric Flame", "Lernaean Scale"}) {
            for (String line : new String[] {"STARFALL DROP! " + item, "\u2726 The star held 3x " + item + " and 1,012x Stardust.", "\u2726 BONUS! Typhon, Father of Monsters also dropped 2x " + item + "."}) assertEquals("", film(line));
        }
        for (String line : new String[] {"\u2726 The star held 1x Fallen Star and 1,012x Stardust.", "\u2726 BONUS! Your pet also dropped 1x Fallen Star.", "\u2726 Your share of the hoard: 3x Storm Core, 1x Fallen Star, and 1,200x Stardust."}) assertEquals("Fallen Star", film(line), line);
        assertEquals("Chimera I", film("STARFALL DROP! Chimera I"));
        assertEquals("Chimera Dye", film("STARFALL DROP! Chimera Dye"));
        assertEquals("", film("STARFALL DROP! Chimera II"));
        assertEquals("", film("\u2726 The star held 3x Talos Ichor and 1,012x Stardust."));
        // Somebody else.
        for (String line : new String[] {"Sam: STARFALL DROP! Eye of Typhon", "OPHION DROP! Sam found Eye of Typhon", "Sam: \u2726 The star held 9x Storm Core and 9x Stardust."}) assertEquals("", film(line));
    }

    @Test
    void knowsTheVoidboundDragon() {
        for (String drop : new String[] {"Empyrean", "Voidstalker Carapace", "Soul of the Forgotten", "Eye of Nihility", "Singularity Core", "Peak of the Void", "Rift Apex", "Void Knight Skin", "Eclipsed Knight Skin"}) {
            assertEquals(drop, film("CRAZY RARE DROP! " + drop + " (+331% \u272f Magic Find)"));
            assertEquals(drop, film("WOW! [MVP+] Balthasar found a " + drop + "!"));
        }
        for (String other : new String[] {"Voidstalker Cell", "Void Knight Skins Box", "Soul of the Void", "Ender Knight Skin"}) assertEquals(other.equals("Soul of the Void") ? other : "", film("RARE DROP! " + other));
    }

    @Test
    void knowsTheDragonsAndTheWolves() {
        for (String drop : new String[] {"Astral Core", "Captured Starlight", "Astral Orrery", "Stagehand's Binding", "Arcane Capacitor", "Astral Dye", "Astral Egg", "Glacial Heart", "Glacial Snow Globe", "Glacial Whelp", "Glacial Dye", "Gleipnir Link", "Red Claw Egg", "Moonbitten Fang", "Grizzly Salmon", "High Class Archfiend Dice"}) {
            assertEquals(drop, film("CRAZY RARE DROP! " + drop + " (+331% \u272f Magic Find)"));
            assertEquals(drop, film("WOW! [MVP+] Balthasar found a " + drop + "!"));
        }
        // Runes have a sign in front, and the site and the menus show two different ones.
        for (String sign : new String[] {"", "\u2726 ", "\u25c6 "}) for (String rune : new String[] {"Astral Rune I", "Howl Rune I"}) {
            assertEquals(rune, film("\u00a75\u00a7lRARE DROP! \u00a75" + sign + rune + " \u00a7b(+331% Magic Find)"));
            assertEquals(rune, film("WOW! Balthasar found a " + sign + rune + "!"));
        }
        assertEquals("Stagehand's Binding", film("RARE DROP! (Stagehands Binding)"));
        assertEquals("Glacial Whelp", film("\u00a76\u00a7lPET DROP! \u00a77[Lvl 1] \u00a76Glacial Whelp"));
        assertEquals("Astral Dye", film("RARE DYE! Astral Dye"));
        for (String other : new String[] {"Howl Rune II", "Glacial Scythe", "Astral Talisman", "Glacial Urn"}) assertEquals("", film("RARE DROP! " + other));
    }

    /** DragSim has a word of its own for dyes. */
    @Test
    void knowsEveryDye() {
        assertEquals("Antares Dye", film("RARE DYE! Antares Dye (+653% \u272f Magic Find)"));
        assertEquals("Hydra Dye", film("\u00a7d\u00a7lRARE DYE! \u00a7dHydra Dye \u00a77(guaranteed)"));
        assertEquals("Aurora Dye", film("RARE DYE! Aurora Dye!"));
        assertEquals("Pure Black Dye", film("RARE DYE! Dye of the Pure Black"));
        assertEquals("Starlight Dye", film("RARE DROP! (Starlight Dye) (+5% Magic Find)"));
        assertEquals("Ocean Dye", film("WOW! [MVP+] Balthasar found an Ocean Dye!"));
        assertEquals("RARE DYE!", DropScenes.label("\u00a7dRARE DYE! \u00a7cAntares Dye", "RARE DROP!"));
        assertEquals("RARE DYE!", DropScenes.label("WOW! Balthasar found an Ocean Dye!", "RARE DYE!"));
        for (String line : new String[] {"RARE DYE! Sam found Antares Dye", "Sam: RARE DYE! Antares Dye", "WOW! Sam found an Ocean Dye!", "RARE DROP! Dye Recipe"}) assertEquals("", film(line), line);
        for (var film : DropScenes.DYES) assertEquals(film.title(), film("RARE DYE! " + film.title()));
        assertEquals("Antares Dye", DropLog.item("RARE DYE! Antares Dye (+653% \u272f Magic Find)"));
        assertTrue(ChatAlerts.isLoot("RARE DYE! Antares Dye") && !ChatAlerts.isLoot("RARE DYE! Sam found Antares Dye"));
    }

    @Test
    void knowsWhatWentIntoASack() {
        assertEquals("Fallen Star", told("sack {\"item\":\"fallen_star\",\"count\":1,\"source\":\"loot_drop\"}", false));
        assertEquals("Fallen Star", told("drop {\"mob\":\"starfall_star\",\"name\":\"\u00a7dFallen Star\",\"count\":1}", true));
        // Put in or taken out by yourself.
        assertEquals("", told("sack {\"item\":\"fallen_star\",\"count\":1,\"source\":\"other\"}", true));
        assertEquals("", told("sack {\"item\":\"fallen_star\",\"count\":-1,\"source\":\"other\"}", false));
        // Not every core of a slayer, only Orion's rare drops.
        for (String item : new String[] {"stardust", "storm_core", "warden_core"}) assertEquals("", told("sack {\"item\":\"" + item + "\",\"count\":1,\"source\":\"loot_drop\"}", false), item);
        assertEquals("", told("sacks {\"sacks\":{\"fallen_star\":3}}", false));
    }

    private static String told(String line, boolean menu) {
        var film = DropScenes.filmOf(SackFeed.read("[Zenith] " + line), menu, id -> id.replace('_', ' '));
        return film == null ? "" : film.title();
    }

    private static String film(String message) {
        return film(Component.literal(message));
    }

    private static String film(Component message) {
        var film = DropScenes.filmOf(message, "Balthasar");
        return film == null ? "" : film.title();
    }

    @Test
    void knowsWhatYouFound() {
        assertEquals("Warden Heart", film("\u00a7d\u00a7lWOW! \u00a7b[MVP\u00a7c+\u00a7b] Balthasar \u00a7efound a \u00a76Warden Heart \u00a7efrom the Atoned Horror!"));
        assertEquals("Bal", film("WOW! Balthasar found a Bal Pet mining a Crying Obsidian!"));
        assertEquals("Golden Egg", film("WOW! Balthasar found a Golden Egg!"));
        assertEquals("Void Core", film("WORMHOLE! [DRAGON] Balthasar found Void Core!"));
        assertEquals("Soul of the Void", film("\u00a7d\u00a7lWORMHOLE! \u00a7c[DRAGON] Balthasar \u00a7efound a \u00a75Soul of the Void\u00a7e opening a Wormhole Core!"));
        // Somebody else, or somebody who only writes it.
        assertEquals("", film("WOW! [MVP+] Steve found a Warden Heart from the Atoned Horror!"));
        assertEquals("", film("[MVP+] Steve: WOW! Balthasar found a Warden Heart from the Atoned Horror!"));
    }

    @Test
    void anArchfiendDiceGivesItsDyeForASeven() {
        for (String line : new String[] {"\u00a7eYour \u00a76High Class Archfiend Dice \u00a7erolled a \u00a757\u00a7e!", "Your Archfiend Dice rolled a 7! Nice!", "RARE DROP! Archfiend Dye", "WOW! [MVP+] Balthasar found an Archfiend Dye!", "WOW! Balthasar found an Archfiend Dye rolling an Archfiend Dice!"}) assertEquals("Archfiend Dye", film(line), line);
        for (String line : new String[] {"Your High Class Archfiend Dice rolled a 6! Nice! Bonus: +100,000,000 Coins", "Sam: Your Archfiend Dice rolled a 7!", "WOW! Steve found an Archfiend Dye!", "RARE DROP! Archfiend Dice"}) assertEquals("", film(line), line);
    }

    @Test
    void playsOnlyForLegendaryPets() {
        for (String rarity : new String[] {"Common", "Uncommon", "Rare", "Epic"}) assertEquals("", film("RARE DROP! Endermite Pet (" + rarity + ")"));
        assertEquals("", film("\u00a76\u00a7lRARE DROP! \u00a7fEndermite Pet \u00a77(\u00a7fCommon\u00a77) \u00a7b(+331% Magic Find)"));
        assertEquals("Endermite", film("RARE DROP! Endermite Pet (Legendary)"));
        // What is written counts more than the colour.
        assertEquals("Endermite", film("\u00a79RARE DROP! Endermite Pet (Legendary)"));
        assertEquals("Bal", film("PET DROP! \u00a76Bal"));
        assertEquals("", film("PET DROP! \u00a75Bal"));
        assertEquals("", film("WOW! \u00a76Balthasar \u00a7efound a \u00a79Bal Pet \u00a7emining a Crying Obsidian!"));
        assertEquals("Phoenix", film("PET DROP! \u00a75Phoenix"));
        assertEquals("", film(Component.literal("PET DROP! ").append(Component.literal("[Lvl 1] ").withStyle(ChatFormatting.GRAY)).append(Component.literal("Silverfish").withStyle(ChatFormatting.BLUE))));
        assertEquals("Silverfish", film(Component.literal("PET DROP! ").append(Component.literal("Silverfish").withStyle(ChatFormatting.GOLD))));
    }

    @Test
    void everySceneDrawsFromStartToEnd() {
        // The other dyes differ only in their colours.
        for (var film : DropScenes.DYES) assertEquals(4, film.takes().size());
        for (var film : DropScenes.FILMS) assertTrue(film.takes().size() >= 3 && film.takes().size() <= 5, film.title());
        Stream.concat(DropScenes.FILMS.stream(), Stream.of(DropScenes.DYES.getFirst(), DropScenes.DYES.getLast())).parallel().flatMap(film -> film.takes().stream().map(take -> Map.entry(film, take.get()))).forEach(one -> {
            var stage = new Stage();
            DropScene scene = one.getValue();
            String name = one.getKey().title() + " as " + scene.getClass().getSimpleName();
            for (float t = 0; t <= scene.length(); t += 0.15f) {
                stage.begin(427, 240);
                scene.draw(stage, "PET DROP!", t);
                for (var mesh : new Stage.Mesh[] {stage.back, stage.lightBehind, stage.solid, stage.light, stage.text}) {
                    for (int i = 0; i < mesh.size * 8; i++) assertTrue(Float.isFinite(mesh.at[i]), name + " at " + t);
                }
                if (t > 0.8f && t < scene.length() - 1.4f) assertTrue(stage.solid.size > 40, name + " shows nothing at " + t);
            }
            // The game is back to normal at the end.
            stage.begin(427, 240);
            scene.draw(stage, "PET DROP!", scene.length());
            for (int i = 0; i < stage.back.size * 4; i++) assertEquals(0, stage.back.colours[i] >>> 24);
        });
    }

    @Test
    void rollsAnotherFilmEachTime() {
        var random = new Random(1);
        for (int last = -1; last < 4; last++) {
            var seen = new HashSet<Integer>();
            for (int i = 0; i < 200; i++) seen.add(DropScenes.roll(List.of(0, 1, 2, 3), last, random));
            assertEquals(last < 0 ? 4 : 3, seen.size());
            assertTrue(!seen.contains(last) && seen.stream().allMatch(take -> take >= 0 && take < 4));
        }
    }

    @Test
    void leavesOutWhatYouDoNotWant() {
        var phoenix = DropScenes.FILMS.getFirst();
        assertEquals(List.of(0, 1, 2, 3), DropScenes.without(phoenix));
        assertEquals(List.of(3), DropScenes.without(phoenix, List.of("Phoenix 1", "Warden Heart 4"), List.of("Phoenix 2", "Phoenix 3")));
        // The only one left plays again and again.
        assertEquals(3, DropScenes.roll(List.of(3), 3, new Random(1)));
        assertEquals("Warden Heart", DropScenesScreen.name("WardenHeartScene"));
        // Names are what is saved, so no two drops can have the same.
        assertEquals(DropScenes.all().count(), DropScenes.all().map(DropScenes.Film::title).distinct().count());
    }

    @Test
    void headsHaveTheFaceInFront() {
        Voxels head = Textures.head(Textures.JUDGEMENT_CORE, 1);
        int red = 0;
        for (int i = 0; i < head.size; i++) if ((head.colour[i] >> 16 & 255) > 100 && (head.colour[i] >> 8 & 255) < 70) {
            // Its red eye is in the middle of the face and nowhere else.
            assertEquals(3, head.z[i]);
            assertTrue(Math.abs(head.x[i] + 0.5f) < 3 && Math.abs(head.y[i] + 0.5f) < 3);
            red++;
        }
        assertTrue(red >= 4);
    }

    @Test
    void sortsFarCubesFirst() {
        var mesh = new Stage.Mesh();
        for (float depth : new float[] {5, 90, 0, 31}) mesh.quad(0, 0, 0, 1, 1, 1, 1, 0, 0, 0, 0, 0, depth);
        java.util.Arrays.sort(mesh.order, 0, mesh.size);
        assertEquals("[1, 3, 0, 2]", java.util.stream.LongStream.of(mesh.order).limit(4).mapToInt(quad -> (int) quad).boxed().toList().toString());
    }

    @Test
    void scathaTakesAnotherTunnelEachTimeAndEndsClose() {
        for (int game = 0; game < 200; game++) {
            int[] way = new ScathaScene().way;
            for (int i = 1; i < way.length; i++) assertTrue(way[i] != way[i - 1] && way[i] >= 0 && way[i] < 6);
            assertTrue(way[way.length - 1] < 3 && way[way.length - 2] >= 3);
        }
    }
}
