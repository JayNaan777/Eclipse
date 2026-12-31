package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
            for (Maze.Thing thing : maze.things) {
                assertTrue(maze.isOpen(thing.x, thing.y));
                if (thing.kind == Maze.Kind.PORTAL) portal = thing.y * maze.size + thing.x;
                else if (thing.kind == Maze.Kind.MOBS) mobs++;
                else if (thing.kind != Maze.Kind.TORCH) shut[thing.y * maze.size + thing.x] = true;
            }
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
        int body = fight.team.getFirst().chance(foe, 1);
        long clock = 0;
        // Both arms and the legs.
        for (int part = 2; part <= 4; part++) while (foe.parts[part] > 0) {
            clock = wait(fight, clock);
            if (fight.coinFor != null) fight.call(true);
            else {
                fight.team.forEach(one -> one.heal(1000));
                fight.strike(part);
            }
        }
        assertEquals(java.util.Set.of("right_arm", "left_arm", "legs"), foe.lost());
        assertEquals(before * 0.3, foe.strength(), 1e-9);
        assertFalse(foe.canCharge());
        assertEquals(body + 25, hero(0).chance(foe, 1));
        assertTrue(foe.lives());
        // Without its head it falls, whatever is left of it.
        foe.parts[1] = 0.5;
        while (fight.end == null) {
            clock = wait(fight, clock);
            if (fight.asks() != null) fight.strike(1);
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
            fight.strike(0);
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
    void eyesCallHeroes() {
        DungeonRun game = new DungeonRun(new Random(1));
        game.eyes = 2000;
        for (int i = 0; i < 2000; i++) assertTrue(game.stars[game.summon()] <= 5);
        assertEquals(0, game.eyes);
        assertEquals(3, game.chosen.size());
        for (int stars : game.stars) assertTrue(stars > 0, java.util.Arrays.toString(game.stars));
        if (!game.chosen.contains(15)) game.choose(15);
        assertTrue(game.chosen.contains(15) && game.chosen.size() == 3);
        assertEquals(100, java.util.Arrays.stream(Fighter.Rarity.values()).mapToInt(rarity -> rarity.chance).sum());
    }

    /** Somebody who plays well and spends their gold gets deeper with every try, but not to the end of the world. */
    @Test
    void theDungeonCanBePlayed() {
        DungeonRun game = new DungeonRun(new Random(5));
        Random random = new Random(6);
        long clock = 0;
        List<Integer> floors = new ArrayList<>();
        for (int run = 0; run < 40; run++) {
            while (game.eyes > 0) game.summon();
            game.chosen.clear();
            java.util.stream.IntStream.range(1, game.stars.length).filter(i -> game.stars[i] > 0).boxed().sorted(java.util.Comparator.comparing(i -> -Fighter.HEROES.get(i).power() - 0.1 * game.stars[i])).limit(3).forEach(game.chosen::add);
            while (true) {
                if (game.sword <= game.armour ? game.pay(game.swordCost()) : false) game.sword++;
                else if (game.sword > game.armour && game.pay(game.armourCost())) game.armour++;
                else break;
            }
            game.descend(game.lastStart());
            int turns = 0;
            while (game.party != null && turns++ < 60_000) {
                game.update(clock += 60);
                if (game.party == null) break;
                assertTrue(game.party.getFirst().lives() || game.fight != null);
                if (game.fight != null) {
                    decide(game, random);
                    continue;
                }
                if (game.party.stream().anyMatch(one -> one.health < one.most / 2)) game.drink();
                game.bandage();
                game.eat();
                if (turns % 4 != 0) continue;
                // To the nearest thing, and down at last.
                int[] far = game.maze.distances(game.x, game.y);
                Maze.Thing goal = game.maze.things.stream().filter(thing -> !thing.gone && thing.kind != Maze.Kind.TORCH && far[thing.y * game.maze.size + thing.x] > 0)
                    .min(java.util.Comparator.comparingInt(thing -> far[thing.y * game.maze.size + thing.x] + (thing.kind == Maze.Kind.PORTAL ? 1000 : 0))).orElseThrow();
                int[] back = game.maze.distances(goal.x, goal.y);
                for (int way = 0; way < 4; way++) {
                    int nx = game.x + Maze.X[way];
                    int ny = game.y + Maze.Y[way];
                    if (!game.maze.isOpen(nx, ny) || back[ny * game.maze.size + nx] >= back[game.y * game.maze.size + game.x]) continue;
                    game.step(way);
                    break;
                }
            }
            assertTrue(turns < 60_000, "stuck on floor " + game.floor);
            assertTrue(game.gold >= 0 && game.potions >= 0);
            floors.add(game.floor);
        }
        System.out.println("floors of 40 runs " + floors + ", level " + game.level + ", sword " + game.sword);
        assertTrue(floors.getFirst() < 16 && game.deepest > 12 && game.deepest < 200, floors.toString());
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
        else fight.strike(foe.parts.length > 1 && one.chance(foe, 1) > 60 ? 1 : 0);
    }

    /** Every place, everyone in it and every hero can be drawn, both ways. */
    @Test
    void everythingHasAPicture() {
        Diorama picture = new Diorama();
        picture.size(64, 48);
        for (int i = 0; i < Fighter.HEROES.size(); i++) DungeonScene.summon(picture, Fighter.HEROES.get(i).look(), 0xFFFFFF, 1000 + 100 * i, i);
        for (int floor = 1; floor <= 30; floor++) {
            DungeonRun game = new DungeonRun(new Random(floor));
            game.chosen.clear();
            for (int i = 0; i < 3; i++) game.chosen.add(1 + (floor * 3 + i) % 15);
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
            game.fight.skill();
            DungeonScene.fight(picture, game, 1400, null);
            picture.paint();
        }
    }
}
