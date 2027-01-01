package dev.eclipse.live;

import static dev.eclipse.live.Motion.*;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** What a weapon does in your hand: when you look at it, while nothing happens, as a blow or a shot, one after the other, and with a right click. Guns have shots, and everything else has blows and uses. */
record Moves(List<Motion> inspects, List<Motion> idles, List<Motion> blows, List<Motion> shots, List<Motion> uses) {
    /** For anything that is no weapon. It swings as the game does it. */
    private static final Moves ITEM = new Moves(List.of(BLADE_SIDES, FLAT, BLADE_TOSS, BALANCE), List.of(WRIST, CATCH, TAP), List.of(), List.of(), List.of());

    private static final Map<Weapon, Moves> ALL = new EnumMap<>(Weapon.class);

    static {
        for (Weapon weapon : Weapon.values()) ALL.put(weapon, make(weapon));
    }

    static Moves of(Weapon weapon) {
        return weapon == null ? ITEM : ALL.get(weapon);
    }

    private static Moves gun(List<Motion> inspects, List<Motion> idles, Motion... shots) {
        return new Moves(inspects, idles, List.of(), List.of(shots), List.of());
    }

    private static Moves blade(List<Motion> inspects, List<Motion> idles, List<Motion> blows, Motion... uses) {
        return new Moves(inspects, idles, blows, List.of(), List.of(uses));
    }

    private static Moves make(Weapon weapon) {
        return switch (weapon) {
            case PISTOL -> gun(List.of(BOTH_SIDES, FINGER_SPIN, GUN_TOSS, CHECK, SIDE_THROW), List.of(NEW_GRIP, GLANCE, GUN_SPIN), FLIP);
            case MACHINE_PISTOL -> gun(List.of(BOTH_SIDES, GUN_TOSS, MAGAZINE, SIDE_THROW), List.of(NEW_GRIP, GUN_SPIN, CATCH), CHATTER_LEFT, CHATTER_RIGHT);
            case REVOLVER -> gun(List.of(GUNSLINGER, FINGER_SPIN, GUN_TOSS, CHECK), List.of(GUN_SPIN, GLANCE, NEW_GRIP), CLIMB, LOW_CLIMB);
            case HAND_CANNON -> gun(List.of(BOTH_SIDES, GUNSLINGER, SPIN_COCK, BARREL), List.of(GUN_SPIN, HEAVE, GLANCE), CLIMB, LOW_CLIMB);
            case LASER_PISTOL -> gun(List.of(ROLL_OVER, FINGER_SPIN, SIDE_THROW, BOTH_SIDES), List.of(GUN_SPIN, GLANCE, NEW_GRIP), ZAP);
            case RAY_BLASTER -> gun(List.of(ROLL_OVER, GUN_TOSS, FINGER_SPIN, BARREL), List.of(GLANCE, GUN_SPIN, NEW_GRIP), ZAP);
            case SMG -> gun(List.of(BOTH_SIDES, MAGAZINE, CHECK, SPIN_COCK), List.of(NEW_GRIP, GLANCE, HEAVE), CHATTER_LEFT, CHATTER_RIGHT);
            case DRUM_GUN -> gun(List.of(MAGAZINE, HEFT, BOTH_SIDES, HEAVY_LOAD), List.of(HEAVE, GLANCE, NEW_GRIP), CHATTER_RIGHT, CHATTER_LEFT);
            case ASSAULT_RIFLE -> gun(List.of(BOTH_SIDES, MAGAZINE, CHECK, BARREL), List.of(NEW_GRIP, GLANCE, HEAVE), BURST_LEFT, BURST_RIGHT);
            case BULLPUP -> gun(List.of(MAGAZINE, THROUGH_THE_SCOPE, BOTH_SIDES, CHECK), List.of(GLANCE, NEW_GRIP, HEAVE), BURST_RIGHT, BURST_LEFT);
            case MACHINE_GUN -> gun(List.of(HEAVY_LOAD, HEFT, BOTH_SIDES, MAGAZINE), List.of(HEAVE, NEW_GRIP, GLANCE), BURST_LEFT, BURST_RIGHT);
            case MINIGUN -> gun(List.of(HEAVY_LOAD, HEFT, BARREL, ON_THE_SHOULDER), List.of(HEAVE, REVS, GLANCE), CHATTER_LEFT, CHATTER_RIGHT);
            case SNIPER -> gun(List.of(THROUGH_THE_SCOPE, BOTH_SIDES, HEFT, BARREL), List.of(GLANCE, NEW_GRIP, HEAVE), BOLT);
            case SHOTGUN -> gun(List.of(SPIN_COCK, BOTH_SIDES, MAGAZINE, HEFT), List.of(NEW_GRIP, HEAVE, GLANCE), PUMP);
            case DOUBLE_BARREL -> gun(List.of(SPIN_COCK, BARREL, BOTH_SIDES, HEFT), List.of(HEAVE, GLANCE, NEW_GRIP), BREAK_OPEN);
            case GRENADE_LAUNCHER -> gun(List.of(HEFT, CHECK, BARREL, BOTH_SIDES), List.of(HEAVE, NEW_GRIP, GLANCE), THUMP);
            case ROCKET_LAUNCHER -> gun(List.of(ON_THE_SHOULDER, HEAVY_LOAD, BOTH_SIDES, HEFT), List.of(HEAVE, GLANCE, LEAN), THUMP);
            case FLAMETHROWER -> gun(List.of(HEAVY_LOAD, BARREL, BOTH_SIDES, HEFT), List.of(HEAVE, REVS, GLANCE), HOSE_LEFT, HOSE_RIGHT);
            case HARPOON -> gun(List.of(STRING, HEFT, ON_THE_SHOULDER, BOTH_SIDES), List.of(HEAVE, GLANCE, NEW_GRIP), LOOSE, THUMP);
            case CROSSBOW -> gun(List.of(STRING, THROUGH_THE_SCOPE, BOTH_SIDES, HEFT), List.of(NEW_GRIP, GLANCE, HEAVE), LOOSE);
            case COMPOUND_BOW -> gun(List.of(STRING, BOTH_SIDES, ROLL_OVER, THROUGH_THE_SCOPE), List.of(GLANCE, WRIST, NEW_GRIP), LOOSE);
            case RAY_BLASTER_2 -> gun(List.of(ROLL_OVER, BOTH_SIDES, THROUGH_THE_SCOPE, MAGAZINE), List.of(GLANCE, NEW_GRIP, HEAVE), ZAP);
            case PLASMA_RIFLE -> gun(List.of(ROLL_OVER, MAGAZINE, BOTH_SIDES, HEFT), List.of(NEW_GRIP, GLANCE, HEAVE), BURST_LEFT, ZAP, BURST_RIGHT);
            case RAILGUN -> gun(List.of(THROUGH_THE_SCOPE, ROLL_OVER, HEAVY_LOAD, BARREL), List.of(HEAVE, GLANCE, REVS), DISCHARGE);
            case THUNDER_CANNON -> gun(List.of(HEAVY_LOAD, ROLL_OVER, ON_THE_SHOULDER, HEFT), List.of(REVS, HEAVE, GLANCE), DISCHARGE, THUMP);
            case FREEZE_RAY -> gun(List.of(ROLL_OVER, BARREL, BOTH_SIDES, CHECK), List.of(GLANCE, REVS, NEW_GRIP), HOSE_LEFT, HOSE_RIGHT);

            case KNIFE -> blade(List.of(BLADE_SIDES, OTHER_GRIP, TWIRL, BLADE_TOSS, BALANCE), List.of(ONE_TWIRL, TAP, CATCH), List.of(SLASH_LEFT, BACKHAND, TWO_STABS, ICE_PICK), WHIP_ROUND, POINT);
            case KARAMBIT -> blade(List.of(RING, TWIRL, BLADE_SIDES, EIGHT, OTHER_GRIP), List.of(ONE_TWIRL, WRIST, TAP), List.of(FLIP_SLASH, HOOK, UPPERCUT, CROSS), WHIP_ROUND, BLOCK);
            case BUTTERFLY -> blade(List.of(FAN, SNAP_OPEN, TWIRL, EIGHT, BLADE_TOSS), List.of(ONE_TWIRL, WRIST, CATCH), List.of(FLIP_SLASH, TWO_STABS, BACKHAND, CROSS), WHIP_ROUND, POINT);
            case DAGGER -> blade(List.of(OTHER_GRIP, BALANCE, BLADE_SIDES, TWIRL), List.of(TAP, ONE_TWIRL, WRIST), List.of(ICE_PICK, TWO_STABS, SLASH_RIGHT, UPPERCUT), POINT, WHIP_ROUND);
            case KUNAI -> blade(List.of(RING, BALANCE, BLADE_TOSS, OTHER_GRIP), List.of(ONE_TWIRL, CATCH, WRIST), List.of(THRUST, FLIP_SLASH, ICE_PICK, CROSS), WHIP_ROUND, POINT);
            case MACHETE -> blade(List.of(FLAT, BLADE_SIDES, SHOULDER, BLADE_TOSS), List.of(TAP, WRIST, CATCH), List.of(CHOP, BACKHAND, SLASH_LEFT, HOOK), RAISE, BLOCK);
            case CLEAVER -> blade(List.of(ALONG_THE_EDGE, HEAD_IN_HAND, BLADE_TOSS, FLAT), List.of(TAP, CATCH, WRIST), List.of(CHOP, SMASH, SLASH_LEFT, CHOP), RAISE, GROUND);
            case KATANA -> blade(List.of(FLICK_OFF, ALONG_THE_EDGE, FLAT, EIGHT, BLADE_SIDES), List.of(WRIST, LEAN, ONE_TWIRL), List.of(SLASH_LEFT, BACKHAND, CROSS, REAP, LUNGE), BLOCK, POINT, WHIP_ROUND);
            case LONGSWORD -> blade(List.of(SALUTE, ALONG_THE_EDGE, FLOURISH, FLAT), List.of(WRIST, LEAN, TAP), List.of(SLASH_LEFT, SLASH_RIGHT, LUNGE, CHOP), RAISE, BLOCK, POINT);
            case GREATSWORD -> blade(List.of(SHOULDER, PLANT, FLAT, SALUTE), List.of(HEAVE, LEAN, KNOCK), List.of(CHOP, REAP, UPPERCUT, SMASH), GROUND, RAISE);
            case RAPIER -> blade(List.of(SALUTE, FLOURISH, ALONG_THE_EDGE, TWIRL), List.of(WRIST, FLICK, TAP), List.of(LUNGE, TWO_STABS, SLASH_RIGHT, LUNGE, BACKHAND), POINT, RAISE);
            case SCIMITAR -> blade(List.of(EIGHT, FLOURISH, BLADE_SIDES, FLICK_OFF), List.of(ONE_TWIRL, WRIST, LEAN), List.of(SLASH_RIGHT, FLIP_SLASH, BACKHAND, REAP), WHIP_ROUND, RAISE);
            case SCISSOR -> blade(List.of(FLAT, FLICK_OFF, SHOULDER, BLADE_SIDES), List.of(WRIST, TAP, LEAN), List.of(CROSS, SLASH_LEFT, LUNGE, HOOK), POINT, RAISE);
            case ENERGY_SWORD -> blade(List.of(FLOURISH, WHEEL, SALUTE, FLAT), List.of(LISTEN, WRIST, ONE_TWIRL), List.of(SLASH_LEFT, SLASH_RIGHT, SPIN, CROSS, UPPERCUT), BLOCK, WHIP_ROUND, POINT);
            case DOUBLE_ENERGY_SWORD -> blade(List.of(WHEEL, ROTOR, EIGHT, FLOURISH), List.of(LISTEN, LEAN, WRIST), List.of(WHIRL, SLASH_LEFT, REAP, SPIN), WHIP_ROUND, BLOCK);
            case CHAINSAW -> blade(List.of(STARTER_CORD, SHOULDER, FLAT, HEAVY_LOAD), List.of(REVS, HEAVE, TWITCH), List.of(SAW), REVS, RAISE);
            case CLAWS -> blade(List.of(PALM, BLADE_SIDES, FLICK_OFF, ALONG_THE_EDGE), List.of(CLENCH, WRIST, TWITCH), List.of(SWIPE, UPPERCUT, BACKHAND, CROSS), CLENCH, BLOCK);
            case SCYTHE -> blade(List.of(WHEEL, PLANT, SHOULDER, ROTOR), List.of(LEAN, KNOCK, HEAVE), List.of(REAP, SLASH_LEFT, HOOK, WHIRL), GROUND, WHIP_ROUND);
            case REAPER -> blade(List.of(ROTOR, SHOULDER, PLANT, EIGHT), List.of(LEAN, HEAVE, KNOCK), List.of(REAP, HOOK, CHOP, WHIRL), RAISE, GROUND);
            case SICKLE -> blade(List.of(RING, EIGHT, BLADE_SIDES, BLADE_TOSS), List.of(ONE_TWIRL, TAP, CATCH), List.of(HOOK, FLIP_SLASH, SLASH_RIGHT, UPPERCUT), WHIP_ROUND, RAISE);
            case SPEAR -> blade(List.of(PLANT, WHEEL, BALANCE, ROTOR), List.of(KNOCK, LEAN, HEAVE), List.of(THRUST, LUNGE, WHIRL, TWO_STABS), POINT, GROUND);
            case TRIDENT -> blade(List.of(PLANT, ROTOR, WHEEL, SALUTE), List.of(KNOCK, HEAVE, LEAN), List.of(LUNGE, THRUST, SLASH_RIGHT, UPPERCUT), RAISE, POINT);
            case HALBERD -> blade(List.of(PLANT, SHOULDER, ROTOR, WHEEL), List.of(LEAN, KNOCK, HEAVE), List.of(CHOP, REAP, LUNGE, SLASH_RIGHT), GROUND, POINT);
            case BATTLE_AXE -> blade(List.of(HEAD_IN_HAND, SHOULDER, BLADE_TOSS, FLAT), List.of(HEAVE, TAP, LEAN), List.of(CHOP, SLASH_LEFT, HOOK, UPPERCUT), GROUND, RAISE);
            case DOUBLE_AXE -> blade(List.of(SHOULDER, WHEEL, HEAD_IN_HAND, PLANT), List.of(HEAVE, LEAN, KNOCK), List.of(SMASH, REAP, SLASH_RIGHT, WHIRL), RAISE, GROUND);
            case WAR_HAMMER -> blade(List.of(HEAD_IN_HAND, SHOULDER, PLANT, HEFT), List.of(HEAVE, KNOCK, TAP), List.of(SMASH, HOME_RUN, UPPERCUT, CHOP), GROUND, RAISE);
            case MACE -> blade(List.of(HEAD_IN_HAND, BLADE_TOSS, SHOULDER, WHEEL), List.of(TAP, WRIST, HEAVE), List.of(CHOP, SLAP, SMASH, BACKHAND), RAISE, GROUND);
            case FLAIL -> blade(List.of(PENDULUM, SIDE_TO_SIDE, WHEEL, SHOULDER), List.of(DANGLE, WRIST, HEAVE), List.of(WHIRL, SMASH, SLAP, SPIN), WHIP_ROUND, GROUND);
            case NUNCHUCKS -> blade(List.of(SIDE_TO_SIDE, PENDULUM, EIGHT, FAN), List.of(ONE_TWIRL, DANGLE, WRIST), List.of(WHIRL, FLIP_SLASH, SPIN, BACKHAND), WHIP_ROUND, BLOCK);
            case BAT -> blade(List.of(CALLED_SHOT, BLADE_TOSS, SHOULDER, TWIRL), List.of(TAP, LEAN, ONE_TWIRL), List.of(HOME_RUN, CHOP, BACKHAND, SMASH), RAISE, POINT);
            case SPIKED_BAT -> blade(List.of(SHOULDER, CALLED_SHOT, HEAD_IN_HAND, WHEEL), List.of(LEAN, TAP, HEAVE), List.of(SMASH, HOME_RUN, SLAP, UPPERCUT), GROUND, RAISE);
            case CROWBAR -> blade(List.of(BLADE_TOSS, TWIRL, HEAD_IN_HAND, SHOULDER), List.of(TAP, ONE_TWIRL, CATCH), List.of(CHOP, HOOK, BACKHAND, THRUST), WHIP_ROUND, RAISE);
            case FRYING_PAN -> blade(List.of(PANCAKE, BLADE_TOSS, TWIRL, HEAD_IN_HAND), List.of(CATCH, TAP, WRIST), List.of(SLAP, SMASH, BACKHAND, HOME_RUN), BLOCK, WHIP_ROUND);
            case GUITAR -> blade(List.of(SOLO, WHEEL, SHOULDER, FLAT), List.of(STRUM, LEAN, WRIST), List.of(SMASH, HOME_RUN, CHOP, SLAP), STRUM, RAISE);
            case LOLLIPOP -> blade(List.of(LICK, TWIRL, BLADE_TOSS, BALANCE), List.of(TASTE, WRIST, CATCH), List.of(SLAP, CHOP, BACKHAND, HOME_RUN), TASTE, RAISE);
            case SWORDFISH -> blade(List.of(FLOP, SHOULDER, BALANCE, BLADE_SIDES), List.of(TWITCH, CATCH, WRIST), List.of(SLAP, LUNGE, BACKHAND, CHOP), TWITCH, POINT);
            case CANDY_CANE -> blade(List.of(LICK, WHEEL, TWIRL, HEAD_IN_HAND), List.of(TASTE, ONE_TWIRL, TAP), List.of(HOOK, CHOP, SLAP, UPPERCUT), WHIP_ROUND, TASTE);
            case STAFF -> blade(List.of(TURNING_STAFF, PLANT, WHEEL, SHOULDER), List.of(KNOCK, LEAN, WRIST), List.of(CAST, SWIRL, CALL_DOWN), CHANT, GROUND, POINT);
            case CRYSTAL_STAFF -> blade(List.of(TURNING_STAFF, ROTOR, PLANT, SALUTE), List.of(LEAN, KNOCK, LISTEN), List.of(CALL_DOWN, CAST, SWIRL), RAISE, CHANT, GROUND);
            case WAND -> blade(List.of(MAGIC_CIRCLES, TWIRL, BALANCE, BLADE_TOSS), List.of(FLICK, ONE_TWIRL, TAP), List.of(SWIRL, CAST, CALL_DOWN), POINT, WHIP_ROUND);
            case STAR_WAND -> blade(List.of(MAGIC_CIRCLES, BLADE_TOSS, TWIRL, SALUTE), List.of(FLICK, LISTEN, CATCH), List.of(CALL_DOWN, SWIRL, CAST), RAISE, POINT);
        };
    }
}
