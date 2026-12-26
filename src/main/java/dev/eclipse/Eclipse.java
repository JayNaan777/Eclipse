package dev.eclipse;

import dev.eclipse.live.LiveMod;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The fixed host: hooks into the game once and forwards to whichever Live is current. */
public final class Eclipse implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("Eclipse");
    public static final Config CONFIG = new Config(FabricLoader.getInstance().getConfigDir().resolve("eclipse.properties"));

    private static final Live BUILT_IN = new LiveMod();
    // Chunks are built on other threads and ask how a block looks.
    private static volatile Live live = BUILT_IN;

    @Override
    public void onInitializeClient() {
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(new KeyMapping("Eclipse menu", GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            run(Live::tick);
            while (menu.consumeClick()) run(Live::openMenu);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eclipse", "hud"), (g, delta) -> run(l -> l.render(g)));
        LevelRenderEvents.END_EXTRACTION.register(context -> run(Live::renderWorld));
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> run(l -> l.tooltip(stack, lines)));
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> ask(true, l -> l.allowChat(message)));
        DevMode.start();
    }

    /** Render thread only. */
    static void swap(Live next) {
        live = next;
    }

    /** A live update that crashes must not take the game down: drop back to the installed version. */
    public static <T> T ask(T fallback, Function<Live, T> question) {
        Live asked = live;
        try {
            return question.apply(asked);
        } catch (RuntimeException | LinkageError e) {
            if (asked == BUILT_IN) throw e;
            live = BUILT_IN;
            LOG.error("Live update crashed, back to the installed version", e);
            toast("Live update crashed. Using the installed version.");
            return fallback;
        }
    }

    public static void run(Consumer<Live> action) {
        ask(null, asked -> {
            action.accept(asked);
            return null;
        });
    }

    static void toast(String text) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> SystemToast.add(mc.getToastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, Component.literal("Eclipse"), Component.literal(text)));
    }
}
