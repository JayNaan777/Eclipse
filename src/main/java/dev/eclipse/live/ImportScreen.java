package dev.eclipse.live;

import com.google.gson.Gson;
import dev.eclipse.Eclipse;
import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Takes the drops and lists of another mod over. The drops in the config folder come by themselves, and everything else is shown first. Never deletes or lowers what you have. */
final class ImportScreen extends Screen {
    private static final String ABOUT = "The drops in your config folder are taken over by themselves. Drop any other file of a mod into this window, or copy a drop list and press Paste.";
    /** Where mods for DragSim keep theirs. Any other file can be dropped in. */
    private static final List<String> KNOWN = List.of("zenith.json", "zenith", "dragsimutils", "endsight");
    /** Files that are only about drops. */
    private static final String DROPS = "(?i)(?:boss-drops|slayer|caches|cache-tracker|disturbed|zealots|starfall|[a-z]+-profit)\\.(?:json|txt)";
    static final String AUTO = "import.auto";
    /** What the files said when they were last taken over, so that what you reset does not come back. */
    private static final String SEEN = "import.seen";
    private static final String ADDED = "import.added";
    private static final long LARGEST = 5_000_000;
    private static final int TOP = 74;
    private static final int LINE = 12;

    /** The lists of Eclipse, by what an entry in them is called. */
    private final Map<String, TextList> lists;
    private final Waypoints waypoints;
    private Import found = new Import();
    private List<String> rows = List.of();
    private String told = "";
    private int first;
    private boolean opened;

    ImportScreen(Map<String, TextList> lists, Waypoints waypoints) {
        super(Component.literal("Import from another mod"));
        this.lists = lists;
        this.waypoints = waypoints;
    }

    @Override
    protected void init() {
        if (!opened) {
            opened = true;
            look();
            // It has built the buttons.
            return;
        }
        int x = width / 2 - 155;
        addRenderableWidget(Sleek.of(Component.literal("Look in config folder"), button -> look()).bounds(x, 48, 150, 20).build());
        addRenderableWidget(Sleek.of(Component.literal("Paste"), button -> {
            Import pasted = new Import();
            pasted.read("", minecraft.keyboardHandler.getClipboard());
            show(pasted);
        }).bounds(x + 160, 48, 150, 20).build());
        if (found.isEmpty()) return;
        if (found.totals.isEmpty()) {
            addRenderableWidget(Sleek.of(Component.literal("Import"), button -> take(false)).bounds(x + 80, height - 26, 150, 20).build());
            return;
        }
        addRenderableWidget(Sleek.of(Component.literal("Keep the higher number"), button -> take(false)).bounds(x, height - 26, 150, 20).build());
        addRenderableWidget(Sleek.of(Component.literal("Add to my numbers"), button -> take(true)).bounds(x + 160, height - 26, 150, 20).build());
    }

    /** When you join a server. The files are read beside the game. */
    static void joined(Minecraft mc) {
        if (!Eclipse.CONFIG.get(AUTO, "On").equals("On")) return;
        CompletableFuture.supplyAsync(() -> of(files().stream().filter(ImportScreen::isDrops).toList())).thenAcceptAsync(read -> {
            String now = Integer.toHexString(new Gson().toJson(read.totals).hashCode());
            if (read.totals.isEmpty() || now.equals(Eclipse.CONFIG.get(SEEN, ""))) return;
            Eclipse.CONFIG.set(SEEN, now);
            Set<Trackers.Kind> fresh = catchUp(read.totals);
            if (!fresh.isEmpty()) mc.getToastManager().addToast(SystemToast.multiline(mc, SystemToast.SystemToastId.PERIODIC_NOTIFICATION, Component.literal("Drops of another mod"), Component.literal(labels(fresh) + (fresh.size() == 1 ? " is" : " are") + " in Eclipse now")));
        }, mc).exceptionally(e -> {
            Eclipse.LOG.warn("Could not take over the drops of another mod", e);
            return null;
        });
    }

    /** Takes the higher number, which is never wrong however often it is done. Tells which were never taken over before. */
    private static Set<Trackers.Kind> catchUp(Map<Trackers.Kind, Trackers.Stats> totals) {
        Set<Trackers.Kind> fresh = Widget.TRACKERS.catchUp(totals);
        fresh.removeIf(kind -> over().contains(kind.name()));
        // To add them on top now would count them twice.
        remember(fresh);
        Settings.save();
        return fresh;
    }

    private static List<String> over() {
        return Eclipse.CONFIG.get(ADDED, "").lines().toList();
    }

    private static void remember(Collection<Trackers.Kind> kinds) {
        Eclipse.CONFIG.set(ADDED, String.join("\n", Stream.concat(over().stream(), kinds.stream().map(Enum::name)).distinct().toList()));
    }

    private static String labels(Collection<Trackers.Kind> kinds) {
        return String.join(", ", kinds.stream().map(kind -> kind.label).toList());
    }

    private static boolean isDrops(Path file) {
        return file.getFileName().toString().matches(DROPS);
    }

    private void look() {
        List<Path> files = files();
        Import drops = of(files.stream().filter(ImportScreen::isDrops).toList());
        catchUp(drops.totals);
        Import all = of(files);
        all.totals.keySet().removeAll(drops.totals.keySet());
        show(all);
        List<String> next = new ArrayList<>();
        drops.totals.forEach((kind, stats) -> next.add(row(kind, stats) + " §ain Eclipse"));
        next.addAll(rows);
        rows = next;
        told = !drops.totals.isEmpty() ? "The drops are in Eclipse now." + (all.isEmpty() ? "" : " Press Import for the rest.")
            : all.isEmpty() ? "There is nothing of another mod for DragSim in your config folder." : "";
    }

    /** What other mods for DragSim keep in the config folder. */
    private static List<Path> files() {
        Path config = FabricLoader.getInstance().getConfigDir();
        List<Path> files = new ArrayList<>();
        for (String name : KNOWN) {
            Path path = config.resolve(name);
            if (Files.isRegularFile(path)) files.add(path);
            // Not the folders inside, which are other days and other accounts.
            if (Files.isDirectory(path)) try (Stream<Path> inside = Files.list(path)) {
                inside.filter(Files::isRegularFile).sorted().forEach(files::add);
            } catch (IOException e) {
                Eclipse.LOG.warn("Could not look into {}", path, e);
            }
        }
        return files;
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        show(of(files));
    }

    private static Import of(List<Path> files) {
        // The files of one mod are parts of the whole. Two mods counted the same.
        Map<Path, Import> mods = new LinkedHashMap<>();
        List<String> failed = new ArrayList<>();
        for (Path file : files) {
            String name = file.getFileName().toString();
            if (!name.matches("(?i).*\\.(?:json|txt|csv|tsv|cfg)")) continue;
            try {
                if (Files.size(file) > LARGEST) failed.add(name + ", which is too large");
                else mods.computeIfAbsent(file.toAbsolutePath().getParent(), folder -> new Import()).read(name, Files.readString(file));
            } catch (MalformedInputException e) {
                failed.add(name + ", which is no text");
            } catch (IOException | RuntimeException e) {
                Eclipse.LOG.warn("Could not import {}", file, e);
                failed.add(name);
            }
        }
        Import all = new Import();
        mods.values().forEach(all::join);
        failed.forEach(all.skipped::add);
        return all;
    }

    private static String row(Trackers.Kind kind, Trackers.Stats stats) {
        return "§6" + kind.label + ": §f%,d ".formatted(stats.kills) + kind.counted(stats.kills) + (stats.drops.size() == 1 ? "§7, 1 item" : "§7, %,d different items".formatted(stats.drops.size()));
    }

    private void show(Import read) {
        found = read;
        first = 0;
        told = read.isEmpty() ? "Eclipse finds nothing it can use in there." : "";
        List<String> next = new ArrayList<>();
        read.totals.forEach((kind, stats) -> next.add(row(kind, stats)));
        read.switches.values().forEach(name -> next.add("§6Switch on: §f" + name));
        read.lists.forEach((list, entries) -> entries.forEach(entry -> next.add("§6" + list + ": §f" + entry)));
        read.spots.forEach(spot -> next.add("§6Waypoint: §f" + spot.name() + " §7" + spot.x() + " " + spot.y() + " " + spot.z()));
        read.skipped.forEach(what -> next.add("§8Left out: " + what));
        rows = next;
        rebuildWidgets();
    }

    /** Adding is for drops from before you had Eclipse, and works once. When both counted at the same time, the higher number is the right one. */
    private void take(boolean add) {
        List<String> before = over();
        List<Trackers.Kind> twice = found.totals.keySet().stream().filter(kind -> add && before.contains(kind.name())).toList();
        if (!twice.isEmpty()) {
            told = "Eclipse already took the drops of " + labels(twice) + " over. Adding them again would count them twice, so nothing changed.";
            return;
        }
        if (!found.totals.isEmpty()) Widget.TRACKERS.take(found.totals, add);
        if (add) remember(found.totals.keySet());
        found.switches.keySet().forEach(key -> Eclipse.CONFIG.set(key, true));
        int added = 0;
        int had = 0;
        for (var entries : found.lists.entrySet()) for (String entry : entries.getValue()) {
            TextList list = lists.get(entries.getKey());
            if (isTaken(list.phrases(), entry) || !list.add(entry)) had++;
            else added++;
        }
        int spots = waypoints.add(minecraft, found.spots);
        Settings.save();
        told = "Done. " + (found.totals.isEmpty() ? "" : found.totals.size() + " profit trackers are up to date. ") + (found.lists.isEmpty() && found.spots.isEmpty() ? "" : (added + spots) + " entries are new, " + (had + found.spots.size() - spots) + " you had already or do not fit. ")
            + "Eclipse does not need the other mod for any of it.";
        found = new Import();
        rows = List.of();
        rebuildWidgets();
    }

    /** What you set for the same key, item or word stays. */
    static boolean isTaken(Collection<String> have, String entry) {
        String left = left(entry);
        return have.stream().anyMatch(old -> left(old).equalsIgnoreCase(left));
    }

    private static String left(String entry) {
        if (entry.contains(">")) return entry.substring(0, entry.indexOf('>')).strip().replaceFirst("^[/!]", "");
        // "k /warp hub"
        return entry.matches("\\S+ +/.*") ? entry.substring(0, entry.indexOf(' ')) : entry;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 8, Scheme.title());
        int y = 22;
        for (FormattedCharSequence line : font.split(Component.literal(ABOUT), Math.min(width - 20, 380))) {
            g.centeredText(font, line, width / 2, y, 0xFF9A9AAE);
            y += LINE;
        }
        int x = Math.max(10, width / 2 - 190);
        int shown = shown();
        first = Math.clamp(first, 0, Math.max(0, rows.size() - shown));
        for (int i = first; i < Math.min(rows.size(), first + shown); i++) g.text(font, font.plainSubstrByWidth(rows.get(i), width - 2 * x), x, TOP + (i - first) * LINE, 0xFFFFFFFF);
        y = rows.isEmpty() ? TOP + 6 : height - 50;
        for (FormattedCharSequence line : font.split(Component.literal(told), Math.min(width - 20, 380))) {
            g.centeredText(font, line, width / 2, y, 0xFFFFFFFF);
            y += LINE;
        }
    }

    /** The space above the message and the buttons. */
    private int shown() {
        return Math.max(1, (height - TOP - 54) / LINE);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        first -= (int) Math.signum(scrollY);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
