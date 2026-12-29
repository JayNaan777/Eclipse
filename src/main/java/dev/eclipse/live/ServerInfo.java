package dev.eclipse.live;

import java.util.List;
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
    private static final Pattern AREA = Pattern.compile("(?:[⏣ф]\\s*|[^\\p{L}]*(?=(?i:the end|the catacombs|catacombs|crypts|void sepulture|dragon['’]?s den|village|hub|spawn|wormhole cave)(?:\\s|$)))(.+)");
    private static final Pattern AREA_LISTED = Pattern.compile("(?i)\\W*area: (.+)");
    private static final Pattern PURSE = Pattern.compile("(?i)[^\\w]*(?:purse|piggy|coins)\\s*[:»]?\\s*([\\d,.]*\\d(?:[kmb]\\b)?)");
    private static final Pattern PROTECTOR = Pattern.compile("(?i)\\W*(?:end ?stone )?protector: (.+)");
    private static final Pattern PET = Pattern.compile("(?i)\\W*pet: (.+)");
    private static final Pattern CARROT = Pattern.compile("(?i)carrot buff:\\s*(.+)");
    private static final Pattern BOOSTER_LISTED = Pattern.compile("(?i)\\W*([a-z0-9_\\- ]+?booster\\s+(?:\\d+\\s*[dhms]\\s*)+)");
    private static final Pattern BOOSTER = Pattern.compile("(?i)booster:\\s*+(?!none)(.+)");

    /** Ticks between looks. Four looks a second are plenty for text people read. */
    private static final int EVERY = 5;

    private int ticks;
    private List<String> sidebar = List.of();
    private String cleanSidebar = "";
    private List<String> listed = List.of();
    /** From the tab list, for when there is no sidebar. */
    private String areaListed = "";
    private String purseListed = "";
    private String protector = "";
    private String booster = "";
    private int arrows;
    private String area = "";
    private String purse = "";
    private String carrot = "";
    private String pet = "";

    void tick(Minecraft mc) {
        if (ticks++ % EVERY != 0) return;
        sidebar(sidebar(mc));
        if (mc.getConnection() == null) return;
        arrows = mc.player == null ? 0 : mc.player.getInventory().countItem(Items.ARROW);
        tab(Stream.concat(Stream.of("header", "footer").map(part -> ServerText.read(PlayerTabOverlay.class, part, mc.gui.getTabList())).filter(Component.class::isInstance).flatMap(part -> ((Component) part).getString().lines()), mc.getConnection().getListedOnlinePlayers().stream()
            .filter(player -> player.getTabListDisplayName() != null)
            .map(player -> player.getTabListDisplayName().getString())));
    }

    void tab(Stream<String> lines) {
        List<String> plain = lines.map(Text::plain).toList();
        listed = plain.stream().map(String::strip).filter(line -> !line.isEmpty()).toList();
        areaListed = first(plain, AREA_LISTED);
        purseListed = first(plain.stream().filter(line -> line.contains(":")).toList(), PURSE);
        // Not all other lines, because players are in there too.
        if (sidebar.isEmpty()) cleanSidebar = plain.stream().map(Text::clean).filter(line -> !SlayerTimer.name(line).isEmpty()).collect(Collectors.joining("\n"));
        String boosted = first(plain, BOOSTER_LISTED);
        booster = (boosted.isEmpty() ? first(sidebar, BOOSTER) : boosted).strip();
        String listed = first(plain, PROTECTOR);
        protector = listed.isEmpty() ? first(sidebar, PROTECTOR) : listed;
    }

    /** All sidebar lines, cleaned for matching. */
    String sidebar() {
        return cleanSidebar;
    }

    /** Every line of the tab list, players included. */
    List<String> listed() {
        return listed;
    }

    /** Where you are, or an empty text. */
    String area() {
        return area.isEmpty() ? areaListed : area;
    }

    /** What the tab list says about the End Stone Protector. */
    String protector() {
        return protector;
    }

    int arrows() {
        return arrows;
    }

    /** "None", or an empty text when the sidebar does not say it. */
    String pet() {
        return pet;
    }

    String carrot() {
        return carrot;
    }

    String booster() {
        return booster;
    }

    String purse() {
        return purse.isEmpty() ? purseListed : purse;
    }

    static String first(List<String> lines, Pattern pattern) {
        for (String line : lines) {
            Matcher matcher = pattern.matcher(line.strip());
            if (matcher.lookingAt()) return Text.plain(matcher.group(1));
        }
        return "";
    }

    void sidebar(List<String> lines) {
        // An empty one is filled from the tab list.
        if (!lines.isEmpty() && lines.equals(sidebar)) return;
        sidebar = lines;
        area = first(lines, AREA);
        purse = first(lines, PURSE);
        carrot = first(lines, CARROT);
        pet = first(lines, PET);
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
