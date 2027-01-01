package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Draws blocks and items as others. Only you see it, and nothing about them changes. */
final class Looks {
    static final String DYE = "dye:";
    static final String SKIN = "skin:";
    static final String WEAPON = "weapon:";
    /** Before a kind, in place of a name: "every sword". */
    static final String EVERY = "every ";
    private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** The dye is null when its colour stays, and there are no faces when its head does. */
    private static final class Look {
        private final ItemStack stack;
        private final Dyes.Dye dye;
        private final List<ResolvableProfile> faces;
        private final int ticks;
        private long moved = -1;

        Look(ItemStack stack, Dyes.Dye dye, List<ResolvableProfile> faces, int ticks) {
            this.stack = stack;
            this.dye = dye;
            this.faces = faces;
            this.ticks = ticks;
        }

        Look(ItemStack stack, Dyes.Dye dye) {
            this(stack, dye, List.of(), 1);
        }

        void move(long tick) {
            // Asked for in every frame and for every slot.
            if (tick == moved) return;
            moved = tick;
            if (dye != null) stack.set(DataComponents.DYED_COLOR, new DyedItemColor(dye.colour(tick) & 0xFFFFFF));
            if (faces.isEmpty()) return;
            ResolvableProfile face = faces.get((int) (tick / ticks % faces.size()));
            // Until its picture is there, the one before stays.
            if (Minecraft.getInstance().playerSkinRenderCache().lookup(face).getNow(Optional.empty()).isPresent()) stack.set(DataComponents.PROFILE, face);
        }
    }

    private static final Look OWN = new Look(ItemStack.EMPTY, null);

    /** What is tried on the page of the looks, and what it is tried on. */
    private String tried = "";
    private ItemStack triedOn = ItemStack.EMPTY;
    private Look trial = OWN;

    final Swaps blocks = new Swaps(new PhraseList("block_looks"), (from, to) -> find(BuiltInRegistries.BLOCK, from).isPresent() && find(BuiltInRegistries.BLOCK, to).isPresent());
    final Swaps items = new Swaps(new PhraseList("item_looks"), (from, to) -> exists(to));
    /** An item can have one of these and a look. */
    final Swaps runes = new Swaps(new PhraseList("item_runes"), (from, to) -> Runes.Rune.named(to) != null);

    /** What hangs from a weapon: an item or a head. */
    final Swaps charms = new Swaps(new PhraseList("weapon_charms"), (from, to) -> !to.startsWith(DYE) && !to.startsWith(WEAPON) && exists(to));
    private static final Map<String, Look> CHARMS = new HashMap<>();

    /** Read by the threads that build the world, so it is only ever replaced. */
    private volatile Map<Block, BlockState> blockLooks = Map.of();
    private final Map<ItemStack, Look> itemLooks = new WeakHashMap<>();

    Looks(Minecraft mc) {
        blocks.onChange(() -> {
            Map<Block, BlockState> next = new HashMap<>();
            blocks.pairs().forEach((from, to) -> next.put(find(BuiltInRegistries.BLOCK, from).get(), find(BuiltInRegistries.BLOCK, to).get().defaultBlockState()));
            boolean same = next.equals(blockLooks);
            blockLooks = next;
            // A live update is created on another thread, and the world already looks like this then.
            if (!same && mc.level != null && mc.isSameThread()) mc.levelRenderer.allChanged();
        });
        items.onChange(itemLooks::clear);
        charms.onChange(itemLooks::clear);
    }

    BlockState look(BlockState state) {
        return blockLooks.isEmpty() ? state : blockLooks.getOrDefault(state.getBlock(), state);
    }

    ItemStack look(ItemStack stack) {
        if (items.pairs().isEmpty() && !Weapons.on() || stack.isEmpty() || Weapons.isDressed(stack)) return stack;
        Look look = itemLooks.computeIfAbsent(stack, this::make);
        if (look.stack.isEmpty()) return stack;
        look.move(Dyes.now());
        return look.stack;
    }

    /** When something else than the list decides about the looks. */
    void changed() {
        itemLooks.clear();
    }

    /** Puts the looks of what you wear on you, too. */
    void wear(Entity entity, EntityRenderState drawn) {
        if (items.pairs().isEmpty() || !(entity instanceof LocalPlayer player) || !(drawn instanceof HumanoidRenderState state)) return;
        for (EquipmentSlot slot : ARMOUR) {
            ItemStack stack = player.getItemBySlot(slot);
            ItemStack look = look(stack);
            if (look != stack) put(player, state, slot, look);
        }
    }

    private static void put(LocalPlayer player, HumanoidRenderState state, EquipmentSlot slot, ItemStack look) {
        // Anything can be on your head, but a sword is no pair of boots.
        if (slot != EquipmentSlot.HEAD && slot(look) != slot) return;
        switch (slot) {
            case CHEST -> state.chestEquipment = look;
            case LEGS -> state.legsEquipment = look;
            case FEET -> state.feetEquipment = look;
            default -> hat(player, state, look);
        }
    }

    /** An item as it would look with this. The item itself when nothing changes. */
    ItemStack tried(ItemStack stack, String text) {
        if (stack != triedOn || !text.equals(tried)) {
            triedOn = stack;
            tried = text;
            trial = make(stack, text);
        }
        trial.move(Dyes.now());
        return trial.stack.isEmpty() ? stack : trial.stack;
    }

    /** Puts one item on you where it belongs, and in your hand when that is nowhere. */
    static void hold(LocalPlayer player, HumanoidRenderState state, ItemStack stack, ItemStack look) {
        EquipmentSlot slot = slot(stack);
        if (slot != null && slot.isArmor()) {
            put(player, state, slot, look);
            return;
        }
        boolean left = state.mainArm == HumanoidArm.LEFT;
        Minecraft.getInstance().getItemModelResolver().updateForLiving(state.getMainHandItemState(), look, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, player);
        if (left) state.leftHandItemStack = look;
        else state.rightHandItemStack = look;
        Weapons.tried(state, look);
    }

    private static void hat(LocalPlayer player, HumanoidRenderState state, ItemStack look) {
        state.headEquipment = look;
        state.headItem.clear();
        SkullBlock.Type skull = look.getItem() instanceof BlockItem item && item.getBlock() instanceof AbstractSkullBlock block ? block.getType() : null;
        state.wornHeadType = skull;
        state.wornHeadProfile = skull == null ? null : look.get(DataComponents.PROFILE);
        if (skull == null && !HumanoidArmorLayer.shouldRender(look, EquipmentSlot.HEAD)) Minecraft.getInstance().getItemModelResolver().updateForLiving(state.headItem, look, ItemDisplayContext.HEAD, player);
    }

    /** Where it is worn, or null. */
    static EquipmentSlot slot(ItemStack stack) {
        Equippable worn = stack.get(DataComponents.EQUIPPABLE);
        return worn == null ? null : worn.slot();
    }

    static boolean isHelmet(ItemStack stack) {
        return slot(stack) == EquipmentSlot.HEAD;
    }

    /** What it looks like when it is dyed, still without a colour: leather, as on Hypixel. Empty when it is no armour. */
    static ItemStack leather(ItemStack stack) {
        ItemStack leather = switch (slot(stack)) {
            case HEAD -> new ItemStack(Items.LEATHER_HELMET);
            case CHEST -> new ItemStack(Items.LEATHER_CHESTPLATE);
            case LEGS -> new ItemStack(Items.LEATHER_LEGGINGS);
            case FEET -> new ItemStack(Items.LEATHER_BOOTS);
            case null, default -> ItemStack.EMPTY;
        };
        if (!leather.isEmpty() && stack.has(DataComponents.TRIM)) leather.set(DataComponents.TRIM, stack.get(DataComponents.TRIM));
        return leather;
    }

    /** Asked while the game starts, when it cannot make items yet. */
    static boolean exists(String text) {
        if (text.startsWith(DYE)) return Dyes.read(text.substring(DYE.length())) != null;
        if (text.startsWith(SKIN)) return Skins.read(text.substring(SKIN.length())) != null;
        if (text.startsWith(WEAPON)) return isNoWeapon(text) || Weapons.read(text.substring(WEAPON.length())) != null;
        return find(BuiltInRegistries.ITEM, text).isPresent();
    }

    private static boolean isNoWeapon(String text) {
        return text.equalsIgnoreCase(WEAPON + Weapons.NONE);
    }

    /** An item's id, or a dye or a skin after its word. Null when there is no such thing. A dye has no item, because that depends on what is dyed. */
    private static Look look(String text) {
        if (text.startsWith(DYE)) {
            Dyes.Dye dye = Dyes.read(text.substring(DYE.length()));
            return dye == null ? null : new Look(ItemStack.EMPTY, dye);
        }
        if (text.startsWith(SKIN)) {
            Skins.Skin skin = Skins.read(text.substring(SKIN.length()));
            if (skin == null) return null;
            List<ResolvableProfile> faces = skin.pictures().stream().map(picture -> Skins.profile(Skins.value(picture))).toList();
            return new Look(Skins.head(faces.getFirst()), null, faces.size() > 1 ? faces : List.of(), skin.ticks());
        }
        return find(BuiltInRegistries.ITEM, text).map(item -> new Look(new ItemStack(item), null)).orElse(null);
    }

    private Look make(ItemStack stack) {
        String name = stack.getHoverName().getString();
        Runes.Kind kind = Runes.Kind.of(stack);
        String text = chosen(stack, kind, items.pairs());
        if (text != null) return text.startsWith(WEAPON) && !Weapons.on() ? OWN : charmed(stack, kind, make(stack, text));
        Weapons.Arm arm = Weapons.on() && Eclipse.CONFIG.get(Weapons.KEY + ".all", "On").equals("On") ? Weapons.standard(Text.uncoloured(name), kind) : null;
        return arm == null ? OWN : charmed(stack, kind, new Look(Weapons.dress(stack, arm), null));
    }

    /** For this item, or else for its kind. Null without one. */
    private static String chosen(ItemStack stack, Runes.Kind kind, Map<String, String> pairs) {
        if (pairs.isEmpty()) return null;
        String fits = fits(stack.getHoverName().getString(), pairs.keySet());
        if (fits == null) fits = every(stack, kind).stream().filter(pairs::containsKey).findFirst().orElse(null);
        return fits == null ? null : pairs.get(fits);
    }

    private Look charmed(ItemStack stack, Runes.Kind kind, Look look) {
        String charm = Weapons.isDressed(look.stack) ? chosen(stack, kind, charms.pairs()) : null;
        return charm == null ? look : new Look(Weapons.hang(look.stack, charm), null);
    }

    /** As it looks at this moment, and empty when there is no such thing. */
    static ItemStack charm(String text) {
        Look look = CHARMS.computeIfAbsent(text, Looks::look);
        if (look == null) return ItemStack.EMPTY;
        look.move(Dyes.now());
        return look.stack;
    }

    /** What stands for all items like this one in the list, the closest first. */
    static List<String> every(ItemStack stack, Runes.Kind kind) {
        String weapon = EVERY + "weapon";
        if (kind != null) return kind.isWorn() ? List.of(EVERY + kind.name().toLowerCase(Locale.ROOT)) : List.of(EVERY + kind.name().toLowerCase(Locale.ROOT), weapon);
        // Such as a gauntlet, a fishing rod or a shovel.
        return stack.has(DataComponents.WEAPON) || stack.has(DataComponents.TOOL) || stack.getItem() instanceof FishingRodItem || Lore.of(stack).stream().anyMatch(line -> Rarity.of(List.of(line)) != null && line.matches(".*\\b(WEAPON|ROD|GAUNTLET|SHOVEL)\\b.*")) ? List.of(weapon) : List.of();
    }

    private static Look make(ItemStack stack, String text) {
        if (text.startsWith(WEAPON)) return isNoWeapon(text) ? OWN : new Look(Weapons.dress(stack, Weapons.read(text.substring(WEAPON.length()))), null);
        Look look = look(text);
        if (look == null) return OWN;
        if (look.dye != null) look = new Look(leather(stack), look.dye);
        // The words can fit more than your helmet.
        if (look.stack.isEmpty() || text.startsWith(SKIN) && !isHelmet(stack)) return OWN;
        look.stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, stack.hasFoil());
        return look;
    }

    /** The words that say the most about an item, or null when none fit. */
    static String fits(String item, Collection<String> words) {
        String name = Text.uncoloured(item);
        return words.stream().filter(each -> Text.hasWords(name, each)).max(Comparator.comparingInt(String::length)).orElse(null);
    }

    /** By its id, where spaces work too: "Diamond Sword" is diamond_sword. */
    static <T> Optional<T> find(Registry<T> all, String name) {
        Identifier id = Identifier.tryParse(name.toLowerCase(Locale.ROOT).replace(' ', '_'));
        return id == null ? Optional.empty() : all.getOptional(id);
    }
}
