package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Reacts to new chat messages: markers for posted coordinates, a banner for your own phrases, a sound for your name, a counter for repeats. */
final class ChatAlerts {
    /** DragSim says "RARE DYE! Antares Dye" for a dye. It can also be somebody else's. */
    private static final Pattern LOOT = Pattern.compile("(?:(?:very |crazy )?rare|epic|legendary|mythic|divine|insane|pet|(?:pray (?:to )?)?rngesus) drop!|(?:(?:very |crazy )?rare|legendary|mythic) dye!(?!.* found )");
    private static final Pattern PRIVATE = Pattern.compile("(?i)from (?:\\[[^]]*] ?)*\\w{1,16}(?: ?\\[[^]]*])* ?: ");
    /** As the menu shows and saves them. */
    static final List<String> SOUNDS = List.of("Level up", "Orb", "Bell", "Pling", "Off");
    private static final long FADE = 500;
    private static final long FIRE_SALE = 10_000;

    private final PhraseList spam;
    private final PhraseList own;
    private final Waypoints waypoints;
    private final ChatReplies replies;
    // shortcut: more than this at once is old chat that another mod brings back, tell them apart by their text if a server ever sends as many
    static final int RESTORED = 60;

    final QuestSwap questSwap = new QuestSwap();
    final DropLog dropLog = new DropLog();
    final Invites invites = new Invites();
    private final ChatStacks stacks = new ChatStacks();
    private GuiMessage last;
    private boolean started;
    private Component banner;
    private long bannerEnds;
    private long fireSale = System.nanoTime() / 1_000_000 - FIRE_SALE;

    ChatAlerts(PhraseList spam, PhraseList own, Waypoints waypoints, ChatReplies replies) {
        this.spam = spam;
        this.own = own;
        this.waypoints = waypoints;
        this.replies = replies;
    }

    void tick(Minecraft mc) {
        List<GuiMessage> history = ChatTabs.history(mc.gui.getChat());
        List<GuiMessage> fresh = fresh(history);
        for (GuiMessage message : fresh) {
            String text = message.content().getString();
            String plain = Text.plain(text);
            if (!spam.in(text)) waypoints.chat(mc, plain);
            replies.chat(mc, plain);
            Widget.CHANNEL.chat(plain);
            Widget.PARTY_LIST.chat(text, mc.getUser().getName());
            long now = System.nanoTime() / 1_000_000;
            Widget.SLAYER_TIMER.chat(plain, now);
            questSwap.chat(plain, now);
            Widget.EXECUTABLES.chat(text, now);
            Widget.PAID.chat(plain, System.currentTimeMillis());
            Widget.BAZAAR.chat(mc, plain, this);
            Widget.COOLDOWNS.chat(plain, now);
            Widget.MINING_ABILITY.chat(mc, plain, now);
            Widget.petChat(plain);
            SlayerLevels.chat(mc, plain);
            Widget.TRACKERS.chat(text, mc.getUser().getName(), SlayerTimer.name(Widget.INFO.sidebar()), Math.round(Settings.number("tracker.discount", 0)), now);
            Widget.METER.chat(plain, now);
            String waited = Widget.TRACKERS.waited();
            if (!waited.isEmpty() && Eclipse.CONFIG.on("drop_kills", false)) mc.schedule(() -> PriceCheck.say(mc, waited));
            Widget.DISTURBED_FORMS.chat(plain, now);
            ChatTimers timer = Eclipse.CONFIG.on("chat_timers", true) || Widget.BAIT.shown() ? ChatTimers.of(plain) : null;
            if (timer != null) Widget.TIMES.replace(timer.name(), System.currentTimeMillis() + timer.millis());
            String answer = Eclipse.CONFIG.on("dragon_math", true) ? DragonMath.answer(text) : "";
            if (!answer.isEmpty()) {
                show(Component.literal("Answer: " + answer).withColor(0x55FF55));
                if (Eclipse.CONFIG.get("dragon_math.copy", "").equals("On")) mc.keyboardHandler.setClipboard(answer);
            }
            String event = Eclipse.CONFIG.on("event_alerts", true) ? EventAlerts.of(plain) : "";
            if (event.equals("Fire sale") && Eclipse.CONFIG.get("event_alerts.firesale", "").equals("On") && mc.screen == null && now - fireSale > FIRE_SALE) {
                // The server can announce the same one twice.
                fireSale = now;
                mc.player.connection.sendCommand("firesale");
            }
            if (!event.isEmpty()) {
                show(Component.literal(event).withColor(0xFFC46B));
                play(mc, "event_alerts.sound", "Bell");
            }
            String miniboss = Eclipse.CONFIG.on(MarkedMobs.MINIBOSSES, true) ? SlayerLine.miniboss(plain, !SlayerTimer.name(Widget.INFO.sidebar()).isEmpty()) : "";
            if (!miniboss.isEmpty()) {
                MarkedMobs.APPEARED.add(miniboss);
                show(Component.literal(miniboss + "!").withColor(0xFF5555));
                play(mc, MarkedMobs.MINIBOSSES + ".sound", "Pling");
            }
            String ophion = Eclipse.CONFIG.on(OrionTexts.KEY, true) && Eclipse.CONFIG.get(OrionTexts.KEY + ".spawned", "On").equals("On") ? OrionTexts.spawned(text, mc.getUser().getName()) : "";
            if (!ophion.isEmpty()) show(Component.literal(ophion).withColor(0xFF55FF));
            String invite = invites.chat(message.content(), plain, now);
            if (!invite.isEmpty()) {
                show(Component.literal(noted(invite, Invites.party(plain) + EventAlerts.trade(plain))).withColor(0x55FFFF));
                play(mc, (Invites.party(plain).isEmpty() ? "trade_alert" : "party_alert") + ".sound", "Pling");
            }
            String joined = PartyList.joined(text, mc.getUser().getName());
            boolean levelled = Eclipse.CONFIG.on("party_joins", false);
            // Someone you wrote a note on is worth a banner either way.
            if (!joined.isEmpty() && (levelled || !note(joined).isEmpty())) (levelled ? Widget.LEVELS.text(joined) : CompletableFuture.completedFuture("")).thenAccept(levels -> mc.execute(() -> {
                show(Component.literal(noted(joined + " joined" + (levels.isEmpty() ? "" : ": " + levels), joined)).withColor(0x55FFFF));
                play(mc, "party_joins.sound", "Pling");
            }));
            String news = Eclipse.CONFIG.on("broadcast_alert", false) ? EventAlerts.broadcast(plain) : "";
            if (!news.isEmpty()) {
                show(Component.literal(news).withColor(0xFFC46B));
                play(mc, "broadcast_alert.sound", "Bell");
            }
            Widget.DRAGONS.chat(text, mc.getUser().getName(), now);
            String downtime = Eclipse.CONFIG.on("downtime_alert", true) && !spam.in(text) ? ChatReplies.downtime(text) : "";
            scenes.drop(message.content(), mc.getUser().getName());
            preview.chat(mc, message.content());
            ScreenshotCopy.chat(mc, message.content());
            if (isLoot(text)) dropLog.drop(text, System.currentTimeMillis());
            if (!downtime.isEmpty()) {
                show(Component.literal(downtime).withColor(0xFFC46B));
                play(mc, "downtime_alert.sound", "Bell");
            } else if (own.in(text)) {
                show(message.content());
                play(mc, "chat_alerts.sound", "Level up");
            } else if (Eclipse.CONFIG.on("message_alerts", true) && PRIVATE.matcher(plain).lookingAt() && !spam.in(text)) {
                show(message.content());
                play(mc, "message_alerts.sound", "Bell");
            } else if (Eclipse.CONFIG.on("name_pings", true) && mentions(text, mc.getUser().getName()) && !spam.in(text)) {
                play(mc, "name_pings.sound", "Orb");
            }
        }
        if (Eclipse.CONFIG.on("chat_stacking", true)) stacks.stack(mc.gui.getChat(), fresh);
        hold(history, mc.gui.getGuiTicks());
        // Only now, because stacking replaces the newest message.
        if (!history.isEmpty()) last = history.getFirst();
    }

    /** Keeps the chat quiet during a film. Afterwards all of it is new again, or it would be too old to be seen. */
    private void hold(List<GuiMessage> history, int now) {
        if (scenes.playing()) {
            scenes.held = Math.min(scenes.held, now);
        } else if (scenes.held != Integer.MAX_VALUE) {
            renew(history, scenes.held, now, stacks);
            scenes.held = Integer.MAX_VALUE;
        }
    }

    static void renew(List<GuiMessage> history, int from, int now, ChatStacks stacks) {
        for (int i = 0; i < history.size() && history.get(i).addedTime() >= from; i++) {
            GuiMessage old = history.get(i);
            GuiMessage fresh = new GuiMessage(now, old.content(), old.signature(), old.source(), old.tag());
            history.set(i, fresh);
            stacks.replace(old, fresh);
        }
    }

    /** What you wrote about a player, or an empty text. */
    static String note(String player) {
        return Widget.PLAYER_NOTES.pairs().getOrDefault(player.toLowerCase(Locale.ROOT), "");
    }

    private static String noted(String banner, String player) {
        String note = note(player);
        return note.isEmpty() ? banner : banner + " (" + note + ")";
    }

    void show(Component text) {
        banner = text;
        bannerEnds = System.nanoTime() / 1_000_000 + (long) (Settings.number("loot_alerts.seconds", 3) * 1000);
    }

    static void play(Minecraft mc, String key, String fallback) {
        SoundEvent sound = sound(Eclipse.CONFIG.get(key, fallback));
        if (sound != null) mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1f));
    }

    /** One of SOUNDS, or null for silence. */
    private static SoundEvent sound(String name) {
        return switch (name) {
            case "Level up" -> SoundEvents.PLAYER_LEVELUP;
            case "Orb" -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            case "Bell" -> SoundEvents.NOTE_BLOCK_BELL.value();
            case "Pling" -> SoundEvents.NOTE_BLOCK_PLING.value();
            default -> null;
        };
    }

    /** Messages since the last call, oldest first. The history is newest first. */
    private List<GuiMessage> fresh(List<GuiMessage> history) {
        List<GuiMessage> fresh = new ArrayList<>();
        for (GuiMessage message : history) {
            // The time check covers a last message that was cleared or deleted by the server.
            if (message == last || last != null && message.addedTime() < last.addedTime()) break;
            fresh.addFirst(message);
        }
        if (started) return fresh.size() > RESTORED ? List.of() : fresh;
        started = true; // whatever was in chat before a live update is old news
        return List.of();
    }

    void draw(GuiGraphicsExtractor g, Minecraft mc) {
        preview.draw(g, mc);
        long left = bannerEnds - System.nanoTime() / 1_000_000;
        if (banner == null || left <= 0) return;
        int width = mc.font.width(banner);
        int alpha = Math.clamp(left * 255 / FADE, 8, 255);
        g.pose().pushMatrix();
        g.pose().translate(g.guiWidth() / 2f, g.guiHeight() / 4f);
        g.pose().scale(Math.min(2f, g.guiWidth() / 2f / width));
        g.text(mc.font, banner, -width / 2, 0, alpha << 24 | 0xFFFFFF);
        g.pose().popMatrix();
    }

    final ScreenshotPreview preview = new ScreenshotPreview();
    final DropScenes scenes = Widget.SCENES;

    static boolean isLoot(String message) {
        return LOOT.matcher(Text.clean(message)).lookingAt();
    }

    /** Only the part after the sender's name counts, so your own messages stay quiet. */
    static boolean mentions(String message, String name) {
        String clean = Text.clean(message);
        int said = clean.indexOf(": ");
        return said >= 0 && Pattern.compile("(?<!\\w)" + Pattern.quote(name.toLowerCase()) + "(?!\\w)").matcher(clean).find(said);
    }
}
