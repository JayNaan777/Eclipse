package dev.eclipse.live;

import com.mojang.authlib.GameProfile;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayerResolver;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.server.players.ProfileResolver;

/** Looks up a player for their face. The game reads the list of players from another thread for that, which fails when someone joins or leaves in that moment, and then it crashes as soon as it draws the face. */
record FaceLookup(ProfileResolver game, ProfileResolver mojang) implements ProfileResolver {
    /** In place of the game's own, so that heads the server sends are safe too. */
    static void tick(Minecraft mc) {
        if (ServerText.read(PlayerSkinRenderCache.class, "profileResolver", mc.playerSkinRenderCache()) instanceof FaceLookup) return;
        ProfileResolver mojang = mc.services().profileResolver();
        ServerText.write(PlayerSkinRenderCache.class, "profileResolver", mc.playerSkinRenderCache(), new FaceLookup(new LocalPlayerResolver(mc, mojang), mojang));
    }

    @Override
    public Optional<GameProfile> fetchByName(String name) {
        return ask(resolver -> resolver.fetchByName(name));
    }

    @Override
    public Optional<GameProfile> fetchById(UUID id) {
        return ask(resolver -> resolver.fetchById(id));
    }

    private Optional<GameProfile> ask(Function<ProfileResolver, Optional<GameProfile>> question) {
        for (ProfileResolver resolver : new ProfileResolver[] {game, mojang}) {
            try {
                return question.apply(resolver);
            } catch (RuntimeException e) {
                // The next one does not need the list of players.
            }
        }
        return Optional.empty();
    }
}
