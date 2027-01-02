package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.eclipse.live.Fighter.Strike;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class DungeonRunTest {
    @BeforeAll
    static void loadModels() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** From every floor there is a way down, and nothing stands in it for good. */
    @Test
    void everyFloorHasAWayDown() {
        for (int floor = 1; floor <= 60; floor++) for (int seed = 0; seed < 20; seed++) {
            Maze maze = new Maze(floor, seed);
            boolean[] shut = new boolean[maze.size * maze.size];
            int portal = -1;
            int mobs = 0;
            int books = 0;
            for (Maze.Thing thing : maze.things) {
                assertTrue(maze.isOpen(thing.x, thing.y));
                if (thing.kind == Maze.Kind.PORTAL) portal = thing.y * maze.size + thing.x;
                else if (thing.kind == Maze.Kind.MOBS) mobs++;
                else if (thing.kind == Maze.Kind.BOOK) books++;
                if (thing.kind != Maze.Kind.PORTAL && thing.kind != Maze.Kind.MOBS && thing.kind != Maze.Kind.TORCH) shut[thing.y * maze.size + thing.x] = true;
            }
            assertEquals(Hidden.at(floor) == null ? 0 : 1, maze.things.stream().filter(thing -> thing.kind == Maze.Kind.GATE).count(), "floor " + floor + " seed " + seed);
            assertEquals(Fighter.isBoss(floor) ? 0 : 1, books, "floor " + floor + " seed " + seed);
            assertTrue(mobs > 0, "floor " + floor + " seed " + seed);
            assertTrue(maze.distances(maze.startX, maze.startY)[portal] > 3, "floor " + floor + " seed " + seed);
            assertEquals(maze.things.size(), new Maze(floor, seed).things.size());
            assertFalse(shut[maze.startY * maze.size + maze.startX]);
        }
    }

    private static Fighter hero(int number) {
        return Fighter.hero(Fighter.HEROES.get(number), 1, 1, 0, 0);
    }

    private static Fighter ghoul(double health, double power) {
        return Fighter.mob(new Fighter.Mob("Ghoul", Fighter.PLACES.getFirst().mobs().getFirst().look(), health, power), 1, 2, false);
    }

    /** Always the same blow gets worse and worse, and one against a cover comes back. */
    @Test
    void theyLearnAndCover() {
        Fighter you = hero(0);
        Fighter foe = ghoul(500, 0.1);
        Fight fight = new Fight(new ArrayList<>(List.of(you)), List.of(foe), 0, false, new Random(2), 0);
        int before = you.chance(foe, 1, Strike.SLASH);
        foe.covers = 1;
        fight.strike(1, Strike.SLASH);
        fight.tick(450);
        assertEquals(foe.most, foe.health);
        assertTrue(fight.told.contains("parries"));
        assertEquals(before - 16, you.chance(foe, 1, Strike.SLASH));
        long clock = 450;
        // A smash goes through the cover, as soon as it hits.
        while (!foe.reels) {
            clock = wait(fight, clock);
            if (fight.coinFor != null) fight.call(true);
            if (fight.asks() == null) continue;
            you.heal(1000);
            foe.covers = 0;
            fight.strike(0, Strike.SMASH);
            fight.tick(clock += 450);
        }
        assertEquals(-1, foe.covers);
        // And so it forgot about its head.
        assertEquals(0, foe.wary[1]);
        assertEquals(before + 25, you.chance(foe, 1, Strike.SLASH));
    }

    /** What a blow does that is blocked in time, and one that is blocked too early. */
    @Test
    void aBlockNeedsItsMoment() {
        double[] harm = new double[2];
        for (int early = 0; early < 2; early++) for (int seed = 0; seed < 80; seed++) {
            Fighter you = hero(0);
            you.most = you.health = 1000;
            Fighter foe = ghoul(500, 3);
            Fight fight = new Fight(new ArrayList<>(List.of(you)), List.of(foe), 0, false, new Random(seed), 0);
            fight.pass("");
            long clock = 0;
            while (fight.lands == 0 && clock < 3000) fight.tick(clock += 10);
            if (fight.lands == 0) continue;
            long lands = fight.lands;
            while (clock < lands - (early == 1 ? 400 : 150)) fight.tick(clock += 10);
            fight.block();
            // Once more does not help.
            fight.tick(lands - 20);
            fight.block();
            fight.tick(lands + 10);
            assertEquals(early == 0, foe.reels);
            harm[early] += 1000 - you.health;
        }
        assertTrue(harm[0] * 3 < harm[1], harm[0] + " " + harm[1]);
    }

    /** Three books tell the secret of the place, and it works once on the boss. */
    @Test
    void theBooksKnowHowToHelp() {
        DungeonRun game = new DungeonRun(new Random(3));
        game.descend(1);
        long clock = 0;
        for (int floor = 1; floor <= 4; floor++) {
            Maze.Thing book = game.maze.things.stream().filter(thing -> thing.kind == Maze.Kind.BOOK).findFirst().orElseThrow();
            Maze.Thing portal = game.maze.things.getFirst();
            for (Maze.Thing goal : List.of(book, portal)) {
                for (Maze.Thing thing : game.maze.things) if (thing.kind == Maze.Kind.MOBS) thing.gone = true;
                int[] far = game.maze.around(goal.x, goal.y);
                for (int steps = 0; steps < 500 && !goal.gone && game.sinks < 0; steps++) for (int way = 0; way < 4; way++) {
                    int nx = game.x + Maze.X[way];
                    int ny = game.y + Maze.Y[way];
                    if (!game.maze.isOpen(nx, ny) || isHatch(game, nx, ny) || far[ny * game.maze.size + nx] >= far[game.y * game.maze.size + game.x]) continue;
                    game.step(way);
                    if (game.altar != null) game.bless(0);
                    if (game.meets != null) game.answer(Fate.PILGRIM);
                    break;
                }
            }
            assertEquals(Math.min(3, floor), game.pages);
            game.key(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE);
            game.update(clock += 10);
            assertTrue(game.sinks >= 0);
            game.update(clock += DungeonRun.SINK);
            assertEquals(floor + 1, game.floor);
        }
        Properties saved = new Properties();
        game.save(saved);
        DungeonRun again = new DungeonRun(new Random(9));
        again.load(saved);
        assertEquals(3, again.pages);
        assertEquals(java.util.Arrays.toString(game.secret()), java.util.Arrays.toString(again.secret()));
        // One from before the books.
        saved.setProperty("dungeon.run", saved.getProperty("dungeon.run").replaceAll(";3;[0-9,]*$", ""));
        again.load(saved);
        assertNotNull(again.party);
        assertEquals(0, again.pages);

        Fighter boss = Fighter.mob(Fighter.place(5).boss(), 5, 1, true);
        game.fight = new Fight(game.party, List.of(boss), 0, false, new Random(1), clock);
        int[] keys = {org.lwjgl.glfw.GLFW.GLFW_KEY_UP, org.lwjgl.glfw.GLFW.GLFW_KEY_D, org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN, org.lwjgl.glfw.GLFW.GLFW_KEY_A};
        game.key(keys[(game.secret()[0] + 1) % 4]);
        for (int key : game.secret()) {
            assertTrue(game.fight.trick < 0);
            game.key(keys[key]);
        }
        assertTrue(game.fight.trick >= 0);
        double power = boss.power;
        game.update(clock += Fight.TRICK + 10);
        game.update(clock += 800);
        assertEquals(boss.most - Math.round(boss.most * 0.35), boss.health);
        assertTrue(boss.tricked && !boss.canCover() && boss.power < power);
        assertFalse(game.fight.trick());
    }

    /** Lets the time go on until somebody has to decide. */
    private static long wait(Fight fight, long clock) {
        while (fight.asks() == null && fight.end == null && (fight.coinFor == null || fight.flipped >= 0)) fight.tick(clock += 50);
        return clock;
    }

    @Test
    void limbsComeOff() {
        Fighter foe = ghoul(50, 1);
        Fight fight = new Fight(new ArrayList<>(List.of(hero(0), hero(2))), List.of(foe), 0, false, new Random(4), 0);
        double before = foe.strength();
        int body = fight.team.getFirst().chance(foe, 1, Strike.SLASH);
        long clock = 0;
        // Both arms and the legs.
        for (int part = 2; part <= 4; part++) while (foe.parts[part] > 0) {
            clock = wait(fight, clock);
            if (fight.coinFor != null) fight.call(true);
            else {
                fight.team.forEach(one -> one.heal(1000));
                fight.strike(part, Strike.SLASH);
            }
        }
        assertEquals(java.util.Set.of("right_arm", "left_arm", "legs"), foe.lost());
        assertEquals(before * 0.3, foe.strength(), 1e-9);
        assertFalse(foe.canCharge());
        foe.wary[1] = 0;
        foe.reels = false;
        assertEquals(body + 20, hero(0).chance(foe, 1, Strike.SLASH));
        assertFalse(foe.canCover());
        assertTrue(foe.lives());
        // Without its head it falls, whatever is left of it.
        foe.parts[1] = 0.5;
        while (fight.end == null) {
            clock = wait(fight, clock);
            if (fight.asks() != null) fight.strike(1, Strike.THRUST);
        }
        assertEquals(Fight.End.WON, fight.end);
    }

    @Test
    void theCoinDecides() {
        int lost = 0;
        for (int seed = 0; seed < 60; seed++) {
            Fighter you = hero(0);
            Fighter foe = ghoul(500, 0.1);
            Fight fight = new Fight(new ArrayList<>(List.of(you)), List.of(foe), 0, false, new Random(seed), 0);
            long clock = wait(fight, 0);
            foe.charges = true;
            fight.strike(0, Strike.THRUST);
            clock = wait(fight, clock);
            assertEquals(you, fight.coinFor);
            assertNull(fight.asks());
            fight.call(true);
            clock = wait(fight, clock);
            boolean whole = you.isWhole();
            if (fight.heads) assertTrue(whole);
            if (!whole) lost++;
            assertEquals(!whole, you.bleeds);
            // On guard there is no coin and no loss.
            you.rightArm = you.leftArm = true;
            you.legs = you.eyes = 2;
            foe.charges = true;
            fight.guard();
            wait(fight, clock);
            assertNull(fight.coinFor);
            assertTrue(you.isWhole());
        }
        assertTrue(lost > 15 && lost < 45, "" + lost);
        Fighter one = hero(0);
        List<String> all = new ArrayList<>();
        for (String limb = one.lose(new Random(1)); limb != null; limb = one.lose(new Random(1))) all.add(limb);
        assertEquals(6, all.size());
        assertEquals(0, one.eyes + one.legs);
        for (int i = 0; i < 6; i++) assertNotNull(one.regrow());
        assertTrue(one.isWhole());
        assertNull(one.regrow());
    }

    /** Without eyes nothing gets onto the map, until there is a new one. */
    @Test
    void aBlindOneOnlyListens() {
        DungeonRun game = new DungeonRun(new Random(3));
        game.descend(1);
        game.party.getFirst().eyes = 0;
        assertTrue(game.isBlind());
        java.util.Arrays.fill(game.maze.seen, false);
        for (int i = 0; i < 4; i++) if (game.step(i)) break;
        for (boolean seen : game.maze.seen) assertFalse(seen);
        assertNotNull(game.eye());
        assertFalse(game.isBlind());
        assertTrue(game.maze.seen[game.y * game.maze.size + game.x]);
        assertEquals(1, game.eyes);
    }

    @Test
    void keepsWhatYouHave() {
        // From before there was a map.
        Properties old = new Properties();
        old.setProperty("dungeon.floor", "23");
        old.setProperty("dungeon.level", "17");
        old.setProperty("dungeon.gold", "4321");
        old.setProperty("dungeon.sword", "9");
        old.setProperty("dungeon.potions", "5");
        old.setProperty("dungeon.health", "120");
        DungeonRun game = new DungeonRun(new Random(1));
        game.load(old);
        assertEquals(List.of(17, 4321, 9, 5, 23, 21), List.of(game.level, game.gold, game.sword, game.potions, game.deepest, game.lastStart()));
        assertNull(game.party);
        // In the middle of a floor.
        game.descend(21);
        for (int i = 0; i < 12; i++) game.step(i / 3 % 4);
        game.party.get(1).leftArm = false;
        game.party.getFirst().eyes = 1;
        game.maze.things.getLast().gone = true;
        Properties saved = new Properties();
        game.save(saved);
        DungeonRun again = new DungeonRun(new Random(2));
        again.load(saved);
        assertEquals(List.of(game.x, game.y, game.floor, game.hunger), List.of(again.x, again.y, again.floor, again.hunger));
        assertEquals(game.party.getFirst().health, again.party.getFirst().health);
        assertEquals(1, again.party.getFirst().eyes);
        assertFalse(again.party.get(1).leftArm);
        assertTrue(again.maze.things.getLast().gone);
        // Broken by hand: back to the camp, with everything else.
        for (String broken : List.of("", "x", "21;5;0;0;0;50;0;;0:50:1:1:2:2:0", saved.getProperty("dungeon.run").replace("|", "|99:"))) {
            saved.setProperty("dungeon.run", broken);
            again.load(saved);
            assertNull(again.party);
            assertEquals(4321, again.gold);
        }
    }

    @Test
    void altarsBlessUntilTheCamp() {
        DungeonRun game = new DungeonRun(new Random(3));
        game.descend(1);
        assertEquals(3, game.offers().size());
        Fighter you = game.party.getFirst();
        double most = you.most;
        game.blessed[Blessing.SKIN.ordinal()] = 1;
        game.altar = game.maze.things.stream().filter(thing -> thing.kind == Maze.Kind.ALTAR).findFirst().orElseThrow();
        you.health = 1;
        game.bless(0);
        assertNull(game.altar);
        assertEquals(2, java.util.Arrays.stream(game.blessed).sum());
        assertTrue(you.health >= 1 && (you.most > most || game.blessed[Blessing.PACT.ordinal()] > 0));
        Properties saved = new Properties();
        game.save(saved);
        DungeonRun again = new DungeonRun(new Random(4));
        again.load(saved);
        assertEquals(you.most, again.party.getFirst().most);
        assertTrue(java.util.Arrays.equals(game.blessed, again.blessed));
        // A run from before there were altars.
        saved.setProperty("dungeon.run", saved.getProperty("dungeon.run").replaceAll(";[^;]*$", ""));
        again.load(saved);
        assertEquals(most, again.party.getFirst().most);
        again.descend(1);
        assertEquals(0, java.util.Arrays.stream(again.blessed).sum());
    }

    /** Thorns and poison can end a fight too, and a champion has its trait. */
    @Test
    void thornsAndPoisonKill() {
        for (Blessing how : new Blessing[] {Blessing.THORNS, null}) {
            Fighter you = hero(0);
            you.health = you.most = 1e6;
            Fighter foe = Fighter.champion(Fighter.PLACES.getFirst().mobs().getFirst(), 5, 1, Fighter.Trait.JAGGED);
            Fight fight = new Fight(new ArrayList<>(List.of(you)), List.of(foe), 0, false, new Random(1), 0);
            if (how == null) foe.poison = 50;
            else fight.blessed[how.ordinal()] = 20;
            for (long now = 0; now < 2_000_000 && fight.end == null; now += 100) {
                fight.tick(now);
                if (fight.coinFor != null) fight.call(true);
                if (fight.asks() != null) fight.guard();
            }
            assertEquals(Fight.End.WON, fight.end, "" + how);
            assertTrue(you.bleeds);
        }
    }

    private static Maze.Thing somebody(DungeonRun game) {
        return game.maze.things.stream().filter(thing -> thing.kind == Maze.Kind.NPC).findFirst().orElseThrow();
    }

    /** Everyone's legs count, and whoever runs away from something falls sooner or later, all on one pile. */
    @Test
    void theTeamFallsAsOne() {
        DungeonRun game = new DungeonRun(new Random(3));
        java.util.Arrays.fill(game.stars, 1);
        game.chosen.clear();
        game.chosen.addAll(List.of(1, 2, 3));
        game.descend(1);
        long clock = 5000;
        game.update(clock);
        for (int i = 0; i < 4 && !game.step(i); i++);
        float whole = game.moveShare(clock + 200);
        game.party.get(2).legs = 0;
        game.party.get(3).legs = 1;
        assertEquals(3, game.lostLegs());
        assertTrue(game.moveShare(clock + 200) < whole / 1.5);
        // Nobody behind you, nobody falls.
        for (Maze.Thing thing : game.maze.things) thing.hunts = false;
        for (int i = 0; i < 300; i++) game.step(i % 4);
        assertEquals(-1, game.tripped);
        if (game.fight != null) return;
        int[] far = game.maze.distances(game.x, game.y);
        Maze.Thing mob = game.maze.things.stream().filter(thing -> thing.kind == Maze.Kind.MOBS).findFirst().orElseThrow();
        for (int i = 0; i < far.length; i++) if (far[i] == 4) {
            mob.x = i % game.maze.size;
            mob.y = i / game.maze.size;
        }
        mob.hunts = true;
        for (int i = 0; i < 400 && game.tripped < 0 && game.fight == null; i++) game.step(i % 4);
        assertTrue(game.tripped >= 0);
        game.update(clock += DungeonRun.TRIP);
        Fight fight = game.fight;
        assertTrue(fight.piled);
        for (Fighter one : game.party) one.health = one.most = 1e6;
        assertEquals(1, fight.lies(clock));
        // They strike first, and then everyone stands.
        for (int i = 0; i < 400 && fight.asks() == null && fight.coinFor == null; i++) fight.tick(clock += 50);
        assertFalse(fight.piled);
        assertTrue(game.party.stream().anyMatch(one -> one.health < one.most));
        assertEquals(0, fight.lies(clock + 1000));
    }

    /** The page of every hero has the numbers of the fight, and its show goes on and on. */
    @Test
    void everyHeroShowsWhatTheyCan() {
        assertEquals("13 harm to the torso of every enemy. Never misses.", Fighter.Skill.FIRE.exactly(10, 1.2));
        assertTrue(Fighter.Skill.POISON.exactly(10, 1.5).startsWith("9 harm to the torso of one enemy, and 6 more"));
        Diorama picture = new Diorama();
        picture.size(64, 48);
        DungeonRun game = new DungeonRun(new Random(3));
        long clock = 1;
        for (int i = 0; i < Fighter.HEROES.size(); i++) {
            game.stars[i] = Math.max(1, game.stars[i]);
            Fighter.Skill skill = Fighter.HEROES.get(i).skill();
            game.open(i);
            game.rehearse();
            DungeonRun first = game.show;
            double health = first.fight.foes.stream().mapToDouble(one -> one.health).sum();
            boolean did = false;
            double least = health;
            while (game.show == first) {
                game.update(clock += 50);
                game.rehearse();
                did |= first.fight.told.endsWith(skill.label + "!");
                if (first.fight.turn == 0) least = first.fight.foes.stream().mapToDouble(one -> one.health).sum();
                if (clock % 20 == 1) DungeonScene.fight(picture, game.show, clock, null);
                assertTrue(clock < 20_000 * (i + 1), skill.label);
            }
            assertTrue(did, skill.label);
            assertNull(first.fight.end);
            if (skill.helps()) assertEquals(health, least, skill.label);
            if (skill == Fighter.Skill.NOVA) assertTrue(least < health);
        }
        assertNull(game.party);
        assertEquals(0, game.gold);
    }

    /** What you do with people counts, and the story ends at the bottom like you were. */
    @Test
    void theStoryEndsLikeYouWere() {
        assertEquals(Fate.WANDERER, Fate.of(new int[] {4, 0, 0, 0, 0}));
        assertEquals(Fate.PILGRIM, Fate.of(new int[] {4, 0, 0, 5, 0}));
        assertEquals(Fate.WANDERER, Fate.of(new int[] {5, 0, 0, 5, 0}));
        DungeonRun game = new DungeonRun(new Random(3));
        game.descend(1);
        game.chosen.clear();
        // Somebody to bring to the way down, who does not fight.
        game.meets = somebody(game);
        game.answer(Fate.SAVIOUR);
        assertTrue(game.party.getLast().isGuest());
        assertEquals(0, game.did[0]);
        Properties saved = new Properties();
        game.save(saved);
        DungeonRun again = new DungeonRun(new Random(4));
        again.load(saved);
        assertTrue(again.party.getLast().isGuest());
        assertEquals(game.party.getLast().npc, again.party.getLast().npc);
        game.sinks = 0;
        game.update(DungeonRun.SINK);
        assertEquals(2, game.floor);
        assertEquals(1, game.did[0]);
        assertTrue(game.party.stream().noneMatch(Fighter::isGuest));
        // One who fights costs gold, and hypnosis needs a mage.
        game.gold = 0;
        game.meets = somebody(game);
        assertFalse(game.can(Fate.CAPTAIN) || game.can(Fate.PUPPETEER));
        game.answer(Fate.CAPTAIN);
        assertNotNull(game.meets);
        game.gold = game.recruitCost();
        game.answer(Fate.CAPTAIN);
        assertEquals(0, game.gold);
        int team = game.party.size();
        game.endings.add(Fate.PUPPETEER);
        somebody(game).gone = false;
        game.meets = somebody(game);
        game.answer(Fate.PUPPETEER);
        assertEquals(team, game.party.size());
        assertEquals(Fate.PUPPETEER, game.party.getLast().bond);
        // Whoever follows you freely runs away from a murderer, and the hypnotised can not.
        somebody(game).gone = false;
        game.meets = somebody(game);
        game.answer(Fate.BUTCHER);
        assertEquals(Fate.PUPPETEER, game.party.getLast().bond);
        long clock = DungeonRun.SINK;
        game.fight.foes.getFirst().health = 1;
        for (int i = 0; i < 4000 && game.fight != null; i++) {
            game.party.forEach(one -> one.health = one.most);
            game.update(clock += 50);
            if (game.fight != null) decide(game, new Random(i));
        }
        assertEquals(1, game.did[Fate.BUTCHER.ordinal()]);
        // The bottom.
        game.leave();
        game.story[Fate.BUTCHER.ordinal()] = 9;
        game.descend(DungeonRun.BOTTOM);
        game.update(clock += 5000);
        Maze.Thing boss = game.maze.things.stream().filter(thing -> thing.kind == Maze.Kind.MOBS).findFirst().orElseThrow();
        boss.next = Long.MAX_VALUE;
        boss.x = game.x;
        boss.y = game.y - 1;
        game.step(0);
        assertEquals(Fate.BUTCHER.helps + ".", game.fight.told);
        game.fight.foes.getFirst().health = 1;
        for (int i = 0; i < 4000 && game.ending == null; i++) {
            game.party.forEach(one -> one.health = one.most = 1e9);
            game.update(clock += 50);
            if (game.fight != null) decide(game, new Random(i));
        }
        assertEquals(Fate.BUTCHER, game.ending);
        assertEquals(0, java.util.Arrays.stream(game.story).sum());
        game.save(saved);
        again.load(saved);
        assertEquals(game.endings, again.endings);
        assertTrue(java.util.Arrays.equals(game.did, again.did));
    }

    /** What happens in a fight and on the way counts, each thing once. */
    @Test
    void secretsGiveAnEyeOnce() {
        DungeonRun game = new DungeonRun(new Random(3));
        game.descend(1);
        int eyes = game.eyes;
        int wall = 0;
        while (game.maze.isOpen(game.x + Maze.X[wall], game.y + Maze.Y[wall])) if (++wall == 4) {
            game.step(wall = 0);
        }
        for (int i = 1; i <= 25; i++) {
            game.update(i * 500);
            game.fight = null;
            game.altar = null;
            game.step(wall);
        }
        assertEquals(java.util.Set.of(Deed.WALL), game.deeds);
        assertEquals(eyes + 1, game.eyes);
        // No limbs left, and it still lives. Then it loses its head.
        Fighter foe = ghoul(1, 0);
        foe.parts[2] = foe.parts[3] = foe.parts[4] = foe.parts[1] = 0.5;
        Fight fight = new Fight(new ArrayList<>(List.of(hero(0))), List.of(foe), 0, false, new Random(1), 0);
        long clock = 0;
        for (int part : new int[] {2, 3, 4, 1}) {
            while (foe.parts[part] > 0 && fight.end == null) {
                clock = wait(fight, clock);
                foe.health = foe.most;
                fight.team.getFirst().health = fight.team.getFirst().most;
                if (fight.coinFor != null) fight.call(true);
                else if (fight.asks() != null) fight.strike(part, Strike.THRUST);
                for (int i = 0; i < 20; i++) fight.tick(clock += 50);
            }
        }
        assertTrue(fight.did.containsAll(List.of(Deed.KNIGHT, Deed.HEAD)), "" + fight.did);
        game.fight = fight;
        game.update(clock);
        assertEquals(eyes + 1 + fight.did.size(), game.eyes);
        Properties saved = new Properties();
        game.fight = null;
        game.save(saved);
        DungeonRun again = new DungeonRun(new Random(4));
        again.load(saved);
        assertEquals(game.deeds, again.deeds);
    }

    /** The dead stand up again, and the eclipse holds everyone. */
    @Test
    void theRarestHeroesHelp() {
        for (Fighter.Skill skill : List.of(Fighter.Skill.RESURRECT, Fighter.Skill.ECLIPSE)) {
            Fighter.Hero hero = Fighter.HEROES.stream().filter(each -> each.skill() == skill).findFirst().orElseThrow();
            Fighter you = hero(0);
            Fighter friend = hero(1);
            friend.health = 0;
            Fight fight = new Fight(new ArrayList<>(List.of(you, friend, Fighter.hero(hero, 1, 1, 0, 0))), List.of(ghoul(50, 1), ghoul(50, 1)), 0, false, new Random(1), 0);
            fight.guard();
            long clock = wait(fight, 0);
            fight.skill();
            fight.tick(clock + 500);
            assertEquals(skill == Fighter.Skill.RESURRECT, friend.lives());
            assertEquals(skill == Fighter.Skill.ECLIPSE, fight.foes.stream().allMatch(foe -> foe.stunned && foe.health < foe.most));
        }
    }

    @Test
    void eyesCallHeroes() {
        DungeonRun game = new DungeonRun(new Random(1));
        game.eyes = 2000;
        for (int i = 0; i < 2000; i++) assertTrue(game.stars[game.summon()] <= 5);
        assertEquals(0, game.eyes);
        assertEquals(3, game.chosen.size());
        for (int stars : game.stars) assertTrue(stars > 0, java.util.Arrays.toString(game.stars));
        if (!game.chosen.contains(15)) game.choose(15);
        assertTrue(game.chosen.contains(15) && game.chosen.size() == 3);
        assertEquals(100, java.util.Arrays.stream(Fighter.Rarity.values()).mapToDouble(rarity -> rarity.chance).sum(), 1e-9);
    }

    /** Somebody who plays well and spends their gold gets deeper with every try, but not to the end of the world. */
    @Test
    void theDungeonCanBePlayed() {
        DungeonRun game = new DungeonRun(new Random(5));
        Random random = new Random(6);
        long clock = 0;
        List<Integer> floors = new ArrayList<>();
        java.util.Set<Long> trips = new java.util.HashSet<>();
        int piles = 0;
        for (int run = 0; run < 40; run++) {
            while (game.eyes > 0) game.summon();
            game.chosen.clear();
            java.util.stream.IntStream.range(1, game.stars.length).filter(i -> game.stars[i] > 0).boxed().sorted(java.util.Comparator.comparing(i -> -Fighter.HEROES.get(i).power() - 0.1 * game.stars[i])).limit(3).forEach(game.chosen::add);
            while (true) {
                if (game.sword <= game.armour ? game.pay(game.swordCost()) : false) game.sword++;
                else if (game.sword > game.armour && game.pay(game.armourCost())) game.armour++;
                else break;
            }
            if (!game.keepsakes.isEmpty()) game.worn = List.copyOf(game.keepsakes).get(random.nextInt(game.keepsakes.size()));
            game.descend(game.lastStart());
            int turns = 0;
            while (game.party != null && turns++ < 60_000) {
                game.update(clock += 60);
                if (game.party == null) break;
                // Closes the book that was just found.
                if (game.fight == null) game.key(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE);
                if (game.altar != null) game.bless(random.nextInt(3));
                if (game.meets != null) {
                    Fate fate = Fate.values()[random.nextInt(game.did.length)];
                    if (game.can(fate)) game.answer(fate);
                    continue;
                }
                if (game.tripped >= 0 && trips.add(game.tripped)) piles++;
                assertTrue(game.party.getFirst().lives() || game.fight != null);
                if (game.fight != null) {
                    decide(game, random);
                    continue;
                }
                if (game.party.stream().anyMatch(one -> one.health < one.most / 2)) game.drink();
                game.bandage();
                game.eat();
                if (turns % 4 != 0 || game.sinks >= 0 || game.tripped >= 0) continue;
                // To the nearest thing, and down at last.
                int[] far = game.maze.around(game.x, game.y);
                Maze.Thing goal = game.maze.things.stream().filter(thing -> !thing.gone && thing.kind != Maze.Kind.TORCH && !isHatch(game, thing.x, thing.y) && far[thing.y * game.maze.size + thing.x] > 0)
                    .min(java.util.Comparator.comparingInt(thing -> far[thing.y * game.maze.size + thing.x] + (thing.kind == Maze.Kind.PORTAL ? 1000 : 0))).orElseThrow();
                int[] back = game.maze.around(goal.x, goal.y);
                for (int way = 0; way < 4; way++) {
                    int nx = game.x + Maze.X[way];
                    int ny = game.y + Maze.Y[way];
                    if (!game.maze.isOpen(nx, ny) || isHatch(game, nx, ny) || back[ny * game.maze.size + nx] >= back[game.y * game.maze.size + game.x]) continue;
                    game.step(way);
                    break;
                }
            }
            assertTrue(turns < 60_000, "stuck on floor " + game.floor + " " + game.hidden + " at " + game.x + "," + game.y + " " + (game.fight == null ? "walking" : game.fight.told + game.fight.foes.getFirst().health) + " " + (game.maze == null ? "" : game.maze.things.stream().filter(thing -> !thing.gone && thing.kind != Maze.Kind.TORCH).map(thing -> thing.kind + " " + thing.x + "," + thing.y).toList()));
            assertTrue(game.gold >= 0 && game.potions >= 0);
            floors.add(game.floor);
        }
        System.out.println("secret floors " + game.cleared + ", keepsakes " + game.keepsakes);
        System.out.println(game.deeds.size() + " secrets " + game.deeds);
        System.out.println("people " + java.util.Arrays.toString(game.did) + ", endings " + game.endings + ", piles " + piles);
        System.out.println("floors of 40 runs " + floors + ", level " + game.level + ", sword " + game.sword);
        assertTrue(floors.getFirst() < 16 && game.deepest > 12 && game.deepest < 200, floors.toString());
    }

    private static Maze.Thing hatchOf(DungeonRun game) {
        return game.maze.things.stream().filter(thing -> thing.kind == Maze.Kind.GATE).findFirst().orElseThrow();
    }

    /** A hatch or a way down that stays shut. There is always a way around it. */
    private static boolean isHatch(DungeonRun game, int x, int y) {
        Maze.Thing thing = game.maze.at(x, y);
        return thing != null && (thing.kind == Maze.Kind.GATE && game.shut() != null || thing.kind == Maze.Kind.PORTAL && game.isShut());
    }

    @Test
    void thereAreAHundredFloors() {
        assertEquals(100, DungeonRun.BOTTOM);
        assertEquals(Fighter.PLACES.size(), DungeonRun.SECRETS.size());
        assertEquals("The Eclipse", Fighter.place(100).boss().name());
        // All the backs of the books that have to name somebody do so.
        for (Hidden hidden : Hidden.values()) if (!hidden.heroes.isEmpty()) assertFalse(DungeonRun.SECRETS.get((hidden.floor - 1) / Fighter.FLOORS_EACH).back().isEmpty());
        // Three heads can be cut, and without its legs an animal is easy to hit.
        for (String name : List.of("Fenrir", "The Eclipse")) {
            Fighter boss = Fighter.mob(Fighter.PLACES.stream().map(Fighter.Place::boss).filter(one -> one.name().equals(name)).findFirst().orElseThrow(), 50, 1, true);
            double strong = boss.strength();
            assertTrue(boss.canCharge());
            for (int i = 2; i < boss.parts.length; i++) boss.parts[i] = 0;
            assertTrue(boss.strength() < strong && !boss.canCharge(), name);
        }
    }

    /** Every secret floor can be reached in its own way only, has its guardian before the way down, and leads to the next floor. */
    @Test
    void everyHatchOpens() {
        for (Hidden hidden : Hidden.values()) {
            String name = hidden.place.name();
            assertEquals(hidden, Hidden.at(hidden.floor + Hidden.EVERY));
            assertEquals(Fighter.isBoss(hidden.floor), !hidden.heroes.isEmpty(), name);
            DungeonRun game = new DungeonRun(new Random(7));
            java.util.Arrays.fill(game.stars, 1);
            game.chosen.clear();
            game.chosen.addAll(hidden.heroes);
            game.worn = hidden.wants;
            if (hidden.wants != null) game.keepsakes.add(hidden.wants);
            game.descend(hidden.floor);
            double most = game.party.getFirst().most;
            Maze.Thing hatch = hatchOf(game);
            if (!hidden.heroes.isEmpty()) {
                assertTrue(game.shut().startsWith("Sealed"), name);
                for (Maze.Thing thing : game.maze.things) if (thing.kind == Maze.Kind.MOBS) thing.gone = true;
                game.pages = 2;
                assertTrue(game.shut().contains("2 of 3"), name);
                game.pages = 3;
                game.party.getLast().health = 0;
                assertEquals(hidden.closed, game.shut());
                game.party.getLast().health = 1;
            } else if (hidden == Hidden.UNSEEN) {
                assertEquals(hidden.closed, game.shut());
                game.party.getFirst().eyes = 0;
            } else {
                game.worn = null;
                assertEquals(hidden.closed, game.shut());
                game.worn = hidden.wants;
                assertEquals(1, game.blessed[hidden.wants.gives.ordinal()]);
            }
            assertNull(game.shut(), name);
            game.x = hatch.x;
            game.y = hatch.y;
            game.sinks = 0;
            game.update(DungeonRun.SINK);
            assertEquals(hidden, game.hidden);
            assertEquals(hidden.floor, game.floor);
            assertEquals(2, game.party.getFirst().eyes);
            assertTrue(game.isShut());
            assertTrue(game.maze.things.stream().filter(thing -> thing.kind == Maze.Kind.CHEST).count() >= hidden.chests, name);
            Properties saved = new Properties();
            game.save(saved);
            DungeonRun again = new DungeonRun(new Random(8));
            again.load(saved);
            assertEquals(List.of(hidden, game.keepsakes), List.of(again.hidden, again.keepsakes));
            assertEquals(game.worn, again.worn);
            assertEquals(game.maze.things.size(), again.maze.things.size());
            // The guardian falls, with no help from the books.
            Maze.Thing guardian = game.maze.things.stream().filter(thing -> thing.kind == Maze.Kind.MOBS && thing.mobs.length == 0).findFirst().orElseThrow();
            for (Maze.Thing thing : game.maze.things) if (thing != guardian && thing.kind != Maze.Kind.PORTAL) thing.gone = true;
            guardian.next = Long.MAX_VALUE;
            long clock = DungeonRun.SINK;
            for (int way = 0; way < 4; way++) {
                int nx = guardian.x + Maze.X[way];
                int ny = guardian.y + Maze.Y[way];
                if (game.fight != null || !game.maze.isOpen(nx, ny) || game.maze.at(nx, ny) != null) continue;
                game.x = nx;
                game.y = ny;
                game.step(way + 2 & 3);
            }
            for (int i = 0; i < 20_000 && !guardian.gone; i++) {
                game.party.forEach(one -> one.health = one.most = 1e9);
                game.update(clock += 50);
                if (game.fight == null) continue;
                assertTrue(game.fight.foes.getFirst().tricked);
                game.fight.foes.getFirst().health = Math.min(1, game.fight.foes.getFirst().health);
                decide(game, new Random(i));
            }
            assertEquals(java.util.Set.of(hidden), game.cleared);
            assertFalse(game.isShut());
            assertNull(game.ending);
            assertFalse(game.deeds.contains(Deed.STRONG));
            game.x = game.maze.things.getFirst().x;
            game.y = game.maze.things.getFirst().y;
            game.sinks = clock;
            game.update(clock + DungeonRun.SINK);
            assertNull(game.hidden);
            assertEquals(hidden.floor + 1, game.floor);
            game.save(saved);
            again.load(saved);
            assertEquals(game.cleared, again.cleared);
            // For good.
            game.level = 1;
            game.descend(hidden.floor);
            assertEquals(most * 1.02, game.party.getFirst().most, 1.1, name);
        }
    }

    /** Nothing in the secret floors stands in the way either, and there is always a guardian. */
    @Test
    void secretFloorsHaveAWayDown() {
        for (Hidden hidden : Hidden.values()) for (int seed = 0; seed < 40; seed++) {
            Maze maze = new Maze(hidden.floor, seed, hidden);
            assertEquals(1, maze.things.stream().filter(thing -> thing.kind == Maze.Kind.MOBS && thing.mobs.length == 0).count());
            Maze.Thing portal = maze.things.getFirst();
            assertEquals(Maze.Kind.PORTAL, portal.kind);
            assertTrue(maze.distances(maze.startX, maze.startY)[portal.y * maze.size + portal.x] > 3);
            for (Maze.Thing thing : maze.things) for (int mob : thing.mobs) assertTrue(mob < hidden.place.mobs().size());
        }
    }

    private static void decide(DungeonRun game, Random random) {
        Fight fight = game.fight;
        if (fight.coinFor != null) fight.call(random.nextBoolean());
        Fighter one = fight.asks();
        if (one == null) return;
        String drunk = game.party.stream().anyMatch(each -> each.lives() && each.health < each.most * 0.3) ? game.drink() : null;
        if (drunk != null) {
            fight.pass(drunk);
            return;
        }
        Fighter foe = fight.foes.get(fight.aim);
        if (foe.charges && random.nextInt(3) > 0) fight.guard();
        else if (one.waits == 0) fight.skill();
        else if (foe.covers >= 0 && random.nextBoolean()) fight.strike(foe.covers, Strike.SMASH);
        else fight.strike(foe.parts.length > 1 && foe.covers != 1 && one.chance(foe, 1, Strike.SLASH) > 60 ? 1 : 0, foe.covers == 0 ? Strike.THRUST : Strike.SLASH);
    }

    /** Every place, everyone in it and every hero can be drawn, both ways. */
    @Test
    void everythingHasAPicture() {
        Diorama picture = new Diorama();
        picture.size(64, 48);
        for (int i = 0; i < Fighter.HEROES.size(); i++) DungeonScene.summon(picture, Fighter.HEROES.get(i).look(), 0xFFFFFF, 1000 + 100 * i, i);
        for (Npc npc : Npc.values()) DungeonScene.summon(picture, npc.hero.look(), 0xFFFFFF, 1500, 1);
        for (Hidden hidden : Hidden.values()) {
            DungeonRun game = new DungeonRun(new Random(2));
            game.descend(hidden.floor);
            for (boolean open : new boolean[] {false, true}) {
                if (open) {
                    game.worn = hidden.wants;
                    game.party.getFirst().eyes = 1;
                }
                game.firstPerson = open;
                Maze.Thing hatch = hatchOf(game);
                game.x = game.fromX = hatch.x;
                game.y = game.fromY = hatch.y;
                game.maze.look(game.x, game.y);
                DungeonScene.walk(picture, game, 5000);
            }
            game.sinks = 5000;
            game.update(5000 + DungeonRun.SINK);
            assertEquals(hidden, game.hidden);
            DungeonScene.walk(picture, game, 9000);
            for (Fighter.Mob mob : java.util.stream.Stream.concat(hidden.place.mobs().stream(), java.util.stream.Stream.of(hidden.place.boss())).toList()) {
                game.fight = new Fight(game.party, List.of(Fighter.mob(mob, 5, 1, mob == hidden.place.boss())), 0, false, new Random(1), 9000);
                DungeonScene.fight(picture, game, 11_000, null);
            }
            picture.paint();
        }
        for (int floor = 1; floor <= DungeonRun.BOTTOM; floor++) {
            DungeonRun game = new DungeonRun(new Random(floor));
            game.chosen.clear();
            for (int i = 0; i < 3; i++) game.chosen.add(1 + (floor * 3 + i) % (Fighter.HEROES.size() - 1));
            game.descend(floor);
            game.firstPerson = floor % 2 == 0;
            DungeonScene.walk(picture, game, 5000);
            picture.paint();
            var foes = new ArrayList<Fighter>();
            Fighter.Place place = Fighter.place(floor);
            if (Fighter.isBoss(floor)) foes.add(Fighter.mob(place.boss(), floor, 1, true));
            else foes.add(Fighter.mob(place.mobs().get(floor % 5 % place.mobs().size()), floor, 1, false));
            game.fight = new Fight(game.party, foes, 0, false, new Random(1), 1000);
            for (Fighter one : game.party) for (int i = 0; i < 6; i++) one.lose(new Random(i));
            for (int part = 0; part < foes.getFirst().parts.length; part++) {
                String id = foes.getFirst().plan.parts.get(part).id();
                DungeonScene.fight(picture, game, 1300, foes.getFirst().parts.length > 1 ? id : null);
                if (part > 0) foes.getFirst().parts[part] = 0;
            }
            // Every way to strike, for both sides, and what the books tell.
            for (Fighter.Move move : Fighter.Move.values()) for (Fighter one : List.of(foes.getFirst(), game.party.getFirst())) {
                one.struck = 2000;
                one.takes = 400;
                one.move = move;
                one.goal = one == foes.getFirst() ? game.party.getFirst() : foes.getFirst();
                for (int time = 2100; time < 2900; time += 150) DungeonScene.fight(picture, game, time, null);
            }
            if (Fighter.isBoss(floor)) {
                game.fight.trick = 3000;
                for (int time = 3000; time < 3000 + Fight.TRICK; time += 200) DungeonScene.fight(picture, game, time, null);
                game.fight.trick = -1;
            }
            game.fight.skill();
            DungeonScene.fight(picture, game, 1400, null);
            picture.paint();
        }
    }
}
