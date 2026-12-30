package dev.eclipse.live;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The arcade without the menu of /afk, for a click on the tile of a game. */
final class ArcadeScreen extends Screen {
    private final Arcade arcade;

    ArcadeScreen(Arcade arcade) {
        super(Component.literal("Arcade"));
        this.arcade = arcade;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        LiveMod.guard("AFK games", () -> arcade.draw(g, this, mouseX, mouseY));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        arcade.click(event.x(), event.y());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) return super.keyPressed(event);
        arcade.key(event);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
