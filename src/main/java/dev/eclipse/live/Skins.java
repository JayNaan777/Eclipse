package dev.eclipse.live;

import com.google.common.collect.ImmutableMultimap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import dev.eclipse.Eclipse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/** Heads to wear in place of your helmet. A picture is a name on Minecraft's own server. */
final class Skins {
    /** An animated one shows each of its pictures for this many ticks. */
    record Skin(String name, List<String> pictures, int ticks) {
        /** As read() takes it. */
        String text() {
            return String.join(" ", pictures) + (pictures.size() > 1 ? "/" + ticks : "");
        }
    }

    // Both lists are looked up when you open the page. What you have chosen is saved with its pictures and needs neither.
    private static final String MOVING = "https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/constants/animatedskulls.json";
    private static final String ITEMS = "https://api.hypixel.net/v2/resources/skyblock/items";
    private static final Pattern PICTURE = Pattern.compile("textures\\.minecraft\\.net/texture/([0-9a-f]{32,64})");
    private static final Pattern VALUE = Pattern.compile("[A-Za-z0-9+/]{60,}={0,2}");
    private static final Pattern SAVED = Pattern.compile("([0-9a-f]{32,64}(?: [0-9a-f]{32,64})*)(?:/([1-9]\\d{0,3}))?");
    // Every skin made for a helmet, from NotEnoughUpdates-REPO.
    private static final String[] HELMETS = {
        "YOG_ABLAZE: Ablaze Skin: ac23b0bfa4e0393d6a598b3990c916507bbbf477d7ee20dca0c9b7625165b4f2",
        "SHADOW_ASSASSIN_ADMIRAL: Admiral Skin: d7fcfa5b0af855f314606a5cd2b597475286a152d1ee08d9949a6386cbc46a8e",
        "FINAL_DESTINATION_ATLAS: Atlas Skin: e35db36870e09a1d85ef1d107798ef7c6b692b054cde2175e3e25a8509ecaa5f",
        "WITHER_AWAKENED: Awakened Wither Helmet Skin: 20724a1373c479e676527b679a37bac6466a04633724c5c5def9b15cdc018218",
        "WATER_HYDRA_BABY: Baby Hydra Skin: 55b656be66be552c36e47fefd209738321dfbe210d033811e1e44ac29937c814",
        "GOBLIN_HELMET_BABY: Baby Skin (Goblin): 7bc069645a0fa512d9cd724048fb418e03e042397870116c3e44a3a76d9f759",
        "HOLY_BABY: Baby Skin (Holy): 1266946f84b27796a1c7b1b6068efb77481b8ad8ba4fc1eef35cc975e06afb42",
        "OLD_BABY: Baby Skin (Old): 2eaf836b7183554269647827289c67a3855e8d0b345719328188defdbd05a64b",
        "PROTECTOR_BABY: Baby Skin (Protector): 979c9144496d21f3334b32437deeb63379766399d0a92bc06712ba592bc237e6",
        "STRONG_BABY: Baby Skin (Strong): aec10b0dceb5bb34af2cb953733f01f20bb3aafd5f21fe0eadf1cc4ce7f4dab4",
        "SUPERIOR_BABY: Baby Skin (Superior): 52a770459fa6d65e22aa95679d93a2870aafea70f9f1c6a0f78eb641e92890",
        "UNSTABLE_BABY: Baby Skin (Unstable): 42a023636a7f0300a74cc50d3e4dbb81a7bc1485f0daf6e9a7c0f4d8a2e3a18f",
        "WISE_BABY: Baby Skin (Wise): 94c6834c8bf0b81f92cf0da4bd99ad764154d5368a38e03c85adda10e518890a",
        "YOUNG_BABY: Baby Skin (Young): 43503dcaae6a6cde027316a3ce6e203b64327b7de72441865cfd3cdb45d5ef44",
        "BIOHAZARD_SPACE_BLACK_ICE: Black Ice Space Skin: 4779324d60c125c4714929d706b1f2dd57ebefa7d6a0a0e6da07f50c88e8610",
        "TARANTULA_BLACK_WIDOW: Black Widow Skin: b2b6732eaa9788458468f5976943986464974af35feafb4fcad05a7a308c2a67",
        "BLAZING_CRIMSON: Blazing Crimson Helmet Skin: a029882e71a945db3d9f07cf1261f73f8b73788dc6694536909a9ebcb25aab1e",
        "FERMENTO_BLOOM: Bloom Skin: 6c09ab35d232fe57e0c6218241a7b2fc31e02171d9253402bbcbf4e2a1f36a40",
        "REAPER_BLUE_ONI_MASK: Blue Oni Reaper Mask Skin: 899e239f27f35761b5726dc77b6b5a3db377d25f7e4ef846daaec76e35cba373",
        "CADUCEUS_MENDING_CROWN: Caduceus Mender Skin: d2ee5c06d71793c0605ed71017296c3059101942f45336677ef3ecd4aefec078",
        "CANDY_CANE_SUPERIOR_DRAGON: Candy Cane Superior Dragon Skin: 25c2817606071f3905aa148df372005d70a2b78b6957258f4263244e1edcfd4f",
        "CANDY_CORN_SUPERIOR_DRAGON: Candy Corn Superior Dragon Skin: 4676db864ffb28881134be160827675fd8aba19a81c98df13dfd4741094ac3fc",
        "GOLDOR_CELESTIAL: Celestial Goldor's Helmet Skin: 8e406f4b1311ecc998b4d7775579d8cc51846fa66f2e4b7637f5593dd8bcdc1e",
        "MAXOR_CELESTIAL: Celestial Maxor's Helmet Skin: 238bff3640cc3ac4db012c50179d2cabba518e5e4522eb3cdc37fe2daf94e49f",
        "NECRON_CELESTIAL: Celestial Necron's Helmet Skin: ee8cb45614e83c1bdfc23f45364f6533a446a13b812d83038669ebc10305e3b5",
        "STORM_CELESTIAL: Celestial Storm's Helmet Skin: 1447cad8e79e1ecab885ff89c07ee6d9fe8a2ba8d2ce649403c950810d837556",
        "WITHER_GOGGLES_CELESTIAL: Celestial Wither Goggles Skin: dc1e2d4bd39ea253dda6a36f6bc352f69ef169facc2b767798c1816aaf70f498",
        "CHAOS_TERROR: Chaos Terror Helmet Skin: 19b74ff302f1aa327435c9f6708a36dbc375bb23b7539d068ae1c409fc3e27f",
        "CLOVER_CROWN: Clover Crown Skin: e4e9241881456af530bebe7ffeb9ca9e621ffa632a909c3fc4cee7ef1c8d3ebd",
        "CORRUPT_WITHER_GOGGLES: Corrupt Wither Goggles Helmet Skin: f9c0e9be800a69107ba0e56d1264df0eb92dff0d21814f6767b26a378086b503",
        "SHADOW_ASSASSIN_CRIMSON: Crimson Skin: 49c7622826a78f9131cb18656b9bdc33f3b0ca59fb73c88e4ea374dd0e0372d3",
        "DIVAN_CURSED_SKULL: Cursed Skull Skin: 1b703b8f8aab1e78def745921a5d3d1b93835f6bb22128ef80b533896e8834d7",
        "GLACITE_GUARDIAN_CYAN: Cyan Guardian Glacite Helmet Skin: b95b38b9b6260b123b637e08839f6cf29c8fdc3b3eb4dcbb30982de307e851db",
        "WITHER_GOGGLES_CYBERPUNK: Cyberpunk Wither Goggles Skin: 84046578650f0b44e6dc570555d61163be03201b717bd9f758244f83d941ffd2",
        "GLACITE_GUARDIAN_DARK: Dark Guardian Glacite Helmet Skin: 4ac537c163d848420842adbdc9033dcd9b02b36e697ccb5393d9592901904df7",
        "ANGLER_DEEP_SEA: Deep Sea Skin: afb849463dcb35acf1d88287606a13a17efe6697ee4c88fda072591beda60d2a",
        "GOBLIN_HELMET_DIAMOND: Diamond Skin: bd48d7e23b19bd13311aa951c3b7209d5d5bfef9b8605c4ae3851976b233479e",
        "WATER_HYDRA_DRAGON: Dragon Hydra Skin: e4cbba3345850a6981afd89a0748a48845b861ae5bce42b109e9baef78c1133b",
        "DUMPSTER_DIVER: Dumpster Diver Helmet Skin: c390f2a38400a44bf6c131938e32c17de5d2ddeef6bbec1a17dc1e156867f33a",
        "WITHER_GOGGLES_ECLIPSED_SPECTRE: Eclipsed Spectre Wither Goggles Skin: 8758a9cbfe192b0faa9ddb6c4a034dbe11b3273b0cddb83d8e50af02418f7fd0",
        "ELECTRIC_SORROW: Electric Sorrow Helmet Skin: d61b30fc241e06b3e2d9dde1e82cd9342e76b6736c11bbead923ad1e0791dcb3",
        "HELIX_ELVEN: Elven Helix Helmet Skin: de553dfadccf67275632ea203a472e2837995363e4aed3c3fd954e4739f55c17",
        "FINAL_DESTINATION_ENDER_KNIGHT: Ender Knight Skin: f6eaa1fd9d2d49d06a894798d3b145d3ae4dcca038b7da718c7b83a66ef264f0",
        "FIREWORKS_SHADOW_ASSASSIN: Fireworks Shadow Assassin Skin: fc0c1c5b9d0f65da2f7a5a3eda892480e2f9d283c69e0b656fba5518a14d38c2",
        "HELIANTHUS_FLORAL: Floral Helianthus Helmet Skin: f53448fc2bb6971664ea96a23199d0097be49df7fe3f5b7a4062ccc8d2a5e419",
        "SHARK_SCALE_HOODIE_FOX: Fox Hoodie Skin: a7dd90c5b68579d5b5f024d60317756005d4ee5809643d80f8e6b32bf088055b",
        "FROZEN_BLAZE_FROST_KNIGHT: Frost Knight Skin: 46c419999da5ff4167f7d90c929e01e3c822832e1bee01069325d3991ec61fb3",
        "DIVER_FROZEN: Frozen Diver Skin: a3098bf9df4a68f30af1cec4e721f1a0e1d2d7bbfdd5b1791570724550f7ae9e",
        "GARDEN_WARRIOR_FERMENTO: Garden Warrior Fermento Helmet Skin: 5b4a3754e82cbbaa1dae0d207e90fcbad67d02d72baae35003b6dfd075518ecb",
        "GEMSTONE_DIVAN: Gemstone Divan Helmet Skin: 3917458bb844a8b330710207f333519cb231997c6a772998fdf8eeda9b32aa7",
        "GOBLIN_HELMET_GENIE: Genie Skin: 60414fa9c0a42f3aad83b1dce7e5706c4a34413d8cbb1d49ccd2b4ba1089bef1",
        "GLACIAL_DIVAN: Glacial Divan Helmet Skin: 673dadedfd0675dc741c4da98518d861f3883c5e3cc2eb640257d06720e449d5",
        "GLACITE_GUARDIAN_GLACIAL: Glacial Guardian Glacite Helmet Skin: fc50044ad04f01405abdf2bac0d80d77c553f844c1caff6ab52780335a8f7919",
        "GOBLIN_HELMET_GOLDEN: Golden Skin: d16c0c551f586893e9397c8886bf090ad54857da0a0bbca1b194e9a229933c2d",
        "CROWN_OF_AVARICE_ROYAL: Grand Royal Skin: 21239b454d7720d615cc339c1b15595f04d3409f26e084691898a73e4114d57b",
        "GREAT_SHARK_MAGMA_LORD: Great Shark Magma Lord Skin: 5fe4b98c1ceeb067f2e84d24115e5216b5d725c616d66a22aaab377c2a7b2615",
        "FERMENTO_ULTIMATE: Harvester Helmet Skin: 6cc7a104895951c15ec2f5ed0091e45f3467e78249b3369c269a3c570d3d3af7",
        "BIOHAZARD_CONTROL: Hazard Control Skin: a3e847bf1bac7044cdb36d0e7301027063fc99d750166aa12fc3f151acaac295",
        "BAT_PERSON_HERO: Hero Skin: b2a579e72d4ae0d42b48ada87d4cb323c548e6954a32451a3872c1b2ee1cdaa",
        "HOLY_DRAGON_DRAKE: Holy Drake Skin: 105d89acc6bdd0a954a13cb210c4df9ad8f881763084d92e6777ddaa71f302d1",
        "SHADOW_ASSASSIN_HOT_HEAD: Hot Head Skin: e6358a776e7ef1fda7edc398e8bbec28ba592d950586040e37f2e59533bf636a",
        "PRIMORDIAL_HUNTER: Hunter Skin: c823860eeb68180b991648d021820e4cd81b742a77dda8d125c07e3ad2513665",
        "WATER_HYDRA_HEAD_ICE_HYDRA: Ice Hydra Skin: 73be7ad9ad6933b36bfb368e22e70b096f3455cbd807afb80f8c78d2c5a0b278",
        "FROZEN_BLAZE_ICEBERG: Iceberg Skin: 445b140208ea0b23655f01e9ae7ea0fc7d83a3c0a44c03be2a2a29d292d4ec20",
        "FROZEN_BLAZE_ICICLE: Icicle Skin: e13c25640705136cf776784910c63a0f160f5af6a38ccacfbb3071f247b82004",
        "BONZO_MASK_JESTER: Jester Bonzo's Mask Skin: 1d93b180a1c707825bb901c6dcd8d16e761b37994527f7f75e3f32feafea9484",
        "WITHER_GOGGLES_KAUSON: Kauson Wither Goggles Skin: 5efb41e5f6ab02a8cf801a82d2b2a9d979b6eb13698ac8d3cc5b244e3f682531",
        "KITSUNE_TIKI_MASK: Kitsune Tiki Mask Skin: e37ea13409e20427e83b29b7772e8d314b62c7ea20fa408b09976014732dbcb8",
        "MERCENARY_KNIGHT: Knight Skin (Mercenary): fb029244042ee6941d010755e30ab5f4d095a30fa80ff58bba67e85ca5b8957d",
        "NECRON_DIAMOND_KNIGHT: Knight Skin (Necron): 5a7834d46e7739bfdc942b660492d590f6f1034437c6e6804eadcc2e83152941",
        "WITHER_GOGGLES_LAGOON_SPECTRE: Lagoon Spectre Wither Goggles Skin: d7c3bf4258147f64b583b3df09f9dc3e1f6c9fffb9bed3ef3c7f1e23af8d0995",
        "FERMENTO_LEAF: Leaf Skin: 2bfc4d48d7c53a6e8fe314ec3282271a5bde11215500bd901fb205e27df7be3b",
        "GLACITE_GUARDIAN_LIGHT: Light Guardian Glacite Helmet Skin: c572ecc2ad428ea04f6a7cdb33ac1192fab59cc32b74c8251f0dda8513d8501c",
        "LUNAR_RABBIT_HAT: Lunar Rabbit Hat Skin: 550ce17991dcf18ce223cdf2103025a18b9d1750db2ad0924d6186b18dacb288",
        "SHADOW_ASSASSIN_MAUVE: Mauve Skin: ebd50bb833ccc84e70a2469f6e47d5d51ac60aae5b9f651ee7ae383fea4a40ed",
        "METEOR_MAGMA_LORD: Meteor Magma Lord Helmet Skin: 63e59250c968e508539bf2e8492f56a2f664efb309f495a07dc3a54c8b6a249e",
        "WITHER_GOGGLES_MIDNIGHT_SPECTRE: Midnight Spectre Wither Goggles Skin: 125783ccae8a57e8d693c9747995a891c0169a87db354812c29da2ce9792c7ff",
        "HELIANTHUS_MUTATED: Mutated Helianthus Helmet Skin: 2812ba533b3952138384989a1c9286168e9ed77833e35a439d84f21bab5edb72",
        "NUTCRACKER_KNIGHT: Nutcracker Knight Skin: 7455ecb0279b373623c9a60f5c4ca0528ddc08cc166eca98bf741e70910495ae",
        "PRECURSOR_EYE_OCULUS: Oculus Skin: 64577d9e5a5adc8e0936295eb6300fde0ff9b023f20befc153b28deeea8047a1",
        "OLD_DRAGON_DRAKE: Old Drake Skin: 3aad6ba02684d975d3e3686705261fea560f18d44183140afbaf3579e0ac8287",
        "REAPER_ONI_MASK: Oni Reaper Mask Skin: e6ff8158f218f7683262443db5ad438d19d9bbc5d45d6c45ce543c8a473aadff",
        "PALADIN_MINERAL: Paladin Mineral Helmet Skin: 6900715bf3e4744abe0d531e610c8b7c72d100dc17cce1b0b61f9067f8f963e1",
        "PERFECT_PALADIN: Paladin Perfect Helmet Skin: a312968fb8fded612b256b353599ec2abbfb5d65e87e231bdb8be2bd040dc950",
        "SORROW_PALADIN: Paladin Skin: 53c03b60f809a69a3d845f686a758e6576083b06626efcd89565b06e02fc8520",
        "PANDA_SPIRIT: Panda Spirit Skin: 9649fad8b25b7ddaa1b99b7ee86573ea5a948df4453bfde7d1fe016516ee3e34",
        "SHARK_SCALE_HOODIE_PENGUIN: Penguin Hoodie Skin: 81b25293befcf336ec9fea082479b7071d3c8a7ab29f94c33d7727712ac729fd",
        "MAGMA_LORD_POLAR_LORD: Polar Bear Lord Skin: 7db619e9ad3b62f3db20b108f97bc42ae84d97c43941f27d63c04c6d31d79407",
        "PROTECTOR_DRAGON_DRAKE: Protector Drake Skin: f9d8d582bd1a94313e5d0000bc3a60b7a96ff65834ce90af9048824192bf4882",
        "DIVER_PUFFER: Puffer Fish Skin: 5c6f54fc06fc388e048d489c049586eaae760101591e3064d0506894482b6b55",
        "BIOHAZARD_PUMPKIN_SPICE: Pumpkin Spice Skin: 18827cfc8c504d00ad676fe7a5ebf70ac4826e6db90a00eb282e5738a6cd558e",
        "MASTIFF_PUPPY: Puppy Skin: f22f67e5fe5badb3a0c231860d2b68682ced4afe92f8d1adf822ce9cd4b0a740",
        "GLACITE_GUARDIAN_PURPLE: Purple Guardian Glacite Helmet Skin: feadcadd492f687104795322204cc761cbc00ffe9110384cb84371732a3ed916",
        "RABBIT_JERRY_ONESIE: Rabbit Onesie Jerry Skin: 6a0385f8ecd04c0c82edd1c716ac10addc6c66fbbbaf0c8178f193ee905c0828",
        "MAGMA_LORD_RAGNAROK: Ragnarok's Bane Magma Lord Skin: c552f85426e7c97dd8333ab2f44b1634b315a1dd3f51f931b0e7bfed517e60a4",
        "REAPER_RED_ONI_MASK: Red Oni Reaper Mask Skin: 266e570a648e19db58f5e0e7a7667f599b1871f286b36572c4b7737491c9b060",
        "BIOHAZARD_SPACE_RED: Red Space Skin: 3a4dedffa98dc3ba3afb5ba25c4d537b1745ef4d51ae90f4aa7646c9b6c9adda",
        "TARANTULA_REDBACK: Redback Skin: 972e9200bb4b2cc35b974acc7c9078fc588504ed88c56c9cbbf2016cc032f6f5",
        "PERFECT_FORGE: Reinforced Skin: 855b72f529f9bd33a6ec1df16f17f054dece6b553c21d286ad4e93fc658147d3",
        "GLOSSY_MINERAL_HELMET_ROYAL: Royal Skin: 74bc9d6c3b23fc7f88842fdf05bc2cddb9934efc396d043d2f95301523015018",
        "BERSERKER_SANDSTORM_CAT: Sandstorm Cat Skin: 620d52f4b9510c96d6e962e5a302a993f16a427453a723700f9138032f0c3d13",
        "SHARK_SCALE_HOODIE_SEAL: Seal Hoodie Skin: 156ec8e1dffcbb36daa6ffb9ae133615ac8e8c18044eea420b6ebb8907249153",
        "SENTINEL_WARDEN: Sentinel Warden Skin: e9c588a8b62affd74643e0d6641bda3a0784a304c579c067fa495e2c43ec9462",
        "HOLY_SHIMMER: Shimmer Skin (Holy): c96696eb13cced8f5c521892d90fe8e2b129469520ade8d1d9f87225e7179761",
        "OLD_SHIMMER: Shimmer Skin (Old): 78bf606f5ace4e3cfb81a14742992ff5a868d1f0f9d14b4bec9393859e0e0a00",
        "PROTECTOR_SHIMMER: Shimmer Skin (Protector): 72cd120841228d2812ca07433a3ec4640de81fa1f4bb9b42269c741403196fdb",
        "STRONG_SHIMMER: Shimmer Skin (Strong): ad3241f4419f06d17d88b21cc8e412f4ef11d7cfadd882e269da5a490e08f0e4",
        "SUPERIOR_SHIMMER: Shimmer Skin (Superior): cb3deae44a93acf001ae6bef1e1f4d56e4b7eca4ba14699d071023a24eed2c2e",
        "UNSTABLE_SHIMMER: Shimmer Skin (Unstable): 17397c1603be4bcf52eae0d2ad66e1663aad724a8f069ba87aa41aa8d2b48820",
        "WISE_SHIMMER: Shimmer Skin (Wise): 25d7c5909f742e2e85ba7f2c7449f9e12a5c42c5a1132974df7f4ef204d6ca1e",
        "YOUNG_SHIMMER: Shimmer Skin (Young): e1ad5d83e55890290f52e4ad06e4351a2e87998d1cb3e76cc952a076deb7882b",
        "GLOSSY_MINERAL_SLIMEY: Slimey Skin: 3b8677ef398dde713973ca7c835975782ff3dc53666bdc91c9161f8f6547fdee",
        "SHADOW_ASSASSIN_SLY_FOX: Sly Fox Skin: cfc75423a2a5773319792c96d9359d42067efa1c7093010131c4056948abf490",
        "REKINDLED_EMBER_BURNING: Smoldering Ember Skin: d2309ca29da534d4c0d5b0ea46471ae9be32b49e44e7d1d78dbdfed48df73e7c",
        "BIOHAZARD_SPACE_SNOWFLAKE: Snowflake Space Skin: b1c813e9cfc81a0e76e6127db76402ccc518a6d8d00147e155b29be2b0e8470e",
        "SNOW_SNOWGLOBE: Snowglobe Skin: 13229f8525726684fb0227dad7621f05f0b8b5d58a8693fd0ea0688349f1d53c",
        "SORROW_SAMURAI: Sorrowful Samurai Skin: b939aa2daf532d5fdb305a3df62aa3f49466e84d74785cd94ef30cf847a52145",
        "HELIX_SPARKLING: Sparkling Helix Skin: dd292511658d876db4b3b07b715584101c29f5a07b151a2e3734dafb43be1a25",
        "WARDEN_SPARTAN: Spartan Warden Helmet Skin: a256936e7d379fb49bdf134db79d770dd5b4b55d9519f24b3a46c524f366445b",
        "REAPER_SPECTRE: Spectre Skin: c9a95c9d7d94a947d2d83cfbc2cbaca66e679f556b120fc2ed8b7c7c7af78fe1",
        "REAPER_SPIRIT: Spirit Skin: 724d2072918054a95a4f4bbc931bf3929d01cb012368bc4c78d0a3acc9cdbeea",
        "CRIMSON_SPOOKY: Spooky Skin: fd649cf5339f4416c11ba3bc59fd3178476b0ed355b59319d72aa1caddc62fea",
        "STARLIGHT_STARKNIGHT: Starknight Skin: bb2171f36b7a71f835ee18f031fa830017edb419e99a656be55807f576ad7c68",
        "STRONG_DRAGON_DRAKE: Strong Drake Skin: 626e13659f0ac7f4f50adaf698d4b632ee0acbd014e17cacaf18e3b1081e786c",
        "SUPERIOR_DRAGON_DRAKE: Superior Drake Skin: ff234183b6964f0593a9b9c8e79807d8c65da210ba3fd06805d71ab895bf8152",
        "WOLFHOUND_TACTICAL: Tactical Wolfhound Helmet Skin: c9832f775e4a68f2509434be3905737bdea6d6438e0234fd9a71231debaca6d7",
        "BIOHAZARD_SPACE_TEAL: Teal Space Skin: 426e493964bcb91075989e270ea45fa4e2f38b8fc4faf8794e1659716d18955c",
        "THERMAL_THERMODYNAMIC: Thermal Thermodynamic Helmet Skin: a27c4d0ff326d477a052d7fb2f9969828103add67e98500e2b55f7ddb2bec4e4",
        "GOBLIN_HELMET_THIEF: Thief Skin: 29df8b7c806a2a02b0171f8ea28fc3eec0667bc9e8da22b9873827434f84b562",
        "THUNDER_BIKER_AQUA: Thunder Aqua Biker Skin: 137d3c068fae54240ae976270d59d4bc9a2d06456f5d9a1ed6691c05940dedb8",
        "THUNDER_BIKER_AZURE: Thunder Azure Biker Skin: c272558d1e4dd95807158145753c138309b3d5ee12a6e5dd4cae84ce15b66353",
        "THUNDER_BIKER_BLACK: Thunder Black Biker Skin: f47012d332ef297cd771450f3d8b00875ea0d7713895efd230c9761796c6a1e2",
        "THUNDER_BIKER_PINK: Thunder Pink Biker Skin: ecff35c76b518c31e290c0862efaf128e9d590f2c6680691403539a7c033d93c",
        "THUNDER_STORM_KNIGHT: Thunder Storm Knight Skin: c4c72ce94586cb740b2ab51411af15235912b74ee675629bbf8c8ea69d451536",
        "THUNDER_BIKER_TEAL: Thunder Teal Biker Skin: 6640bba00cbc1fae890507012ccb4a4ab7d2d0ec53929032b4329ed868ac4a18",
        "REAPER_MASK_TRIBAL_ORC: Tribal Orc Reaper Mask Skin: a3f2e39169488d48b8c2ae67c9a1baf7f4218a1646311a14c34d584942f1f105",
        "TRUE_WARDEN: True Warden Skin: 1cafe848fd755d998a06a58321912244cf76eef1ce78a51228fdd1020ab73a68",
        "FIG_TRUNK: Trunk Skin: 6a77aebe68ecc78cdfffaeffc04fa97e2339941e3aff41cdaa1ebc5ba44628a1",
        "UNSTABLE_DRAGON_DRAKE: Unstable Drake Skin: 9e4a8a071b6540ee8569cfd6a25c48090dcc076114391681aa5d1ce6c94ab27c",
        "WISE_DRAGON_DRAKE: Wise Drake Skin: 468b1e281c03e57f4737757cda26f993bc407da7170473863429956dd135b95",
        "WISP_SPIRIT: Wisp Spirit Skin: 111b1c166d1eb3325278a911d5dc1d94d570f70f7d326ee8a0450adb64d78eab",
        "WEREWOLF_WOLF_PACK: Wolf Pack Werewolf Skin: 97cb30773039940c7376af2a260ee2316476ae23173d46a664600a1b30f5cb6f",
        "DRAGON_WYVERN: Wyvern Dragon Helmet Skin: 3d536f51069e991e870db812f116aa0ccca5f404cf6ce5dad32e923be101718",
        "BIOHAZARD_SPACE_YELLOW: Yellow Space Skin: 1b86061108ce99a017b2bf962c3233214bc0c50f8de423c2232cec7a3e11e7cf",
        "YOUNG_DRAGON_DRAKE: Young Drake Skin: fdf709f82e96981665421d753208fb8e7f89d38c41ae5c60dc5b428ff0725f93"
    };

    private static String moving = "";
    private static String items = "";
    /** Filled by the threads that ask. */
    private static volatile List<Skin> all = list("", "");
    /** What the page says while some are missing. */
    static volatile String missing = "";
    private static boolean asked;

    private Skins() {}

    static List<Skin> all() {
        return all;
    }

    /** Asks for the lists, once. */
    static synchronized void load() {
        if (asked) return;
        asked = true;
        missing = "Loading more...";
        var variants = Market.get(MOVING).thenAccept(answer -> add(answer, ""));
        var heads = Market.get(ITEMS).thenAccept(answer -> add("", answer));
        CompletableFuture.allOf(variants, heads).whenComplete((done, error) -> {
            missing = error == null ? "" : "Some are missing: " + Market.why(error);
            if (error == null) return;
            Eclipse.LOG.warn("Could not read all skins: {}", Market.why(error));
            synchronized (Skins.class) {
                asked = false;
            }
        });
    }

    private static synchronized void add(String newMoving, String newItems) {
        List<Skin> next = list(newMoving.isEmpty() ? moving : newMoving, newItems.isEmpty() ? items : newItems);
        // Only kept when they could be read.
        if (!newMoving.isEmpty()) moving = newMoving;
        if (!newItems.isEmpty()) items = newItems;
        all = next;
    }

    /** Skins for helmets, then their variants, then SkyBlock's helmets, then every other head. */
    static List<Skin> list(String moving, String items) {
        Map<String, Skin> animated = moving.isEmpty() ? Map.of() : animated(moving);
        Map<String, String> helmets = new LinkedHashMap<>();
        List<Skin> skins = new ArrayList<>();
        for (String line : HELMETS) {
            String[] helmet = line.split(": ");
            Skin moves = animated.get(helmet[0]);
            helmets.put(helmet[0], helmet[1]);
            skins.add(moves == null ? new Skin(helmet[1], List.of(helmet[2]), 1) : new Skin(helmet[1], moves.pictures, moves.ticks));
        }
        List<Skin> others = new ArrayList<>();
        List<Skin> variants = new ArrayList<>();
        animated.forEach((id, skin) -> {
            if (helmets.containsKey(id)) return;
            String base = helmets.keySet().stream().filter(helmet -> id.startsWith(helmet + "_")).max(Comparator.comparingInt(String::length)).orElse(null);
            if (base != null) variants.add(new Skin(helmets.get(base) + " (" + Catalog.words(id.substring(base.length() + 1)) + ")", skin.pictures, skin.ticks));
            else others.add(new Skin(id.startsWith("PET_SKIN_") ? Catalog.words(id.substring(9)) + " Pet Skin" : Catalog.words(id), skin.pictures, skin.ticks));
        });
        List<Skin> worn = new ArrayList<>();
        if (!items.isEmpty()) for (JsonElement each : JsonParser.parseString(items).getAsJsonObject().getAsJsonArray("items")) {
            JsonObject item = each.getAsJsonObject();
            String id = Market.text(item, "id");
            String picture = item.has("skin") && item.get("skin").isJsonObject() ? picture(Market.text(item.getAsJsonObject("skin"), "value")) : null;
            if (picture == null || helmets.containsKey(id) || animated.containsKey(id)) continue;
            (Market.text(item, "category").equals("HELMET") ? worn : others).add(new Skin(Text.plain(Market.text(item, "name")), List.of(picture), 1));
        }
        for (List<Skin> group : List.of(variants, worn, others)) {
            group.sort(Comparator.comparing(Skin::name));
            skins.addAll(group);
        }
        return List.copyOf(skins);
    }

    private static Map<String, Skin> animated(String json) {
        Map<String, Skin> skins = new LinkedHashMap<>();
        JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("skins").entrySet().forEach(entry -> {
            JsonObject skin = entry.getValue().getAsJsonObject();
            List<String> pictures = skin.getAsJsonArray("textures").asList().stream().map(value -> picture(value.getAsString())).filter(Objects::nonNull).toList();
            if (!pictures.isEmpty()) skins.put(entry.getKey(), new Skin(entry.getKey(), pictures, Math.clamp((int) Market.number(skin, "ticks"), 1, 1000)));
        });
        return skins;
    }

    /** What text() has written, or null. */
    static Skin read(String text) {
        Matcher saved = SAVED.matcher(text);
        return saved.matches() ? new Skin("", List.of(saved.group(1).split(" ")), saved.group(2) == null ? 1 : Integer.parseInt(saved.group(2))) : null;
    }

    /** The picture in what you pasted: a head's value, a link to the picture, a /give command or only its name. Null when there is none. */
    static String picture(String pasted) {
        Matcher link = PICTURE.matcher(pasted);
        if (link.find()) return link.group(1);
        for (Matcher value = VALUE.matcher(pasted); value.find(); ) {
            try {
                Matcher inside = PICTURE.matcher(new String(Base64.getDecoder().decode(value.group()), StandardCharsets.UTF_8));
                if (inside.find()) return inside.group(1);
            } catch (IllegalArgumentException e) {
                // Not a value, so look further.
            }
        }
        String name = pasted.strip();
        return name.matches("[0-9a-f]{32,64}") ? name : null;
    }

    static String value(String picture) {
        return Base64.getEncoder().encodeToString(("{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + picture + "\"}}}").getBytes(StandardCharsets.UTF_8));
    }

    /** Whoever wears this head's value. */
    static ResolvableProfile profile(String value) {
        return ResolvableProfile.createResolved(new GameProfile(UUID.nameUUIDFromBytes(value.getBytes()), "item", new PropertyMap(ImmutableMultimap.of("textures", new Property("textures", value)))));
    }

    static ItemStack head(ResolvableProfile profile) {
        ItemStack stack = new ItemStack(Items.PLAYER_HEAD);
        stack.set(DataComponents.PROFILE, profile);
        return stack;
    }
}
