package dev.eclipse.live;

import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** What you do with the people in the Dungeon Run, and how the story ends for somebody who mostly does that. The order is saved and is that of the keys, so new ones go to the end. */
enum Fate {
    SAVIOUR("Saviour", Items.LANTERN, "Escort", "Bring them to the way down", "Everyone you saved calls your name", "The Open Gate", List.of("The last gate opens, and behind you stand", "all those whom you brought down here.", "One by one they walk out into the light."), "+10% health"),
    CAPTAIN("Captain", Items.GOAT_HORN, "Recruit", "Fights for you until the camp", "Your people strike from the shadows", "The Last Company", List.of("You came with three and leave with an army.", "Somebody has painted your face on a flag.", "It does not look like you at all."), "Recruits are free"),
    PUPPETEER("Puppeteer", Items.ENDER_EYE, "Hypnotise", "Free, but one in four wakes up", "It can not look away from you", "The Long Sleep", List.of("They all smile, and all in the same way.", "You snap your fingers.", "Nobody wakes up."), "Hypnosis always works"),
    PILGRIM("Pilgrim", Items.FEATHER, "Let go", "They leave you a gift", "It is not sure that it wants to fight you", "The Quiet Road", List.of("You took nothing, and you asked for nothing.", "Far away in the dark", "somebody has left a light on for you."), "+25% gold"),
    BUTCHER("Butcher", Items.NETHERITE_AXE, "Kill", "All they have, and friends run away", "It has heard of you, and it is afraid", "The Empty Halls", List.of("Nobody is left to tell what happened here.", "It is very quiet now.", "It will stay that way."), "+10% harm"),
    /** For whoever did a bit of everything. */
    WANDERER("Wanderer", Items.COMPASS, "", "", "", "The Way Back", List.of("You have seen the bottom of it all,", "and still nobody can say who you are.", "Perhaps you find out on the next way down."), "Runs start with a blessing");

    /** So often, for the goals of each. */
    static final int[] STEPS = {3, 10, 25};
    /** So often at least, or it is no more than a mood. */
    static final int LEAST = 5;

    final String label;
    final Item icon;
    final String verb;
    final String about;
    /** What happens when you meet the one at the bottom. */
    final String helps;
    final String ending;
    final List<String> story;
    final String gift;

    Fate(String label, Item icon, String verb, String about, String helps, String ending, List<String> story, String gift) {
        this.label = label;
        this.icon = icon;
        this.verb = verb;
        this.about = about;
        this.helps = helps;
        this.ending = ending;
        this.story = story;
        this.gift = gift;
    }

    /** What you did most, when that is enough and nothing else was done as often. */
    static Fate of(int[] did) {
        int best = 0;
        for (int i = 1; i < did.length; i++) if (did[i] > did[best]) best = i;
        for (int i = 0; i < did.length; i++) if (i != best && did[i] == did[best]) return WANDERER;
        return did[best] < LEAST ? WANDERER : values()[best];
    }
}
