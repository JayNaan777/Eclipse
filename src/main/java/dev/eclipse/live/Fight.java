package dev.eclipse.live;

import dev.eclipse.live.Fighter.Move;
import dev.eclipse.live.Fighter.Part;
import dev.eclipse.live.Fighter.Strike;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** One fight of the Dungeon Run: your team one after the other, then all the others. What happens takes its time, so that you see it. */
final class Fight {
    /** A number or a word over somebody. */
    record Note(Fighter at, String text, int colour, long since) {}

    private record Later(long at, Runnable what) {}

    enum End { WON, LOST, FLED }

    private static final long BLOW = 420;
    private static final long PAUSE = 850;
    /** So long before a blow lands you can still block it, and longer on guard. */
    static final long BLOCK = 260;
    static final long TRICK = 3200;
    private static final double TRICKED = 0.6;
    static final long COIN = 1500;

    final List<Fighter> team;
    final List<Fighter> foes;
    private final int armour;
    private final Random random;
    /** How many of each blessing the team has. */
    int[] blessed = new int[Blessing.values().length];
    /** All of the team lie on each other until the others had their turn, and when they got up. */
    boolean piled;
    private long rose = -10_000;
    /** The secrets that somebody found in it. */
    final Set<Deed> did = EnumSet.noneOf(Deed.class);
    /** How many coins you called right in a row. */
    int lucky;
    final List<Note> notes = new ArrayList<>();
    private final List<Later> later = new ArrayList<>();
    /** What is done by now, for whoever plays the sounds. */
    final List<String> sounds = new ArrayList<>();
    String told = "";
    long now;
    /** Whose turn it is of the team. Beyond the last one it is the others' turn. */
    int turn = -1;
    /** The one you aim at. */
    int aim;
    End end;
    /** The last skill, for the picture. */
    Fighter caster;
    long cast = -10_000;
    /** The one who is about to lose a limb, unless you call the coin. */
    Fighter coinFor;
    private Fighter coinBy;
    long flipped = -1;
    boolean heads;
    boolean called;
    /** When the blow that is on its way lands, and who strikes. 0 when there is none. */
    long lands;
    Fighter striker;
    private long blocked;
    /** When your secret began, or -1. */
    long trick = -1;
    final long began;
    long fled = -1;
    boolean away;

    Fight(List<Fighter> team, List<Fighter> foes, int armour, boolean ambush, Random random, long now) {
        this.team = team;
        this.foes = foes;
        this.armour = armour;
        this.random = random;
        this.now = began = now;
        told = ambush ? "They got you by surprise!" : (foes.size() == 1 ? foes.getFirst().name : foes.size() + " of them") + " in your way!";
        for (Fighter one : team) {
            one.guards = one.away = one.taunts = one.poised = false;
            one.waits = 0;
        }
        cover();
        if (ambush) after(PAUSE + 600, () -> foe(0));
        else next();
    }

    private void after(long wait, Runnable what) {
        later.add(new Later(now + wait, what));
    }

    void tick(long now) {
        this.now = now;
        notes.removeIf(note -> now - note.since > 1300);
        while (true) {
            Later due = later.stream().filter(one -> one.at <= now).min(java.util.Comparator.comparingLong(Later::at)).orElse(null);
            if (due == null) return;
            later.remove(due);
            due.what.run();
        }
    }

    /** Who waits for your word, or null. */
    Fighter asks() {
        return end == null && later.isEmpty() && coinFor == null && turn >= 0 && turn < team.size() ? team.get(turn) : null;
    }

    private boolean over() {
        if (end != null) return true;
        if (!team.getFirst().lives()) end = End.LOST;
        else if (foes.stream().noneMatch(Fighter::lives)) end = End.WON;
        return end != null;
    }

    private void next() {
        if (over()) return;
        do turn++; while (turn < team.size() && (!team.get(turn).lives() || team.get(turn).isGuest()));
        if (turn >= team.size()) {
            foe(0);
            return;
        }
        Fighter one = team.get(turn);
        one.guards = one.taunts = one.away = false;
        if (one.waits > 0) one.waits--;
        if (!foes.get(aim).lives()) aimNext(1);
    }

    void aimNext(int way) {
        for (int i = 0; i < foes.size(); i++) {
            aim = Math.floorMod(aim + way, foes.size());
            if (foes.get(aim).lives()) return;
        }
    }

    /** From 1 in the pile to 0 for standing. */
    float lies(long clock) {
        return piled ? 1 : 1 - Stage.smooth(clock - rose, 0, 600);
    }

    private int has(Blessing blessing) {
        return blessed[blessing.ordinal()];
    }

    /** How long before it lands a blow can be blocked. */
    long window(boolean guards) {
        return Math.round(BLOCK * (guards ? 2 : 1) * (1 + 0.5 * has(Blessing.HANDS)));
    }

    private void note(Fighter at, String text, int colour) {
        notes.add(new Note(at, text, colour, now));
    }

    private double about(double number) {
        return number * (0.85 + 0.3 * random.nextDouble());
    }

    // What the team can do.

    void strike(int part, Strike strike) {
        Fighter one = asks();
        Fighter foe = foes.get(aim);
        told = one.name + (strike == Strike.SLASH ? " slashes at " : strike == Strike.THRUST ? " thrusts at " : " smashes down on ") + foe.name + ".";
        move(one, one.look.weapon().endsWith("bow") ? Move.SHOT : strike == Strike.SLASH ? Move.SLASH : strike == Strike.THRUST ? Move.STAB : Move.SLAM, foe, BLOW);
        sounds.add("swing");
        after(BLOW, () -> {
            strike(one, foe, foe.parts[part] > 0 ? part : 0, strike);
            one.poised = false;
        });
        after(PAUSE, this::next);
    }

    private void move(Fighter one, Move move, Fighter goal, long takes) {
        one.struck = now;
        one.move = move;
        one.goal = goal;
        one.takes = takes;
    }

    private void strike(Fighter one, Fighter foe, int part, Strike strike) {
        if (!foe.lives()) return;
        boolean covered = foe.covers == part;
        int chance = one.chance(foe, part, strike);
        // It learns where you strike, and forgets the rest.
        for (int i = 0; i < foe.wary.length; i++) foe.wary[i] = i == part && foe.parts.length > 1 ? Math.min(4, foe.wary[i] + 1) : Math.max(0, foe.wary[i] - 1);
        foe.struckAt[part]++;
        if (covered && strike == Strike.SLASH) {
            note(foe, "Parried", 0xFF70B0FF);
            sounds.add("block");
            told = foe.name + " parries and strikes back!";
            harm(foe, one, 1);
            return;
        }
        if (hit(one, foe, part, strike.times * (covered && strike == Strike.THRUST ? 0.5 : 1), strike.cuts / strike.times, chance) == 0 || !covered || strike != Strike.SMASH || !foe.lives()) return;
        foe.covers = -1;
        foe.reels = true;
        told = foe.name + " reels, its cover is broken!";
        note(foe, "Broken!", 0xFFFFD040);
        sounds.add("slam");
    }

    /** What it did. */
    private double hit(Fighter one, Fighter foe, int part, double times, double cuts, int chance) {
        if (!foe.lives()) return 0;
        if (foe.parts[part] <= 0) part = 0;
        if (random.nextInt(100) >= chance) {
            note(foe, "Miss", 0xFFB0B0B8);
            sounds.add("miss");
            return 0;
        }
        boolean critical = random.nextInt(100) < 12;
        double damage = Math.max(1, Math.round(about(one.strength()) * times * (critical ? 1.8 : 1) * (one.poised ? 2 : 1) * (1 + 0.2 * has(Blessing.EDGE) + 0.5 * has(Blessing.PACT)) * (foe.trait == Fighter.Trait.ARMOURED ? 0.67 : 1)));
        Part hurt = foe.plan.parts.get(part);
        foe.parts[part] -= damage * cuts * (1 + 0.5 * has(Blessing.SAW));
        one.heal(damage * 0.1 * has(Blessing.THIRST));
        foe.health -= damage * (hurt.deadly() ? 1 : 0.6);
        foe.wounded = now;
        note(foe, String.valueOf((long) damage), critical ? 0xFFFFD040 : 0xFFFFFFFF);
        sounds.add(critical ? "crit" : "hit");
        if (foe.parts[part] <= 0) {
            if (hurt.deadly()) foe.health = 0;
            else {
                told = foe.name + " loses " + (hurt.id().equals("legs") || hurt.id().equals("wings") ? "its " : "the ") + hurt.label().toLowerCase() + "!";
                note(foe, hurt.label() + " off!", 0xFFFF6040);
                sounds.add("cut");
                if (foe.charges && !foe.canCharge()) foe.charges = false;
                if (foe.health > 0 && foe.plan == Fighter.Plan.HUMAN && foe.lost().containsAll(List.of("right_arm", "left_arm", "legs"))) did.add(Deed.KNIGHT);
            }
        }
        if (foe.health <= 0) {
            // Without its head, and not only hit there at last.
            if (hurt.id().equals("head") && foe.parts[part] <= 0) did.add(Deed.HEAD);
            fall(foe, hurt.id().equals("head") ? " falls without its head." : " falls.");
        }
        return damage;
    }

    private void fall(Fighter foe, String how) {
        foe.health = 0;
        foe.died = now;
        told = foe.name + how;
        sounds.add("die");
    }

    void skill() {
        Fighter one = asks();
        Fighter foe = foes.get(aim);
        one.waits = Math.max(1, one.hero.skill().waits + 1 - has(Blessing.QUICK));
        told = one.name + ": " + one.hero.skill().label + "!";
        boolean hits = List.of(Fighter.Skill.TWIN, Fighter.Skill.REND, Fighter.Skill.DRAIN).contains(one.hero.skill());
        move(one, one.hero.skill() == Fighter.Skill.SNIPE ? Move.SHOT : hits ? Move.SLASH : Move.CAST, foe, BLOW);
        caster = one;
        cast = now;
        sounds.add("skill");
        after(BLOW, () -> {
            switch (one.hero.skill()) {
                case TELEPORT -> one.away = one.poised = true;
                case WARD -> {
                    one.guards = one.taunts = true;
                    one.guarded = now;
                }
                case SNIPE -> hit(one, foe, foe.parts.length > 1 ? 1 : 0, 1.8, 1, 100);
                case HEAL -> heal(1 / 3d);
                case TWIN -> {
                    for (int i = 0; i < 3; i++) hit(one, foe, random.nextInt(foe.parts.length), 0.6, 1, 85);
                }
                case REND -> {
                    int limb = foe.parts.length - 1;
                    for (int i = 2; i < foe.parts.length; i++) if (foe.parts[i] > 0) limb = i;
                    hit(one, foe, limb, 1, 3, 100);
                }
                case DRAIN -> {
                    double got = hit(one, foe, 0, 1.5, 1, 95);
                    one.heal(got);
                    if (got > 0) note(one, "+" + Math.round(got), Pad.GOOD);
                }
                case STUN -> {
                    if (hit(one, foe, 0, 1.3, 1, 90) > 0 && foe.lives()) {
                        foe.stunned = true;
                        foe.charges = false;
                    }
                }
                case FIRE -> foes.forEach(each -> hit(one, each, 0, 1.1, 1, 100));
                case ECLIPSE -> foes.forEach(each -> {
                    if (hit(one, each, 0, 1.2, 1, 100) == 0 || !each.lives()) return;
                    each.stunned = true;
                    each.charges = false;
                });
                case STARFALL -> {
                    for (int i = 0; i < 7; i++) {
                        List<Fighter> there = foes.stream().filter(Fighter::lives).toList();
                        if (there.isEmpty()) break;
                        Fighter each = there.get(random.nextInt(there.size()));
                        hit(one, each, random.nextInt(each.parts.length), 0.8, 1, 90);
                    }
                }
                case BULWARK -> {
                    one.guards = one.taunts = true;
                    one.guarded = now;
                    heal(0.25);
                }
                case RESURRECT -> {
                    for (Fighter friend : team) if (!friend.lives()) {
                        friend.health = 1;
                        friend.died = -10_000;
                    }
                    heal(0.5);
                }
                case NOVA -> foes.forEach(each -> hit(one, each, 0, 2.5, 1, 100));
                case CHEER -> team.forEach(friend -> {
                    if (!friend.lives()) return;
                    friend.poised = true;
                    note(friend, "x2", 0xFFFFD040);
                });
                case POISON -> {
                    if (hit(one, foe, 0, 0.6, 1, 100) > 0) foe.poison = Math.max(foe.poison, Math.round(one.strength() * 0.6));
                }
                case BOOM -> {
                    sounds.add("slam");
                    foes.forEach(each -> hit(one, each, 0, 1.8, 1, 100));
                    one.health = Math.max(1, one.health - Math.round(one.most * 0.2));
                    one.wounded = now;
                }
            }
            // Only those that hit use it up.
            if (!one.hero.skill().helps()) one.poised = false;
        });
        after(PAUSE + 150, this::next);
    }

    private void heal(double share) {
        for (Fighter friend : team) {
            if (!friend.lives()) continue;
            friend.heal(friend.most * share);
            note(friend, "+" + Math.round(friend.most * share), Pad.GOOD);
        }
    }

    void guard() {
        Fighter one = asks();
        one.guards = true;
        one.guarded = now;
        told = one.name + " is on guard.";
        sounds.add("guard");
        after(450, this::next);
    }

    /** After a potion or a bandage. */
    void pass(String what) {
        told = what;
        move(asks(), Move.DRINK, asks(), BLOW);
        after(900, this::next);
    }

    void flee() {
        Fighter you = team.getFirst();
        away = random.nextInt(100) < 25 + 15 * you.legs;
        told = away ? "You get away." : "You do not get away!";
        fled = now;
        sounds.add("run");
        after(700, () -> {
            if (away) {
                end = End.FLED;
                return;
            }
            fled = -1;
            turn = team.size();
            foe(0);
        });
    }

    /** What you found out about the boss. Once in a fight, and it costs no turn. */
    boolean trick() {
        if (asks() == null || trick >= 0 || !foes.getFirst().boss) return false;
        Fighter foe = foes.getFirst();
        trick = now;
        told = foe.name + " hears something...";
        sounds.add("trick");
        after(TRICK, () -> {
            foe.tricked = true;
            foe.charges = false;
            foe.covers = -1;
            foe.power *= TRICKED;
            double damage = Math.min(foe.health - 1, Math.round(foe.most * 0.35));
            foe.health -= damage;
            foe.wounded = now;
            note(foe, String.valueOf((long) damage), 0xFFFFD040);
            sounds.add("slam");
            told = foe.name + " will never be the same again.";
        });
        // So that the last of it can be seen.
        after(TRICK + 700, () -> {});
        return true;
    }

    // What the others do.

    private void foe(int number) {
        if (over()) return;
        turn = team.size();
        if (number >= foes.size() * 3) {
            round();
            return;
        }
        // Bosses strike again after everyone else, and once more for as long as nobody has found out how to stop that.
        Fighter foe = foes.get(number % foes.size());
        if (!foe.lives() || number >= foes.size() && !foe.boss && (foe.trait != Fighter.Trait.SWIFT || number >= foes.size() * 2) || number >= foes.size() * 2 && foe.tricked) {
            foe(number + 1);
            return;
        }
        foe.reels = false;
        if (foe.stunned) {
            foe.stunned = false;
            told = foe.name + " can not move.";
            after(500, () -> foe(number + 1));
            return;
        }
        if (foe.charges) {
            foe.charges = false;
            Fighter target = target();
            if (target.guards || target.away) {
                blow(foe, target, 1.6, number, true);
                return;
            }
            coinFor = target;
            coinBy = foe;
            coinNumber = number;
            flipped = -1;
            told = foe.name + " goes for a limb of " + (target == team.getFirst() ? "yours" : target.name) + "!";
            sounds.add("coin");
            return;
        }
        if (foe.canCharge() && random.nextInt(100) < (foe.boss ? 30 : 16)) {
            foe.charges = true;
            told = foe.name + " gets ready for a terrible blow.";
            note(foe, "!", 0xFFFF4040);
            sounds.add("charge");
            after(PAUSE, () -> foe(number + 1));
            return;
        }
        blow(foe, target(), 1, number, false);
    }

    private int coinNumber;

    private Fighter target() {
        List<Fighter> there = team.stream().filter(one -> one.lives() && !one.away).toList();
        for (Fighter one : there) if (one.taunts) return one;
        return there.isEmpty() ? team.getFirst() : there.get(random.nextInt(there.size()));
    }

    private void blow(Fighter foe, Fighter target, double times, int number, boolean terrible) {
        List<Move> moves = foe.moves();
        Move move = terrible && moves.contains(Move.SLAM) ? Move.SLAM : moves.get(random.nextInt(moves.size()));
        // In the pile a blow hits everyone, but nobody as hard.
        boolean all = (move == Move.BREATH || piled) && !terrible;
        told = foe.name + " " + move.verb + " " + (all ? "all of you" : target == team.getFirst() ? "you" : target.name) + "!";
        // The faster ones are harder to block.
        long takes = Math.round(move.takes * (0.85 + 0.35 * random.nextDouble()));
        move(foe, move, target, takes);
        striker = foe;
        lands = now + takes;
        blocked = 0;
        sounds.add("growl");
        sounds.add(move.name());
        after(takes, () -> {
            lands = 0;
            List<Fighter> hits = all ? team.stream().filter(Fighter::lives).toList() : List.of(target);
            boolean saved = blocked > 0 && now - blocked <= window(hits.stream().anyMatch(one -> one.guards));
            if (saved) {
                sounds.add("block");
                foe.reels = true;
            }
            for (Fighter one : hits) harm(foe, one, move.times * times * (saved ? 0.2 : 1) * (piled && all ? 0.5 : 1));
            if (saved) told = "Blocked! " + foe.name + " reels.";
            else if (move == Move.STAB && target.lives() && !target.guards && random.nextInt(100) < 30) target.bleeds = true;
        });
        after(takes + 650, () -> foe(number + 1));
    }

    /** Your hand on the shield. Only the first try for each blow counts. */
    void block() {
        if (lands > 0 && blocked == 0) blocked = now;
    }

    private void harm(Fighter foe, Fighter target, double times) {
        if (target.away || !piled && random.nextInt(100) < 3 * target.legs + 8 * has(Blessing.NIMBLE)) {
            note(target, "Dodged", 0xFFB0B0B8);
            sounds.add("miss");
            return;
        }
        double hard = about(foe.strength()) * times;
        // Armour never stops everything.
        double damage = Math.max(1, Math.round(Math.max(hard / 5, hard - 1.5 * armour) * (target.guards ? 0.5 : 1)));
        hurt(target, damage);
        if (foe.trait == Fighter.Trait.THIRSTY) foe.heal(damage / 2);
        if (foe.trait == Fighter.Trait.JAGGED) target.bleeds = true;
        if (has(Blessing.THORNS) == 0 || !foe.lives()) return;
        double back = Math.max(1, Math.round(damage * 0.25 * has(Blessing.THORNS)));
        foe.health -= back;
        note(foe, String.valueOf((long) back), 0xFF90E070);
        if (foe.health > 0) return;
        did.add(Deed.SELF);
        fall(foe, " dies of your thorns.");
    }

    private void hurt(Fighter target, double damage) {
        target.health = Math.max(0, target.health - damage);
        target.wounded = now;
        note(target, "-" + (long) damage, Pad.BAD);
        sounds.add("ouch");
        if (target.lives()) return;
        target.died = now;
        told = target == team.getFirst() ? "You die." : target.name + " dies.";
    }

    /** Your word on the coin. */
    void call(boolean onHeads) {
        if (coinFor == null || flipped >= 0) return;
        called = onHeads;
        heads = random.nextBoolean();
        flipped = now;
        sounds.add("flip");
        after(COIN, () -> {
            Fighter target = coinFor;
            Fighter foe = coinBy;
            coinFor = null;
            lucky = called == heads ? lucky + 1 : 0;
            if (lucky == 3) did.add(Deed.COIN);
            move(foe, foe.moves().getFirst() == Move.SHOT ? Move.SHOT : Move.SLAM, target, 1);
            if (called == heads || random.nextInt(100) < 35 * has(Blessing.LUCK)) {
                told = "The blow goes past " + (target == team.getFirst() ? "you" : target.name) + ".";
                note(target, "Lucky!", Pad.GOOD);
                sounds.add("miss");
            } else {
                harm(foe, target, 1.3);
                String limb = target.lives() ? target.lose(random) : null;
                if (limb != null) {
                    told = (target == team.getFirst() ? "You lose " : target.name + " loses ") + limb + "!";
                    sounds.add("cut");
                }
            }
            after(PAUSE + 300, () -> foe(coinNumber + 1));
        });
    }

    /** When everyone had their turn. */
    private void round() {
        for (Fighter one : team) if (one.lives() && one.bleeds) hurt(one, Math.max(1, Math.round(one.most * 0.04)));
        for (Fighter foe : foes) {
            if (!foe.lives() || foe.poison == 0) continue;
            foe.health -= foe.poison;
            note(foe, String.valueOf((long) foe.poison), 0xFF70E050);
            if (foe.health > 0) continue;
            did.add(Deed.SELF);
            fall(foe, " dies of the poison.");
        }
        cover();
        turn = -1;
        boolean rises = piled;
        if (rises) {
            piled = false;
            rose = now;
            told = "Everyone gets up again.";
        }
        after(rises ? 800 : 200, this::next);
    }

    /** Whoever can, holds something before the part that was struck most, or before any other. */
    private void cover() {
        for (Fighter foe : foes) {
            foe.covers = -1;
            if (foe.lives() && foe.canCover() && random.nextInt(100) < (foe.boss ? 85 : foe.parts.length == 1 ? 25 : 60)) {
                int most = 0;
                for (int i = 1; i < foe.parts.length; i++) if (foe.parts[i] > 0 && foe.struckAt[i] > foe.struckAt[most]) most = i;
                int any = random.nextInt(foe.parts.length);
                foe.covers = foe.struckAt[most] > 0 && random.nextInt(4) > 0 ? most : foe.parts[any] > 0 ? any : 0;
            }
            java.util.Arrays.fill(foe.struckAt, 0);
        }
    }
}
