package dev.eclipse.live;

import dev.eclipse.live.Fighter.Part;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** One fight of the Dungeon Run: your team one after the other, then all the others. What happens takes its time, so that you see it. */
final class Fight {
    /** A number or a word over somebody. */
    record Note(Fighter at, String text, int colour, long since) {}

    private record Later(long at, Runnable what) {}

    enum End { WON, LOST, FLED }

    private static final long BLOW = 420;
    private static final long PAUSE = 850;
    static final long COIN = 1500;

    final List<Fighter> team;
    final List<Fighter> foes;
    private final int armour;
    private final Random random;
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

    Fight(List<Fighter> team, List<Fighter> foes, int armour, boolean ambush, Random random, long now) {
        this.team = team;
        this.foes = foes;
        this.armour = armour;
        this.random = random;
        this.now = now;
        told = ambush ? "They got you by surprise!" : (foes.size() == 1 ? foes.getFirst().name : foes.size() + " of them") + " in your way!";
        for (Fighter one : team) {
            one.guards = one.away = one.taunts = one.poised = false;
            one.waits = 0;
        }
        if (ambush) after(PAUSE + 300, () -> foe(0));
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
        do turn++; while (turn < team.size() && !team.get(turn).lives());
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

    private void note(Fighter at, String text, int colour) {
        notes.add(new Note(at, text, colour, now));
    }

    private double about(double number) {
        return number * (0.85 + 0.3 * random.nextDouble());
    }

    // What the team can do.

    void strike(int part) {
        Fighter one = asks();
        Fighter foe = foes.get(aim);
        told = one.name + " strikes at " + foe.name + ".";
        one.struck = now;
        sounds.add("swing");
        after(BLOW, () -> {
            hit(one, foe, part, 1, 1, false);
            one.poised = false;
        });
        after(PAUSE, this::next);
    }

    /** What it did. */
    private double hit(Fighter one, Fighter foe, int part, double times, double cuts, boolean sure) {
        if (!foe.lives()) return 0;
        if (foe.parts[part] <= 0) part = 0;
        if (!sure && random.nextInt(100) >= one.chance(foe, part)) {
            note(foe, "Miss", 0xFFB0B0B8);
            sounds.add("miss");
            return 0;
        }
        boolean critical = random.nextInt(100) < 12;
        double damage = Math.max(1, Math.round(about(one.strength()) * times * (critical ? 1.8 : 1) * (one.poised ? 2 : 1)));
        Part hurt = foe.plan.parts.get(part);
        foe.parts[part] -= damage * cuts;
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
            }
        }
        if (foe.health <= 0) {
            foe.health = 0;
            foe.died = now;
            told = foe.name + " falls" + (hurt.id().equals("head") ? " without its head." : ".");
            sounds.add("die");
        }
        return damage;
    }

    void skill() {
        Fighter one = asks();
        Fighter foe = foes.get(aim);
        one.waits = one.hero.skill().waits + 1;
        told = one.name + ": " + one.hero.skill().label + "!";
        one.struck = now;
        caster = one;
        cast = now;
        sounds.add("skill");
        after(BLOW, () -> {
            switch (one.hero.skill()) {
                case TELEPORT -> one.away = one.poised = true;
                case WARD -> one.guards = one.taunts = true;
                case SNIPE -> hit(one, foe, foe.parts.length > 1 ? 1 : 0, 2.2 * (foe.parts.length > 1 ? 0.6 : 1), 1, true);
                case HEAL -> team.forEach(friend -> {
                    if (!friend.lives()) return;
                    friend.heal(friend.most / 3);
                    note(friend, "+" + Math.round(friend.most / 3), Pad.GOOD);
                });
                case TWIN -> {
                    for (int i = 0; i < 3; i++) hit(one, foe, random.nextInt(foe.parts.length), 0.6, 1, false);
                }
                case REND -> {
                    int limb = foe.parts.length - 1;
                    for (int i = 2; i < foe.parts.length; i++) if (foe.parts[i] > 0) limb = i;
                    hit(one, foe, limb, 1, 3, true);
                }
                case DRAIN -> {
                    double got = hit(one, foe, 0, 1.5, 1, false);
                    one.heal(got);
                    if (got > 0) note(one, "+" + Math.round(got), Pad.GOOD);
                }
                case STUN -> {
                    if (hit(one, foe, 0, 1.3, 1, false) > 0 && foe.lives()) {
                        foe.stunned = true;
                        foe.charges = false;
                    }
                }
                case FIRE -> foes.forEach(each -> hit(one, each, 0, 1.1, 1, true));
            }
        });
        after(PAUSE + 150, this::next);
    }

    void guard() {
        Fighter one = asks();
        one.guards = true;
        told = one.name + " is on guard.";
        after(250, this::next);
    }

    /** After a potion or a bandage. */
    void pass(String what) {
        told = what;
        after(500, this::next);
    }

    void flee() {
        Fighter you = team.getFirst();
        boolean away = random.nextInt(100) < 25 + 15 * you.legs;
        told = away ? "You get away." : "You do not get away!";
        after(700, () -> {
            if (away) {
                end = End.FLED;
                return;
            }
            turn = team.size();
            foe(0);
        });
    }

    // What the others do.

    private void foe(int number) {
        if (over()) return;
        turn = team.size();
        if (number >= foes.size() * 2) {
            round();
            return;
        }
        // Bosses strike once more after everyone else.
        Fighter foe = foes.get(number % foes.size());
        if (!foe.lives() || number >= foes.size() && !foe.boss) {
            foe(number + 1);
            return;
        }
        if (foe.stunned) {
            foe.stunned = number < foes.size() && foe.boss;
            told = foe.name + " can not move.";
            after(500, () -> foe(number + 1));
            return;
        }
        if (foe.charges) {
            foe.charges = false;
            Fighter target = target();
            if (target.guards || target.away) {
                blow(foe, target, 1.6, number);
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
        blow(foe, target(), 1, number);
    }

    private int coinNumber;

    private Fighter target() {
        List<Fighter> there = team.stream().filter(one -> one.lives() && !one.away).toList();
        for (Fighter one : there) if (one.taunts) return one;
        return there.isEmpty() ? team.getFirst() : there.get(random.nextInt(there.size()));
    }

    private void blow(Fighter foe, Fighter target, double times, int number) {
        told = foe.name + " attacks " + (target == team.getFirst() ? "you" : target.name) + ".";
        foe.struck = now;
        sounds.add("growl");
        after(BLOW, () -> harm(foe, target, times));
        after(PAUSE, () -> foe(number + 1));
    }

    private void harm(Fighter foe, Fighter target, double times) {
        if (target.away || random.nextInt(100) < 3 * target.legs) {
            note(target, "Dodged", 0xFFB0B0B8);
            sounds.add("miss");
            return;
        }
        double hard = about(foe.strength()) * times;
        // Armour never stops everything.
        double damage = Math.max(1, Math.round(Math.max(hard / 5, hard - 1.5 * armour) * (target.guards ? 0.5 : 1)));
        hurt(target, damage);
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
            foe.struck = now;
            if (called == heads) {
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
        turn = -1;
        after(200, this::next);
    }
}
