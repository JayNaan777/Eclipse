package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class RecentTest {
    @Test
    void newestFirstOnceAndWithoutTheHidden() {
        Recent recent = new Recent();
        for (String name : List.of("block.anvil.land", "entity.cat.ambient", "entity.cat.ambient", "ui.button.click", "block.anvil.land", "entity.bat.death")) recent.add(Identifier.parse(name));
        assertEquals(List.of("entity.bat.death", "block.anvil.land", "ui.button.click", "entity.cat.ambient"), recent.list(new PhraseList("", List.of()), "", null).phrases());
        TextList list = recent.list(new PhraseList("", List.of("anvil")), "", null);
        recent.add(Identifier.parse("entity.pig.death"));
        assertEquals(List.of("entity.bat.death", "ui.button.click", "entity.cat.ambient"), list.phrases());
        for (int i = 0; i < 100; i++) recent.add(Identifier.parse("sound" + i));
        assertEquals(Recent.MOST, recent.list(new PhraseList("", List.of()), "", null).phrases().size());
    }
}
