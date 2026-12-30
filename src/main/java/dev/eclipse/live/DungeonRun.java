package dev.eclipse.live;

import java.util.List;
import java.util.Properties;
import java.util.Random;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Fight your way down, floor by floor. Every tenth floor has a boss, and between fights you spend your gold. */
final class DungeonRun extends MiniGame {
    private record Mob(String name, Item item) {}

    private static final List<Mob> MOBS = List.of(new Mob("Zombie", Items.ZOMBIE_HEAD), new Mob("Skeleton", Items.SKELETON_SKULL), new Mob("Spider", Items.SPIDER_EYE), new Mob("Creeper", Items.CREEPER_HEAD), new Mob("Enderman", Items.ENDER_PEARL), new Mob("Piglin", Items.PIGLIN_HEAD), new Mob("Blaze", Items.BLAZE_ROD), new Mob("Guardian", Items.PRISMARINE_SHARD), new Mob("Ravager", Items.SADDLE));
    private static final List<Mob> BOSSES = List.of(new Mob("The Wither", Items.WITHER_SKELETON_SKULL), new Mob("The Dragon", Items.DRAGON_HEAD));
    private static final int BOSS_EVERY = 10;

    private final Random random;
    int floor = 1;
    int level = 1;
    int xp;
    int gold;
    int sword;
    int armour;
    int potions = 2;
    int health = most();
    int mobHealth;
    boolean fighting;
    private String first = "Something waits on floor 1.";
    private String second = "";

    DungeonRun() {
        this(new Random());
    }

    DungeonRun(Random random) {
        super("Dungeon Run", Items.SKELETON_SKULL, 0x9A3030);
        this.random = random;
    }

    @Override
    void load(Properties saved) {
        floor = read(saved, "floor", 1, 1);
        level = read(saved, "level", 1, 1);
        xp = read(saved, "xp", 0, 0);
        gold = read(saved, "gold", 0, 0);
        sword = read(saved, "sword", 0, 0);
        armour = read(saved, "armour", 0, 0);
        potions = read(saved, "potions", 2, 0);
        health = Math.min(most(), read(saved, "health", most(), 1));
        first = "Something waits on floor " + floor + ".";
    }

    private static int read(Properties saved, String key, int fallback, int least) {
        return (int) Math.clamp(number(saved, "dungeon." + key, fallback), least, 1_000_000);
    }

    @Override
    void save(Properties saved) {
        int[] numbers = {floor, level, xp, gold, sword, armour, potions, health};
        String[] keys = {"floor", "level", "xp", "gold", "sword", "armour", "potions", "health"};
        for (int i = 0; i < keys.length; i++) saved.setProperty("dungeon." + keys[i], Integer.toString(numbers[i]));
    }

    private boolean boss() {
        return floor % BOSS_EVERY == 0;
    }

    private Mob mob() {
        return boss() ? BOSSES.get(floor / BOSS_EVERY % BOSSES.size()) : MOBS.get(floor * 7 % MOBS.size());
    }

    int most() {
        return 50 + 10 * level;
    }

    private int attack() {
        return 8 + 2 * level + 4 * sword;
    }

    private int mobMost() {
        return (20 + 9 * floor) * (boss() ? 3 : 1);
    }

    int swordCost() {
        return 30 + 25 * sword;
    }

    int armourCost() {
        return 25 + 25 * armour;
    }

    int potionCost() {
        return 10 + 2 * floor;
    }

    int restCost() {
        return health == most() ? 0 : 3 * floor;
    }

    private double about(double number) {
        return number * (0.8 + 0.4 * random.nextDouble());
    }

    void fight() {
        fighting = true;
        mobHealth = mobMost();
        first = mob().name + " attacks!";
        second = "";
    }

    void hit(boolean hard) {
        if (hard && random.nextInt(100) < 40) {
            first = "You miss.";
        } else {
            boolean critical = random.nextInt(100) < 15;
            int damage = (int) Math.round(about(attack()) * (hard ? 2 : 1) * (critical ? 2 : 1));
            mobHealth -= damage;
            first = (critical ? "Critical! " : "") + "You hit for " + damage + ".";
        }
        if (mobHealth > 0) hitBack();
        else won();
    }

    void drink() {
        potions--;
        health = Math.min(most(), health + most() / 2);
        first = "You drink a potion.";
        hitBack();
    }

    void run() {
        fighting = false;
        first = "You run away.";
        second = "";
    }

    private void hitBack() {
        // Armour never stops everything.
        double hard = about(6 + 2.2 * floor) * (boss() ? 1.4 : 1);
        int damage = (int) Math.max(1 + hard / 5, hard - 2 * armour);
        health -= damage;
        second = mob().name + " hits for " + damage + ".";
        if (health > 0) return;
        fighting = false;
        health = most();
        gold /= 2;
        floor = Math.max(1, floor - 3);
        first = "You died, and lost half your gold.";
        second = "You wake up on floor " + floor + ".";
    }

    private void won() {
        fighting = false;
        int found = (10 + 6 * floor) * (boss() ? 5 : 1);
        gold += found;
        xp += (10 + 5 * floor) * (boss() ? 3 : 1);
        first = mob().name + " is dead. +" + found + " gold";
        second = "";
        while (xp >= level * 30) {
            xp -= level * 30;
            level++;
            health = most();
            second = "Level " + level + "! You feel better.";
        }
        if (boss()) potions++;
        floor++;
    }

    private boolean pay(int cost) {
        if (gold < cost) return false;
        gold -= cost;
        return true;
    }

    @Override
    List<String> info() {
        return List.of("Floor " + floor + ", level " + level, health + "/" + most() + " health, " + Market.coins(gold) + " gold");
    }

    @Override
    void draw(Pad pad, long now) {
        pad.text("Floor " + floor + (boss() ? ", boss" : ""), 6, 4, pad.scheme.accent());
        pad.right(gold + " gold", 194, 4, 0xFFE0A020);
        pad.text("You, level " + level, 6, 18, pad.scheme.text);
        pad.bar(6, 29, 88, (double) health / most(), Pad.GOOD);
        pad.text(health + "/" + most(), 6, 37, pad.scheme.faint);
        pad.bar(6, 47, 88, xp / (level * 30.0), 0xFF5F9CFF);
        pad.item(Items.IRON_SWORD, 6, 55, 14);
        pad.text(String.valueOf(attack()), 22, 59, pad.scheme.text);
        pad.item(Items.IRON_CHESTPLATE, 46, 55, 14);
        pad.text(String.valueOf(2 * armour), 62, 59, pad.scheme.text);
        pad.text(mob().name, 106, 18, fighting ? pad.scheme.text : pad.scheme.faint);
        if (fighting) {
            pad.bar(106, 29, 88, (double) mobHealth / mobMost(), Pad.BAD);
            pad.text(Math.max(0, mobHealth) + "/" + mobMost(), 106, 37, pad.scheme.faint);
        }
        pad.item(mob().item, 134, fighting ? 45 + 2 * (float) Math.sin(now / 200.0) : 45, 32);
        pad.text(first, 6, 82, pad.scheme.text);
        pad.text(second, 6, 93, pad.scheme.faint);
        if (fighting) {
            pad.button("Attack", 6, 108, 92, true, () -> act(pad, () -> hit(false)));
            pad.button("Hard hit, 60%", 102, 108, 92, true, () -> act(pad, () -> hit(true)));
            pad.button("Potion (" + potions + ")", 6, 125, 92, potions > 0 && health < most(), this::drink);
            pad.button("Run", 102, 125, 92, true, this::run);
            return;
        }
        pad.button("Fight", 6, 108, 92, true, this::fight);
        pad.button("Rest: " + restCost(), 102, 108, 92, restCost() > 0 && gold >= restCost(), () -> {
            if (pay(restCost())) health = most();
        });
        pad.button("Sword: " + swordCost(), 6, 125, 92, gold >= swordCost(), () -> {
            if (pay(swordCost())) sword++;
        });
        pad.button("Armour: " + armourCost(), 102, 125, 92, gold >= armourCost(), () -> {
            if (pay(armourCost())) armour++;
        });
        pad.button("Potion: " + potionCost() + "  (you have " + potions + ")", 6, 142, 188, gold >= potionCost(), () -> {
            if (pay(potionCost())) potions++;
        });
    }

    private static void act(Pad pad, Runnable action) {
        pad.play(SoundEvents.PLAYER_ATTACK_STRONG, 0.5f, 1);
        action.run();
    }
}
