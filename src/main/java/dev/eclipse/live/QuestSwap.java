package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/** Picking a slayer quest while another is active cancels the old one and starts your pick, once for each pick. */
final class QuestSwap {
    private static final Pattern COMMAND = Pattern.compile("slayer(?: [a-z]+)? [1-9]");
    private static final Pattern TIER = Pattern.compile("\\b(IV|V|I{1,3}|[1-5])$");
    private static final Pattern ACTIVE = Pattern.compile("already have an active (?:slayer )?quest");
    /** How long the server has to answer. */
    private static final long ANSWER = 4000;
    /** After being warped to the slayer, without the quest starting. */
    private static final long WARPED = 3000;
    private static final long CANCELLED = 250;

    private enum Step { NOTHING, PICKED, WARPED, CANCELLING, AGAIN }

    private Step step = Step.NOTHING;
    private long at;
    /** What starts the pick: a command, a button of the menu, or both. */
    private String command = "";
    private String button = "";
    private int tier;
    /** Whether a command is ours, which is not a new pick. */
    private boolean sending;

    void clicked(Minecraft mc, int slot, long now) {
        if (sending || !Eclipse.CONFIG.on("quest_swap", false) || !(mc.screen instanceof AbstractContainerScreen<?> screen) || slot < 0 || slot >= screen.getMenu().slots.size()) return;
        Slot at = screen.getMenu().getSlot(slot);
        if (!starts(at)) return;
        button = name(at);
        tier = tier(button);
        command = command(screen.getTitle().getString() + " " + button, tier);
        go(Step.PICKED, now);
    }

    void typed(String sent, long now) {
        String line = sent.strip().toLowerCase(Locale.ROOT);
        if (sending || !Eclipse.CONFIG.on("quest_swap", false) || !COMMAND.matcher(line).matches()) return;
        command = line;
        button = "";
        go(Step.PICKED, now);
    }

    void chat(String line, long now) {
        if (step == Step.NOTHING || !ServerText.fromServer(line)) return;
        String lower = line.strip().toLowerCase(Locale.ROOT);
        if (lower.contains("slayer quest started")) go(Step.NOTHING, now);
        else if (step == Step.CANCELLING && lower.contains("cancelled")) go(Step.AGAIN, now);
        else if (step == Step.PICKED && ACTIVE.matcher(lower).find()) go(Step.WARPED, now - WARPED);
        else if (step == Step.PICKED && lower.startsWith("travelling to the ")) {
            boolean crypts = lower.startsWith("crypts", 18);
            if (!crypts && !lower.startsWith("end", 18)) return;
            if (command.isEmpty() && tier > 0) command = (crypts ? "slayer " : "slayer enderman ") + tier;
            // The menu is of the place you left.
            button = "";
            go(Step.WARPED, now);
        }
    }

    void tick(Minecraft mc, long now) {
        if (step == Step.NOTHING || mc.player == null) {
            step = Step.NOTHING;
            return;
        }
        long passed = now - at;
        if (step == Step.PICKED && passed > ANSWER) {
            go(Step.NOTHING, now);
        } else if (step == Step.WARPED && passed >= WARPED) {
            go(Step.CANCELLING, now);
            send(mc, "slayer cancel");
        } else if (step == Step.CANCELLING && passed > ANSWER) {
            // The old quest may still be there, so it is not up to us any more.
            go(Step.NOTHING, now);
        } else if (step == Step.AGAIN && passed >= CANCELLED) {
            go(Step.NOTHING, now);
            again(mc);
        }
    }

    private void go(Step next, long now) {
        step = next;
        at = now;
    }

    private void again(Minecraft mc) {
        if (!button.isEmpty() && mc.screen instanceof AbstractContainerScreen<?> screen) {
            for (Slot slot : screen.getMenu().slots) {
                if (!starts(slot) || !name(slot).equals(button)) continue;
                sending = true;
                mc.gameMode.handleContainerInput(screen.getMenu().containerId, slot.index, 0, ContainerInput.PICKUP, mc.player);
                sending = false;
                return;
            }
        }
        if (!command.isEmpty()) send(mc, command);
        else mc.gui.getChat().addClientSystemMessage(Component.literal("Your old quest is cancelled. Open the slayer menu to start the new one.").withColor(0xFFC46B));
    }

    private void send(Minecraft mc, String what) {
        sending = true;
        mc.player.connection.sendCommand(what);
        sending = false;
    }

    private static String name(Slot slot) {
        return Text.plain(slot.getItem().getHoverName().getString()).strip();
    }

    /** A button that starts a quest says so. */
    private static boolean starts(Slot slot) {
        var lore = slot.getItem().get(DataComponents.LORE);
        return lore != null && lore.lines().stream().anyMatch(line -> Text.plain(line.getString()).contains("Click to slay!"));
    }

    /** The tier at the end of a button's name, or 0. */
    static int tier(String button) {
        Matcher found = TIER.matcher(button);
        if (!found.find()) return 0;
        return switch (found.group(1)) {
            case "I", "1" -> 1;
            case "II", "2" -> 2;
            case "III", "3" -> 3;
            case "IV", "4" -> 4;
            default -> 5;
        };
    }

    /** The command for the two slayers that have one, or empty. */
    static String command(String menu, int tier) {
        String which = menu.toLowerCase(Locale.ROOT);
        if (tier == 0) return "";
        if (which.contains("revenant") || which.contains("atoned") || which.contains("zombie")) return "slayer " + tier;
        return which.contains("voidgloom") || which.contains("enderman") ? "slayer enderman " + tier : "";
    }
}
