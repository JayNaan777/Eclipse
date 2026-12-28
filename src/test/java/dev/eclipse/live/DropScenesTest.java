package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        DropScenes.FILMS.parallelStream().forEach(film -> {
            var stage = new Stage();
            DropScene scene = film.make().get();
            for (float t = 0; t <= scene.length(); t += 0.05f) {
                stage.begin(427, 240);
                scene.draw(stage, "PET DROP!", t);
                for (var mesh : new Stage.Mesh[] {stage.back, stage.lightBehind, stage.solid, stage.light, stage.text}) {
                    for (int i = 0; i < mesh.size * 8; i++) assertTrue(Float.isFinite(mesh.at[i]), film.title() + " at " + t);
                }
                if (t > 0.8f && t < scene.length() - 1.4f) assertTrue(stage.solid.size > 40, film.title() + " shows nothing at " + t);
            }
            // The game is back to normal at the end.
            stage.begin(427, 240);
            scene.draw(stage, "PET DROP!", scene.length());
            for (int i = 0; i < stage.back.size * 4; i++) assertEquals(0, stage.back.colours[i] >>> 24);
        });
    }

    @Test
    void longFilmsGoFaster() {
        assertEquals(12, DropScenes.at(4, 12, 4), 0.001f);
        assertEquals(1.5f, DropScenes.at(1, 6, 4), 0.001f);
        // A short one is not slowed down.
        assertEquals(1, DropScenes.at(1, 3, 4), 0.001f);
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
