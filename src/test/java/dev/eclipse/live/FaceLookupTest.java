package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.authlib.GameProfile;
import java.util.ConcurrentModificationException;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.players.ProfileResolver;
import org.junit.jupiter.api.Test;

class FaceLookupTest {
    private static ProfileResolver resolver(GameProfile answer) {
        return new ProfileResolver() {
            @Override
            public Optional<GameProfile> fetchByName(String name) {
                if (answer == null) throw new ConcurrentModificationException();
                return Optional.of(answer);
            }

            @Override
            public Optional<GameProfile> fetchById(UUID id) {
                return fetchByName("");
            }
        };
    }

    /** As in the crash report: someone joined while the game went through the list of players. */
    @Test
    void neverFails() {
        GameProfile alex = new GameProfile(new UUID(1, 2), "Alex");
        assertEquals(Optional.of(alex), new FaceLookup(resolver(null), resolver(alex)).fetchByName("Alex"));
        assertEquals(Optional.empty(), new FaceLookup(resolver(null), resolver(null)).fetchById(alex.id()));
    }
}
