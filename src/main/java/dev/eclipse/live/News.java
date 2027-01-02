package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** What the last builds brought. They load while you play, so nobody would notice. */
final class News {
    static final String KEY = "news";
    /** The newest first. A new line goes on top, short enough for one row. */
    static final List<String> LINES = List.of(
        "Wardrobe view: all your armor sets side by side",
        "Target: name and health of the mob you look at",
        "Executables: a ! shows a banner, such as !Jump",
        "Keep cursor: it stays when a new menu opens",
        "Profiles: by wardrobe, items or what you mine",
        "Executables: mob health, armor, blocks and more",
        "Sack preview: put it anywhere, with right pictures",
        "HUD Customizer: own colours, gradients, icons",
        "Leaderboards for every game of the arcade",
        "Status: any text above your head or that of others",
        "Block Miner: guardians, pets and trials",
        "Weapons: a Thundergun that blasts waves of air",
        "Flappy Phantom: crystals, items and a dragon",
        "Poker: Texas hold'em, and a mode with powers",
        "Sack preview: point at a sack to see its items",
        "Descriptions: wheel moves them, Shift to the side",
        "HUD blocks: choose the border and the background",
        "Trackers: an example beside the menu, more looks",
        "Weapon speed: how fast all or each one moves",
        "Drops of Zenith come over by themselves",
        "Flail and nunchucks: a chain that really swings",
        "Weapons: each comes out in its own way",
        "Weapons: 88 new inspects, idles, shots and blows",
        "Dungeon Run: a page for each of your heroes",
        "Dungeon Run: people to meet and six endings",
        "Dungeon Run: 16 secrets, mythic and divine heroes",
        "Dungeon Run: altars, champions and four new heroes",
        "Block Miner: 13 secrets, 10 new goals and thieves",
        "Slayer levels: how long the next one takes",
        "Boss health: bars, time left, and the minibosses",
        "Drop scenes: switch off or remove every single film",
        "Viewmodel: every item gets its own place",
        "Slayer boss: a box and a line before it is there",
        "Slayer minibosses: marked in more places",
        "Best RNG meter for Sven Packmaster IV and Fenrir",
        "Sven slayer: minibosses, boss outline and timer",
        "Slayer boss and minibosses: a line and a hitbox",
        "Charms: an item or a head that hangs from a weapon",
        "Kill counter: on your weapons, and how many it was",
        "Weapons: move, turn and size each one in your hand",
        "Bazaar orders: live, with what is left of each",
        "Drop scenes: Astral, Glacial Dragon and Fenrir",
        "Storage view: open each page once, then all stay",
        "Own hands: items sit in your fist, softer landings",
        "Inspect: press V to look at what you hold",
        "Own hands: arms that hold and punch, no Punchy",
        "Block Miner: harder rebirths, a faster foreman",
        "Weapons: yours as 67 guns and blades, 34 paints",
        "Block Miner: weak spots, skills and jobs for gems",
        "Dungeon Run: new fights, and books about the bosses",
        "Block Miner: rebirths, relics and eight new helpers",
        "Falling Blocks: a new arcade game",
        "Hit marker: lines at the crosshair when you hit",
        "Player notes: shown when they join or trade",
        "Achievements: 24 with five medals each",
        "Hide game bars: hearts, hunger, XP and more",
        "Party: levels of members, and a banner on joining",
        "Drop scenes: nine drops of the Voidbound Dragon",
        "Translucent blocks: tiles fade behind the F3 text",
        "Sidebar: a tile you can move, size and shorten",
        "Chat heads: who wrote it, in front of a message",
        "Value guard: asks before you drop or sell riches",
        "Drop scenes: play for dyes now, and for every dye",
        "Dungeon Run: walk, in 3D, with a team of heroes",
        "Dungeon Run: limbs and eyes can be lost",
        "Block Miner: larger, in 3D, End blocks, a wormhole",
        "Rock Simulator: a new arcade game. You are a rock",
        "Recap: your session as a card to copy as a picture",
        "Drop scenes: skip with Backspace, save a picture",
        "Slayer minibosses: a banner and an outline",
        "Hide players in the Hub, for more FPS",
        "Drop scenes: four films per drop, a random one plays",
        "Profit trackers: one tile and module for each",
        "Ophion: no big titles, a banner says who spawned it",
        "Storage view: stays open from page to page",
        "Party: invites by !invite when you may not",
        "Party: heads of friends on other servers too",
        "Custom executables: a command when something happens",
        "Chat customizer: a wider and higher chat",
        "Drop scenes: the chat waits until the film is over",
        "Rarity colours: every item, also in /ah and /pv",
        "Death hider: no more who was killed by what",
        "Orion texts: hides Ophion and the Hydra's stumps",
        "/eclipse player: a new page with the player on it",
        "Films for five more dyes of Orion's stars",
        "Runes: eleven auras, wings too, for your armour",
        "Runes: eight for pickaxes and drills",
        "Storage view: /pv and /ec side by side",
        "Wardrobe keys: pick a set, then a key for it",
        "Deals and flips open what you click, after fees",
        "Bazaar orders: read from more menus, filled ones too",
        "Damage numbers: shorter, only crits, or none",
        "Warden/Protector waypoint, each with a switch",
        "Forge timers in a box, inventory with hotbar",
        "Gone: 17 modules you asked to have removed",
        "Hide maxed skill XP: a cleaner line at the hotbar",
        "Fallen Star: its film also plays from the sack",
        "Runes: eight kill effects, and armour runes work",
        "Dragon tile: health, time left and your damage",
        "Gone: Auto RNG meter and zero ping etherwarp",
        "Auto clicker: at most 10 clicks, as the rules say",
        "Recipes: Eclipse learns the missing ones itself",
        "Party menu: leave or disband your party",
        "Drop scenes: a quick one for the Fallen Star",
        "Drop scenes: an Archfiend Dice that rolls a 7",
        "Profit tracker counts with DragSim's own data",
        "Sacks: known without opening them",
        "Dark Auction: a countdown with reminders",
        "Music: lyrics light up word by word",
        "Long chat: scroll back 20,000 messages",
        "The inventory opens without a stutter",
        "Music: your song, its cover and its lyrics",
        "Party tile: click it to promote, kick and invite",
        "Viewmodel also moves the hands of the Punchy mod",
        "Arcade tiles: a small window of every game",
        "Devil Clover Dye, made for the Green Demon skin",
        "Drop scenes: films for the rare drops of star bosses",
        "Hide Orion texts: no big words before your eyes",
        "Outfits: change all looks and runes with one click",
        "Muted sounds: pick from those you just heard",
        "Hide particles: pick from those you just saw",
        "Item looks: see a look on you before you click it",
        "Block looks: pick blocks by their pictures",
        "Runes: all 69, and only those that fit your item",
        "Skins: every helmet skin, in all its colours",
        "Background FPS: saves power behind other windows",
        "Party outline: finds your party in a crowd",
        "What's new: this list, and a banner after an update",
        "Snake and 2048 in the arcade",
        "Menus without flicker",
        "Less work for the game in full chests",
        "Block Miner: layers, gems, tools, goals and stars",
        "New look for buttons, menu and arcade",
        "Import drops, keys and waypoints of other mods",
        "Kills and collections on the player page",
        "Friends: who is online, message or invite them",
        "Party invite alert, and a key to accept",
        "Glass inventory");
    /** Not in the first moment, when everything else comes up too. */
    private static final int WAIT = 100;

    private int ticks;

    void tick(Minecraft mc, ChatAlerts alerts) {
        if (mc.player == null || mc.screen != null || ticks > WAIT || ++ticks <= WAIT) return;
        String text = told((int) Settings.number(KEY + ".seen", 0), LINES);
        if (text.isEmpty()) return;
        Eclipse.CONFIG.set(KEY + ".seen", String.valueOf(LINES.size()));
        Settings.save();
        if (!Eclipse.CONFIG.get(KEY + ".banner", "").equals("Off")) alerts.show(Component.literal(text).withColor(0xFFC46B));
    }

    /** Empty when there is nothing new. Who never saw any is only told the newest. */
    static String told(int seen, List<String> lines) {
        int more = lines.size() - seen;
        if (more <= 0) return "";
        return "New in Eclipse: " + lines.getFirst().replaceFirst(":.*", "") + (seen == 0 || more == 1 ? "" : " and " + (more - 1) + " more");
    }
}
