package dev.eclipse.live;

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
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Takes the drops and lists of another mod over. Shows what it found first, and never changes or deletes what you have. */
final class ImportScreen extends Screen {
    private static final String ABOUT = "Drop files of another mod into this window, copy a drop list and press Paste, or let Eclipse look in your config folder.";
    /** Where mods for DragSim keep theirs. Any other file can be dropped in. */
    private static final List<String> KNOWN = List.of("zenith.json", "zenith", "dragsimutils", "endsight");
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

    ImportScreen(Map<String, TextList> lists, Waypoints waypoints) {
        super(Component.literal("Import from another mod"));
        this.lists = lists;
        this.waypoints = waypoints;
    }

    @Override
    protected void init() {
        int x = width / 2 - 155;
        addRenderableWidget(Button.builder(Component.literal("Look in config folder"), button -> look()).bounds(x, 48, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Paste"), button -> {
            Import pasted = new Import();
            pasted.read("", minecraft.keyboardHandler.getClipboard());
            show(pasted);
        }).bounds(x + 160, 48, 150, 20).build());
        if (found.isEmpty()) return;
        if (found.totals.isEmpty()) {
            addRenderableWidget(Button.builder(Component.literal("Import"), button -> take(false)).bounds(x + 80, height - 26, 150, 20).build());
            return;
        }
        addRenderableWidget(Button.builder(Component.literal("Keep the higher number"), button -> take(false)).bounds(x, height - 26, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Add to my numbers"), button -> take(true)).bounds(x + 160, height - 26, 150, 20).build());
    }

    private void look() {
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
        read(files, "There is nothing of another mod for DragSim in your config folder.");
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        read(files, "Eclipse finds nothing it can use in there.");
    }

    private void read(List<Path> files, String nothing) {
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
        show(all);
        if (all.isEmpty()) told = nothing;
    }

    private void show(Import read) {
        found = read;
        first = 0;
        told = read.isEmpty() ? "Eclipse finds nothing it can use in there." : "";
        List<String> next = new ArrayList<>();
        read.totals.forEach((kind, stats) -> next.add("§6" + kind.label + ": §f%,d ".formatted(stats.kills) + kind.counted(stats.kills) + (stats.drops.size() == 1 ? "§7, 1 item" : "§7, %,d different items".formatted(stats.drops.size()))));
        read.switches.values().forEach(name -> next.add("§6Switch on: §f" + name));
        read.lists.forEach((list, entries) -> entries.forEach(entry -> next.add("§6" + list + ": §f" + entry)));
        read.spots.forEach(spot -> next.add("§6Waypoint: §f" + spot.name() + " §7" + spot.x() + " " + spot.y() + " " + spot.z()));
        read.skipped.forEach(what -> next.add("§8Left out: " + what));
        rows = next;
        rebuildWidgets();
    }

    /** Adding is for drops from before you had Eclipse, and works once. When both counted at the same time, the higher number is the right one. */
    private void take(boolean add) {
        List<String> before = Eclipse.CONFIG.get(ADDED, "").lines().toList();
        List<Trackers.Kind> twice = found.totals.keySet().stream().filter(kind -> add && before.contains(kind.name())).toList();
        if (!twice.isEmpty()) {
            told = "You already added the drops of " + String.join(", ", twice.stream().map(kind -> kind.label).toList()) + ". Adding them again would count them twice, so nothing changed.";
            return;
        }
        if (!found.totals.isEmpty()) Widget.TRACKERS.take(found.totals, add);
        if (add) Eclipse.CONFIG.set(ADDED, String.join("\n", Stream.concat(before.stream(), found.totals.keySet().stream().map(Enum::name)).distinct().toList()));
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
