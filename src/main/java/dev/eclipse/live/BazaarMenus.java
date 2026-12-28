package dev.eclipse.live;

import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Clicks through the bazaar to cancel one order, and to the page where you put in a new one. That one stays yours to put in. */
final class BazaarMenus {
    private enum Step { ORDERS, CANCEL, WAIT, CANCELLED, ITEM }

    // shortcut: the usual SkyBlock names of the buttons, adjust if DragSim has others
    private static final String MANAGE = "(?:manage|view|my|your)(?: bazaar)? orders";
    private static final String CANCEL = "cancel (?:buy |sell )?(?:order|offer)";
    private static final long PATIENCE = 6000;
    /** So a menu has its items before the next click. */
    private static final long PAUSE = 400;
    /** The first click on an order can also just hand over what was filled. */
    private static final long AGAIN = 1500;

    private Bazaar.Order order;
    private Step step;
    private boolean renew;
    private boolean opened;
    private long ready;
    private long until;
    private long again;

    boolean isFree() {
        return order == null;
    }

    void start(Minecraft mc, Bazaar.Order order, boolean cancel, boolean renew, long now) {
        this.order = order;
        this.renew = renew;
        send(mc, cancel ? Step.ORDERS : Step.ITEM, now);
    }

    private void send(Minecraft mc, Step next, long now) {
        opened = false;
        mc.player.connection.sendCommand(next == Step.ITEM ? MarketKey.command(order.item(), "Bazaar") : "bazaar");
        go(next, now);
    }

    private void go(Step next, long now) {
        step = next;
        ready = now + PAUSE;
        until = now + PATIENCE;
    }

    /** The server says an order was cancelled. */
    void cancelled() {
        if (order != null && step == Step.WAIT) step = Step.CANCELLED;
    }

    void tick(Minecraft mc, long now) {
        if (order == null) return;
        if (step == Step.CANCELLED) {
            if (renew) {
                send(mc, Step.ITEM, now);
            } else {
                mc.player.closeContainer();
                order = null;
            }
            return;
        }
        if (now > until) {
            PriceCheck.say(mc, step == Step.ITEM ? "Could not open a new order for " + order.item() + "." : "Could not cancel your order for " + order.item() + ", please look yourself.");
            order = null;
            return;
        }
        if (now < ready) return;
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) {
            // You closed the menu, so you want to do something else.
            if (opened && step != Step.WAIT) order = null;
            return;
        }
        opened = true;
        boolean orders = Bazaar.isOrders(screen.getTitle().getString());
        switch (step) {
            case ORDERS -> {
                if (orders && click(mc, screen, stack -> order.equals(Bazaar.order(stack)))) {
                    go(Step.CANCEL, now);
                    again = now + AGAIN;
                } else if (!orders && click(mc, screen, named(MANAGE))) {
                    go(Step.ORDERS, now);
                }
            }
            case CANCEL -> {
                if (!orders && click(mc, screen, named(CANCEL))) go(Step.WAIT, now);
                else if (orders && now > again && click(mc, screen, stack -> order.equals(Bazaar.order(stack)))) again = now + AGAIN;
            }
            case ITEM -> {
                if (click(mc, screen, named("(?:create |place |new )?" + (order.buy() ? "buy order" : "sell offer")))) order = null;
                // A search shows the item among others first.
                else if (click(mc, screen, stack -> Prices.name(stack).equalsIgnoreCase(order.item()))) go(Step.ITEM, now);
            }
            // Back among your orders, where it is gone.
            case WAIT -> {
                if (orders && has(screen, stack -> true) && !has(screen, stack -> order.equals(Bazaar.order(stack)))) cancelled();
            }
            case CANCELLED -> {}
        }
    }

    private static Predicate<ItemStack> named(String pattern) {
        return stack -> Text.clean(stack.getHoverName().getString()).matches(pattern);
    }

    private static boolean has(AbstractContainerScreen<?> screen, Predicate<ItemStack> wanted) {
        return screen.getMenu().slots.stream().anyMatch(slot -> !(slot.container instanceof Inventory) && slot.hasItem() && wanted.test(slot.getItem()));
    }

    private static boolean click(Minecraft mc, AbstractContainerScreen<?> screen, Predicate<ItemStack> wanted) {
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container instanceof Inventory || !slot.hasItem() || !wanted.test(slot.getItem())) continue;
            mc.gameMode.handleContainerInput(screen.getMenu().containerId, slot.index, 0, ContainerInput.PICKUP, mc.player);
            return true;
        }
        return false;
    }
}
