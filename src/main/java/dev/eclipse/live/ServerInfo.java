package dev.eclipse.live;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerTeam;

/** What the server tells us in the sidebar, the tab list and chat. */
final class ServerInfo {
    // shortcut: matches the usual SkyBlock wording, adjust if DragSim words it differently
    private static final Pattern AREA = Pattern.compile("(?:[⏣ф]\\s*|[^\\p{L}]*(?=(?i:the end|the catacombs|catacombs|crypts|void sepulture|dragon['’]?s den|village|hub|spawn)(?:\\s|$)))(.+)");
    private static final Pattern PURSE = Pattern.compile("(?i)[^\\w]*(?:purse|piggy|coins)\\s*[:»]?\\s*([\\d,.]*\\d(?:[kmb]\\b)?)");
    private static final Pattern GEMS = Pattern.compile("(?i)[^\\w]*gems\\s*[:»]?\\s*([\\d,.]*\\d(?:[kmb]\\b)?)");
    /** In the text above the hotbar. */
    private static final Pattern MAGIC_FIND_NOW = Pattern.compile("([\\d,.]*\\d)\\s*[✯✮★⭐]?\\s*Magic Find");
    private static final Pattern MAGIC_FIND = Pattern.compile("(?i)magic find:?\\W*(\\d[\\d,.]*)");
    private static final Pattern PROTECTOR = Pattern.compile("(?i)\\W*(?:end ?stone )?protector: (.+)");
    private static final Pattern PET = Pattern.compile("(?:Pet:\\s*)?(\\[Lvl \\d+] [^!]+)");
    /** The sidebar can leave out the level. */
    private static final Pattern PET_NOW = Pattern.compile("Pet:\\s*([^!]+)");
    private static final Pattern CARROT = Pattern.compile("(?i)carrot buff:\\s*(.+)");
    private static final Pattern BOOSTER_LISTED = Pattern.compile("(?i)\\W*([a-z0-9_\\- ]+?booster\\s+(?:\\d+\\s*[dhms]\\s*)+)");
    private static final Pattern BOOSTER = Pattern.compile("(?i)booster:\\s*+(?!none)(.+)");
    private static final Pattern SUMMONED = Pattern.compile("(?i)you summoned your ([^!]+)!");
    private static final Pattern EQUIPPED = Pattern.compile("(?i)(?:autopet equipped your|activated) (\\[Lvl \\d+] [^!]+)!");
    private static final Pattern DESPAWNED = Pattern.compile("(?i)you despawned your |deactivated ");

    /** Ticks between looks. Four looks a second are plenty for text people read. */
    private static final int EVERY = 5;

    private int ticks;
    private List<String> sidebar = List.of();
    private String cleanSidebar = "";
    private String pet = "";
    private String magicFind = "";
    private String magicFindNow = "";
    private String protector = "";
    private String booster = "";
    private int arrows;

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        sidebar(sidebar(mc));
        Matcher now = MAGIC_FIND_NOW.matcher(SkillXp.actionBar(mc));
        if (now.find()) magicFindNow = now.group(1);
        if (mc.getConnection() == null) return;
        arrows = mc.player == null ? 0 : mc.player.getInventory().countItem(Items.ARROW);
        tab(Stream.concat(Stream.of("header", "footer").map(part -> ServerText.read(PlayerTabOverlay.class, part, mc.gui.getTabList())).filter(Component.class::isInstance).flatMap(part -> ((Component) part).getString().lines()), mc.getConnection().getListedOnlinePlayers().stream()
            .filter(player -> player.getTabListDisplayName() != null)
            .map(player -> player.getTabListDisplayName().getString())));
    }

    void tab(Stream<String> lines) {
        List<String> plain = lines.map(Text::plain).toList();
        magicFind = first(plain, MAGIC_FIND);
        String boosted = first(plain, BOOSTER_LISTED);
        booster = (boosted.isEmpty() ? first(sidebar, BOOSTER) : boosted).strip();
        String listed = first(plain, PROTECTOR);
        protector = listed.isEmpty() ? first(sidebar, PROTECTOR) : listed;
        plain.stream().map(PET::matcher).filter(Matcher::lookingAt).findFirst().ifPresent(found -> pet = found.group(1).strip());
    }

    void chat(String line) {
        Matcher summoned = SUMMONED.matcher(line);
        Matcher equipped = EQUIPPED.matcher(line);
        if (summoned.lookingAt()) pet = summoned.group(1).strip();
        else if (equipped.lookingAt()) pet = equipped.group(1).strip();
        else if (DESPAWNED.matcher(line).lookingAt()) pet = "";
    }

    /** All sidebar lines, cleaned for matching. */
    String sidebar() {
        return cleanSidebar;
    }

    /** Where you are, or an empty text. */
    String area() {
        return first(sidebar, AREA);
    }

    /** What the tab list says about the End Stone Protector. */
    String protector() {
        return protector;
    }

    int arrows() {
        return arrows;
    }

    String carrot() {
        return first(sidebar, CARROT);
    }

    String booster() {
        return booster;
    }

    String purse() {
        return first(sidebar, PURSE);
    }

    /** Area, purse, magic find and pet, leaving out what is unknown or not wanted. */
    Stream<String> parts(Predicate<String> wanted) {
        String purse = purse();
        Map<String, String> parts = new LinkedHashMap<>();
        parts.put("area", area());
        parts.put("purse", purse.isEmpty() ? "" : "§6" + purse + " coins");
        String gems = first(sidebar, GEMS);
        parts.put("gems", gems.isEmpty() ? "" : "§a" + gems + " gems");
        String find = magicFindNow.isEmpty() ? magicFind : magicFindNow;
        parts.put("magic_find", find.isEmpty() ? "" : "§b" + find + " MF");
        parts.put("pet", pet);
        parts.put("arrows", arrows == 0 ? "" : arrows + " arrows");
        String carrot = carrot();
        parts.put("carrot", carrot.isEmpty() || carrot.equalsIgnoreCase("None") ? "" : "§6Carrot " + carrot);
        parts.put("booster", booster.isEmpty() ? "" : "§d" + booster);
        return parts.entrySet().stream().filter(part -> !part.getValue().isEmpty() && wanted.test(part.getKey())).map(Map.Entry::getValue);
    }

    static String first(List<String> lines, Pattern pattern) {
        for (String line : lines) {
            Matcher matcher = pattern.matcher(line.strip());
            if (matcher.lookingAt()) return Text.plain(matcher.group(1));
        }
        return "";
    }

    void sidebar(List<String> lines) {
        sidebar = lines;
        String shown = first(lines, PET_NOW).strip();
        if (!shown.isEmpty()) pet = shown.equalsIgnoreCase("None") ? "" : shown;
        cleanSidebar = lines.stream().map(Text::clean).collect(Collectors.joining("\n"));
    }

    static List<String> sidebar(Minecraft mc) {
        if (mc.level == null) return List.of();
        var board = mc.level.getScoreboard();
        var objective = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) return List.of();
        return board.listPlayerScores(objective).stream().filter(entry -> !entry.isHidden()).map(entry ->
            entry.display() != null ? entry.display() : PlayerTeam.formatNameForTeam(board.getPlayersTeam(entry.owner()), entry.ownerName()))
            .map(line -> Text.uncoloured(line.getString())).toList();
    }
}
