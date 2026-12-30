package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class SightingsTest {
    @Test
    void knowsWhenYouLeaveTheWormhole() {
        Sightings sightings = new Sightings(null, null);
        for (String area : new String[] {"The End", "The End", "Wormhole Cave", "", "", "", "Wormhole Cave", "The End"}) assertFalse(sightings.left(area), area);
        assertTrue(sightings.left("The End"));
        assertFalse(sightings.left("The End"));
    }

    @Test
    void readsNameTags() {
        assertTrue(Sightings.isWaiting("§eRIGHT-CLICK to search"));
        assertFalse(Sightings.isWaiting("Umber Corpse (searched)"));
        assertEquals("Umber Corpse", Sightings.corpse("right-click to search\n☠ Umber Corpse"));
        assertTrue(Sightings.isCore("§d§lWORMHOLE CORE"));
        assertFalse(Sightings.isCore("Wormhole"));
        assertTrue(Sightings.isTendril("[Lv25] lirdneT etaG 10/10") && Sightings.isTendril("[Lv25] Gate Tendril 3/10"));
        assertTrue(Sightings.isOpen("Wormhole\nStep in! Closes in 20s"));
        assertEquals("Star 3/7", Sightings.star("§d✦ Fallen Star §73/7\n§7Mine it with your §dOrion pick".replaceAll("§.", "")));
        assertEquals("", Sightings.star("Alex's ✦ Fallen Star 3/7"));
        assertEquals("", Sightings.star("✦ Fallen Star"));
        assertTrue(OrionTexts.isTitle("§d§lCONSTELLATION COMPLETE"));
        assertFalse(OrionTexts.isTitle("LEVEL UP"));
        assertTrue(OrionTexts.isBoss("§7has woken from the stars"));
        for (String dash : new String[] {"-", "–", "—"}) assertTrue(OrionTexts.isBoss("§7Asterion, the Starborn Minotaur " + dash + " Phase II of III"));
        assertFalse(OrionTexts.isBoss("Right-click your pick to read the sky again"));
        assertFalse(OrionTexts.isBoss(""));
    }

    @Test
    void saysWhoSpawnedOphion() {
        for (String title : List.of("§5§lOPHION", "OPHION SLAIN")) assertTrue(OrionTexts.isOphion(title), title);
        for (String title : List.of("OPHION DROP", "DRACO", "")) assertFalse(OrionTexts.isOphion(title), title);
        assertEquals("Alex spawned Ophion", OrionTexts.spawned("§d✦ §5§lOPHION! §7Alex's constellation woke §5Ophion, the World Serpent§7.", "Me"));
        assertEquals("Alex spawned Ophion", OrionTexts.spawned("\n✦ OPHION, THE WORLD SERPENT descends at [VIP] Alex's call! Only a Legendary Ladon or better can hurt it.", "Me"));
        assertEquals("Me spawned Ophion", OrionTexts.spawned("✦ OPHION! Your constellation woke Ophion, the World Serpent.", "Me"));
        for (String line : List.of("Sam: ✦ OPHION! Alex's constellation woke Ophion", "✦ OPHION, THE WORLD SERPENT HAS FALLEN!", "✦ Alex's star woke Draco!")) assertEquals("", OrionTexts.spawned(line, "Me"), line);
    }

    @Test
    void hidesTheChatOfOrion() {
        var lines = Map.of(
            ".sky", List.of("✦ You read the night sky. A constellation of 8 stars falls around you."),
            ".failed", List.of("A starfall needs at least 25 open end stone you can walk to, 8 to 22 blocks around you. Find a wider patch and try again.", "Stars only fall below Y 27. Head lower and read the sky again.", "Defeat Talos, the Bronze Sentinel before you read the sky again.", "✦ Defeat Draco before you read the sky again!"),
            ".next", List.of("§d✦ §7Star §e1/8 §7- §e11m §7away", "✦ Star 5/8 – 16m away"),
            ".cracks", List.of("§d✦ §7The star cracks open: §aSpartoi Hoplite§7! x3"),
            ".erupts", List.of("✦ Alex's star woke Typhon, Father of Monsters!", "✦ Your star woke Draco, the Starbound Wyrm!", "✦ Talos, the Bronze Sentinel erupts from the star!", "§d✦ §5§lAsterion, the Starborn Minotaur §7erupts from the star!"),
            ".held", List.of("✦ The star held 2x Ariadne's Thread and 1,012x Stardust."),
            ".bonus", List.of("✦ BONUS! Talos, the Bronze Sentinel also dropped 2x Talos Ichor."),
            ".ophion", List.of("✦ OPHION, THE WORLD SERPENT HAS FALLEN! Your damage: 12.3M (4.5%)", "✦ OPHION! Alex's constellation woke Ophion, the World Serpent. Anyone with a Legendary Ladon or better can fight it.", "✦ OPHION, THE WORLD SERPENT descends at Alex's call! Only a Legendary Ladon or better can hurt it. The top 5 damage dealers with at least 1%, and whoever woke it, share the hoard. It leaves after 10 minutes."),
            ".defeated", List.of("✦ You defeated Scorpius!"),
            ".tips", """
                Monsters of myth take only 40% damage from your weapon and 5% from its magic. Orion swords strike them at full force and more. x2
                The Lernaean Hydra is shielded by its heads. Cut a head, then stand on the stump to sear it.
                The Hydra grows two more heads and spits acid. Stumps now regrow in 5 seconds.
                The immortal head rises. It leaves no stump, and the Hydra is shielded while it lives.
                A head falls! Sear the stump before two grow back.
                You sear the stump shut.
                Scorpius' stings stack venom. Dodge its tail strike: it stacks three at once.
                Scorpius’ stings stack venom. Dodge its tail strike: it stacks three at once.
                Scorpius digs in. Watch the ground for where it bursts out.
                Scorpius goes for the kill and its stings stack twice as fast. Its shell cracks (x1.5 damage).
                Asterion raises the Labyrinth. Lure his charge into a pillar to stun him, and get behind his cleave.
                Asterion takes up the bronze guard of King Minos.
                From the front he takes 40% damage. Strike his back for 160%.
                The Labyrinth swallows the light. Stay near Ariadne's spool or lose your way.
                Typhon calls the storm. Keep moving: the lightning follows you.
                Typhon summons the hurricane. It drags you in: get out of the slam.
                Typhon wakes Etna. Fire rains from the sky.
                Typhon calls his children! Kill them to break his guard.
                Typhon, Father of Monsters calls its servants. It takes 90% less damage until they fall.
                Draco takes the sky. It is vulnerable when it lands. Its star shards burst in a cross.
                Edasich wakes: shards fall in waves of four and Draco flies less.
                Altais wakes: Draco lands and sweeps its tail all the way round. Jump the tail or outrun it.
                Thuban, the pole star, wakes in Draco's eye. Look away when it flares!
                Draco lands! (x1.5 damage)
                The Nemean Lion's hide turns aside arrows and magic. Only blades cut it. Jump over its roar.
                The Nemean Lion drags you into its cave. It strikes from the dark.
                The Nemean Lion is dragged into the light and pounces three times.
                Dodge a pounce and it is winded (x2.5 damage).
                Antares, the red heart, beats above Scorpius. Stand still when it beats.
                Python of Delphi speaks in prophecy. Only the green circle is safe. Leave its coils through the gap.
                The Delphic fumes rise. Python speaks two prophecies at once: stand where they meet.
                Its spokes now turn on their own.
                The Chimera's lion head breathes fire, and sweeps it. Stay out of the flames.
                The Chimera's goat head wakes. It tosses you skyward and bleats you away.
                All three heads wake and take turns: fire, goat, serpent. Don't stand behind it.
                Talos guards Crete. He hurls boulders, glows before a heat pulse, and runs a lap around you.
                Talos pulls the nail from his heel and his ichor runs red hot.
                Stay off him, and strike when the nail glows. He now runs two laps.
                """.lines().toList());
        lines.forEach((which, texts) -> texts.forEach(line -> lines.keySet().forEach(other -> assertEquals(which.equals(other), OrionTexts.hides(Set.of(other), line), line))));
        assertTrue(OrionTexts.hides(lines.keySet(), "Talos pulls the nail from his heel.\n§eStay off him, and strike when the nail glows."));
        for (String line : List.of("CRAZY RARE DROP! Antares", "Sam: ✦ The star held 9x Storm Core and 9x Stardust.", "[VIP] Sam: Scorpius digs in.", "Sam: Stars only fall below Y 27.", "Sam: Defeat Draco before you read the sky again", "Sam: my star woke Typhon!", "RARE DROP! Antares, the red heart", "Sam: Draco lands!", "Sam: Typhon calls its servants. It takes 90% less damage", "BONUS! You received 2x Stardust!", "You defeated x!", "✦ You defeated Talos!\nYour reward", "")) assertFalse(OrionTexts.hides(lines.keySet(), line), line);
        assertTrue(Sightings.isProtector("[Lv100] Endstone Protector 5M❤"));
        assertFalse(Sightings.isProtector("[Lvl 100] Endstone Protector"));
        assertFalse(Sightings.isProtector("Alex's Endstone Protector"));
        for (String boss : List.of("The Warden", "☠ The Warden 5M❤", "[Lv100] Warden 300M/300M❤")) assertTrue(Sightings.isWarden(boss), boss);
        for (String other : List.of("Warden Core", "[Lvl 100] Warden 5❤", "Alex's Warden 5❤", "Warden Altar", "")) assertFalse(Sightings.isWarden(other), other);
    }
}
