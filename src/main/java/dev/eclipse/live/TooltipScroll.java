package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;

/** The mouse wheel moves an item description that is too long for the screen, and with Shift any description to the side. */
final class TooltipScroll {
    /** A description that waits to be drawn: what it is of, and where it would be. */
    private record Box(Object of, int x, int y, int width, int height) {}

    private static final int EDGE = 5;
    private static final int STEP = 20;

    private Event<?> attached;
    private Box box;
    private int sideways;
    private int down;

    void tick(Minecraft mc) {
        Screen screen = mc.screen;
        if (screen == null) return;
        // Every new screen, and every resize, comes with a fresh event.
        var event = ScreenMouseEvents.allowMouseScroll(screen);
        if (event == attached) return;
        attached = event;
        box = null;
        event.register((current, x, y, side, up) -> LiveMod.ask("Tooltip scroll", true, () -> !scroll(screen, side, up, mc.hasShiftDown())));
        // The last moment before the game draws the description is the overlay of half-typed letters. One that is really there replaces this.
        ScreenEvents.beforeExtract(screen).register((current, g, mouseX, mouseY, delta) -> g.setPreeditOverlay((same, sameX, sameY, sameDelta) -> LiveMod.guard("Tooltip scroll", () -> place(mc, g, screen))));
    }

    /** Whether the wheel was for the description. */
    private boolean scroll(Screen screen, double side, double up, boolean shift) {
        if (box == null || !Eclipse.CONFIG.on("tooltip_scroll", true)) return false;
        // Some systems turn the wheel sideways themselves while you hold Shift.
        int step = (int) Math.signum(up != 0 ? up : side) * STEP;
        if (shift || up == 0) sideways = moved(box.x, sideways + step, box.width, screen.width) - box.x;
        else if (box.height > screen.height - 2 * EDGE) down = moved(box.y, down + step, box.height, screen.height) - box.y;
        else return false;
        return true;
    }

    /** Where it starts after moving it by that much. One that fits stays on the screen, and a longer one always fills it. */
    static int moved(int start, int by, int size, int screen) {
        int far = screen - EDGE - size;
        return Math.clamp(start + by, Math.min(EDGE, far), Math.max(EDGE, far));
    }

    private void place(Minecraft mc, GuiGraphicsExtractor g, Screen screen) {
        Runnable draws = (Runnable) ServerText.read(GuiGraphicsExtractor.class, "deferredTooltip", g);
        Box now = draws == null || !Eclipse.CONFIG.on("tooltip_scroll", true) ? null : box(mc, draws, screen);
        boolean fresh = now == null || box == null || !now.of.equals(box.of);
        box = now;
        if (now == null) return;
        if (fresh) {
            sideways = 0;
            // The game would put the end of a long one on the screen.
            down = now.height > screen.height - 2 * EDGE ? EDGE - now.y : 0;
        }
        int x = sideways == 0 ? 0 : moved(now.x, sideways, now.width, screen.width) - now.x;
        int y = down == 0 ? 0 : moved(now.y, down, now.height, screen.height) - now.y;
        if (x == 0 && y == 0) return;
        ServerText.write(GuiGraphicsExtractor.class, "deferredTooltip", g, (Runnable) () -> {
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            draws.run();
            g.pose().popMatrix();
        });
    }

    /** The game keeps what it will draw inside a function, so this looks at what that function holds. Null when it is not the game's own. */
    private static Box box(Minecraft mc, Runnable draws, Screen screen) {
        List<?> parts = null;
        ClientTooltipPositioner positioner = null;
        Font font = mc.font;
        List<Integer> mouse = new ArrayList<>();
        try {
            for (Field field : draws.getClass().getDeclaredFields()) {
                field.setAccessible(true);
                switch (field.get(draws)) {
                    case List<?> list -> parts = list;
                    case ClientTooltipPositioner found -> positioner = found;
                    case Font found -> font = found;
                    case Integer number -> mouse.add(number);
                    case null, default -> {}
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
        if (parts == null || parts.isEmpty() || positioner == null || mouse.size() < 2) return null;
        int width = 0;
        int height = parts.size() == 1 ? -2 : 0;
        for (Object part : parts) {
            if (!(part instanceof ClientTooltipComponent line)) return null;
            width = Math.max(width, line.getWidth(font));
            height += line.getHeight(font);
        }
        var at = positioner.positionTooltip(screen.width, screen.height, mouse.get(0), mouse.get(1), width, height);
        // Its text may change while you read it, such as a timer.
        Object of = screen instanceof AbstractContainerScreen<?> && ServerText.read(AbstractContainerScreen.class, "hoveredSlot", screen) instanceof Object slot ? slot : width;
        return new Box(of, at.x(), at.y(), width, height);
    }
}
