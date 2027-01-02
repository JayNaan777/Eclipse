package dev.eclipse.live;

import dev.eclipse.live.Fighter.Hero;
import dev.eclipse.live.Fighter.Part;
import dev.eclipse.live.Fighter.Rarity;
import dev.eclipse.live.Fighter.Strike;
import dev.eclipse.live.Figure.Body;
import dev.eclipse.live.Figure.Look;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/**
 * Gather a team, walk down floor by floor and fight what waits there. Limbs can be lost, and somebody without eyes only hears
 * what is around them. Every fifth floor has a boss.
 */
final class DungeonRun extends MiniGame {
    private enum Page { TEAM, SUMMON, SHOP, SECRETS, STORY, DOORS }

    private static final int TEAM = 3;
    private static final int STARS = 5;
    private static final int HOARD = 10_000;
    /** The most any hero has, for the bars on their pages. */
    private static final double BEST_HEALTH = Fighter.HEROES.stream().mapToDouble(Hero::health).max().orElseThrow();
    private static final double BEST_POWER = Fighter.HEROES.stream().mapToDouble(Hero::power).max().orElseThrow();
    /** The last floor of the last place. Here the story ends. */
    static final int BOTTOM = Fighter.FLOORS_EACH * Fighter.PLACES.size();
    /** How long you fall over each other. */
    static final long TRIP = 900;
    private static final int EYE_COST = 250;
    static final int MOB_STEP = 420;
    private static final int TURN = 170;
    /** A fight stays a little after its last blow. */
    private static final long AFTER = 1300;
    /** Down into the portal, and out of it again. */
    static final long SINK = 1100;
    static final long LAND = 1500;
    /** How long something flies out of what you opened. */
    static final long LOOT = 1500;
    private static final int PAGES = 3;
    /** Of a hundred chests, so many have a keepsake, for as long as you miss one. */
    private static final int KEEPSAKES = 8;
    private static final String[] ARROWS = {"↑", "→", "↓", "←"};

    /** What the books of a place tell about its boss, page by page, and on the back about a secret floor. The hatches start anew every 40 floors, and so do the backs. */
    record Secret(String name, List<String> pages, String back) {}

    /** In the order of the places. */
    static final List<Secret> SECRETS = List.of(new Secret("The Hungry Flock", List.of("The gravedigger kept hens. None of them ever feared the Horror.", "It owes them for the corn. They still count every grain.", "Call, and they will come. All of them."), "bring a hen, and one who digs."),
        new Secret("The Rain Dance", List.of("It never rains in the End. She made very sure of that.", "We danced anyway. One cloud came, a small one.", "You should have seen her run from it."), "one who is cold, and one with a bow."),
        new Secret("The Bedtime Story", List.of("Nobody sleeps here twice. The beds do not like it.", "The dragon has never seen a bed. It is a curious animal.", "We put one under it and ran. Oh, how we ran."), "its first egg broke on floor 13."),
        new Secret("The Big Frog", List.of("Small slimes are a treat, says the frog.", "It has been growing for a hundred years.", "It is hungry. It only waits for somebody to whistle."), "one small frog, and one small snack."),
        new Secret("The Last Disc", List.of("It hears everything. So we gave it something to hear.", "Nobody can hit you while they dance. Nobody.", "The box still plays when you knock like this."), "they still dance, on floor 23."),
        new Secret("The Falling Anvil", List.of("He looks into the void and never up. Nobody told him.", "The smith lost an anvil up there. It is still falling.", "Knock, step aside and enjoy."), "one who mines, and one who goes boom."),
        new Secret("The Thirsty Cook", List.of("It is always hot here. Nobody ever brings a drink.", "The cook spilled one bucket. We lost half a wall to it.", "There is a second bucket. Mind your feet."), "one room is cold. Floor 34."),
        new Secret("The Wish", List.of("Stars fall here every night. Nobody asks them to.", "One night all of us wished for the same thing.", "Look up, count to three, and wish."), "one who heals, and one who reaps."),
        new Secret("The Old Bone", List.of("He is still a good boy. Somebody has to tell him.", "He buried a bone here and forgot where. We did not.", "Throw it far. He always brings it back."), ""),
        new Secret("The Slipper", List.of("He is as big as a cart. He still hides from the lamp.", "Grandfather had a slipper. A very large one.", "Lift it, hold your breath, and be quick."), ""),
        new Secret("The Plug", List.of("The sea did not come in by itself. It was invited.", "There is a plug in the floor, and it has a chain.", "Pull it. A fish on dry land is only a fish."), ""),
        new Secret("The Haircut", List.of("She was a plain cow once. Ask the shepherd.", "He had shears, and nobody told him to stop.", "Snip, snip. She was so embarrassed."), ""),
        new Secret("Return to Sender", List.of("It throws fire, and it never learned to catch.", "We sent one back. It looked so surprised.", "Wait for the ball, and swing."), ""),
        new Secret("The Thunderstorm", List.of("Copper is a fine thing to be, in good weather.", "Somebody put a rod on its head, as a joke.", "Clap your hands. The sky claps back."), ""),
        new Secret("The Staring Game", List.of("It only moves when you look away.", "So all of us looked. All at once.", "Do not blink. It gets nervous."), ""),
        new Secret("The Late Fee", List.of("He borrowed a book, three hundred years ago.", "The library forgets nothing. It counts every day.", "Call the librarian, and stand back."), ""),
        new Secret("The Loose Thread", List.of("He is wrapped in one very long bandage.", "One end of it hangs out at the back.", "Hold on to it, and let him turn."), ""),
        new Secret("The Three Cats", List.of("What has wings is afraid of what has whiskers.", "They had only three cats up here. Three were enough.", "Open a can, and they come."), ""),
        new Secret("Seven Years", List.of("It does all that you do. It has no ideas of its own.", "Behind it is one mirror, and all of it hangs on that.", "One stone is enough. Bad luck is for later."), ""),
        new Secret("The Sunrise", List.of("It covered the sun, and it thinks that it won.", "No eclipse ever lasted. Not a single one.", "Wait for it. Look up. Here it comes."), ""));

    private final Random random;
    int level = 1;
    int xp;
    int gold;
    int sword;
    int armour;
    int potions = 2;
    int food = 2;
    int bandages = 1;
    /** Summoning Eyes. They call somebody to the camp, or give back an eye. */
    int eyes = 2;
    int deepest = 1;
    /** Of each hero, 0 for one you do not have. */
    final int[] stars = new int[Fighter.HEROES.size()];
    /** Who comes with you, by number. */
    final List<Integer> chosen = new ArrayList<>(List.of(1));

    /** The secrets you found, and the last one of them, for the picture. */
    final Set<Deed> deeds = EnumSet.noneOf(Deed.class);
    private Item toastIcon;
    private String toast = "";
    private String toastUnder = "";
    private long toastAt;
    /** How often you did what with the people down there, since the last ending and for all time. */
    final int[] story = new int[Fate.WANDERER.ordinal()];
    final int[] did = new int[Fate.WANDERER.ordinal()];
    /** How it ended so far. Each of them leaves you something for good. */
    final Set<Fate> endings = EnumSet.noneOf(Fate.class);
    /** What you can wear, and what you do wear, or null. */
    final Set<Keepsake> keepsakes = EnumSet.noneOf(Keepsake.class);
    Keepsake worn;
    /** The secret floors whose guardian fell. Each makes all of you a bit stronger for good. */
    final Set<Hidden> cleared = EnumSet.noneOf(Hidden.class);
    /** The one you read right now, or null. */
    Fate ending;
    private int lucky;
    private int fled;
    private int walls;

    // The way down. Null in the camp.
    List<Fighter> party;
    Maze maze;
    int floor = 1;
    /** The secret floor you are on, or null. It is between this floor and the next one. */
    Hidden hidden;
    private long seed;
    int hunger = 100;
    /** What you lose when you die is half of this. */
    int found;
    int x;
    int y;
    int fromX;
    int fromY;
    private long moved = -10_000;
    /** Where you look: 0 up on the map, then right, down and left. */
    int way;
    private float fromYaw;
    private long turned = -10_000;
    private int steps;
    private int[] far;
    /** Where you were before, for those behind you. */
    private final List<int[]> path = new ArrayList<>();
    private Maze.Thing against;
    Fight fight;
    private long ended;
    /** When you went into the portal, or -1, and when you came out on this floor. */
    long sinks = -1;
    long entered = -10_000;
    /** Where you reach into something. */
    long reached = -10_000;
    /** What somebody just took out of the bag, for the picture. */
    String used = "";
    long usedAt = -10_000;
    /** How many pages you found about the boss of this place. */
    int pages;
    private boolean reading;
    /** How many of each blessing you have on this way down. */
    final int[] blessed = new int[Blessing.values().length];
    /** The one that waits for your choice, or null. */
    Maze.Thing altar;
    /** The same for somebody you talk to. */
    Maze.Thing meets;
    /** When you fell over each other, or -1, and who was behind you. */
    long tripped = -1;
    private Maze.Thing chaser;
    private final List<Integer> typed = new ArrayList<>();
    private String told = "";
    private long toldAt = -10_000;
    private long listened;
    private long bumped;

    boolean firstPerson = true;
    private Page page = Page.TEAM;
    private int sheet;
    /** On the list, for the light in the camp. */
    private int shown;
    /** Whose page is open, or null. */
    private Fighter details;
    /** Where they show what they can, over and over. Its clock is ours. */
    DungeonRun show;
    private long shows;
    private int start = -1;
    private int summoned = -1;
    private long summonedAt;
    private boolean sure;

    /** Goes on only while somebody looks. */
    long clock = 1;
    private long looked;
    private final Diorama picture = new Diorama();
    private Pad pad;
    /** What the keys 1 to 9 do in the last picture. */
    private final List<Runnable> keys = new ArrayList<>();
    private boolean aiming;
    private Strike strike = Strike.SLASH;
    private boolean bag;
    private boolean askedSkin;
    /** Where the last name over a foe is, so that the next one does not cover it. */
    private int nameX;
    private int nameY;

    DungeonRun() {
        this(new Random());
    }

    DungeonRun(Random random) {
        super("Dungeon Run", Items.SKELETON_SKULL, 0x9A3030);
        this.random = random;
        stars[0] = stars[1] = 1;
    }

    // Saving.

    @Override
    void load(Properties saved) {
        level = read(saved, "level", 1, 1);
        xp = read(saved, "xp", 0, 0);
        gold = read(saved, "gold", 0, 0);
        sword = read(saved, "sword", 0, 0);
        armour = read(saved, "armour", 0, 0);
        potions = read(saved, "potions", 2, 0);
        food = read(saved, "food", 2, 0);
        bandages = read(saved, "bandages", 1, 0);
        eyes = read(saved, "eyes", 2, 0);
        // Before there was a map, this was the floor of the next fight.
        deepest = read(saved, "deepest", read(saved, "floor", 1, 1), 1);
        long secrets = (long) number(saved, "dungeon.secrets", 0);
        deeds.clear();
        for (Deed deed : Deed.values()) if ((secrets & 1L << deed.ordinal()) != 0) deeds.add(deed);
        long ends = (long) number(saved, "dungeon.endings", 0);
        endings.clear();
        for (Fate fate : Fate.values()) if ((ends & 1L << fate.ordinal()) != 0) endings.add(fate);
        for (int i = 0; i < did.length; i++) {
            story[i] = read(saved, "story" + i, 0, 0);
            did[i] = read(saved, "did" + i, 0, 0);
        }
        long keeps = (long) number(saved, "dungeon.keepsakes", 0);
        keepsakes.clear();
        for (Keepsake one : Keepsake.values()) if ((keeps & 1L << one.ordinal()) != 0) keepsakes.add(one);
        worn = keepsakes.stream().filter(one -> one.name().equals(saved.getProperty("dungeon.worn"))).findFirst().orElse(null);
        long doors = (long) number(saved, "dungeon.hidden", 0);
        cleared.clear();
        for (Hidden one : Hidden.values()) if ((doors & 1L << one.ordinal()) != 0) cleared.add(one);
        firstPerson = !saved.getProperty("dungeon.view", "").equals("above");
        String[] all = saved.getProperty("dungeon.stars", "").split(",");
        for (int i = 0; i < stars.length; i++) stars[i] = i < all.length && all[i].matches("[0-" + STARS + "]") ? Integer.parseInt(all[i]) : 0;
        stars[0] = 1;
        stars[1] = Math.max(1, stars[1]);
        chosen.clear();
        for (String one : saved.getProperty("dungeon.team", "1").split(",")) {
            if (one.matches("\\d{1,2}") && Integer.parseInt(one) > 0 && Integer.parseInt(one) < stars.length && stars[Integer.parseInt(one)] > 0 && !chosen.contains(Integer.parseInt(one)) && chosen.size() < TEAM) chosen.add(Integer.parseInt(one));
        }
        leave();
        try {
            if (saved.containsKey("dungeon.run")) read(saved.getProperty("dungeon.run"));
        } catch (RuntimeException e) {
            // Broken by hand. Then you wake up in the camp, with everything else.
            leave();
        }
    }

    private static int read(Properties saved, String key, int fallback, int least) {
        return (int) Math.clamp(number(saved, "dungeon." + key, fallback), least, 1_000_000);
    }

    @Override
    void save(Properties saved) {
        int[] numbers = {level, xp, gold, sword, armour, potions, food, bandages, eyes, deepest};
        String[] names = {"level", "xp", "gold", "sword", "armour", "potions", "food", "bandages", "eyes", "deepest"};
        for (int i = 0; i < names.length; i++) saved.setProperty("dungeon." + names[i], Integer.toString(numbers[i]));
        saved.setProperty("dungeon.secrets", Long.toString(deeds.stream().mapToLong(deed -> 1L << deed.ordinal()).sum()));
        saved.setProperty("dungeon.endings", Long.toString(endings.stream().mapToLong(fate -> 1L << fate.ordinal()).sum()));
        saved.setProperty("dungeon.keepsakes", Long.toString(keepsakes.stream().mapToLong(one -> 1L << one.ordinal()).sum()));
        saved.setProperty("dungeon.worn", worn == null ? "" : worn.name());
        saved.setProperty("dungeon.hidden", Long.toString(cleared.stream().mapToLong(one -> 1L << one.ordinal()).sum()));
        for (int i = 0; i < did.length; i++) {
            saved.setProperty("dungeon.story" + i, Integer.toString(story[i]));
            saved.setProperty("dungeon.did" + i, Integer.toString(did[i]));
        }
        saved.setProperty("dungeon.view", firstPerson ? "eyes" : "above");
        saved.setProperty("dungeon.stars", Arrays.stream(stars).mapToObj(String::valueOf).collect(Collectors.joining(",")));
        saved.setProperty("dungeon.team", chosen.stream().map(String::valueOf).collect(Collectors.joining(",")));
        if (party != null) saved.setProperty("dungeon.run", run());
    }

    /** The floor grows again from its seed. Only what is gone from it, and how everyone is, has to be kept. */
    private String run() {
        String gone = maze.things.stream().map(thing -> thing.gone ? "1" : "0").collect(Collectors.joining());
        String team = party.stream().map(one -> number(one) + ":" + one.health + ":" + (one.rightArm ? 1 : 0) + ":" + (one.leftArm ? 1 : 0) + ":" + one.legs + ":" + one.eyes + ":" + (one.bleeds ? 1 : 0)).collect(Collectors.joining("|"));
        return String.join(";", String.valueOf(floor), String.valueOf(seed), String.valueOf(x), String.valueOf(y), String.valueOf(way), String.valueOf(hunger), String.valueOf(found), gone, team, String.valueOf(pages), Arrays.stream(blessed).mapToObj(String::valueOf).collect(Collectors.joining(","))) + (hidden == null ? "" : ";" + hidden.ordinal());
    }

    private void read(String run) {
        String[] all = run.split(";");
        floor = Math.clamp(Integer.parseInt(all[0]), 1, 1_000_000);
        seed = Long.parseLong(all[1]);
        hidden = all.length > 11 ? Hidden.values()[Integer.parseInt(all[11])] : null;
        enter();
        x = fromX = Integer.parseInt(all[2]);
        y = fromY = Integer.parseInt(all[3]);
        if (!maze.isOpen(x, y)) throw new IllegalArgumentException("in a wall");
        way = Integer.parseInt(all[4]) & 3;
        fromYaw = way * (float) Math.PI / 2;
        hunger = Math.clamp(Integer.parseInt(all[5]), 0, 100);
        found = Math.max(0, Integer.parseInt(all[6]));
        for (int i = 0; i < maze.things.size() && i < all[7].length(); i++) maze.things.get(i).gone = all[7].charAt(i) == '1';
        // Runs from before there were altars have none.
        String[] had = all.length > 10 ? all[10].split(",") : new String[0];
        for (int i = 0; i < blessed.length && i < had.length; i++) blessed[i] = Math.clamp(Integer.parseInt(had[i]), 0, 99);
        List<Fighter> team = new ArrayList<>();
        for (String one : all[8].split("\\|")) {
            String[] parts = one.split(":");
            Fighter fighter = fighter(Integer.parseInt(parts[0]));
            fighter.health = Math.clamp(Double.parseDouble(parts[1]), 0, fighter.most);
            fighter.rightArm = parts[2].equals("1");
            fighter.leftArm = parts[3].equals("1");
            fighter.legs = Math.clamp(Integer.parseInt(parts[4]), 0, 2);
            fighter.eyes = Math.clamp(Integer.parseInt(parts[5]), 0, 2);
            fighter.bleeds = parts[6].equals("1");
            team.add(fighter);
        }
        if (team.size() > 1 + TEAM + 2 || team.getFirst().hero != Fighter.HEROES.getFirst() || !team.getFirst().lives()) throw new IllegalArgumentException("not a team");
        party = team;
        // Runs from before there were books have none.
        pages = all.length > 9 ? Math.clamp(Integer.parseInt(all[9]), 0, PAGES) : 0;
        arrive();
    }

    // The way down.

    /** Of a hero, or from 100 on of somebody who came along. */
    private static int number(Fighter one) {
        return one.npc == null ? Fighter.HEROES.indexOf(one.hero) : 100 * (1 + one.bond.ordinal()) + one.npc.ordinal();
    }

    private Fighter fighter(int number) {
        Fighter one;
        if (number < 100) {
            one = Fighter.hero(Fighter.HEROES.get(number), Math.max(1, stars[number]), level, sword, armour);
        } else {
            Npc npc = Npc.values()[number % 100];
            one = Fighter.hero(npc.hero, 2, level, sword, armour);
            one.npc = npc;
            one.bond = List.of(Fate.SAVIOUR, Fate.CAPTAIN, Fate.PUPPETEER).get(number / 100 - 1);
        }
        if (endings.contains(Fate.BUTCHER)) one.power *= 1.1;
        if (endings.contains(Fate.SAVIOUR)) one.most *= 1.1;
        one.power *= 1 + 0.02 * cleared.size();
        one.most *= 1 + 0.02 * cleared.size();
        one.most = one.health = Math.round(one.most * (1 + 0.2 * has(Blessing.SKIN)) * Math.pow(0.75, has(Blessing.PACT)));
        return one;
    }

    /** How much more gold you find. */
    private double riches() {
        return 1 + 0.5 * has(Blessing.GREED) + (endings.contains(Fate.PILGRIM) ? 0.25 : 0);
    }

    // The secret floors.

    Fighter.Place place() {
        return hidden == null ? Fighter.place(floor) : hidden.place;
    }

    /** Why you can not go through the hatch of this floor, or null when you can. */
    String shut() {
        Hidden below = Hidden.at(floor);
        if (isShut()) return "Sealed, for as long as " + place().boss().name() + " lives.";
        if (below.wants != null) return below.wants == worn ? null : below.closed;
        if (below.heroes.isEmpty()) return party.getFirst().eyes < 2 ? null : below.closed;
        if (pages < PAGES) return "The books say what it wants. You read " + pages + " of " + PAGES + ".";
        return below.heroes.stream().allMatch(hero -> party.stream().anyMatch(one -> one.lives() && one.npc == null && one.hero == Fighter.HEROES.get(hero))) ? null : below.closed;
    }

    /** One from a chest. The first one you find goes on right away. */
    private void keep(Keepsake one) {
        keepsakes.add(one);
        toast(one.icon, "Keepsake: " + one.label, worn == null ? "You wear it now" : "It waits in the camp");
        if (worn != null) return;
        worn = one;
        blessed[one.gives.ordinal()]++;
        refresh();
    }

    // The people.

    /** Who sits there. */
    Npc npc(Maze.Thing thing) {
        return Npc.values()[(int) (Stage.hash(maze.things.indexOf(thing), floor, (int) seed + 5) * Npc.values().length)];
    }

    int recruitCost() {
        return endings.contains(Fate.CAPTAIN) ? 0 : 20 + 8 * floor;
    }

    private boolean canHypnotise() {
        return endings.contains(Fate.PUPPETEER) || party.stream().anyMatch(one -> one.lives() && one.hero.isMage() && !one.isGuest());
    }

    boolean can(Fate fate) {
        return fate == Fate.CAPTAIN ? gold >= recruitCost() : fate != Fate.PUPPETEER || canHypnotise();
    }

    /** What you do with the one you talk to. */
    void answer(Fate fate) {
        if (!can(fate)) return;
        Maze.Thing thing = meets;
        Npc npc = npc(thing);
        String name = npc.hero.name();
        meets = null;
        switch (fate) {
            case SAVIOUR -> {
                join(thing, npc, fate);
                tell(name + " follows you. Find the way down!");
            }
            case CAPTAIN -> {
                pay(recruitCost());
                join(thing, npc, fate);
                count(fate);
                tell(name + " fights for you now.");
            }
            case PUPPETEER -> {
                if (!endings.contains(fate) && random.nextInt(4) == 0) {
                    attack(thing, npc, name + " wakes up, and is furious!");
                    return;
                }
                join(thing, npc, fate);
                count(fate);
                tell(name + " does what you say.");
                sound(pad -> pad.play(SoundEvents.ILLUSIONER_CAST_SPELL, 0.6f, 1));
            }
            case PILGRIM -> {
                thing.gone = true;
                int luck = random.nextInt(10);
                if (luck == 0) eyes++;
                else if (luck < 4) potions++;
                else if (luck < 7) bandages++;
                else food++;
                count(fate);
                tell(name + " leaves you " + (luck == 0 ? "a Summoning Eye." : luck < 4 ? "a potion." : luck < 7 ? "a bandage." : "something to eat."));
            }
            default -> {
                boolean ran = party.removeIf(one -> one.bond == Fate.SAVIOUR || one.bond == Fate.CAPTAIN);
                attack(thing, npc, name + ": Why?" + (ran ? " Your friends run away from you!" : ""));
            }
        }
        sound(pad -> pad.play(fate == Fate.BUTCHER ? SoundEvents.VILLAGER_HURT : SoundEvents.VILLAGER_YES, 0.5f, 1));
    }

    /** There is room for one who fights. Whoever did that before goes home. */
    private void join(Maze.Thing thing, Npc npc, Fate bond) {
        thing.gone = true;
        party.removeIf(one -> one.npc != null && one.isGuest() == (bond == Fate.SAVIOUR));
        Fighter one = fighter(100 * (1 + bond.ordinal()) + npc.ordinal());
        if (npc == Npc.KNIGHT) one.legs = 1;
        party.add(one);
    }

    private void attack(Maze.Thing thing, Npc npc, String says) {
        begin(thing, new ArrayList<>(List.of(Fighter.mob(new Fighter.Mob(npc.hero.name(), npc.hero.look(), npc.hero.health(), npc.hero.power()), floor, 1, false))), false);
        fight.told = says;
    }

    private void count(Fate fate) {
        story[fate.ordinal()]++;
        int now = ++did[fate.ordinal()];
        for (int i = 0; i < Fate.STEPS.length; i++) {
            if (now != Fate.STEPS[i]) continue;
            eyes += i + 1;
            toast(fate.icon, "Goal reached: " + fate.label + " " + "I".repeat(i + 1), "+" + (i + 1) + (i == 0 ? " Summoning Eye" : " Summoning Eyes"));
        }
    }

    /** Those you brought here safely. */
    private String deliver() {
        Fighter guest = party.stream().filter(one -> one.isGuest() && one.lives()).findFirst().orElse(null);
        if (guest == null) return "";
        party.remove(guest);
        int got = (int) Math.round((25 + 9 * floor) * riches());
        gold += got;
        found += got;
        boolean eye = random.nextInt(100) < 35;
        if (eye) eyes++;
        count(Fate.SAVIOUR);
        return guest.name + " is safe! +" + got + " gold" + (eye ? " and a Summoning Eye." : ".") + gain(8 + 5 * floor);
    }

    /** The one at the bottom fell. */
    private void finish() {
        ending = Fate.of(story);
        Arrays.fill(story, 0);
        if (!endings.add(ending)) eyes += 3;
        sound(pad -> pad.play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 0.8f));
    }

    private int has(Blessing blessing) {
        return blessed[blessing.ordinal()];
    }

    /** Always the same three for the same altar. */
    List<Blessing> offers() {
        return new Random(seed * 13 + floor * 7919L + (hidden == null ? 0 : 1)).ints(0, blessed.length).distinct().limit(3).mapToObj(i -> Blessing.values()[i]).toList();
    }

    void bless(int number) {
        Blessing blessing = offers().get(number);
        blessed[blessing.ordinal()]++;
        if (blessing == Blessing.PACT) found(Deed.PACT);
        altar.gone = true;
        altar.opened = reached = clock;
        altar.loot = List.of("item/nether_star");
        altar = null;
        refresh();
        tell(blessing.label + ": " + blessing.about + ".");
        sound(pad -> pad.play(SoundEvents.ENCHANTMENT_TABLE_USE, 0.8f, 1));
    }

    /** One in eight groups has a champion, from the third floor on. Null for the others. */
    Fighter.Trait trait(Maze.Thing thing) {
        int number = maze.things.indexOf(thing);
        if (thing.mobs.length == 0 || floor < 3 || Stage.hash(number, floor, (int) seed) > 0.125f) return null;
        return Fighter.Trait.values()[(int) (Stage.hash(number, floor, (int) seed + 1) * 3.999f)];
    }

    /** The first floor of the last place you were in. */
    int lastStart() {
        return (deepest - 1) / Fighter.FLOORS_EACH * Fighter.FLOORS_EACH + 1;
    }

    void descend(int from) {
        details = null;
        Arrays.fill(blessed, 0);
        if (worn != null) blessed[worn.gives.ordinal()]++;
        hidden = null;
        party = new ArrayList<>(List.of(fighter(0)));
        for (int hero : chosen) party.add(fighter(hero));
        floor = from;
        if (endings.contains(Fate.WANDERER)) {
            blessed[random.nextInt(blessed.length)]++;
            refresh();
            for (Fighter one : party) one.health = one.most;
        }
        hunger = 100;
        found = fled = 0;
        steps = pages = 0;
        seed = random.nextInt(1 << 30);
        enter();
    }

    private void enter() {
        maze = new Maze(floor, seed, hidden);
        x = fromX = maze.startX;
        y = fromY = maze.startY;
        fight = null;
        sinks = tripped = -1;
        entered = clock;
        if (floor % Fighter.FLOORS_EACH == 1) pages = 0;
        path.clear();
        moved = turned = -10_000;
        way = 0;
        // Not with your face to a wall.
        for (int i = 0, best = 0; i < 4; i++) {
            int free = 0;
            while (maze.isOpen(x + Maze.X[i] * (free + 1), y + Maze.Y[i] * (free + 1))) free++;
            if (free > best) {
                best = free;
                way = i;
            }
        }
        fromYaw = way * (float) Math.PI / 2;
        for (Maze.Thing thing : maze.things) thing.next = clock + LAND + random.nextInt(1000);
        arrive();
        deepest = Math.max(deepest, floor);
        // The name of the place is written large.
        Hidden below = Hidden.at(floor);
        boolean calls = hidden == null && below != null && below.wants != null && below.wants == worn;
        tell(hidden != null ? "Nobody was here for a long time." : calls ? "Your " + worn.label + " trembles." : !Fighter.isBoss(floor) ? "" : pages > 0 ? "You remember what the books said." : "Something big waits here.");
    }

    void leave() {
        party = null;
        maze = null;
        hidden = null;
        fight = null;
        altar = meets = null;
        details = null;
        tripped = -1;
        Arrays.fill(blessed, 0);
        sure = aiming = bag = reading = false;
        sinks = -1;
        start = -1;
    }

    private void tell(String text) {
        told = text;
        toldAt = clock;
    }

    /** Each secret gives a Summoning Eye, but only once. */
    private void found(Deed deed) {
        if (!deeds.add(deed)) return;
        eyes++;
        toast(deed.icon, "Secret found: " + deed.label, "+1 Summoning Eye");
    }

    private void toast(Item icon, String title, String under) {
        toastIcon = icon;
        toast = title;
        toastUnder = under;
        toastAt = clock;
        sound(pad -> pad.play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.5f, 1));
    }

    boolean isBlind() {
        return party != null && party.getFirst().eyes == 0;
    }

    /** The way down stays shut until the boss, or the guardian of a secret floor, is dead. */
    boolean isShut() {
        return maze.things.stream().anyMatch(thing -> thing.kind == Maze.Kind.MOBS && thing.mobs.length == 0 && !thing.gone);
    }

    private long stepTime() {
        return Math.min(1100, 240 + 90 * lostLegs());
    }

    /** You only go as fast as all of you together. */
    int lostLegs() {
        return party.stream().filter(Fighter::lives).mapToInt(one -> 2 - one.legs).sum();
    }

    /** With somebody behind you, all of you can fall over each other: the more you are, and the fewer legs you have, the sooner. */
    private void stumble() {
        Maze.Thing behind = maze.things.stream().filter(thing -> thing.kind == Maze.Kind.MOBS && !thing.gone && thing.hunts && far[thing.y * maze.size + thing.x] > 0 && far[thing.y * maze.size + thing.x] <= 6)
            .min(java.util.Comparator.comparingInt(thing -> far[thing.y * maze.size + thing.x])).orElse(null);
        if (behind == null || party.size() < 2 || random.nextInt(100) >= Math.min(30, 1 + party.size() + 2 * lostLegs())) return;
        chaser = behind;
        tripped = clock;
        tell("You trip over each other!");
        sound(pad -> pad.play(SoundEvents.PLAYER_BIG_FALL, 0.8f, 0.9f));
    }

    /** From 0 for standing to 1 for lying on each other. */
    float fallen(long now) {
        return tripped < 0 ? 0 : Stage.smooth(now - tripped, 0, 500);
    }

    /** Whether everything stands still until you chose or read something. */
    private boolean waits() {
        return reading || altar != null || meets != null || ending != null || details != null && party != null;
    }

    float moveShare(long now) {
        return Stage.clamp((now - moved) / (float) stepTime());
    }

    float yaw(long now) {
        float to = way * (float) Math.PI / 2;
        // The short way around.
        float turn = (float) Math.IEEEremainder(to - fromYaw, Math.TAU);
        return fromYaw + turn * Stage.smooth(now - turned, 0, TURN);
    }

    /** Where somebody behind you is on the map, and where they look. */
    float[] trail(int behind, long now) {
        int[] to = path.size() >= behind ? path.get(path.size() - behind) : new int[] {x, y};
        int[] from = path.size() > behind ? path.get(path.size() - behind - 1) : to;
        int[] ahead = behind == 1 || path.size() < behind ? new int[] {x, y} : path.get(path.size() - behind + 1);
        float share = moveShare(now);
        // With nowhere to go yet, they stand around you.
        float aside = path.size() < behind ? (behind - 2) * 0.35f : 0;
        float back = path.size() < behind ? 0.4f : 0;
        return new float[] {Stage.mix(from[0], to[0], share) + aside, Stage.mix(from[1], to[1], share) + back, (float) Math.atan2(ahead[0] - to[0], to[1] - ahead[1])};
    }

    private void turn(int by) {
        fromYaw = yaw(clock);
        way = way + by & 3;
        turned = clock;
    }

    /** One step that way on the map. */
    boolean step(int to) {
        int nx = x + Maze.X[to];
        int ny = y + Maze.Y[to];
        if (!maze.isOpen(nx, ny)) {
            if (clock - bumped > 450) {
                sound(pad -> pad.play(SoundEvents.STONE_HIT, 0.5f, 0.6f));
                if (++walls == 10) found(Deed.WALL);
            }
            bumped = clock;
            return false;
        }
        Maze.Thing thing = maze.at(nx, ny);
        if (thing != null && thing.kind == Maze.Kind.MOBS) {
            meet(thing, false);
            return false;
        }
        if (thing != null && thing.kind == Maze.Kind.GATE && shut() != null) {
            if (clock - toldAt > 1000) tell(shut());
            return false;
        }
        if (thing != null && thing.kind != Maze.Kind.PORTAL && thing.kind != Maze.Kind.GATE) {
            open(thing);
            return false;
        }
        if (thing != null && isShut()) {
            if (clock - toldAt > 1000) tell("Shut, for as long as " + place().boss().name() + " lives.");
            return false;
        }
        path.add(new int[] {x, y});
        if (path.size() > 6) path.removeFirst();
        fromX = x;
        fromY = y;
        x = nx;
        y = ny;
        moved = clock;
        walls = 0;
        steps++;
        sound(pad -> pad.play(party.getFirst().legs == 0 ? SoundEvents.WOOL_STEP : SoundEvents.STONE_STEP, 0.25f, 0.9f + 0.2f * random.nextFloat()));
        if (steps % (7 * (1 + has(Blessing.BELLY))) == 0) {
            hunger = Math.max(0, hunger - 1);
            if (hunger == 15) tell("You are starving.");
            if (hunger == 0) {
                harm(0.03);
                found(Deed.DIET);
            }
        }
        if (steps % 6 == 0) for (Fighter one : party) if (one.bleeds && one.lives()) one.health = Math.max(1, one.health - Math.round(one.most * 0.02));
        if (thing != null) {
            sinks = clock;
            sound(pad -> pad.play(SoundEvents.PORTAL_TRAVEL, 0.15f, 1.4f));
            return true;
        }
        arrive();
        stumble();
        return true;
    }

    /** Never the last bit, because nobody should die of a step. */
    private void harm(double share) {
        for (Fighter one : party) if (one.lives()) one.health = Math.max(1, one.health - Math.round(one.most * share));
    }

    private void arrive() {
        far = maze.around(x, y);
        // Without eyes, nothing gets onto the map.
        if (!isBlind()) maze.look(x, y);
    }

    private void open(Maze.Thing thing) {
        if (thing.kind == Maze.Kind.ALTAR) {
            altar = thing;
            sound(pad -> pad.play(SoundEvents.BEACON_POWER_SELECT, 0.5f, 1.2f));
            return;
        }
        if (thing.kind == Maze.Kind.NPC) {
            meets = thing;
            sound(pad -> pad.play(SoundEvents.VILLAGER_AMBIENT, 0.6f, 1));
            return;
        }
        thing.gone = true;
        thing.opened = reached = clock;
        switch (thing.kind) {
            case CHEST -> {
                int got = (int) Math.round((12 + 7 * floor) * (0.7 + 0.6 * random.nextDouble()) * riches());
                gold += got;
                found += got;
                String more = "";
                int luck = random.nextInt(100);
                thing.loot = List.of("item/gold_ingot", luck < 22 ? "item/ender_eye" : luck < 50 ? "item/potion" : luck < 70 ? "item/paper" : "item/gold_ingot", "item/gold_ingot");
                if (luck < 22) {
                    eyes++;
                    more = " and a Summoning Eye";
                } else if (luck < 50) {
                    potions++;
                    more = " and a potion";
                } else if (luck < 70) {
                    bandages++;
                    more = " and a bandage";
                }
                Keepsake keepsake = Arrays.stream(Keepsake.values()).filter(one -> !keepsakes.contains(one) && floor > one.from * Fighter.FLOORS_EACH).findFirst().orElse(null);
                if (keepsake != null && random.nextInt(100) < KEEPSAKES) {
                    thing.loot = List.of("item/gold_ingot", keepsake.picture, "item/gold_ingot");
                    keep(keepsake);
                }
                tell("A chest: " + got + " gold" + more + ".");
                sound(pad -> pad.play(SoundEvents.ENDER_CHEST_OPEN, 0.5f, 1));
            }
            case BARREL -> {
                int luck = random.nextInt(100);
                if (luck < 60) food++;
                else if (luck < 80) bandages++;
                thing.loot = luck < 60 ? List.of("item/chorus_fruit") : luck < 80 ? List.of("item/paper") : List.of();
                tell(luck < 60 ? "A barrel with something to eat." : luck < 80 ? "A barrel with a bandage." : "The barrel is empty.");
                sound(pad -> pad.play(SoundEvents.BARREL_OPEN, 0.5f, 1));
            }
            case BOOK -> {
                thing.loot = List.of("item/written_book");
                sound(pad -> pad.play(SoundEvents.BOOK_PAGE_TURN, 0.8f, 1));
                if (pages < PAGES) {
                    pages++;
                    reading = true;
                } else {
                    tell("You know this one by heart." + gain(5 * floor));
                }
            }
            default -> {
                String limb = Stream.concat(Stream.of(party.getFirst()), party.stream()).filter(one -> one.lives() && !one.isWhole()).findFirst().map(one -> (one == party.getFirst() ? "You grow back " : one.name + " grows back ") + one.regrow()).orElse(null);
                for (Fighter one : party) {
                    one.heal(one.most * 0.4);
                    one.bleeds = false;
                }
                arrive();
                tell(limb == null ? "The crystal heals you." : limb + ".");
                sound(pad -> pad.play(SoundEvents.BEACON_ACTIVATE, 0.6f, 1.2f));
            }
        }
    }

    /** The keys that wake the secret of this place: 0 up, then right, down and left. Others on every way down. */
    int[] secret() {
        return new Random(seed * 7 + (floor - 1) / Fighter.FLOORS_EACH).ints(2 * PAGES, 0, 4).toArray();
    }

    private void type(int key) {
        // The books only know those who are not hidden.
        if (hidden != null) return;
        typed.add(key);
        int[] secret = secret();
        if (typed.size() > secret.length) typed.removeFirst();
        if (fight.asks() == null || !typed.equals(Arrays.stream(secret).boxed().toList())) return;
        typed.clear();
        aiming = bag = false;
        fight.trick();
    }

    private void meet(Maze.Thing thing, boolean ambush) {
        Fighter.Place place = place();
        int deep = floor + (hidden == null ? 0 : Hidden.DEEPER);
        List<Fighter> foes = new ArrayList<>();
        if (thing.mobs.length == 0) foes.add(Fighter.mob(place.boss(), deep, 1, true));
        else for (int mob : thing.mobs) foes.add(Fighter.mob(place.mobs().get(mob), deep, thing.mobs.length, false));
        // No book helps against a guardian, so it is never as quick as a boss at its best.
        if (hidden != null && thing.mobs.length == 0) foes.getFirst().tricked = true;
        Fighter.Trait trait = trait(thing);
        if (trait != null) foes.set(0, Fighter.champion(place.mobs().get(thing.mobs[0]), deep, thing.mobs.length, trait));
        begin(thing, foes, ambush);
        if (trait != null) fight.told = foes.getFirst().name + "! " + trait.about + ".";
        Fate fate = Fate.of(story);
        if (floor % BOTTOM != 0 || hidden != null || thing.mobs.length > 0 || fate == Fate.WANDERER) return;
        Fighter boss = foes.getFirst();
        fight.told = fate.helps + ".";
        switch (fate) {
            case SAVIOUR -> {
                for (Fighter one : party) {
                    one.health = one.most;
                    one.poised = true;
                }
            }
            case CAPTAIN -> boss.poison = Math.round(boss.most * 0.015);
            case PUPPETEER -> boss.stunned = true;
            case PILGRIM -> boss.power *= 0.85;
            default -> boss.health = Math.round(boss.most * 0.85);
        }
    }

    private void begin(Maze.Thing thing, List<Fighter> foes, boolean ambush) {
        typed.clear();
        against = thing;
        // The dead stay where they fell.
        party.removeIf(one -> !one.lives());
        fight = new Fight(party, foes, armour, ambush, random, clock);
        fight.blessed = blessed;
        fight.lucky = lucky;
        ended = 0;
        aiming = bag = false;
        sound(pad -> pad.play(voice(foes.getFirst().look.body(), 0), 0.7f, 1));
    }

    private void end() {
        Fight.End how = fight.end;
        if (how == Fight.End.LOST) {
            int lost = found / 2;
            gold = Math.max(0, gold - lost);
            leave();
            tell("You died on floor " + floor + (lost > 0 ? " and lost " + lost + " gold." : "."));
            return;
        }
        if (how == Fight.End.FLED && ++fled == 3) found(Deed.COWARD);
        int foes = fight.foes.size();
        boolean helped = fight.trick >= 0;
        boolean hurt = party.stream().anyMatch(one -> one.wounded >= fight.began);
        boolean boss = fight.foes.getFirst().boss;
        boolean champion = fight.foes.getFirst().trait != null;
        fight = null;
        aiming = bag = false;
        party.removeIf(one -> !one.lives());
        boolean npc = against.kind == Maze.Kind.NPC;
        if (how == Fight.End.FLED) {
            // Nobody waits for somebody who tried to kill them.
            against.gone = npc;
            against.hunts = false;
            against.next = clock + 3500;
            return;
        }
        against.gone = true;
        if (party.getFirst().legs == 0) found(Deed.CRAWL);
        if (foes == 3 && !hurt) found(Deed.UNHURT);
        if (boss) {
            if (hidden == null) found(helped ? Deed.BOOKS : Deed.STRONG);
            if (party.size() == 1) found(Deed.ALONE);
            if (party.stream().anyMatch(one -> one.npc == null && one.hero.skill() == Fighter.Skill.CHEER)) found(Deed.HEN);
            if (hidden == null && floor % BOTTOM == 0) finish();
            if (hidden != null && cleared.add(hidden)) {
                eyes += 2;
                refresh();
                toast(Items.NETHER_STAR, "Secret floor: " + hidden.place.name(), "+2 Summoning Eyes, +2% health and harm");
            }
        }
        if (npc) count(Fate.BUTCHER);
        for (Fighter one : party) one.heal(one.most * 0.15 * has(Blessing.WIND));
        int got = (int) Math.round((5 + 3 * floor) * foes * (boss ? 8 : champion || npc ? 3 : 1) * (0.8 + 0.4 * random.nextDouble()) * riches());
        gold += got;
        found += got;
        String more = "";
        if (boss) {
            eyes += 2;
            potions++;
            more = ", two Summoning Eyes and a potion";
        } else if (champion && random.nextBoolean()) {
            potions++;
            more = " and a potion";
        } else if (champion || random.nextInt(100) < 7) {
            eyes++;
            more = " and a Summoning Eye";
        } else if (random.nextInt(100) < 25) {
            food++;
            more = " and something to eat";
        }
        String up = gain((6 + 4 * floor) * foes * (boss ? 5 : champion ? 2 : 1));
        tell("+" + got + " gold" + more + "." + up);
        sound(pad -> pad.play(SoundEvents.PLAYER_LEVELUP, 0.3f, up.isEmpty() ? 1.6f : 1));
    }

    private String gain(int more) {
        xp += more;
        int before = level;
        while (xp >= level * 60) {
            xp -= level * 60;
            level++;
        }
        if (level == before) return "";
        refresh();
        for (Fighter one : party) one.heal(one.most * 0.3);
        return " Level " + level + "!";
    }

    /** After a new level or a blessing. */
    private void refresh() {
        for (Fighter one : party) {
            Fighter now = fighter(number(one));
            if (one.lives()) one.health = Math.max(1, one.health + now.most - one.most);
            one.most = now.most;
            one.power = now.power;
        }
    }

    // What is in the bag. All of them say what happened, or null when it would be wasted.

    private Fighter neediest() {
        return party.stream().filter(Fighter::lives).min(java.util.Comparator.comparingDouble(one -> one.health / one.most)).orElseThrow();
    }

    private static String named(Fighter one, String you, String they) {
        return one.hero == Fighter.HEROES.getFirst() ? "You " + you : one.name + " " + they;
    }

    private void took(String item) {
        used = item;
        usedAt = clock;
    }

    String drink() {
        Fighter one = neediest();
        if (potions == 0 || one.health >= one.most) return null;
        potions--;
        took("item/potion");
        one.heal(one.most * 0.6);
        sound(pad -> pad.play(SoundEvents.GENERIC_DRINK.value(), 0.6f, 1));
        return named(one, "drink a potion.", "drinks a potion.");
    }

    String bandage() {
        Fighter one = party.stream().filter(each -> each.lives() && each.bleeds).findFirst().orElse(null);
        if (bandages == 0 || one == null) return null;
        bandages--;
        took("item/paper");
        one.bleeds = false;
        one.heal(one.most * 0.1);
        sound(pad -> pad.play(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.7f, 1));
        return named(one, "stop bleeding.", "stops bleeding.");
    }

    String eye() {
        Fighter one = party.stream().filter(each -> each.lives() && each.eyes < 2).findFirst().orElse(null);
        if (eyes == 0 || one == null) return null;
        eyes--;
        took("item/ender_eye");
        one.eyes++;
        arrive();
        sound(pad -> pad.play(SoundEvents.ENDER_EYE_LAUNCH, 0.6f, 0.8f));
        return named(one, "see through a Summoning Eye.", "sees through a Summoning Eye.");
    }

    String eat() {
        if (food == 0 || hunger > 70) return null;
        food--;
        took("item/chorus_fruit");
        hunger = Math.min(100, hunger + 45);
        sound(pad -> pad.play(SoundEvents.PLAYER_BURP, 0.5f, 1));
        return "That was good.";
    }

    // Time goes on.

    /** Without a pad, in the tests, it is silent. */
    private void sound(Consumer<Pad> what) {
        if (pad != null) what.accept(pad);
    }

    void update(long time) {
        clock = time;
        if (gold >= HOARD) found(Deed.RICH);
        if (party == null || waits()) return;
        if (sinks >= 0) {
            if (clock - sinks < SINK) return;
            if (isBlind()) found(Deed.BLIND);
            String safe = deliver();
            Maze.Thing under = maze.at(x, y);
            if (under != null && under.kind == Maze.Kind.GATE) {
                hidden = Hidden.at(floor);
                if (hidden == Hidden.UNSEEN) for (Fighter one : party) one.eyes = 2;
            } else {
                hidden = null;
                floor++;
            }
            enter();
            if (!safe.isEmpty()) tell(safe);
        }
        if (fight != null) {
            fight.tick(clock);
            for (String one : fight.sounds) sound(pad -> fightSound(pad, one));
            fight.sounds.clear();
            fight.did.forEach(this::found);
            lucky = fight.lucky;
            if (fight.end == null) return;
            if (ended == 0) ended = clock;
            if (clock - ended > (fight.end == Fight.End.FLED ? 300 : AFTER)) end();
            return;
        }
        if (tripped >= 0) {
            if (clock - tripped < TRIP) return;
            tripped = -1;
            meet(chaser, true);
            fight.piled = true;
            fight.told = "You lie in a pile, and " + fight.foes.getFirst().name + " is there!";
            return;
        }
        for (Maze.Thing thing : maze.things) {
            if (thing.kind != Maze.Kind.MOBS || thing.gone || clock < thing.next) continue;
            roam(thing);
            if (fight != null) return;
        }
        listen();
    }

    private void roam(Maze.Thing thing) {
        int spot = thing.y * maze.size + thing.x;
        boolean boss = thing.mobs.length == 0;
        boolean sees = far[spot] >= 0 && far[spot] <= 7 && maze.sees(thing.x, thing.y, x, y);
        // From behind it hears you only when you are close.
        boolean ahead = (x - thing.x) * Maze.X[thing.way] + (y - thing.y) * Maze.Y[thing.way] > 0;
        if (!thing.hunts && sees && (ahead || far[spot] <= 2)) {
            thing.hunts = true;
            thing.next = clock + 500;
            voice(thing, 0.8f);
            return;
        }
        if (far[spot] > 10) thing.hunts = false;
        thing.next = clock + (thing.hunts ? boss ? 650 : MOB_STEP : 900 + random.nextInt(1500));
        if (thing.hunts) {
            for (int to = 0; to < 4; to++) {
                int nx = thing.x + Maze.X[to];
                int ny = thing.y + Maze.Y[to];
                if (!maze.isOpen(nx, ny) || far[ny * maze.size + nx] >= far[spot]) continue;
                boolean there = nx == x && ny == y;
                // Around whatever stands in its way.
                if (!there && maze.at(nx, ny) != null) continue;
                thing.way = to;
                // You see it come when you look at it.
                if (there) meet(thing, way != (to + 2 & 3) || isBlind());
                else go(thing, nx, ny);
                return;
            }
        } else if (!boss) {
            thing.way = random.nextInt(4);
            int nx = thing.x + Maze.X[thing.way];
            int ny = thing.y + Maze.Y[thing.way];
            if (random.nextInt(3) > 0 && maze.isOpen(nx, ny) && maze.at(nx, ny) == null && !(nx == x && ny == y)) go(thing, nx, ny);
        }
    }

    private void go(Maze.Thing thing, int nx, int ny) {
        thing.fromX = thing.x;
        thing.fromY = thing.y;
        thing.x = nx;
        thing.y = ny;
        thing.moved = clock;
    }

    /** Whoever is near can be heard, and without eyes that is all there is. */
    private void listen() {
        if (clock < listened) return;
        listened = clock + (isBlind() ? 900 : 4500) + random.nextInt(500);
        List<Maze.Thing> near = maze.things.stream().filter(thing -> !thing.gone && (thing.kind == Maze.Kind.MOBS || isBlind() && (thing.kind == Maze.Kind.PORTAL || thing.kind == Maze.Kind.SHRINE || thing.kind == Maze.Kind.NPC || thing.kind == Maze.Kind.GATE))
            && far[thing.y * maze.size + thing.x] >= 0 && far[thing.y * maze.size + thing.x] <= (thing.kind == Maze.Kind.PORTAL ? 14 : 9)).toList();
        if (near.isEmpty()) return;
        Maze.Thing thing = near.get(random.nextInt(near.size()));
        float loud = 1 - far[thing.y * maze.size + thing.x] / 16f;
        if (thing.kind == Maze.Kind.MOBS) voice(thing, loud * loud);
        else if (thing.kind == Maze.Kind.NPC) sound(pad -> from(pad, thing, SoundEvents.VILLAGER_AMBIENT, loud * loud, 1, "Somebody mumbles"));
        else if (thing.kind == Maze.Kind.GATE) sound(pad -> from(pad, thing, SoundEvents.AMETHYST_BLOCK_CHIME, loud, 0.6f, "A hatch rattles"));
        else sound(pad -> from(pad, thing, thing.kind == Maze.Kind.PORTAL ? SoundEvents.PORTAL_AMBIENT : SoundEvents.BEACON_AMBIENT, loud * loud, 1, thing.kind == Maze.Kind.PORTAL ? "The way down hums" : "A crystal hums"));
    }

    private void voice(Maze.Thing thing, float loud) {
        Fighter.Place place = place();
        Fighter.Mob mob = thing.mobs.length == 0 ? place.boss() : place.mobs().get(thing.mobs[0]);
        sound(pad -> from(pad, thing, voice(mob.look().body(), 0), loud, 0.9f + 0.2f * random.nextFloat(), mob.name()));
    }

    /** From where it is, as you stand there. Seen from above, up is ahead. */
    private void from(Pad pad, Maze.Thing thing, SoundEvent sound, float loud, float pitch, String who) {
        double yaw = firstPerson ? way * Math.PI / 2 : 0;
        double dx = thing.x - x;
        double dy = thing.y - y;
        float right = (float) (dx * Math.cos(yaw) + dy * Math.sin(yaw));
        float ahead = (float) (dx * Math.sin(yaw) - dy * Math.cos(yaw));
        pad.playAt(sound, loud, pitch, right, ahead);
        // The setting of the game for those who can not hear.
        if (isBlind() && Minecraft.getInstance().options.showSubtitles().get()) tell(who + (Math.abs(right) > Math.abs(ahead) ? right > 0 ? ", to the right" : ", to the left" : ahead > 0 ? ", ahead" : ", behind you"));
    }

    /** What a mob sounds like: 0 for just being there, 1 when it is hit and 2 when it dies. */
    private static SoundEvent voice(Body body, int kind) {
        SoundEvent[] all = switch (body) {
            case ENDERMAN -> new SoundEvent[] {SoundEvents.ENDERMAN_AMBIENT, SoundEvents.ENDERMAN_HURT, SoundEvents.ENDERMAN_DEATH};
            case SKELETON -> new SoundEvent[] {SoundEvents.SKELETON_AMBIENT, SoundEvents.SKELETON_HURT, SoundEvents.SKELETON_DEATH};
            case GOLEM -> new SoundEvent[] {SoundEvents.IRON_GOLEM_STEP, SoundEvents.IRON_GOLEM_HURT, SoundEvents.IRON_GOLEM_DEATH};
            case WARDEN -> new SoundEvent[] {SoundEvents.WARDEN_AMBIENT, SoundEvents.WARDEN_HURT, SoundEvents.WARDEN_DEATH};
            case DRAGON -> new SoundEvent[] {SoundEvents.ENDER_DRAGON_GROWL, SoundEvents.ENDER_DRAGON_HURT, SoundEvents.ENDER_DRAGON_GROWL};
            case MITE -> new SoundEvent[] {SoundEvents.ENDERMITE_AMBIENT, SoundEvents.ENDERMITE_HURT, SoundEvents.ENDERMITE_DEATH};
            case SLIME -> new SoundEvent[] {SoundEvents.SLIME_SQUISH, SoundEvents.SLIME_HURT, SoundEvents.SLIME_DEATH};
            case MAGMA -> new SoundEvent[] {SoundEvents.MAGMA_CUBE_SQUISH, SoundEvents.MAGMA_CUBE_HURT, SoundEvents.MAGMA_CUBE_DEATH};
            case SPIDER -> new SoundEvent[] {SoundEvents.SPIDER_AMBIENT, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_DEATH};
            case GUARDIAN -> new SoundEvent[] {SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundEvents.ELDER_GUARDIAN_HURT, SoundEvents.ELDER_GUARDIAN_DEATH};
            case BLAZE -> new SoundEvent[] {SoundEvents.BLAZE_AMBIENT, SoundEvents.BLAZE_HURT, SoundEvents.BLAZE_DEATH};
            case GHAST -> new SoundEvent[] {SoundEvents.GHAST_AMBIENT, SoundEvents.GHAST_HURT, SoundEvents.GHAST_DEATH};
            case PHANTOM -> new SoundEvent[] {SoundEvents.PHANTOM_AMBIENT, SoundEvents.PHANTOM_HURT, SoundEvents.PHANTOM_DEATH};
            case ILLAGER -> new SoundEvent[] {SoundEvents.EVOKER_AMBIENT, SoundEvents.EVOKER_HURT, SoundEvents.EVOKER_DEATH};
            case COPPER -> new SoundEvent[] {SoundEvents.COPPER_GOLEM_STEP, SoundEvents.COPPER_GOLEM_HURT, SoundEvents.COPPER_GOLEM_DEATH};
            case CREAKING -> new SoundEvent[] {SoundEvents.CREAKING_AMBIENT, SoundEvents.CREAKING_SWAY, SoundEvents.CREAKING_DEATH};
            case WITHER -> new SoundEvent[] {SoundEvents.WITHER_AMBIENT, SoundEvents.WITHER_HURT, SoundEvents.WITHER_DEATH};
            case FROG -> new SoundEvent[] {SoundEvents.FROG_AMBIENT, SoundEvents.FROG_HURT, SoundEvents.FROG_DEATH};
            default -> new SoundEvent[] {SoundEvents.ZOMBIE_AMBIENT, SoundEvents.ZOMBIE_HURT, SoundEvents.ZOMBIE_DEATH};
        };
        return all[kind];
    }

    private void fightSound(Pad pad, String what) {
        Body body = (fight.lands > 0 ? fight.striker : fight.foes.get(fight.aim)).look.body();
        float pitch = 0.9f + 0.2f * random.nextFloat();
        switch (what) {
            case "swing" -> pad.play(SoundEvents.PLAYER_ATTACK_SWEEP, 0.3f, pitch);
            case "miss" -> pad.play(SoundEvents.PLAYER_ATTACK_NODAMAGE, 0.5f, pitch);
            case "hit" -> pad.play(voice(body, 1), 0.5f, pitch);
            case "crit" -> pad.play(SoundEvents.PLAYER_ATTACK_CRIT, 0.6f, pitch);
            case "cut" -> pad.play(SoundEvents.TURTLE_EGG_BREAK, 0.8f, 0.6f);
            case "die" -> pad.play(voice(body, 2), 0.6f, pitch);
            case "skill" -> pad.play(SoundEvents.ENDERMAN_TELEPORT, 0.35f, 1.3f);
            case "block" -> pad.play(SoundEvents.SHIELD_BLOCK.value(), 0.7f, pitch);
            case "guard" -> pad.play(SoundEvents.ARMOR_EQUIP_IRON.value(), 0.7f, 0.8f);
            case "slam" -> pad.play(SoundEvents.MACE_SMASH_GROUND, 0.5f, pitch);
            case "run" -> pad.play(SoundEvents.STONE_STEP, 0.6f, 1.4f);
            case "trick" -> pad.play(switch ((floor - 1) / Fighter.FLOORS_EACH % SECRETS.size()) {
                case 0 -> SoundEvents.TURTLE_EGG_HATCH;
                case 1 -> SoundEvents.WEATHER_RAIN;
                case 2 -> SoundEvents.TNT_PRIMED;
                case 3 -> SoundEvents.FROG_TONGUE;
                case 4 -> SoundEvents.NOTE_BLOCK_PLING.value();
                case 6 -> SoundEvents.BUCKET_EMPTY;
                case 7 -> SoundEvents.AMETHYST_BLOCK_CHIME;
                case 8 -> SoundEvents.WOLF_SHAKE;
                case 10 -> SoundEvents.PLAYER_SPLASH_HIGH_SPEED;
                case 11 -> SoundEvents.SHEEP_SHEAR;
                case 12 -> SoundEvents.GHAST_SHOOT;
                case 13 -> SoundEvents.LIGHTNING_BOLT_THUNDER;
                case 14 -> SoundEvents.CREAKING_FREEZE;
                case 15 -> SoundEvents.BOOK_PAGE_TURN;
                case 16 -> SoundEvents.ARMOR_EQUIP_LEATHER.value();
                case 17 -> SoundEvents.BARREL_OPEN;
                case 18 -> SoundEvents.GLASS_BREAK;
                case 19 -> SoundEvents.BEACON_ACTIVATE;
                default -> SoundEvents.ANVIL_LAND;
            }, 0.8f, 1);
            case "SHOT" -> pad.play(SoundEvents.SKELETON_SHOOT, 0.5f, pitch);
            case "BREATH" -> pad.play(body == Body.WARDEN ? SoundEvents.WARDEN_SONIC_BOOM : SoundEvents.ENDER_DRAGON_SHOOT, 0.5f, pitch);
            case "BLINK" -> pad.play(SoundEvents.ENDERMAN_TELEPORT, 0.5f, pitch);
            case "SLASH", "STAB", "SLAM", "LEAP" -> pad.play(SoundEvents.PLAYER_ATTACK_SWEEP, 0.3f, 0.7f * pitch);
            case "coin" -> pad.play(SoundEvents.BELL_BLOCK, 0.5f, 0.6f);
            case "flip" -> pad.play(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 0.7f);
            case "charge" -> pad.play(SoundEvents.WARDEN_SONIC_CHARGE, 0.3f, 1.3f);
            case "ouch" -> pad.play(SoundEvents.PLAYER_HURT, 0.5f, pitch);
            default -> pad.play(voice(body, 0), 0.5f, pitch);
        }
    }

    /** The keys that are down right now. In first person they turn you, from above they are the ways on the map. */
    private void walk(Pad pad) {
        if (clock - moved < stepTime() || clock - turned < TURN || sinks >= 0 || tripped >= 0 || waits() || clock - entered < LAND * 2 / 3 || clock - reached < 700) return;
        boolean up = pad.held(GLFW.GLFW_KEY_W) || pad.held(GLFW.GLFW_KEY_UP);
        boolean down = pad.held(GLFW.GLFW_KEY_S) || pad.held(GLFW.GLFW_KEY_DOWN);
        boolean left = pad.held(GLFW.GLFW_KEY_A) || pad.held(GLFW.GLFW_KEY_LEFT);
        boolean right = pad.held(GLFW.GLFW_KEY_D) || pad.held(GLFW.GLFW_KEY_RIGHT);
        if (firstPerson) {
            if (left != right) turn(left ? -1 : 1);
            else if (up != down) step(up ? way : way + 2 & 3);
            else if (pad.held(GLFW.GLFW_KEY_Q) != pad.held(GLFW.GLFW_KEY_E)) step(way + (pad.held(GLFW.GLFW_KEY_E) ? 1 : 3) & 3);
            return;
        }
        int to = up ? 0 : right ? 1 : down ? 2 : left ? 3 : -1;
        if (to < 0) return;
        if (to != way) turn(to - way);
        step(to);
    }

    @Override
    void key(int key) {
        if (details != null) {
            if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_BACKSPACE) details = null;
        } else if (ending != null) {
            if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) ending = null;
        } else if (meets != null) {
            int number = key - GLFW.GLFW_KEY_1;
            if (number == did.length) meets = null;
            else if (number >= 0 && number < did.length) answer(Fate.values()[number]);
        } else if (altar != null) {
            if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_3) bless(key - GLFW.GLFW_KEY_1);
        } else if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_9 && !reading) {
            int number = key - GLFW.GLFW_KEY_1;
            if (number < keys.size()) keys.get(number).run();
        } else if (key == GLFW.GLFW_KEY_V) {
            firstPerson = !firstPerson;
        } else if (reading && (key == GLFW.GLFW_KEY_B || key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER)) {
            reading = false;
        } else if (key == GLFW.GLFW_KEY_B && pages > 0 && party != null) {
            reading = true;
        } else if (fight != null && key == GLFW.GLFW_KEY_SPACE) {
            fight.block();
        } else if (fight != null) {
            int way = key == GLFW.GLFW_KEY_W || key == GLFW.GLFW_KEY_UP ? 0 : key == GLFW.GLFW_KEY_D || key == GLFW.GLFW_KEY_RIGHT ? 1 : key == GLFW.GLFW_KEY_S || key == GLFW.GLFW_KEY_DOWN ? 2 : key == GLFW.GLFW_KEY_A || key == GLFW.GLFW_KEY_LEFT ? 3 : -1;
            if (way >= 0) type(way);
            if (fight.asks() == null) return;
            if (key == GLFW.GLFW_KEY_A || key == GLFW.GLFW_KEY_LEFT) fight.aimNext(-1);
            if (key == GLFW.GLFW_KEY_D || key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_TAB) fight.aimNext(1);
        }
    }

    // The camp.

    boolean pay(int cost) {
        if (gold < cost) return false;
        gold -= cost;
        return true;
    }

    int swordCost() {
        return 30 + 25 * sword;
    }

    int armourCost() {
        return 25 + 25 * armour;
    }

    int potionCost() {
        return 14 + 3 * deepest;
    }

    /** Puts them into the team, or out of it. */
    void choose(int hero) {
        if (chosen.remove((Integer) hero)) return;
        if (chosen.size() == TEAM) chosen.removeFirst();
        chosen.add(hero);
    }

    /** Who comes for one Summoning Eye. Somebody you have gets a star, and with all stars there is gold. */
    int summon() {
        eyes--;
        double luck = 100 * random.nextDouble();
        Rarity rarity = Rarity.COMMON;
        for (Rarity each : Rarity.values()) {
            rarity = each;
            luck -= each.chance;
            if (luck < 0) break;
        }
        Rarity rolled = rarity;
        List<Hero> could = Fighter.HEROES.stream().skip(1).filter(hero -> hero.rarity() == rolled).toList();
        int hero = Fighter.HEROES.indexOf(could.get(random.nextInt(could.size())));
        if (stars[hero] == STARS) {
            gold += 100 * (rarity.ordinal() + 1);
            tell(Fighter.HEROES.get(hero).name() + " has all stars. +" + 100 * (rarity.ordinal() + 1) + " gold");
        } else {
            tell(stars[hero] == 0 ? Fighter.HEROES.get(hero).name() + " joins you!" : Fighter.HEROES.get(hero).name() + " gets a star.");
            // Whoever comes first goes with you right away.
            if (stars[hero]++ == 0 && chosen.size() < TEAM) chosen.add(hero);
        }
        return hero;
    }

    @Override
    List<Score> scores() {
        // You do not count as one of the heroes.
        double heroes = Arrays.stream(stars).skip(1).filter(star -> star > 0).count() / (stars.length - 1d);
        double done = 100 * (heroes + deeds.size() / (double) Deed.values().length + endings.size() / (double) Fate.values().length) / 3;
        return List.of(new Score("dungeon.deepest", "Floor", "Deepest floor", Kind.COUNT, deepest), new Score("dungeon.level", "Level", "Highest level", Kind.COUNT, level),
            new Score("dungeon.done", "Done", "Heroes, secrets, endings", Kind.PERCENT, done));
    }

    @Override
    List<String> info() {
        if (party == null) return List.of("In the camp, level " + level, Market.coins(gold) + " gold, " + eyes + " eyes");
        Fighter you = party.getFirst();
        return List.of("Floor " + floor + ", level " + level, Math.round(you.health) + "/" + Math.round(you.most) + " health, " + Market.coins(gold) + " gold");
    }

    // The pictures.

    @Override
    void fit(int wide, int high) {
        grow(wide, high);
    }

    @Override
    void draw(Pad pad, long now) {
        this.pad = pad;
        if (!askedSkin) skin();
        long passed = looked == 0 ? 0 : Math.clamp(now - looked, 0, 100);
        looked = now;
        keys.clear();
        if (party != null && fight == null) walk(pad);
        // While you read, everyone waits.
        update(waits() ? clock : clock + passed);
        if (party == null) camp(pad, now);
        else if (fight == null) floor(pad, now);
        else fight(pad, now);
        if (reading && party != null) book(pad);
        if (altar != null) altar(pad);
        if (meets != null) talk(pad, now);
        if (ending != null) ending(pad);
        if (details != null && party != null) {
            int wide = Math.min(230, width - 8);
            int left = (width - wide) / 2;
            pad.above();
            pad.fill(0, 0, width, height, 0xB0000000);
            pad.spot(0, 0, width, height, () -> details = null);
            pad.fill(left - 5, 0, wide + 10, height, details.hero.rarity().colour);
            pad.fill(left - 4, 0, wide + 8, height, 0xFF181024);
            pad.spot(left - 4, 0, wide + 8, height, () -> {});
            details(pad, left, wide);
        }
        if (toastIcon != null && clock - toastAt < 5000) {
            int wide = Math.max(150, pad.wide(toast) + 38);
            int left = (width - wide) / 2;
            pad.above();
            pad.fill(left - 1, 33, wide + 2, 30, 0xFFFFD040);
            pad.fill(left, 34, wide, 28, 0xF0181024);
            pad.item(toastIcon, left + 6, 39, 18);
            pad.text(toast, left + 30, 39, 0xFFFFE080);
            pad.text(toastUnder, left + 30, 50, 0xFFC890FF);
        }
    }

    private void talk(Pad pad, long now) {
        Npc npc = npc(meets);
        int wide = 236;
        int left = (width - wide) / 2;
        int row = Math.min(23, (height - 62) / (did.length + 1));
        int top = Math.max(2, (height - 46 - row * (did.length + 1)) / 2);
        pad.above();
        pad.fill(0, 0, width, height, 0x90000000);
        pad.spot(0, 0, width, height, () -> {});
        pad.fill(left - 1, top - 1, wide + 2, 30, 0xFF60C060);
        pad.fill(left, top, wide, 28, 0xF0181024);
        pad.text(npc.hero.name(), left + 8, top + 5, 0xFF80FF80);
        pad.text(npc.says, left + 8, top + 16, 0xFFFFFFFF);
        for (int i = 0; i < did.length; i++) {
            Fate fate = Fate.values()[i];
            boolean can = can(fate);
            int y = top + 34 + i * row;
            pad.plate(left, y, wide, row - 1, can ? pad.scheme.card : pad.scheme.inner, can, can && pad.over(left, y, wide, row - 1));
            pad.item(fate.icon, left + 4, y + (row - 15) / 2f, 14);
            pad.text((i + 1) + " " + fate.verb + (fate == Fate.CAPTAIN && recruitCost() > 0 ? " for " + recruitCost() + " gold" : ""), left + 23, y + (row - 20) / 2 + 1, can ? pad.scheme.text : pad.scheme.faint);
            pad.text(fate == Fate.PUPPETEER && !can ? "You need a mage in your team" : fate.about, left + 23, y + (row - 20) / 2 + 11, can ? pad.scheme.accent() : pad.scheme.faint);
            if (can) pad.spot(left, y, wide, row - 1, () -> answer(fate));
        }
        pad.button((did.length + 1) + " Not now", left, top + 36 + did.length * row, wide, true, () -> meets = null);
    }

    private void ending(Pad pad) {
        int y = height / 2 - 70;
        pad.above();
        pad.fill(0, 0, width, height, 0xE8000000);
        pad.middle("You have reached the bottom", width / 2, y, 0xFFB8B0C8);
        pad.big(ending.ending, width / 2, y + 16, 2, 0xFFFFE080);
        for (int i = 0; i < ending.story.size(); i++) pad.middle(ending.story.get(i), width / 2, y + 44 + i * 13, 0xFFFFFFFF);
        pad.item(ending.icon, width / 2f - 10, y + 88, 20);
        pad.middle(ending.label + ": " + ending.gift + ", for good", width / 2, y + 112, Pad.GOOD);
        pad.middle(endings.size() + " of " + Fate.values().length + " endings. It goes on below, and the story starts anew.", width / 2, y + 126, 0xFFB8B0C8);
        pad.spot(0, 0, width, height, () -> ending = null);
    }

    /** What you are after, under the name of the floor. */
    private void goals(Pad pad) {
        int bottom = (floor + BOTTOM - 1) / BOTTOM * BOTTOM;
        pad.text(hidden != null ? "Secret floor, below floor " + floor : "Floor " + floor + " of " + bottom, 6, 16, 0xFFB8B0C8);
        int y = 46;
        Fate fate = Fate.of(story);
        if (Arrays.stream(story).sum() > 0) {
            pad.text("Your way: " + fate.label + (fate == Fate.WANDERER ? "" : " " + story[fate.ordinal()]), 6, y, 0xFFFFE080);
            y += 11;
        }
        for (Fighter one : party) {
            if (!one.isGuest() || !one.lives()) continue;
            pad.text("Bring " + one.name + " to the way down", 6, y, 0xFF80FF80);
            y += 11;
        }
        int legs = lostLegs();
        if (legs > 0) pad.text(legs + (legs == 1 ? " leg" : " legs") + " lost, all of you are slower", 6, y, Pad.BAD);
    }

    private void altar(Pad pad) {
        int wide = 210;
        int left = (width - wide) / 2;
        int top = Math.max(4, height / 2 - 70);
        pad.above();
        pad.fill(0, 0, width, height, 0xA0000000);
        // Nothing behind it can be clicked.
        pad.spot(0, 0, width, height, () -> {});
        pad.big("Choose a blessing", width / 2, top, 1.4f, 0xFFFFE080);
        List<Blessing> offers = offers();
        for (int i = 0; i < offers.size(); i++) {
            Blessing blessing = offers.get(i);
            int number = i;
            int y = top + 20 + i * 36;
            pad.plate(left, y, wide, 33, pad.scheme.card, true, pad.over(left, y, wide, 33));
            pad.item(blessing.icon, left + 6, y + 7, 19);
            pad.text((i + 1) + " " + blessing.label + (has(blessing) > 0 ? ", you have " + has(blessing) : ""), left + 32, y + 7, pad.scheme.text);
            pad.text(blessing.about, left + 32, y + 19, pad.scheme.accent());
            pad.spot(left, y, wide, 33, () -> bless(number));
        }
        pad.middle("It lasts until you are back in the camp.", width / 2, top + 133, 0xFFB8B0C8);
    }

    /** What the altars gave you, under the name of the floor. */
    private void blessings(Pad pad) {
        int x = 5;
        boolean over = pad.over(5, 28, 15 * ((int) Arrays.stream(blessed).filter(count -> count > 0).count() + (worn == null ? 0 : 1)), 14);
        if (!over) goals(pad);
        if (worn != null) {
            pad.item(worn.icon, x, 28, 13);
            pad.outline(x - 1, 27, 15, 15, 0xFFFFC040);
            if (pad.over(x, 28, 14, 14)) pad.text(worn.label + ": " + worn.about, 6, 45, 0xFFFFE080);
            x += 17;
        }
        for (Blessing blessing : Blessing.values()) {
            int count = has(blessing);
            if (count == 0) continue;
            pad.item(blessing.icon, x, 28, 13);
            if (pad.over(x, 28, 14, 14)) pad.text(blessing.label + (count > 1 ? " x" + count : "") + ": " + blessing.about, 6, 45, 0xFFFFE080);
            x += 15;
        }
    }

    private void book(Pad pad) {
        Secret secret = SECRETS.get((floor - 1) / Fighter.FLOORS_EACH % SECRETS.size());
        int[] order = secret();
        int wide = 282;
        int high = 54 + 38 * PAGES;
        int left = (width - wide) / 2;
        int top = Math.max(2, (height - high) / 2);
        pad.above();
        pad.fill(0, 0, width, height, 0xA0000000);
        pad.fill(left - 2, top - 2, wide + 4, high + 4, 0xFF4A2C14);
        pad.fade(left, top, wide, high, 0xFFF2E4C0, 0xFFD8C090);
        pad.plain(secret.name(), left + (wide - pad.wide(secret.name())) / 2, top + 7, 0xFF7A1818);
        for (int i = 0; i < PAGES; i++) {
            int y = top + 22 + i * 38;
            if (i >= pages) {
                pad.plain("This page is missing. Look for more books.", left + 10, y + 10, 0xFFA08860);
                continue;
            }
            // One sentence in each line, as far as there are two.
            String[] lines = secret.pages().get(i).split("(?<=\\.) ", 2);
            for (int k = 0; k < lines.length; k++) pad.plain(lines[k], left + 10, y + k * 10, 0xFF3A2410);
            pad.plain((i + 1) + ".   " + ARROWS[order[2 * i]] + "   " + ARROWS[order[2 * i + 1]], left + 10, y + 22, 0xFF7A1818);
        }
        pad.plain(pages < PAGES ? "Something is written on the back." : "On the back: " + SECRETS.get((floor - 1) % Hidden.EVERY / Fighter.FLOORS_EACH).back(), left + 10, top + high - 26, 0xFF3A5A18);
        pad.plain("All of it on your turn, before its boss. B closes.", left + 10, top + high - 13, 0xFF806840);
        pad.spot(0, 0, width, height, () -> reading = false);
    }

    /** Yours, as it is right now. */
    private void skin() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        askedSkin = true;
        var skin = mc.player.getSkin();
        Figure.slim = skin.model() == PlayerModelType.SLIM;
        var texture = mc.getTextureManager().getTexture(skin.body().texturePath());
        if (texture instanceof DynamicTexture own && own.getPixels() != null) Figure.you = new Diorama.Skin(own.getPixels().getWidth(), own.getPixels().getHeight(), own.getPixels().getPixels());
        else if (skin.body().texturePath().getNamespace().equals("minecraft")) Figure.you = Diorama.skin(skin.body().texturePath().getPath().replaceAll("^textures/|\\.png$", ""));
    }

    private void numbered(Pad pad, String label, int x, int y, int wide, boolean active, Runnable action) {
        int number = keys.size() + 1;
        keys.add(active ? action : () -> {});
        pad.button(number + " " + label, x, y, wide, active, action);
    }

    private void view(Pad pad, long now, int wide, Consumer<Diorama> build) {
        if (picture.due("dungeon", wide, height, now)) {
            build.accept(picture);
            picture.paintLater();
        }
        picture.draw(pad, 0, 0, wide, height);
    }

    /** What you do not see any more: everything, or the side of the lost eye. */
    private void blindness(Pad pad) {
        Fighter you = party.getFirst();
        if (you.eyes == 0) pad.fill(0, 0, width, height, 0xFF000000);
        if (you.eyes != 1 || !firstPerson) return;
        int strips = 24;
        for (int i = 0; i < strips; i++) pad.fill(i * width / 2 / strips, 0, width / 2 / strips + 1, height, Math.round(255 * (1 - Stage.smooth(i, strips * 0.45f, strips))) << 24);
    }

    private void line(Pad pad, String text, int y, float share) {
        // The game draws a text with almost no colour as a full one.
        if (text.isEmpty() || share < 0.05f) return;
        int half = text.length() * 3 + 10;
        pad.fill(width / 2 - half, y - 4, half * 2, 16, Stage.alpha(0xA0000000, share));
        pad.middle(text, width / 2, y, Stage.alpha(0xFFFFFFFF, share));
    }

    private void floor(Pad pad, long now) {
        if (!isBlind()) view(pad, now, width, d -> DungeonScene.walk(d, this, clock));
        blindness(pad);
        pad.fade(0, 0, width, 30, 0xA0000000, 0);
        pad.text(place().name(), 6, 5, 0xFFFFFFFF);
        blessings(pad);
        float enters = (clock - entered) / 2600f;
        if (enters < 1) {
            float shows = Stage.smooth(enters, 0.15f, 0.35f) * (1 - Stage.smooth(enters, 0.8f, 1));
            pad.fill(0, 0, width, height, Stage.alpha(0xFF000000, 1 - Stage.smooth(enters, 0, 0.3f)));
            if (shows > 0.05f) {
                pad.big(place().name(), width / 2, height / 2 - 34, 2, Stage.alpha(0xFFFFFFFF, shows));
                pad.big(hidden != null ? "A secret floor" : "Floor " + floor, width / 2, height / 2 - 12, 1.3f, Stage.alpha(hidden != null ? 0xFFFFD040 : Fighter.isBoss(floor) ? 0xFFFF5040 : 0xFFC8A0FF, shows));
            }
        } else {
            line(pad, told, height / 4, Stage.clamp(((entered + 2600 > toldAt ? 6000 : 3600) - (clock - toldAt)) / 500f));
        }
        if (sinks >= 0) pad.fill(0, 0, width, height, Stage.alpha(0xFF1A0428, Stage.smooth((clock - sinks) / (float) SINK, 0.55f, 1)));
        if (isBlind()) pad.middle("You have no eyes. Listen.", width / 2, height / 2, 0xFF504860);
        else map(pad);
        int top = height - 38;
        cards(pad, top);
        int wide = 84;
        int x = width - 2 * wide - 6;
        numbered(pad, "Potion " + potions, x, top + 3, wide, potions > 0 && neediest().health < neediest().most, () -> use(drink()));
        numbered(pad, "Eat " + food, x + wide + 2, top + 3, wide, food > 0 && hunger <= 70, () -> use(eat()));
        numbered(pad, "Bandage " + bandages, x, top + 20, wide, bandages > 0 && party.stream().anyMatch(one -> one.bleeds), () -> use(bandage()));
        numbered(pad, "Eye " + eyes, x + wide + 2, top + 20, wide, eyes > 0 && party.stream().anyMatch(one -> one.eyes < 2), () -> use(eye()));
        // Hunger, over the buttons.
        pad.item(hunger > 30 ? Items.COOKED_BEEF : Items.ROTTEN_FLESH, x - 1, top - 13, 11);
        pad.bar(x + 12, top - 10, 2 * wide - 10, hunger / 100.0, hunger > 30 ? 0xFFD08030 : Pad.BAD);
        pad.button(firstPerson ? "V From above" : "V Your eyes", width - 84, 4, 80, true, () -> firstPerson = !firstPerson);
        pad.button(sure ? "Sure?" : "Camp", width - 130, 4, 44, true, () -> {
            if (sure) leave();
            sure = !sure;
        });
        if (pages > 0) pad.button("B Books " + pages, width - 200, 4, 66, true, () -> reading = true);
        if (steps < 4 && enters >= 1) line(pad, firstPerson ? "W and S to walk, A and D to turn, Q and E to the side" : "W, A, S and D to walk", height / 4 + 22, 1);
    }

    private void use(String what) {
        if (what == null) return;
        if (fight != null) {
            bag = false;
            fight.pass(what);
        } else {
            tell(what);
        }
    }

    private void map(Pad pad) {
        int dot = 2;
        int left = width - maze.size * dot - 6;
        int top = 24;
        pad.fill(left - 2, top - 2, maze.size * dot + 4, maze.size * dot + 4, 0x90000000);
        for (int my = 0; my < maze.size; my++) {
            int from = -1;
            // One bar for all places in a row.
            for (int mx = 0; mx <= maze.size; mx++) {
                boolean seen = mx < maze.size && maze.seen[my * maze.size + mx];
                if (seen && from < 0) from = mx;
                if (seen || from < 0) continue;
                pad.fill(left + from * dot, top + my * dot, (mx - from) * dot, dot, 0xFF6A6478);
                from = -1;
            }
        }
        for (Maze.Thing thing : maze.things) {
            if (thing.gone || thing.kind == Maze.Kind.TORCH || !maze.seen[thing.y * maze.size + thing.x]) continue;
            // Those who walk only while you see them.
            if (thing.kind == Maze.Kind.MOBS && !maze.sees(x, y, thing.x, thing.y)) continue;
            int colour = switch (thing.kind) {
                case MOBS -> 0xFFFF4040;
                case PORTAL -> 0xFFE060FF;
                case CHEST -> 0xFFFFC040;
                case SHRINE -> 0xFF60FFC0;
                case BOOK -> 0xFF70B0FF;
                case ALTAR -> 0xFFFFFFA0;
                case NPC -> 0xFF60FF60;
                case GATE -> 0xFFFF70D0;
                default -> 0xFFB08050;
            };
            pad.fill(left + thing.x * dot, top + thing.y * dot, dot, dot, colour);
        }
        pad.fill(left + x * dot - 1, top + y * dot - 1, dot + 2, dot + 2, 0xFFFFFFFF);
        pad.fill(left + x * dot + Maze.X[way] * 2, top + y * dot + Maze.Y[way] * 2, dot, dot, 0xFFFFFFFF);
    }

    /** Everyone of the team: a little body that shows what is lost, and their health. */
    private void cards(Pad pad, int top) {
        int room = width - 2 * 84 - 14;
        int wide = Math.min(110, room / party.size());
        for (int i = 0; i < party.size(); i++) {
            Fighter one = party.get(i);
            int left = 4 + i * wide;
            boolean turn = fight != null && fight.asks() == one;
            pad.fill(left, top, wide - 3, 34, turn ? 0xD0302848 : 0xB0100C18);
            pad.spot(left, top, wide - 3, 34, () -> details = one);
            pad.outline(left, top, wide - 3, 34, pad.over(left, top, wide - 3, 34) ? 0xFFFFFFFF : turn ? 0xFF50FF70 : one.lives() ? one.hero.rarity().colour : 0xFF504850);
            doll(pad, one, left + 4, top + 4);
            int text = left + 22;
            int free = wide - 29;
            String name = one.name;
            while (name.length() > 3 && Minecraft.getInstance().font.width(name) > free) name = name.substring(0, name.length() - 1);
            pad.text(name, text, top + 4, one.lives() ? 0xFFFFFFFF : 0xFF807880);
            pad.bar(text, top + 15, free, one.health / one.most, one.health < one.most * 0.3 ? Pad.BAD : Pad.GOOD);
            pad.text(!one.lives() ? "Dead" : one.bleeds ? "Bleeds" : String.valueOf(Math.round(one.health)), text, top + 23, one.bleeds || !one.lives() ? Pad.BAD : 0xFFB8B0C8);
        }
    }

    private static void doll(Pad pad, Fighter one, int x, int y) {
        int there = one.lives() ? 0xFFD0C8E0 : 0xFF605860;
        int gone = 0xFF5A1818;
        pad.fill(x + 4, y, 6, 6, there);
        pad.fill(x + 5, y + 2, 1, 2, one.eyes > 1 ? 0xFF6020A0 : 0xFFFF2020);
        pad.fill(x + 8, y + 2, 1, 2, one.eyes > 0 ? 0xFF6020A0 : 0xFFFF2020);
        pad.fill(x + 4, y + 7, 6, 9, there);
        pad.fill(x, y + 7, 3, 9, one.rightArm ? there : gone);
        pad.fill(x + 11, y + 7, 3, 9, one.leftArm ? there : gone);
        pad.fill(x + 4, y + 17, 2, 8, one.legs > 1 ? there : gone);
        pad.fill(x + 8, y + 17, 2, 8, one.legs > 0 ? there : gone);
    }

    private void fight(Pad pad, long now) {
        Fighter asks = fight.asks();
        Fighter foe = fight.foes.get(fight.aim);
        boolean blind = isBlind();
        int wide = 128;
        int left = width - wide - 4;
        int top = height - 38;
        // The part under the mouse is red on the foe itself.
        List<Integer> parts = new ArrayList<>();
        for (int i = 0; i < foe.parts.length; i++) if (foe.parts[i] > 0) parts.add(i);
        int list = top - 8 - parts.size() * 22;
        String marked = null;
        if (asks != null && aiming) for (int i = 0; i < parts.size(); i++) if (pad.over(left, list + i * 22, wide, 21)) marked = foe.plan.parts.get(parts.get(i)).id();
        if (foe.plan == Fighter.Plan.BLOB) marked = null;
        String red = marked;
        if (!blind) view(pad, now, width, d -> DungeonScene.fight(d, this, clock, red));
        blindness(pad);
        pad.fade(0, 0, width, 30, 0xA0000000, 0);
        float hurts = Stage.clamp(1 - (clock - party.getFirst().wounded) / 450f);
        if (hurts > 0) {
            int blood = Stage.alpha(0xFFC01010, 0.55f * hurts);
            pad.fade(0, 0, width, height / 3, blood, 0);
            pad.fade(0, height * 2 / 3, width, height / 3 + 1, 0, blood);
        }
        line(pad, fight.told, 10, 1);
        if (blind) pad.middle("You only hear them.", width / 2, height / 2, 0xFF504860);
        nameX = nameY = -1000;
        for (int i = 0; i < fight.foes.size(); i++) if (clock - fight.began > 700) foe(pad, i, blind);
        for (Fight.Note note : fight.notes) note(pad, note, blind);
        cards(pad, top);
        pad.button(firstPerson ? "V From above" : "V Your eyes", 4, 4, 80, true, () -> firstPerson = !firstPerson);
        if (fight.coinFor != null) {
            coin(pad);
            return;
        }
        float comes = (clock - fight.began) / 1800f;
        if (foe.boss && comes < 1) pad.big(foe.name, (width - 132) / 2, height / 2 - 20, 2, Stage.alpha(0xFFFF5040, Math.max(0.05f, Stage.smooth(comes, 0.1f, 0.3f) * (1 - Stage.smooth(comes, 0.8f, 1)))));
        if (fight.lands > 0) incoming(pad);
        if (asks == null) return;
        if (pages > 0) pad.button("B Books " + pages, 4, 20, 80, true, () -> reading = true);
        if (aiming) {
            for (int i = 0; i < parts.size(); i++) {
                int part = parts.get(i);
                Part each = foe.plan.parts.get(part);
                int y = list + i * 22;
                keys.add(() -> strike(part));
                pad.plate(left, y, wide, 21, pad.scheme.card, true, false);
                pad.text(keys.size() + " " + each.label(), left + 5, y + 3, pad.scheme.text);
                pad.right((foe.covers == part ? "covered " : "") + asks.chance(foe, part, strike) + "%", left + wide - 5, y + 3, foe.covers == part ? 0xFF70B0FF : each.deadly() ? 0xFFFFB040 : pad.scheme.faint);
                pad.bar(left + 5, y + 14, wide - 10, foe.parts[part] / (each.share() * foe.most), Pad.BAD);
                pad.spot(left, y, wide, 21, () -> strike(part));
            }
            numbered(pad, "Back", width - 88, top + 3, 84, true, () -> aiming = false);
            return;
        }
        if (bag) {
            int y = top - 66;
            numbered(pad, "Potion " + potions, left, y, wide, potions > 0 && neediest().health < neediest().most, () -> use(drink()));
            numbered(pad, "Bandage " + bandages, left, y + 16, wide, bandages > 0 && party.stream().anyMatch(one -> one.bleeds && one.lives()), () -> use(bandage()));
            numbered(pad, "Eye " + eyes, left, y + 32, wide, eyes > 0 && party.stream().anyMatch(one -> one.eyes < 2 && one.lives()), () -> use(eye()));
            numbered(pad, "Back", left, y + 48, wide, true, () -> bag = false);
            return;
        }
        Fighter.Skill skill = asks.hero.skill();
        int y = top - 118;
        pad.text(asks.name + (asks.poised ? ", x2" : ""), left + 2, y - 12, 0xFFFFFFFF);
        for (Strike each : Strike.values()) {
            numbered(pad, each.label, left, y, wide, true, () -> {
                strike = each;
                aiming = true;
            });
            if (pad.over(left, y, wide, 14)) line(pad, each.about, 28, 1);
            y += 16;
        }
        y -= 16;
        numbered(pad, skill.label + (asks.waits > 0 ? " in " + asks.waits : ""), left, y + 16, wide, asks.waits == 0, fight::skill);
        if (pad.over(left, y + 16, wide, 14)) line(pad, skill.about, 28, 1);
        numbered(pad, "Guard", left, y + 32, wide, true, fight::guard);
        numbered(pad, "Bag", left, y + 48, wide, true, () -> bag = true);
        numbered(pad, "Flee", left, y + 64, wide, !foe.boss, fight::flee);
    }

    /** How long the blow still takes. In the green end of it you can block. */
    private void incoming(Pad pad) {
        long takes = fight.striker.takes;
        int wide = 140;
        int left = (width - wide) / 2;
        int y = height - 62;
        long zone = fight.window(party.stream().anyMatch(one -> one.guards && one == fight.striker.goal));
        int green = (int) Math.min(wide, wide * zone / takes);
        int at = (int) Math.clamp(wide - wide * (fight.lands - clock) / takes, 0, wide);
        pad.fill(left - 2, y - 2, wide + 4, 10, 0xC0000000);
        pad.fill(left + wide - green, y, green, 6, 0xFF40C050);
        pad.fill(left + at - 1, y - 3, 3, 12, fight.lands - clock <= zone ? 0xFFFFFFFF : 0xFFFFC040);
        pad.middle("Space in the green blocks it", width / 2, y - 13, 0xFFFFFFFF);
        pad.spot(0, 26, width, height - 66, fight::block);
    }

    private void strike(int part) {
        aiming = false;
        if (fight.asks() != null) fight.strike(part, strike);
    }

    /** Name and health over it, and a click aims at it. */
    private void foe(Pad pad, int number, boolean blind) {
        Fighter foe = fight.foes.get(number);
        if (!foe.lives()) return;
        float[] spot = DungeonScene.foeSpot(fight.foes, number);
        int x;
        int y;
        if (blind) {
            x = width * (number + 1) / (fight.foes.size() + 1);
            y = height / 3;
        } else {
            if (!picture.project(spot[0], foe.look.tall() + spot[1] + 0.15f, spot[2])) return;
            x = Math.clamp(Math.round(picture.x * width), 44, width - (fight.asks() != null ? 184 : 44));
            y = Math.clamp(Math.round(picture.y * height) - 26, 32, height - 70);
            if (Math.abs(x - nameX) < 96 && Math.abs(y - nameY) < 29) y = nameY > 61 ? nameY - 29 : nameY + 29;
            nameX = x;
            nameY = y;
        }
        boolean aimed = fight.aim == number && fight.asks() != null;
        pad.middle(blind ? "?" : foe.name, x, y, aimed ? 0xFFFFD040 : foe.boss ? 0xFFFF7060 : foe.trait != null ? foe.trait.colour : 0xFFFFFFFF);
        if (!blind) pad.bar(x - 32, y + 11, 64, foe.health / foe.most, Pad.BAD);
        if (!blind && foe.reels) pad.middle("reels", x, y + 18, 0xFFFFD040);
        else if (!blind && foe.covers >= 0) pad.middle("covers " + foe.plan.parts.get(foe.covers).label().toLowerCase(), x, y + 18, 0xFF70B0FF);
        if (fight.asks() != null) pad.spot(x - 36, y - 4, 72, Math.min(130, height - 50 - y), () -> fight.aim = number);
    }

    private void note(Pad pad, Fight.Note note, boolean blind) {
        int number = fight.foes.indexOf(note.at());
        int friend = party.indexOf(note.at());
        float share = (clock - note.since()) / 1300f;
        int x;
        int y;
        if (number >= 0) {
            float[] spot = DungeonScene.foeSpot(fight.foes, number);
            if (blind || !picture.project(spot[0], spot[1] + note.at().look.tall() * 0.6f, spot[2])) {
                x = width * (number + 1) / (fight.foes.size() + 1);
                y = height / 3 + 30;
            } else {
                x = Math.round(picture.x * width);
                y = Math.round(picture.y * height);
            }
        } else {
            // Over their card, where it is in no one's way.
            int wide = Math.min(110, (width - 2 * 84 - 14) / party.size());
            x = 4 + friend * wide + wide / 2;
            y = height - 50;
        }
        // Two at once stand above each other.
        y -= 16 * (int) fight.notes.stream().takeWhile(one -> one != note).filter(one -> one.at() == note.at() && note.since() - one.since() < 300).count();
        int alpha = Math.round(255 * (1 - share * share)) << 24;
        if (alpha >>> 24 > 8) pad.big(note.text(), x, y - Math.round(26 * share), 1.5f, note.colour() & 0xFFFFFF | alpha);
    }

    private void coin(Pad pad) {
        int x = width / 2;
        int y = height / 2 - 30;
        pad.fill(0, 26, width, height - 66, 0x90000000);
        long since = fight.flipped < 0 ? -1 : clock - fight.flipped;
        boolean lies = since > Fight.COIN - 500;
        float turn = since < 0 ? 1 : lies ? 1 : Math.abs((float) Math.cos(since * 0.02));
        int up = since < 0 || lies ? 0 : Math.round(34 * (float) Math.sin(Math.PI * since / (Fight.COIN - 500)));
        int half = Math.max(2, Math.round(20 * turn));
        pad.fill(x - half, y - 20 - up, half * 2, 40, 0xFFB07818);
        pad.fill(x - Math.max(1, half - 3), y - 17 - up, Math.max(2, half * 2 - 6), 34, 0xFFFFD050);
        if (since < 0 || lies) pad.item(lies && !fight.heads ? Items.BONE : Items.SKELETON_SKULL, x - 12, y - 12, 24);
        String who = fight.coinFor == party.getFirst() ? "You" : fight.coinFor.name;
        pad.middle(since < 0 ? who + " will lose a limb, unless you call it right." : lies ? (fight.heads ? "Heads" : "Tails") + (fight.called == fight.heads ? "! It misses." : "...") : "", x, y + 28, lies ? fight.called == fight.heads ? Pad.GOOD : Pad.BAD : 0xFFFFFFFF);
        if (since >= 0) return;
        numbered(pad, "Heads", x - 72, y + 42, 70, true, () -> fight.call(true));
        numbered(pad, "Tails", x + 2, y + 42, 70, true, () -> fight.call(false));
    }

    private void camp(Pad pad, long now) {
        int view = width * 11 / 20;
        float time = clock / 1000f;
        if (details != null) rehearse();
        view(pad, now, view, d -> {
            if (details != null) {
                DungeonScene.fight(d, show, clock, null);
                return;
            }
            if (page == Page.SUMMON) {
                Hero hero = summoned < 0 ? null : Fighter.HEROES.get(summoned);
                DungeonScene.summon(d, hero == null ? null : hero.look(), hero == null ? 0 : hero.rarity().colour & 0xFFFFFF, clock - summonedAt, time);
                return;
            }
            List<Integer> team = new ArrayList<>(chosen);
            team.add(team.size() / 2, 0);
            boolean guest = !team.contains(shown);
            // Whoever you look at on the list stands with them for now.
            if (guest) team.add(shown);
            DungeonScene.camp(d, team.stream().map(hero -> Fighter.HEROES.get(hero).look()).toList(), page == Page.TEAM ? team.indexOf(shown) : -1, time);
        });
        pad.fill(view, 0, 1, height, pad.scheme.accent());
        pad.fade(0, 0, view, 30, 0xB0000000, 0);
        pad.fade(0, height - 60, view, 60, 0, 0xD0000000);
        pad.text("Level " + level, 6, 5, 0xFFFFFFFF);
        pad.bar(6, 16, 70, xp / (level * 60.0), 0xFF5F9CFF);
        pad.right(Market.coins(gold) + " gold", view - 6, 5, 0xFFFFC040);
        pad.right(eyes + (eyes == 1 ? " Summoning Eye" : " Summoning Eyes"), view - 6, 16, 0xFFC890FF);
        boolean reveals = summoned >= 0 && page == Page.SUMMON && details == null;
        if (clock - toldAt < 6000 && !told.isEmpty() && (!reveals || clock - summonedAt > DungeonScene.SUMMON)) pad.middle(told, view / 2, height - 54, 0xFFFFFFFF);
        if (reveals && clock - summonedAt > DungeonScene.SUMMON * 0.7) {
            Rarity rarity = Fighter.HEROES.get(summoned).rarity();
            pad.big(Fighter.HEROES.get(summoned).name(), view / 2, 34, 1.6f, rarity.colour);
            pad.middle(rarity.label(), view / 2, 50, rarity.colour);
            pad.button("What they do", view / 2 - 40, 62, 80, true, () -> open(summoned));
        }
        if (start < 1 || start > lastStart()) start = lastStart();
        pad.button("<", 6, height - 38, 16, start > 1, () -> start -= Fighter.FLOORS_EACH);
        pad.middle(Fighter.place(start).name() + ", floor " + start, view / 2, height - 35, 0xFFB8B0C8);
        pad.button(">", view - 22, height - 38, 16, start < lastStart(), () -> start += Fighter.FLOORS_EACH);
        pad.button("Go down", 6, height - 20, view - 12, true, () -> descend(start));

        int left = view + 4;
        int wide = width - view - 8;
        if (details != null) {
            pad.middle(show.fight.told, view / 2, 30, 0xFFFFFFFF);
            details(pad, left, wide);
            return;
        }
        String[] labels = {"Team", "Summon", "Shop", "Secrets", "Story", "Doors"};
        Item[] icons = {Items.IRON_HELMET, Items.ENDER_EYE, Items.GOLD_INGOT, Items.SPYGLASS, Items.WRITTEN_BOOK, Items.IRON_DOOR};
        int tab = wide / labels.length;
        for (Page each : Page.values()) {
            int x = left + each.ordinal() * tab;
            pad.plate(x, 4, tab - 2, 16, pad.scheme.card, true, each == page);
            // Without room for the words.
            if (tab < 44) pad.item(icons[each.ordinal()], x + tab / 2f - 7, 6, 12);
            else pad.middle(labels[each.ordinal()], x + (tab - 2) / 2, 8, pad.scheme.text);
            pad.spot(x, 4, tab - 2, 16, () -> {
                page = each;
                sheet = 0;
                summoned = -1;
                pad.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1.2f);
            });
        }
        switch (page) {
            case TEAM -> team(pad, left, wide);
            case SUMMON -> summon(pad, left, wide);
            case SHOP -> shop(pad, left, wide);
            case SECRETS -> secrets(pad, left, wide);
            case STORY -> story(pad, left, wide);
            case DOORS -> doors(pad, left, wide);
        }
    }

    private void story(Pad pad, int left, int wide) {
        boolean room = wide > 170;
        pad.text(room ? "Reach the bottom" : "", left + 2, 25, pad.scheme.text);
        pad.right("floor " + Math.min(deepest, BOTTOM) + " of " + BOTTOM, left + wide - 2, 25, 0xFFFFE080);
        pad.bar(left + 2, 36, wide - 4, deepest / (double) BOTTOM, 0xFFFFC040);
        int row = Math.min(34, (height - 62) / Fate.values().length);
        for (Fate fate : Fate.values()) {
            int number = fate.ordinal();
            int y = 45 + number * row;
            boolean seen = endings.contains(fate);
            boolean now = Fate.of(story) == fate && Arrays.stream(story).sum() > 0;
            pad.plate(left, y, wide, row - 1, seen ? Stage.blend(pad.scheme.card, 0xFFFFC040, 0.15f) : pad.scheme.card, true, now);
            pad.item(fate.icon, left + 4, y + (row - 17) / 2f, 15);
            int text = y + (row - 20) / 2;
            pad.text(fate.label, left + 24, text, pad.scheme.text);
            String gift = !room ? "" : seen ? fate.gift : "ending not seen";
            pad.right(gift, left + wide - 5, text, seen ? Pad.GOOD : pad.scheme.faint);
            if (fate == Fate.WANDERER) {
                pad.text("A bit of everything", left + 24, text + 11, pad.scheme.faint);
                continue;
            }
            int step = 0;
            while (step < Fate.STEPS.length && did[number] >= Fate.STEPS[step]) step++;
            pad.text(fate.verb + " " + did[number] + (step < Fate.STEPS.length ? " of " + Fate.STEPS[step] : ", all goals done"), left + 24, text + 11, pad.scheme.accent());
            if (room) pad.right(story[number] + " in this story", left + wide - 5, text + 11, pad.scheme.faint);
        }
        pad.middle("What you do with people decides the end", left + wide / 2, height - 13, pad.scheme.faint);
    }

    private void secrets(Pad pad, int left, int wide) {
        int row = 22;
        int fits = (height - 42) / row;
        Deed[] all = Deed.values();
        int sheets = (all.length + fits - 1) / fits;
        sheet = Math.min(sheet, sheets - 1);
        for (int i = 0; i < fits && sheet * fits + i < all.length; i++) {
            Deed deed = all[sheet * fits + i];
            boolean has = deeds.contains(deed);
            int y = 23 + i * row;
            pad.plate(left, y, wide, row - 1, has ? pad.scheme.card : pad.scheme.inner, has, false);
            pad.item(has ? deed.icon : Items.GRAY_DYE, left + 4, y + 3, 14);
            pad.text(has ? deed.label : "???", left + 23, y + 2, has ? 0xFFFFE080 : pad.scheme.faint);
            pad.text(deed.hint, left + 23, y + 12, pad.scheme.faint);
        }
        pager(pad, left, wide, sheets, deeds.size() + " of " + all.length + ", an eye each");
    }

    private void pager(Pad pad, int left, int wide, int sheets, String text) {
        int foot = height - 18;
        if (sheets > 1) {
            pad.button("<", left, foot, 16, sheet > 0, () -> sheet--);
            pad.button(">", left + wide - 16, foot, 16, sheet < sheets - 1, () -> sheet++);
        }
        pad.middle(text, left + wide / 2, foot + 3, pad.scheme.faint);
    }

    /** What you can wear on the way down, and the secret floors. */
    private void doors(Pad pad, int left, int wide) {
        Keepsake about = worn;
        for (Keepsake one : Keepsake.values()) {
            int x = left + one.ordinal() * 27;
            boolean has = keepsakes.contains(one);
            boolean over = pad.over(x, 23, 25, 25);
            if (over) about = one;
            pad.plate(x, 23, 25, 25, has ? pad.scheme.card : pad.scheme.inner, has, over && has);
            if (has) pad.item(one.icon, x + 4, 27, 17);
            else pad.middle("?", x + 13, 32, pad.scheme.faint);
            if (one == worn) pad.outline(x, 23, 25, 25, 0xFFFFC040);
            if (has) pad.spot(x, 23, 25, 25, () -> worn = one == worn ? null : one);
        }
        pad.lines(about == null ? "Chests hold keepsakes. Wear one on the way down." : !keepsakes.contains(about) ? "In a chest, from " + Fighter.PLACES.get(about.from).name() + " on." : about.label + ": " + about.gives.about + ". " + about.about, left + 2, 52, wide - 4, about == worn ? pad.scheme.accent() : pad.scheme.text);
        int row = 22;
        int top = 85;
        int fits = (height - 18 - top) / row;
        Hidden[] all = Hidden.values();
        int sheets = (all.length + fits - 1) / fits;
        sheet = Math.min(sheet, sheets - 1);
        for (int i = 0; i < fits && sheet * fits + i < all.length; i++) {
            Hidden one = all[sheet * fits + i];
            boolean has = cleared.contains(one);
            int y = top + i * row;
            pad.plate(left, y, wide, row - 1, has ? pad.scheme.card : pad.scheme.inner, has, false);
            pad.item(has ? Items.NETHER_STAR : Items.IRON_DOOR, left + 4, y + 3, 14);
            pad.text(has ? one.place.name() : "???", left + 23, y + 2, has ? 0xFFFFE080 : pad.scheme.faint);
            pad.text(one.hint, left + 23, y + 12, pad.scheme.faint);
        }
        pager(pad, left, wide, sheets, cleared.size() + " of " + all.length + ", +2% each");
    }

    /** All heroes you have, the best ones first, after you. */
    private List<Integer> own() {
        List<Integer> own = new ArrayList<>();
        for (int i = 0; i < stars.length; i++) if (stars[i] > 0) own.add(i);
        own.subList(1, own.size()).sort(java.util.Comparator.comparingInt((Integer hero) -> Fighter.HEROES.get(hero).rarity().ordinal()).reversed());
        return own;
    }

    void open(int hero) {
        details = fighter(shown = hero);
        show = null;
    }

    /** One skill after the other on two who hold still for it, like in a real fight. */
    void rehearse() {
        Fight fight = show == null ? null : show.fight;
        if (fight != null && fight.end == null) {
            show.clock = clock;
            fight.tick(clock);
            fight.sounds.clear();
            boolean asks = fight.asks() != null;
            if (!asks) shows = clock;
            if (!asks || clock - shows < 700) return;
            if (fight.turn > 0) fight.guard();
            else if (clock - fight.began < 2500) fight.skill();
            else show = null;
            if (show != null) return;
        }
        show = new DungeonRun(random);
        show.chosen.clear();
        show.firstPerson = false;
        show.descend(1);
        Fighter one = fighter(shown);
        Fighter friend = fighter(shown == 0 ? 1 : 0);
        // So that there is something to heal, and somebody to call back.
        for (Fighter each : List.of(one, friend)) each.health = Math.round(each.most * 0.4);
        if (one.hero.skill() == Fighter.Skill.RESURRECT) friend.health = 0;
        List<Fighter> foes = new ArrayList<>();
        for (int i = 0; i < 2; i++) foes.add(Fighter.target(one.strength()));
        show.party = new ArrayList<>(List.of(one, friend));
        show.clock = shows = clock;
        show.fight = new Fight(show.party, foes, 0, false, random, clock);
        show.fight.told = one.name + " shows what they can.";
    }

    /** Everything about one of them, with the numbers they have right now. */
    private void details(Pad pad, int left, int wide) {
        Fighter one = details;
        Hero hero = one.hero;
        Fighter.Skill skill = hero.skill();
        int number = Fighter.HEROES.indexOf(hero);
        double blessing = Blessing.harm(blessed);
        pad.button("Back", left, 4, 40, true, () -> details = null);
        pad.right(one.npc != null ? "From the floors" : hero.rarity().label(), left + wide - 2, 8, hero.rarity().colour);
        pad.text(one.name, left + 2, 25, hero.rarity().colour);
        if (number > 0) pad.right("★".repeat(stars[number]), left + wide - 2, 25, 0xFFFFC040);
        int half = wide / 2;
        pad.text(Math.round(one.most) + " health", left + 2, 38, pad.scheme.text);
        pad.bar(left + 2, 48, half - 8, hero.health() / BEST_HEALTH, Pad.GOOD);
        pad.text(Math.round(one.strength() * blessing) + " harm", left + half + 2, 38, pad.scheme.text);
        pad.bar(left + half + 2, 48, half - 4, hero.power() / BEST_POWER, 0xFFFF7050);

        int y = 60;
        int rest = Math.max(0, skill.waits - has(Blessing.QUICK));
        pad.text(skill.label, left + 2, y, pad.scheme.accent());
        pad.right("rests " + rest + (rest == 1 ? " turn" : " turns"), left + wide - 2, y, pad.scheme.faint);
        y = pad.lines(skill.exactly(one.strength(), blessing), left + 2, y + 12, wide - 4, pad.scheme.text) + 6;

        pad.text("Strikes", left + 2, y, pad.scheme.accent());
        pad.right("torso", left + wide - 40, y, pad.scheme.faint);
        pad.right("head", left + wide - 2, y, pad.scheme.faint);
        y += 12;
        Fighter target = Fighter.target(1);
        for (Strike strike : Strike.values()) {
            pad.text(strike.label + " " + Math.round(one.strength() * strike.times * blessing), left + 2, y, pad.scheme.text);
            pad.right(one.chance(target, 0, strike) + "%", left + wide - 40, y, pad.scheme.text);
            pad.right(one.chance(target, 1, strike) + "%", left + wide - 2, y, pad.scheme.text);
            y += 11;
        }
        y += 6;
        if (hero.isMage()) y = pad.lines("A mage: can hypnotise people on the floors.", left + 2, y, wide - 4, 0xFFD070FF) + 2;
        if (one.isGuest()) y = pad.lines("Only follows you, and does not fight.", left + 2, y, wide - 4, 0xFF80FF80) + 2;
        if (number > 0 && stars[number] < STARS) {
            double more = 0.15 / (1 + 0.15 * (stars[number] - 1));
            y = pad.lines("Next star: +" + Math.round(one.most * more) + " health, +" + String.format(java.util.Locale.ROOT, "%.1f", one.power * more) + " harm", left + 2, y, wide - 4, 0xFFFFC040) + 2;
        }
        pad.lines("Each hit varies by 15%, and 12 of 100 do x1.8. On a limb, 60% of it counts for the health.", left + 2, y, wide - 4, pad.scheme.faint);
        if (party != null) return;
        List<Integer> own = own();
        int at = own.indexOf(number);
        pad.button("<", left, height - 18, 16, at > 0, () -> open(own.get(at - 1)));
        pad.button(">", left + wide - 16, height - 18, 16, at < own.size() - 1, () -> open(own.get(at + 1)));
        if (number > 0) pad.button(chosen.contains(number) ? "Leave in the camp" : "Take along", left + 20, height - 18, wide - 40, true, () -> choose(number));
    }

    private void team(Pad pad, int left, int wide) {
        List<Integer> own = own();
        int row = 22;
        int foot = height - 18;
        int fits = (foot - 24 - 46) / row;
        int sheets = (own.size() + fits - 1) / fits;
        sheet = Math.min(sheet, sheets - 1);
        for (int i = 0; i < fits && sheet * fits + i < own.size(); i++) {
            int number = own.get(sheet * fits + i);
            Hero hero = Fighter.HEROES.get(number);
            int y = 23 + i * row;
            boolean in = number == 0 || chosen.contains(number);
            pad.plate(left, y, wide, row - 1, Stage.blend(pad.scheme.card, hero.rarity().colour, in ? 0.28f : 0.08f), true, number == shown);
            pad.fill(left + 1, y + 1, 3, row - 3, hero.rarity().colour);
            pad.text(hero.name(), left + 8, y + 2, pad.scheme.text);
            pad.text(number == 0 ? "always first" : "★".repeat(stars[number]), left + 8, y + 12, number == 0 ? pad.scheme.faint : 0xFFFFC040);
            if (pad.over(left, y, wide, row - 1)) shown = number;
            if (number > 0) pad.right(in ? "in the team" : "take along", left + wide - 22, y + 7, in ? Pad.GOOD : pad.scheme.faint);
            pad.spot(left, y, wide, row - 1, () -> {
                if (number > 0) choose(number);
                pad.play(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.5f, 1.1f);
            });
            pad.button("i", left + wide - 18, y + 3, 14, true, () -> open(number));
        }
        Fighter one = fighter(shown);
        int y = foot - 44;
        pad.text(one.name, left + 2, y, one.hero.rarity().colour);
        pad.right(Math.round(one.most) + " health, " + Math.round(one.power) + " harm", left + wide - 2, y, pad.scheme.text);
        pad.text(one.hero.skill().label, left + 2, y + 12, pad.scheme.accent());
        pad.text(one.hero.skill().about, left + 2, y + 23, pad.scheme.faint);
        if (sheets > 1) {
            pad.button("<", left, foot, 16, sheet > 0, () -> sheet--);
            pad.button(">", left + wide - 16, foot, 16, sheet < sheets - 1, () -> sheet++);
        }
        pad.middle(own.size() + " of " + stars.length + " heroes", left + wide / 2, foot + 3, pad.scheme.faint);
    }

    private void summon(Pad pad, int left, int wide) {
        int middle = left + wide / 2;
        pad.item(Items.ENDER_EYE, middle - 14, 28, 28);
        pad.middle("An eye calls somebody", middle, 60, pad.scheme.text);
        int y = 76;
        for (Rarity rarity : Rarity.values()) {
            pad.text(rarity.label(), left + 8, y, rarity.colour);
            pad.right((rarity.chance % 1 == 0 ? "%.0f%%" : "%.1f%%").formatted(rarity.chance), left + wide - 8, y, pad.scheme.faint);
            y += Math.min(12, (height - 114) / Rarity.values().length);
        }
        boolean busy = summoned >= 0 && clock - summonedAt < DungeonScene.SUMMON;
        numbered(pad, "Summon", left, height - 36, wide, eyes > 0 && !busy, () -> {
            summoned = summon();
            summonedAt = clock;
            // Said when they are there.
            toldAt = clock + DungeonScene.SUMMON;
            pad.play(SoundEvents.END_PORTAL_SPAWN, 0.25f, 1.5f);
        });
        numbered(pad, "Buy an eye: " + EYE_COST, left, height - 18, wide, gold >= EYE_COST, () -> {
            if (pay(EYE_COST)) eyes++;
        });
    }

    private void shop(Pad pad, int left, int wide) {
        ware(pad, left, 0, wide, Items.DIAMOND_SWORD, "Weapons " + sword, "+3 harm for all", swordCost(), () -> sword++);
        ware(pad, left, 1, wide, Items.DIAMOND_CHESTPLATE, "Armour " + armour, "+4 health, -1.5 harm", armourCost(), () -> armour++);
        ware(pad, left, 2, wide, Items.POTION, "Potion " + potions, "heals the weakest", potionCost(), () -> potions++);
        ware(pad, left, 3, wide, Items.CHORUS_FRUIT, "Food " + food, "against hunger", 10 + deepest, () -> food++);
        ware(pad, left, 4, wide, Items.PAPER, "Bandage " + bandages, "stops the bleeding", 12 + deepest, () -> bandages++);
    }

    private void ware(Pad pad, int left, int number, int wide, Item item, String name, String about, int cost, Runnable buys) {
        int y = 23 + number * 29;
        boolean can = gold >= cost;
        pad.plate(left, y, wide, 27, can ? pad.scheme.card : pad.scheme.inner, can, false);
        pad.item(item, left + 4, y + 5, 16);
        pad.text(name, left + 24, y + 4, can ? pad.scheme.text : pad.scheme.faint);
        pad.text(about, left + 24, y + 15, pad.scheme.faint);
        pad.right(String.valueOf(cost), left + wide - 5, y + 4, can ? 0xFFFFC040 : pad.scheme.faint);
        Runnable buy = () -> {
            if (!pay(cost)) return;
            buys.run();
            pad.play(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.3f, 1.3f);
        };
        keys.add(buy);
        if (can) pad.spot(left, y, wide, 27, buy);
    }
}
