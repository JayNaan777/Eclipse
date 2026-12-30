package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;

/** Buttons and a search box above the chat box that narrow which messages are shown. */
final class ChatTabs {
    enum Tab {
        ALL("All", "", "global"),
        PARTY("Party", "party >", "party"),
        GUILD("Guild", "(guild|officer) >", "guild"),
        INSTANCE("Instance", "instance >", "instance"),
        PRIVATE("Private", "(from|to) [^:]+:", "");

        final String label;
        /** Where you write in this tab. Empty for replies to private messages, which have a command instead. */
        final String channel;
        private final Pattern start;

        Tab(String label, String start, String channel) {
            this.label = label;
            this.channel = channel;
            this.start = Pattern.compile(start);
        }

        /** All of them for a name it does not know, which only someone who edits the file can write. */
        static Tab named(String label) {
            for (Tab tab : values()) if (tab.label.equalsIgnoreCase(label)) return tab;
            return ALL;
        }

        boolean shows(String message) {
            return start.matcher(Text.clean(message)).lookingAt();
        }
    }

    // Reflection, because mixin accessors could not be updated live.
    private static final Field CURRENT_FILTER;
    private static final Field HISTORY;
    private static final Method LOG;
    private static final Method REMEMBER;

    static {
        try {
            CURRENT_FILTER = ChatComponent.class.getDeclaredField("visibleMessageFilter");
            HISTORY = ChatComponent.class.getDeclaredField("allMessages");
            LOG = ChatComponent.class.getDeclaredMethod("logChatMessage", GuiMessage.class);
            REMEMBER = ChatComponent.class.getDeclaredMethod("addMessageToQueue", GuiMessage.class);
            CURRENT_FILTER.setAccessible(true);
            HISTORY.setAccessible(true);
            LOG.setAccessible(true);
            REMEMBER.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static final String REPLY = "/r ";

    private final PhraseList spam;
    private Connection server;
    private Tab selected = Tab.ALL;
    /** Tabs with a message that came while you had another one open. */
    private final Set<Tab> unread = EnumSet.noneOf(Tab.class);
    private String search = "";
    private Tab applied;
    private String searched = "";
    private List<String> hidden;
    private List<String> hiddenDrops;
    private int chatter;
    private double close;
    private int slayer;
    private Set<String> orion = Set.of();
    private Predicate<GuiMessage> allowed;
    private Predicate<GuiMessage> filter;

    ChatTabs(PhraseList spam) {
        this.spam = spam;
    }

    void tick(Minecraft mc) {
        if (mc.player == null) return;
        boolean on = Eclipse.CONFIG.on("chat_tabs", true);
        if (!on) selected = Tab.ALL;
        if (!on || !(mc.screen instanceof ChatScreen)) search = "";
        Connection now = mc.player.connection.getConnection();
        if (now != server) {
            // You are back in the public chat after joining.
            selected = Tab.ALL;
            Widget.CHANNEL = new ChatChannel();
            Widget.PARTY_LIST = new PartyList();
        }
        server = now;
        String channel = Widget.CHANNEL.next(System.nanoTime() / 1_000_000);
        if (!channel.isEmpty()) mc.player.connection.sendCommand(command(mc, channel));
        String failed = Widget.CHANNEL.failed();
        if (!failed.isEmpty()) mc.gui.setOverlayMessage(Component.literal("You do not write in the " + failed + " chat, the server did not switch").withColor(0xFF5555), false);
        if (selected == Tab.ALL) unread.clear();
        applyFilter(mc);
        if (on && mc.screen instanceof ChatScreen screen) addButtons(mc, screen);
    }

    private static String command(Minecraft mc, String channel) {
        if (channel.equals("global")) return "allchat";
        // shortcut: nobody has confirmed /instancechat, only /ic, drop the other one once it is known
        if (channel.equals("instance") && mc.player.connection.getCommands().getRoot().getChild("instancechat") == null) return "ic";
        return channel + "chat";
    }

    /** Whether it just came as the server's answer to a command of Eclipse, which the tab or the party tile shows already. Not kept, so nothing can bring it back. */
    private static boolean isAnswer(ChatComponent chat, GuiMessage message, String text) {
        if (Widget.PARTY_LIST.isAnswer(text, System.nanoTime() / 1_000_000) && !isKnown(chat, message)) {
            Widget.PARTY_LIST.chat(text, Minecraft.getInstance().getUser().getName());
            return true;
        }
        if (!isKnown(chat, message) && Widget.FRIENDS.isAnswer(text, System.nanoTime() / 1_000_000)) return true;
        String line = Text.plain(text);
        if (!Widget.CHANNEL.waiting() || ChatChannel.named(line).isEmpty() || isKnown(chat, message)) return false;
        Widget.CHANNEL.chat(line);
        return true;
    }

    private static boolean isKnown(ChatComponent chat, GuiMessage message) {
        for (GuiMessage known : history(chat)) if (known == message) return true;
        return false;
    }

    private void applyFilter(Minecraft mc) {
        ChatComponent chat = mc.gui.getChat();
        // The account's own chat restrictions always stay in force.
        Predicate<GuiMessage> nowAllowed = mc.player.chatAbilities().visibleMessagesFilter();
        int chosen = ServerChatter.chosen();
        double near = ServerChatter.close();
        int lines = SlayerLine.chosen();
        Set<String> stars = OrionTexts.chosen();
        if (chosen != chatter || near != close || lines != slayer || !stars.equals(orion) || selected != applied || !search.equals(searched) || spam.phrases() != hidden || Widget.HIDDEN_DROPS.phrases() != hiddenDrops || nowAllowed != allowed) {
            Tab tab = selected;
            applied = tab;
            String words = search;
            searched = words;
            hidden = spam.phrases();
            List<String> drops = Widget.HIDDEN_DROPS.phrases();
            hiddenDrops = drops;
            chatter = chosen;
            close = near;
            slayer = lines;
            orion = stars;
            allowed = nowAllowed;
            // shortcut: hidden messages still count towards the 100 Minecraft keeps, drop them if that cuts off useful chat
            filter = allowed.and(message -> {
                String text = message.content().getString();
                return !isAnswer(chat, message, text) && (tab.shows(text) && !spam.in(text) && !DropLog.hides(drops, text) && !ServerChatter.hides(chosen, near, text) && !SlayerLine.hides(lines, text) && !OrionTexts.hides(stars, text) && Text.hasWords(Text.uncoloured(text), words) || hide(chat, message, text));
            });
        }
        try {
            // Minecraft puts its own filter back now and then.
            if (CURRENT_FILTER.get(chat) != filter) chat.setVisibleMessageFilter(filter);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Minecraft forgets a message its filter rejects on arrival, so keep it for the other tabs and the log. */
    private boolean hide(ChatComponent chat, GuiMessage message, String text) {
        try {
            if (isKnown(chat, message)) return false;
            if (!spam.in(text)) for (Tab tab : Tab.values()) if (tab != Tab.ALL && tab != selected && tab.shows(text)) unread.add(tab);
            LOG.invoke(chat, message);
            REMEMBER.invoke(chat, message);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return false;
    }

    /** Whether the tab, the search and the hidden phrases let it through. */
    @SuppressWarnings("unchecked")
    static boolean shows(ChatComponent chat, GuiMessage message) {
        try {
            return ((Predicate<GuiMessage>) CURRENT_FILTER.get(chat)).test(message);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Newest first. */
    @SuppressWarnings("unchecked")
    static List<GuiMessage> history(ChatComponent chat) {
        try {
            return (List<GuiMessage>) HISTORY.get(chat);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private void addButtons(Minecraft mc, ChatScreen screen) {
        var widgets = Screens.getWidgets(screen);
        for (AbstractWidget widget : widgets) if (widget instanceof TabButton) return;
        startReply(screen);
        int x = 2;
        for (Tab tab : Tab.values()) {
            TabButton button = new TabButton(mc, tab, x, screen.height - 28);
            widgets.add(button);
            x += button.getWidth() + 2;
        }
        EditBox box = new EditBox(mc.font, x, screen.height - 28, 90, 12, Component.literal("Search chat"));
        box.setHint(Component.literal("Search"));
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            mc.gui.getChat().resetChatScroll();
        });
        widgets.add(box);
        // Enter would otherwise send what is still in the chat box.
        ScreenKeyboardEvents.allowKeyPress(screen).register((current, key) -> LiveMod.ask("Chat tabs", true, () -> screen.getFocused() != box || !key.isConfirmation()));
    }

    /** Writes the reply command into an empty chat box in the private tab, and takes it out of it in another one. */
    private void startReply(ChatScreen screen) {
        if (!(screen.getFocused() instanceof EditBox box)) return;
        if (selected == Tab.PRIVATE && box.getValue().isEmpty()) box.setValue(REPLY);
        else if (selected != Tab.PRIVATE && box.getValue().equals(REPLY)) box.setValue("");
    }

    private final class TabButton extends AbstractWidget {
        private final Minecraft mc;
        private final Tab tab;

        TabButton(Minecraft mc, Tab tab, int x, int y) {
            super(x, y, mc.font.width(tab.label) + 8, 12, Component.literal(tab.label + " chat"));
            this.mc = mc;
            this.tab = tab;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            boolean active = tab == selected;
            g.fill(getX(), getY(), getRight(), getBottom(), isHoveredOrFocused() ? 0xD0303040 : 0xB0101018);
            if (active) g.fill(getX(), getBottom() - 1, getRight(), getBottom(), 0xFFFFC46B);
            g.text(mc.font, tab.label, getX() + 4, getY() + 2, active ? 0xFFFFFFFF : 0xFF9A9AAE);
            if (unread.contains(tab)) g.fill(getRight() - 4, getY() + 1, getRight() - 1, getY() + 4, 0xFFFF5555);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubled) {
            selected = tab;
            unread.remove(tab);
            if (!tab.channel.isEmpty()) Widget.CHANNEL.want(tab.channel);
            if (mc.screen instanceof ChatScreen screen) startReply(screen);
            mc.gui.getChat().resetChatScroll();
        }

        /** Keeps the cursor in the chat box, so typing carries on after a click. */
        @Override
        public boolean shouldTakeFocusAfterInteraction() {
            return false;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
