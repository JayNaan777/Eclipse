package dev.eclipse.live;

/** Made-up content for the tiles that have nothing to show right now, so you see how big they get. Lines are as the tiles write them. */
final class TileExample {
    private TileExample() {}

    /** Empty for those that always have something, and for those that are a picture. */
    static String of(Widget tile) {
        return switch (tile) {
            case PING -> "42 ms";
            case SLAYER -> "Spawning 1:05.2";
            case BOSS -> "Superior Dragon 1:32.4, 46%";
            case PROFIT -> "+12.5M, +48M/h";
            case TIMERS -> "Forge 12:40, Dragon Egg 3:05";
            case PET -> "[Lvl 100] Ender Dragon";
            case MAGIC_FIND -> "312.5";
            case FORGE -> "Mithril Plate §aready\nRefined Obsidian §72h 05m";
            case SKILL -> "Combat 42.5%, 1.2M/h, level in 3h 10m";
            case DRAGON -> "Superior 0:32.1\n8.4M, 56%\nYou 3.2M, 48%";
            case DRILL -> "72.4% §8| §aready";
            case SECOND_CHAT, THIRD_CHAT -> "[MVP] Alex: dragons in two minutes\n[VIP] Kai: I have four eyes\nSunny: on my way";
            case PARTY -> "Alex (leader)\nKai (moderator)\nSunny\nNoor";
            case GOALS -> "Null Ovoid 120/500\nSummoning Eye 3/8";
            case DPS -> "1.2M/s, best 4.8M";
            case CHECKLIST -> "Empty the forge\nDark Auction\nFetch the daily reward";
            case NOTES -> "Your own text\non as many lines as you like";
            case TAB_LINES -> "Gems: 1,250\nNext expiry: 2h 10m";
            case KILLS_PER_HOUR -> "Zealot 1,261, 3.6k/h";
            case RIFT -> "12:34";
            case DISTURBED -> "goop in 1:05.2";
            case ZEALOTS -> "1,261, 84 since a special one";
            case PROTECTOR -> "Awakening";
            case ORDERS -> "§aBuy Null Ovoid §f12,400§7, 320 left\n§cSell Summoning Eye §f1,150,000§7, 24 ahead, 8 left";
            case HEALTH -> "4,250/6,000";
            case MANA -> "1,240/2,050";
            case RNG -> "Judgement Core, +1.2M a boss";
            case COOLDOWN -> "Astral Rift §c4.2s §8| §fWither Shield §c2.8s";
            default -> tile.game ? "Your best round\nand the last one" : "";
        };
    }
}
