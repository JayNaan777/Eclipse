package dev.eclipse.live;

import dev.eclipse.live.Fighter.Hero;
import dev.eclipse.live.Fighter.Rarity;
import dev.eclipse.live.Fighter.Skill;
import dev.eclipse.live.Figure.Body;
import dev.eclipse.live.Figure.Look;

/** Somebody who sits on a floor of the Dungeon Run and means no harm. The order is saved, so new ones go to the end. */
enum Npc {
    MINER("Lost Miner", "My lamp went out three floors ago.", Fighter.human("sunny").wears("iron", -1, "item/iron_pickaxe"), 1.1, 0.9, Skill.REND),
    GHOUL("Shy Ghoul", "I never bit anybody. Well, hardly ever.", Look.mob(Body.ZOMBIE, "entity/zombie/zombie", 0xFFC0FFC0, 0.9f), 1.2, 0.9, Skill.DRAIN),
    TRADER("Stranded Trader", "I had a cart. And a horse. And hope.", Fighter.human("efe").wears("gold", -1, ""), 0.9, 0.8, Skill.SNIPE),
    MITE("Tiny Endermite", "*squeaks, full of hope*", Look.mob(Body.MITE, "entity/endermite/endermite", 0xFFFFC0FF, 1.6f), 0.7, 1, Skill.TWIN),
    APPRENTICE("Runaway Apprentice", "I said one wrong word. One!", Fighter.human("ari").wears("leather", 0xFF3050C0, "item/blaze_rod"), 0.8, 1.1, Skill.FIRE),
    KNIGHT("Fallen Knight", "My leg gave up. I did not.", Fighter.human("steve").wears("iron", -1, "item/iron_sword"), 1.4, 1, Skill.WARD),
    BARD("Bard of the Deep", "I know a song about you. It ends badly.", Fighter.human("kai").wears("leather", 0xFFB02060, "item/goat_horn"), 0.9, 0.7, Skill.CHEER),
    MONK("Old Monk", "Sit down for a moment. No? Nobody ever does.", Fighter.human("noor").wears("leather", 0xFFE0A030, "item/stick"), 1, 0.7, Skill.HEAL);

    final String says;
    final Hero hero;

    Npc(String label, String says, Look look, double health, double power, Skill skill) {
        this.says = says;
        hero = new Hero(label, Rarity.UNCOMMON, look, health, power, skill);
    }
}
