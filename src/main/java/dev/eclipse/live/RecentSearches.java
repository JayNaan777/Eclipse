package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.SignItem;

/** On the search sign of the auction house, buttons for what you searched last. */
final class RecentSearches {
    private static final int MOST = 8;
    /** From the menu to the sign. */
    private static final long SOON = 2000;

    /** The newest last. */
    private final PhraseList searches = new PhraseList("auction_searches");
    private Event<?> attached;
    private boolean expected;
    private long seen;
    /** The lines of the open sign, which the game changes as you type. */
    private String[] typed;

    void tick(Minecraft mc, long now) {
        if (expected && mc.screen instanceof AbstractSignEditScreen sign && Eclipse.CONFIG.on("recent_searches", true)) {
            typed = (String[]) ServerText.read(AbstractSignEditScreen.class, "messages", sign);
            // Every new screen, and every resize, comes with a fresh event.
            var event = ScreenKeyboardEvents.allowKeyPress(sign);
            if (event != attached) addButtons(mc, sign);
            attached = event;
            return;
        }
        if (typed != null) remember(searches, typed[0]);
        typed = null;
        if (mc.screen instanceof AbstractContainerScreen<?> screen) {
            expected = Text.clean(screen.getTitle().getString()).contains("auction") && screen.getMenu().slots.stream()
                .anyMatch(slot -> slot.getItem().getItem() instanceof SignItem && Prices.name(slot.getItem()).contains("search"));
            seen = now;
        } else if (now - seen > SOON) {
            expected = false;
        }
    }

    private void addButtons(Minecraft mc, AbstractSignEditScreen sign) {
        int y = 30;
        for (String search : searches.phrases().reversed()) {
            String shown = mc.font.plainSubstrByWidth(search, 90);
            Screens.getWidgets(sign).add(Button.builder(Component.literal(shown), pressed -> {
                SignKeys.type(sign, search);
                sign.onClose();
            }).bounds(8, y, 100, 16).build());
            y += 18;
        }
    }

    static void remember(PhraseList searches, String text) {
        // The sign for a bid asks for a number.
        if (Text.clean(text).isBlank() || Text.amount(text) >= 0) return;
        searches.phrases().stream().filter(old -> old.equalsIgnoreCase(text.strip())).toList().forEach(searches::remove);
        searches.add(text);
        List<String> all = searches.phrases();
        if (all.size() > MOST) searches.remove(all.getFirst());
    }
}
