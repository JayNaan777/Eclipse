package dev.eclipse.live;

import com.mojang.brigadier.tree.CommandNode;
import java.nio.file.Path;
import java.util.Locale;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Tells which mod adds a command, and the file it is in. */
final class CommandOwner {
    private CommandOwner() {}

    static void tell(Minecraft mc, String text) {
        String name = text.strip().replaceFirst("^/", "").toLowerCase(Locale.ROOT);
        var added = ClientCommands.getActiveDispatcher();
        ModContainer mod = added == null ? null : owner(added.getRoot().getChild(name));
        // shortcut: a mod that catches what you type without adding a command is only found by its own name
        if (mod == null) mod = FabricLoader.getInstance().getModContainer(name).orElse(null);
        if (mod == null) {
            boolean server = mc.getConnection() != null && mc.getConnection().getCommands().getRoot().getChild(name) != null;
            PriceCheck.say(mc, server ? "The server adds /" + name + ", no mod does" : "No mod and not the server adds /" + name);
            return;
        }
        while (mod.getContainingMod().isPresent()) mod = mod.getContainingMod().get();
        MutableComponent said = Component.literal("/" + name + " comes from the mod " + mod.getMetadata().getName() + " " + mod.getMetadata().getVersion().getFriendlyString());
        if (mod.getOrigin().getKind() == ModOrigin.Kind.PATH) {
            Path file = mod.getOrigin().getPaths().getFirst().toAbsolutePath();
            said.append(", the file " + file + " ").append(Component.literal("[Open its folder]").withStyle(style -> style.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent.OpenFile(file.getParent()))));
        }
        mc.gui.getChat().addClientSystemMessage(said.withStyle(ChatFormatting.GOLD));
    }

    /** The mod with the code that the command, or the first one below it, runs. */
    private static ModContainer owner(CommandNode<?> node) {
        if (node == null) return null;
        if (node.getCommand() != null) {
            String code = node.getCommand().getClass().getName().replaceFirst("\\$\\$Lambda.*", "").replace('.', '/') + ".class";
            for (ModContainer mod : FabricLoader.getInstance().getAllMods()) if (mod.findPath(code).isPresent()) return mod;
        }
        for (CommandNode<?> child : node.getChildren()) {
            ModContainer found = owner(child);
            if (found != null) return found;
        }
        return null;
    }
}
