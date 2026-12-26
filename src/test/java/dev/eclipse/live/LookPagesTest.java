package dev.eclipse.live;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;

class LookPagesTest {
    private static final String PICTURE = "78bd1889bf8a635ec71fc05b1ed548763778e3d371926d39a62c29d350c48b49";
    private static final String VALUE = Base64.getEncoder().encodeToString(("{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + PICTURE + "\"}}}").getBytes(StandardCharsets.UTF_8));

    @Test
    void everyDyeCanBeReadAndSaved() {
        assertEquals(79, Dyes.ALL.size());
        Dyes.ALL.forEach((name, dye) -> {
            assertFalse(name.contains(">"), name);
            assertArrayEquals(dye.colours(), Dyes.read(dye.text()).colours(), name);
        });
        assertEquals(0xFF7FFFD4, Dyes.ALL.get("Aquamarine").colour(12345));
    }

    @Test
    void aDyeGoesRoundWithoutAJump() {
        Dyes.Dye dye = Dyes.read("#000000 #FF0000/10");
        assertEquals(0xFF000000, dye.colour(0));
        assertEquals(0xFFFF0000, dye.colour(10));
        assertEquals(dye.colour(5), dye.colour(15));
        assertEquals(dye.colour(3), dye.colour(23));
        assertEquals(dye.colour(17), dye.colour(-3));
        for (String wrong : List.of("", "red", "#FF", "#FF0000/0", "#FF0000/x", "Nothing")) assertNull(Dyes.read(wrong), wrong);
    }

    @Test
    void aHeadIsFoundInWhateverYouPaste() {
        for (String pasted : List.of(VALUE, " " + PICTURE + "\n", "http://textures.minecraft.net/texture/" + PICTURE,
            "/give @p minecraft:player_head[profile={properties:[{name:\"textures\",value:\"" + VALUE + "\"}]}] 1")) assertEquals(PICTURE, Skins.picture(pasted), pasted);
        for (String wrong : List.of("", "Notch", "https://minecraft-heads.com/custom-heads/head/46213-worm", "A".repeat(80))) assertNull(Skins.picture(wrong), wrong);
        assertEquals(PICTURE, Skins.picture(Skins.value(PICTURE)));
    }

    @Test
    void helmetSkinsComeFirst() {
        List<Skins.Skin> known = Skins.list("", "");
        assertEquals(145, known.size());
        String skin = "\"skin\":{\"value\":\"" + VALUE + "\"}";
        String moving = "{\"skins\":{\"SUPERIOR_SHIMMER\":{\"ticks\":2,\"textures\":[\"a-b:" + VALUE.replace("=", "") + "\",\"a-c:" + VALUE + "\"]},\"GEMSTONE_DIVAN_RUBY\":{\"textures\":[\"a:" + VALUE + "\"]},\"PET_SKIN_X\":{\"ticks\":1,\"textures\":[\"a:" + VALUE + "\"]}}}";
        List<Skins.Skin> skins = Skins.list(moving, "{\"items\":[{\"id\":\"A\",\"name\":\"A Talisman\"," + skin + "},{\"id\":\"B\",\"name\":\"Stone\"},{\"id\":\"YOUNG_BABY\",\"name\":\"Baby Skin\"," + skin
            + "},{\"id\":\"H\",\"name\":\"\u00a76Old Helmet\",\"category\":\"HELMET\"," + skin + "}]}");
        assertEquals(List.of("Gemstone Divan Helmet Skin (Ruby)", "Old Helmet", "A Talisman", "X Pet Skin"), skins.stream().skip(145).map(Skins.Skin::name).toList());
        Skins.Skin shimmer = skins.stream().filter(one -> one.name().equals("Shimmer Skin (Superior)")).findFirst().orElseThrow();
        assertEquals(PICTURE + " " + PICTURE + "/2", shimmer.text());
        assertEquals(shimmer.pictures(), Skins.read(shimmer.text()).pictures());
        assertEquals(List.of(PICTURE), Skins.read(PICTURE).pictures());
        for (String wrong : List.of("", "Notch", PICTURE + "/0", PICTURE + " x")) assertNull(Skins.read(wrong), wrong);
    }
}
