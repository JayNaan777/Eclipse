package dev.eclipse.live;

import static dev.eclipse.live.Shape.Part.BODY;
import static dev.eclipse.live.Shape.Part.GLOW;
import static dev.eclipse.live.Shape.Part.GRIP;
import static dev.eclipse.live.Shape.Part.METAL;

import com.google.common.base.Suppliers;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.joml.Vector3f;

/** What any weapon can look like. All of it is only for your eyes. */
enum Weapon {
    // Guns.
    PISTOL("Pistol", Shot.LIGHT, 4, false, 0.9, 9.6, 3.8, 0x454A54, 0xFF5040, s -> handle(guard(s))
        .box(BODY, -2.5, 2.6, 9, 5, 0.9).box(METAL, -2, 1.2, 7.5, 2.6, 0.75).rod(METAL, 8.5, 3.8, 9.6, 3.8, 0.55, 0.55)
        .box(METAL, -2.2, 5, -1.5, 5.6, 0.5).box(GLOW, 8, 5, 8.5, 5.6, 0.25).box(METAL, -2, 3, -1.7, 4.6, 0.95).box(METAL, -1.3, 3, -1, 4.6, 0.95).box(METAL, -0.6, 3, -0.3, 4.6, 0.95)),
    REVOLVER("Revolver", Shot.HEAVY, 8, false, 1.6, 12, 4, 0x8C929C, 0xFFC050, s -> handle(guard(s))
        .rod(BODY, 3.5, 4, 12, 4, 0.75, 0.75).box(BODY, 4, 2.6, 10.5, 3.4, 0.4).rod(METAL, 0.3, 3.2, 3.8, 3.2, 1.5, 1.5).box(BODY, -1.5, 1.2, 4.5, 2, 0.7).box(BODY, -1.6, 2, 0.2, 5, 0.7)
        .bar(METAL, -1.4, 4.4, -2.6, 5.8, 0.7, 0.3).box(BODY, 0, 4.7, 4, 5.3, 0.5).box(METAL, 11, 4.7, 11.8, 5.5, 0.2)),
    HAND_CANNON("Hand Cannon", Shot.HEAVY, 8, false, 1.8, 13.2, 4.2, 0xB9BEC6, 0xFFB030, s -> handle(guard(s))
        .plate(BODY, 1.1, -3, 2.6, -2.6, 6, 6, 2.6, 6, 6, 9, 2.8, 9, 6, 12.6, 3, 12.6, 5.4).box(METAL, -2.4, 1.2, 8.5, 2.6, 0.85).rod(METAL, 12, 4.2, 13.2, 4.2, 0.8, 0.8)
        .box(METAL, -2.4, 6, -1.6, 6.6, 0.6).box(GLOW, 11.4, 5.6, 12, 6.3, 0.25).box(METAL, 1, 4.4, 4, 5.4, 1.15)),
    MACHINE_PISTOL("Machine Pistol", Shot.LIGHT, 2, true, 0.7, 11, 4, 0x3C4048, 0xFF5040, s -> handle(guard(s))
        .box(BODY, -4, 2, 7.5, 5.4, 1.2).rod(METAL, 7.5, 4, 11, 4, 0.6, 0.6).box(METAL, -0.9, -8, 0.9, -3.5, 0.6).box(METAL, 1.5, 5.4, 3, 6.4, 0.4).box(METAL, -3.4, 5.4, -2.9, 6.2, 0.5)
        .bar(METAL, -4, 4.8, -8, 4.8, 0.4, 0.8).bar(METAL, -8, 5, -8, 1.8, 0.5, 0.8).box(GLOW, 6.6, 5.4, 7, 6, 0.2)),
    SMG("SMG", Shot.LIGHT, 2, true, 0.7, 15.5, 4, 0x474C56, 0x50D0FF, s -> handle(guard(s))
        .box(BODY, -4, 2, 8, 5.5, 1.1).rod(METAL, 8, 4, 15.5, 4, 0.9, 0.8).box(GRIP, 8, 2.6, 11.5, 3.8, 0.9).plate(METAL, 0.6, 4.6, 2, 6.8, 2, 4.9, -2, 7, -2, 5.8, -6, 7.8, -6)
        .bar(METAL, -4, 4.6, -9, 4.2, 0.7, 0.5).bar(GRIP, -9.3, 5.4, -9.3, 0.6, 1.1, 0.8).box(METAL, -2, 5.5, 5, 6, 0.5).box(METAL, 0, 6, 3.4, 7.6, 0.7).box(GLOW, 3.3, 6.3, 3.5, 7.3, 0.5)),
    DRUM_GUN("Drum Gun", Shot.LIGHT, 2, true, 0.8, 17, 4.4, 0x50555E, 0xFFB030, s -> handle(guard(s))
        .box(BODY, -5, 2, 7, 5.4, 1.1).rod(METAL, 7, 4.4, 15, 4.4, 0.7, 0.7).rod(METAL, 15, 4.4, 17, 4.4, 1, 1).ring(METAL, 9.2, 4.4, 0.6, 1.1, 0.9).ring(METAL, 11.2, 4.4, 0.6, 1.1, 0.9)
        .bar(GRIP, 9.5, 2.6, 8.6, -1.6, 1.7, 0.8).ring(METAL, 4.8, -0.9, 0.5, 3.2, 1.2).ring(BODY, 4.8, -0.9, 0.4, 1.4, 1.5).plate(GRIP, 0.8, -5, 4.8, -5, 2.2, -9, 4, -9, 0.6, -13, 3.6, -13, -1.2)
        .box(METAL, -1, 5.4, 3, 6, 0.4)),
    ASSAULT_RIFLE("Assault Rifle", Shot.RIFLE, 3, true, 1.1, 21, 4.2, 0x3B3E45, 0xFF5040, s -> handle(guard(s))
        .box(BODY, -5, 2, 6, 5.3, 1).box(GRIP, 6, 2.4, 13, 4.8, 1.1).box(GRIP, 6.4, 4.9, 12.4, 5.7, 0.7).rod(METAL, 13, 4.2, 20, 4.2, 0.5, 0.5).rod(METAL, 19.4, 4.2, 21, 4.2, 0.8, 0.7).bar(METAL, 17.6, 4.2, 17.6, 7, 0.7, 0.3)
        .plate(METAL, 0.65, 3.4, 2, 6, 2, 4, -1, 6.6, -1, 5.2, -4, 7.7, -3.6, 7, -6.4, 9.2, -5.4).plate(GRIP, 0.8, -5, 5, -5, 2.4, -9, 4.4, -9, 1.4, -13, 4.2, -13, -0.8).box(METAL, 3, 5.3, 5.4, 6.3, 0.4)
        .box(METAL, -3, 5.3, 2.6, 5.8, 0.7)),
    BULLPUP("Bullpup Rifle", Shot.RIFLE, 2, true, 0.9, 16, 4.4, 0x5A6450, 0x60FF80, s -> handle(guard(s))
        .plate(BODY, 1.2, -11, 6, -11, 0.4, -6, 6.4, -6, 1, 2, 6.2, 2, 1.6, 9, 5.8, 9, 2.4).rod(METAL, 9, 4.4, 16, 4.4, 0.55, 0.55).rod(METAL, 14.6, 4.4, 16, 4.4, 0.8, 0.8)
        .plate(METAL, 0.7, -7, 1, -4, 1, -6.4, -4.4, -3.2, -4.4).box(METAL, -1, 6.2, 6, 8.2, 0.9).box(GLOW, 5.9, 6.6, 6.1, 7.8, 0.6).bar(GRIP, 7, 2.6, 7, -1.4, 1.5, 0.7).box(METAL, -4, 6.2, 8, 6.7, 0.5)),
    MACHINE_GUN("Machine Gun", Shot.RIFLE, 2, true, 1.1, 24, 4.4, 0x4B5040, 0xFFB030, s -> handle(guard(s))
        .box(BODY, -6, 1.8, 8, 6, 1.4).rod(METAL, 8, 4.4, 23, 4.4, 0.8, 0.7).rod(METAL, 22, 4.4, 24, 4.4, 1.1, 1.1).box(GRIP, 8, 2.4, 14, 3.9, 1.1).box(METAL, 1.6, -3.4, 7, 1.8, 2.2).bar(METAL, 18, 4, 20.4, -2.4, 0.5, 0.3)
        .bar(METAL, 18, 4, 15.8, -2.4, 0.5, 0.3).bar(METAL, 3, 6, 6.4, 8.2, 0.7, 0.4).bar(METAL, 6.4, 8.2, 9.4, 6.8, 0.7, 0.4).plate(GRIP, 1, -6, 5.6, -6, 2, -13, 5.2, -13, 0).box(GLOW, 2, 2.2, 7, 2.8, 1.5)),
    MINIGUN("Minigun", Shot.RIFLE, 2, true, 0.8, 25, 1, 0x60656E, 0xFFC040, s -> minigun(s)
        .box(BODY, -6, -2.6, 5, 4.6, 2.7).rod(METAL, 5, 1, 7.4, 1, 2.9, 2.9).rod(METAL, 15, 1, 15.8, 1, 2.6, 2.6).rod(METAL, 23.6, 1, 24.4, 1, 2.6, 2.6).bar(GRIP, -4, 4.6, -4, 7.6, 1, 0.6).bar(GRIP, 3, 4.6, 3, 7.6, 1, 0.6)
        .bar(GRIP, -4.5, 7.6, 3.5, 7.6, 1.2, 0.8).box(METAL, -4, -7, 2, -2.6, 2).box(GLOW, -5, 0.4, 4, 1.2, 2.8)),
    SNIPER("Sniper", Shot.HEAVY, 20, false, 2.2, 27, 4, 0x4C5A44, 0xFF4040, s -> handle(guard(s))
        .box(METAL, -4, 2.6, 7, 5, 0.9).plate(BODY, 1, -4, 4.6, -4, 1, 2, 3, 2, 1, 12, 3.4, 12, 1.8).plate(BODY, 1, -4, 4.8, -4, 1, -8, 4, -8, 0.8, -14, 5, -14, -1.4).rod(METAL, 7, 4, 25, 4, 0.55, 0.5)
        .box(METAL, 24.6, 3.1, 27, 4.9, 0.8).rod(METAL, -3, 7.4, 6, 7.4, 0.9, 0.9).rod(METAL, 6, 7.4, 8.4, 7.4, 0.9, 1.5).rod(GLOW, 8.4, 7.4, 8.5, 7.4, 1.2, 1.2).rod(METAL, -5, 7.4, -3, 7.4, 1.3, 0.9)
        .box(METAL, -1, 5, 0, 6.8, 0.4).box(METAL, 3.6, 5, 4.6, 6.8, 0.4).bar(METAL, -2, 3.8, -3, 2, 0.5, 1.4).box(METAL, 3.4, -1, 6.4, 1, 0.7)),
    SHOTGUN("Shotgun", Shot.SHOTGUN, 14, true, 2, 20, 4.6, 0x35383F, 0xFF5040, s -> handle(guard(s))
        .box(BODY, -4, 2, 6, 5.4, 1.1).rod(METAL, 6, 4.6, 20, 4.6, 0.8, 0.8).rod(METAL, 6, 2.9, 18, 2.9, 0.65, 0.65).rod(GRIP, 9, 2.9, 14, 2.9, 1.3, 1.3).plate(GRIP, 0.9, -4, 5, -4, 2, -8, 4, -8, 0.8, -13, 3.6, -13, -1.8)
        .box(GLOW, 19, 5.4, 19.5, 5.9, 0.2).box(METAL, 0, 3.4, 3.6, 4.8, 1.2)),
    DOUBLE_BARREL("Double Barrel", Shot.SHOTGUN, 12, false, 2.6, 19, 4.2, 0x7A7F88, 0xFFB030, s -> handle(guard(s))
        .rod(BODY, 4, 4.2, 19, 4.2, 0.85, 0.85, 0.85).rod(BODY, 4, 4.2, 19, 4.2, 0.85, 0.85, -0.85).box(METAL, -2, 1.6, 4, 5, 1.5).plate(GRIP, 1.3, 4, 3.4, 4, 1.8, 12, 3.4, 12, 2.2).plate(GRIP, 0.9, -2, 4.6, -2, 1.6, -6, 3.6, -6, 0.6, -12, 3, -12, -2)
        .bar(METAL, -1, 5, -2.2, 6, 0.6, 1).box(METAL, 18.4, 4.9, 18.9, 5.5, 0.2)),
    GRENADE_LAUNCHER("Grenade Launcher", Shot.CANNON, 14, false, 2.2, 15, 4, 0x56604C, 0xFFA030, s -> handle(guard(s))
        .rod(BODY, 8, 4, 15, 4, 1.5, 1.5).rod(METAL, 2.4, 3, 8, 3, 3, 3).box(BODY, -4, 1.8, 2.4, 5.2, 1).bar(GRIP, 10.5, 2.6, 10.5, -1.6, 1.6, 0.8).bar(METAL, -4, 4.4, -10, 4, 0.9, 0.6).bar(GRIP, -10.4, 5.6, -10.4, 0.4, 1.2, 0.9)
        .box(METAL, 11, 5.4, 11.7, 7.4, 0.3).rod(GLOW, 2.3, 4.8, 2.5, 4.8, 0.7, 0.7).box(METAL, -2, 5.2, 2, 5.8, 0.5)),
    ROCKET_LAUNCHER("Rocket Launcher", Shot.CANNON, 24, false, 3, 20, 5.6, 0x58634A, 0xFF5030, s -> handle(guard(s))
        .rod(BODY, -14, 5.6, 14, 5.6, 1.8, 1.8).rod(BODY, -17, 5.6, -14, 5.6, 2.8, 1.8).rod(METAL, 13, 5.6, 14.4, 5.6, 2.1, 2.1).rod(GLOW, 14.4, 5.6, 17, 5.6, 1.3, 2).rod(GLOW, 17, 5.6, 20, 5.6, 2, 0.2).bar(GRIP, 7, 4.2, 7, -0.6, 1.6, 0.8)
        .box(METAL, -1, 7.2, 3.4, 9.6, 0.7).box(METAL, 10, 7.2, 10.7, 9.2, 0.3).box(GRIP, -8, 2.6, -4, 4.2, 1.2).box(METAL, -2, 1.4, 3, 4.2, 0.9)),
    FLAMETHROWER("Flamethrower", Shot.FIRE, 4, true, 0.3, 20, 4, 0xA83A26, 0xFF9020, s -> handle(guard(s))
        .box(METAL, -5, 2, 6, 5, 1.2).rod(METAL, 6, 4, 18, 4, 0.8, 0.8).rod(METAL, 17, 4, 20, 4, 0.9, 1.6).rod(BODY, -3, -1.6, 7, -1.6, 2.2, 2.2).rod(METAL, 7, -1.6, 8.2, -1.6, 2.2, 0.7).rod(METAL, -4.2, -1.6, -3, -1.6, 0.7, 2.2)
        .bar(METAL, 8, -1.6, 10.6, 3.6, 0.6, 0.3).rod(GLOW, 19, 2, 20.4, 2.6, 0.4, 0.3).bar(METAL, 15, 3, 19, 2, 0.5, 0.3).bar(GRIP, 11.6, 3.2, 11.6, -0.8, 1.5, 0.7).box(BODY, -4, 5, 4, 6.4, 0.9)),
    HARPOON("Harpoon Gun", Shot.ARROW, 14, false, 1.6, 21, 4.6, 0x4A7A8C, 0xFFE060, s -> handle(guard(s))
        .rod(BODY, -6, 4, 11, 4, 1.2, 1.1).rod(METAL, 2, 4.8, 19, 4.8, 0.35, 0.35).sword(METAL, 0.5, 18, 6.4, 18, 3.2, 19, 5.8, 19, 3.8, 22, 4.9, 22, 4.7).bar(METAL, 8, 3, 8, 7.4, 0.8, 0.5).ring(METAL, 4.6, 0.6, 0.6, 2.2, 1)
        .bar(GRIP, -6, 4, -11, 2.4, 2.2, 0.8).box(GLOW, 10.6, 3, 11.2, 5, 1.3)),
    CROSSBOW("Heavy Crossbow", Shot.ARROW, 10, false, 1.3, 17, 4.6, 0x6A4A2E, 0xFF4040, s -> handle(guard(s))
        .plate(BODY, 1, -10, 4.4, -10, 0.6, -4, 4.6, -4, 1.6, 13, 4.2, 13, 2.4).box(METAL, 11, 2.2, -6.4, 12.4, 4, 6.4).box(METAL, 9.4, 2.6, -8, 11, 3.8, -6).box(METAL, 9.4, 2.6, 6, 11, 3.8, 8).box(GRIP, 2, 4.2, -0.15, 2.3, 4.5, 0.15)
        .rod(METAL, 2, 4.7, 15.4, 4.7, 0.3, 0.3).rod(GLOW, 15.4, 4.7, 17, 4.7, 0.7, 0.05).box(METAL, 1.2, 4.4, 2.2, 5.6, 0.5).rod(METAL, -3, 6.8, 4, 6.8, 0.8, 0.9).box(METAL, 0, 5, 0.8, 6.2, 0.3)),
    COMPOUND_BOW("Compound Bow", Shot.ARROW, 8, false, 0.8, 12, 1, 0x3E434B, 0x60FF80, s -> s
        .bar(GRIP, 0, -2.4, 0, 2.4, 1.8, 0.8).plate(BODY, 0.6, -0.9, 2.2, 1, 2.2, 0.4, 6, 2.4, 6, -0.6, 10, 1.2, 10.4, -4, 14, -2.8, 15).plate(BODY, 0.6, -0.9, -2.2, 1, -2.2, 0.4, -6, 2.4, -6, -0.6, -10, 1.2, -10.4, -4, -14, -2.8, -15)
        .ring(METAL, -3.8, 14.4, 0.4, 1.5, 0.4).ring(METAL, -3.8, -14.4, 0.4, 1.5, 0.4).bar(METAL, -5, 14.4, -5, -14.4, 0.2, 0.1).bar(METAL, -5, 1, 10, 1, 0.35, 0.2).sword(GLOW, 0.3, 10, 1.9, 10, 0.1, 12.4, 1.05, 12.4, 0.95)
        .box(METAL, 1.4, 3, 3.2, 3.5, 0.6)),
    RAY_BLASTER("Ray Blaster", Shot.LASER, 6, true, 1, 13, 4, 0xC94B3C, 0x60FF70, s -> handle(guard(s))
        .ball(BODY, 1, 4, 3.1).rod(BODY, 1, 4, 7, 4, 2.6, 1).ring(METAL, 7.4, 4, 0.5, 2.8, 0.4).ring(METAL, 9, 4, 0.5, 2.2, 0.35).ring(METAL, 10.4, 4, 0.5, 1.6, 0.3).rod(GLOW, 7, 4, 12, 4, 0.5, 0.5).ball(GLOW, 12.4, 4, 0.9)
        .plate(METAL, 0.4, -2, 5, -1, 3, -5, 8.4, -4.4, 5.6).box(GLOW, 0, 3, 2.4, 5, 3.1)),
    RAY_BLASTER_2("Ray Blaster MK2", Shot.LASER, 3, true, 1, 18, 4, 0xE0E4EA, 0x50C8FF, s -> handle(guard(s))
        .plate(BODY, 1.4, -6, 5.4, -6, 2.6, -2, 6.4, -2, 1.4, 7, 6, 7, 1.8, 11, 4.8, 11, 3).rod(METAL, 11, 4, 16, 4, 0.8, 0.6).ring(GLOW, 13, 4, 0.6, 1.9, 0.3).ring(GLOW, 15, 4, 0.5, 1.5, 0.3).ball(GLOW, 17, 4, 1).box(GLOW, -1, 3, 7, 4, 1.5)
        .plate(METAL, 0.3, -4, 6, -1, 6.4, -6, 9.4, -3, 7.6).box(METAL, 2, 6.2, 6, 7.4, 0.5)),
    LASER_PISTOL("Laser Pistol", Shot.LASER, 5, false, 0.7, 10.4, 3.6, 0xD8DCE2, 0xFF3050, s -> handle(guard(s))
        .plate(BODY, 1, -3, 5, -3, 2, 3, 5.6, 3, 1.4, 9, 4.4, 9, 2.4).box(GLOW, 0, 3, 8, 3.5, 1.1).rod(METAL, 9, 3.6, 10.4, 3.6, 0.7, 0.5).box(METAL, -2, 5, 2, 5.7, 0.4)),
    PLASMA_RIFLE("Plasma Rifle", Shot.LASER, 4, true, 1, 19, 4.4, 0x48506A, 0xB060FF, s -> handle(guard(s))
        .plate(BODY, 1.5, -10, 5.4, -10, 0, -6, 6, -6, 2, 4, 6.4, 4, 1.6, 10, 5.6, 10, 2.8).plate(BODY, 0.8, 9, 7, 9, 5.8, 17, 6, 17, 5.4).plate(BODY, 0.8, 9, 3, 9, 1.8, 17, 3.4, 17, 2.8).rod(GLOW, 9, 4.4, 15, 4.4, 0.9, 0.4)
        .rod(GLOW, 1, 4, 6, 4, 1.9, 1.9).ring(METAL, 1, 4, 1.5, 2.3, 2).box(METAL, -4, 6, 3, 7, 0.6)),
    RAILGUN("Railgun", Shot.THUNDER, 18, false, 2.4, 26, 4.4, 0x3A4454, 0x40E0FF, s -> handle(guard(s))
        .box(BODY, -7, 1.8, 7, 6.4, 1.5).box(METAL, 7, 5.4, 26, 6.6, 1).box(METAL, 7, 2.2, 26, 3.4, 1).box(GLOW, 7, 4.2, 25, 4.6, 0.3).box(BODY, 11, 1.8, 12.6, 7, 1.3).box(BODY, 17, 1.8, 18.6, 7, 1.3).box(BODY, 23, 1.8, 24.6, 7, 1.3)
        .box(GLOW, -5, 3.8, 5, 4.6, 1.6).plate(GRIP, 0.9, -7, 5.6, -7, 2.4, -13, 5, -13, 0.4).box(METAL, -2, 6.4, 4, 8.2, 0.7)),
    THUNDER_CANNON("Thunder Cannon", Shot.THUNDER, 16, true, 2.2, 20, 4.6, 0x5C4A80, 0xFFE850, s -> handle(guard(s))
        .box(BODY, -6, 1.6, 4, 7, 1.9).rod(BODY, 4, 4.6, 16, 4.6, 2.2, 1.8).rod(METAL, 16, 4.6, 18, 4.6, 2.6, 2.6).ring(GLOW, 7, 4.6, 1.8, 3, 0.4).ring(GLOW, 10, 4.6, 1.8, 2.9, 0.4).ring(GLOW, 13, 4.6, 1.7, 2.8, 0.4)
        .bar(GLOW, 18, 6.4, 20, 5, 0.5, 0.3).bar(GLOW, 18, 2.8, 20, 4.2, 0.5, 0.3).plate(GLOW, 2, -4, 6, -2.6, 6, -3, 4.2, -1, 4.4, -2.6, 2.2, -2.4, 2.2).bar(GRIP, 9, 2.4, 9, -1.4, 1.7, 0.9).box(METAL, -10, 3, -6, 5.6, 1.1)),
    THUNDERGUN("Thundergun", Shot.AIR, 15, false, 4, 18.4, 4.6, 0x4C5154, 0x62DCFF, s -> handle(guard(s))
        // The housing with its vents, the drum with its bands, and the wide mouth with a fan in front of the light.
        .box(BODY, -7, 1.4, 7, 7.4, 2.3).plate(BODY, 2, -7, 7.4, -7, 2, -9.4, 6.4, -9.4, 3).box(METAL, -5.6, 7.4, 6, 8.1, 1.7).rod(BODY, 7, 4.6, 14.6, 4.6, 3.3, 3.5).rod(METAL, 8.4, 4.6, 9.4, 4.6, 3.8, 3.8).rod(METAL, 11.2, 4.6, 12.2, 4.6, 3.9, 3.9)
        .rod(BODY, 14.6, 4.6, 17.4, 4.6, 3.5, 4.6).rod(METAL, 17.4, 4.6, 18.4, 4.6, 4.8, 4.6).rod(GLOW, 18.35, 4.6, 18.5, 4.6, 3.7, 3.7).box(METAL, 18.4, 4.2, -4.2, 18.8, 5, 4.2).box(METAL, 18.4, 0.4, -0.4, 18.8, 8.8, 0.4).rod(METAL, 18, 4.6, 19.4, 4.6, 1.3, 0.8)
        .box(GLOW, -5, 4.4, -4, 6.6, 2.4).box(GLOW, -2.8, 4.4, -1.8, 6.6, 2.4).box(GLOW, -0.6, 4.4, 0.4, 6.6, 2.4).ring(METAL, 4, 5, 0.9, 1.6, 2.5).box(GLOW, 3.4, 4.4, 4.6, 5.6, 2.4)
        // The cell on top, its clamps and the pipes to the drum.
        .rod(GLOW, -3.4, 9.4, 2.4, 9.4, 1.25, 1.25).rod(METAL, -4.6, 9.4, -3.4, 9.4, 1.6, 1.6).rod(METAL, 2.4, 9.4, 3.6, 9.4, 1.6, 1.6).box(METAL, -1, 8, 0, 10.9, 1.5)
        .rod(METAL, 3.6, 9.2, 8.8, 8, 0.45, 0.45, 1).rod(METAL, 3.6, 9.2, 8.8, 8, 0.45, 0.45, -1).rod(METAL, -8, 2.6, 8, 1.2, 0.5, 0.5, 2.4).rod(METAL, -8, 2.6, 8, 1.2, 0.5, 0.5, -2.4)
        // It is carried by its belly.
        .box(GRIP, 5.4, -0.4, 11, 1.2, 1.5).bar(GRIP, 6, 0, 5.4, 1.6, 1.2, 1.2)),
    FREEZE_RAY("Freeze Ray", Shot.LASER, 5, true, 0.6, 16, 4, 0x9ED4EC, 0xC0F6FF, s -> handle(guard(s))
        .rod(METAL, -5, 4, 6, 4, 1.7, 1.7).rod(GLOW, -3, 7, 4, 7, 1.4, 1.4).rod(METAL, 4, 7, 5, 7, 1.5, 1.5).rod(METAL, -4, 7, -3, 7, 1.5, 1.5).rod(BODY, 6, 4, 11, 4, 1.7, 2.4).sword(GLOW, 0.8, 11, 6.6, 11, 5, 16, 4.6, 16, 4.5)
        .sword(GLOW, 0.8, 11, 3, 11, 1.4, 16, 3.5, 16, 3.4).sword(GLOW, 0.7, 11, 4.6, 11, 3.4, 14, 4.1, 14, 3.9).bar(METAL, 2, 5, 2, 6, 0.8, 0.5)),
    // Blades.
    KNIFE("Knife", Shot.SWING, 7, false, 0.6, 0, 0, 0xC4C9D0, 0xFF5040, s -> s
        .bar(GRIP, 0, -3.6, 0, 2, 1.8, 0.6).box(METAL, -1.6, 2, 1.8, 2.8, 0.7).blade(BODY, 0.35, -1, 2.8, 1.2, 2.8, -1, 9, 1.4, 8, -0.4, 11, 1.2, 10, 0.9, 13, 0.9, 12.9).box(METAL, -1, -4.4, 1, -3.6, 0.7)),
    KARAMBIT("Karambit", Shot.SWING, 7, false, 0.6, 0, 0, 0xC4C9D0, 0xFF5040, s -> s
        .ring(METAL, -0.6, -5, 0.9, 1.9, 0.45).plate(GRIP, 0.6, -1.4, -3.4, 0.6, -3.6, -1.2, 0, 1.2, 0, -0.6, 3, 1.8, 2.6).blade(BODY, 0.4, -0.7, 3, 1.9, 2.6, 0, 6, 3, 4.6, 1.8, 8.6, 4.6, 6.2, 4.6, 10.2, 6.4, 7.2, 8.4, 10, 8.4, 8, 11.6, 7.8, 11.6, 7.7)
        .box(METAL, -0.9, 2.4, 2, 3, 0.65)),
    BUTTERFLY("Butterfly Knife", Shot.SWING, 6, false, 0.6, 0, 0, 0xC4C9D0, 0xFF5040, s -> s
        .bar(METAL, -0.8, 2.6, -1.6, -5, 1.2, 0.5).bar(METAL, 0.9, 2.6, 2.6, -4.6, 1.2, 0.5).bar(GRIP, -1, 1, -1.5, -3.8, 0.7, 0.6).bar(GRIP, 1.2, 1, 2.3, -3.4, 0.7, 0.6).blade(BODY, 0.35, -1, 2.6, 1.2, 2.6, -1, 8.6, 1.3, 9, 0.2, 12.4, 0.3, 12.5)
        .ring(METAL, -0.7, 2.6, 0.2, 0.6, 0.65).ring(METAL, 0.8, 2.6, 0.2, 0.6, 0.65)),
    DAGGER("Dagger", Shot.SWING, 6, false, 0.6, 0, 0, 0xB8BEC8, 0xC050FF, s -> s
        .rod(GRIP, 0, -3.4, 0, 1.6, 0.8, 0.8).ball(GLOW, 0, -4.2, 1.1).plate(METAL, 0.6, -3.2, 3.2, -2.6, 1.8, 0, 2.6, 0, 1.4, 3.2, 3.2, 2.6, 1.8).sword(BODY, 0.5, -1.5, 2.6, 1.5, 2.6, -1.3, 8, 1.3, 8, 0, 13.4, 0.1, 13.4)),
    KUNAI("Kunai", Shot.SWING, 5, false, 0.5, 0, 0, 0x60666F, 0xFF5040, s -> s
        .rod(GRIP, 0, -3, 0, 2, 0.6, 0.6).ring(METAL, 0, -4.4, 0.8, 1.5, 0.35).sword(BODY, 0.6, -0.5, 2, 0.5, 2, -2.2, 4.4, 2.2, 4.4, 0, 12.4, 0.1, 12.4).bar(GLOW, 0, -5.6, 2.4, -8.4, 0.8, 0.1)),
    MACHETE("Machete", Shot.SWING, 8, false, 0.6, 0, 0, 0xAEB4BC, 0xFF5040, s -> s
        .bar(GRIP, 0, -4, 0, 2.2, 1.9, 0.7).box(METAL, -1.2, 2.2, 1.6, 3, 0.8).blade(BODY, 0.35, -1.1, 3, 1.3, 3, -1.3, 10, 1.9, 10, -1.4, 15, 2.6, 15, 0.2, 18.4, 1.8, 17)),
    CLEAVER("Cleaver", Shot.SWING, 9, false, 0.7, 0, 0, 0xC8CCD2, 0xC02020, s -> s
        .bar(GRIP, 0, -4.4, 0, 2, 1.8, 0.7).blade(BODY, 0.35, -1, 2, 1, 2, -1.1, 3, 5.4, 3.2, -1.2, 12.4, 5.4, 12).ring(METAL, 0.4, 11, 0.5, 0.9, 0.4).box(METAL, -1, 1.4, 1, 2.2, 0.75)),
    KATANA("Katana", Shot.SWING, 9, false, 0.5, 0, 0, 0xCDD3DB, 0xFF5040, s -> s
        .rod(GRIP, 0.3, -7, 0, 2, 0.85, 0.85).box(METAL, -0.6, -7.8, 1.1, -7, 0.9).ring(METAL, 0, 2.3, 0, 0.5, 0.5).rod(METAL, 0, 2, 0, 2.7, 2, 2).blade(BODY, 0.4, -0.7, 2.7, 0.8, 2.7, -0.8, 10, 0.8, 10, -1.4, 17, 0.2, 17, -2.6, 24, -1, 23.4, -3, 25.6, -2.8, 25.5)
        .box(GLOW, -0.9, -3.6, 1, -3.1, 0.9).box(GLOW, -0.9, -1, 1, -0.5, 0.9)),
    LONGSWORD("Longsword", Shot.SWING, 10, false, 0.6, 0, 0, 0xC2C8D0, 0x60A0FF, s -> s
        .rod(GRIP, 0, -5, 0, 2, 0.8, 0.8).ball(METAL, 0, -5.9, 1.3).box(METAL, -4.6, 2, 4.6, 3.2, 0.8).box(GLOW, -0.7, 2.1, 0.7, 3.1, 1).sword(BODY, 0.5, -1.5, 3.2, 1.5, 3.2, -1.3, 17, 1.3, 17, 0, 21, 0.1, 21).box(METAL, -0.3, 3.2, 0.3, 13, 0.55)),
    GREATSWORD("Greatsword", Shot.HEAVY_SWING, 14, false, 1, 0, 0, 0x8E96A2, 0xFF6030, s -> s
        .rod(GRIP, 0, -7, 0, 2, 0.9, 0.9).ball(METAL, 0, -8, 1.4).plate(METAL, 1, -5.4, 4.4, -4.4, 2.2, 0, 3.4, 0, 1.6, 5.4, 4.4, 4.4, 2.2).sword(BODY, 0.8, -2.8, 3.4, 2.8, 3.4, -3, 20, 3, 20, 0, 26, 0.1, 26).box(GLOW, -0.5, 5, 0.5, 18, 0.85)),
    RAPIER("Rapier", Shot.SWING, 6, false, 0.4, 0, 0, 0xD4D8DE, 0xFFD060, s -> s
        .rod(GRIP, 0, -4, 0, 2, 0.7, 0.7).ball(METAL, 0, -4.6, 0.9).rod(METAL, 0, 2, 0, 3.2, 2.6, 1).ring(METAL, 1, -0.8, 2.5, 3, 0.25).box(METAL, -3.6, 2.6, 3.6, 3.1, 0.3).rod(BODY, 0, 3, 0, 23, 0.55, 0.1)),
    SCIMITAR("Scimitar", Shot.SWING, 9, false, 0.6, 0, 0, 0xD0C8B0, 0x40D0A0, s -> s
        .rod(GRIP, 0, -4, 0, 2, 0.8, 0.8).ball(GLOW, -0.4, -4.8, 1).box(METAL, -2.8, 2, 3, 2.9, 0.7).blade(BODY, 0.4, -1, 2.9, 1, 2.9, -0.8, 9, 1.8, 8, 0, 15, 4, 13, 2.6, 19.4, 6, 17, 7, 22, 7.1, 21.9)),
    SCISSOR("Serrated Sword", Shot.SWING, 9, false, 0.6, 0, 0, 0x7C828C, 0xFF3040, s -> s
        .rod(GRIP, 0, -5, 0, 2, 0.8, 0.8).box(METAL, -2.6, 2, 2.6, 3.1, 0.9).blade(BODY, 0.45, -1.4, 3.1, 1.2, 3.1, -1.4, 5, 2.6, 6.4, -1.4, 6.4, 1.3, 6.5, -1.4, 8.4, 2.6, 9.8, -1.4, 9.8, 1.3, 9.9, -1.4, 11.8, 2.6, 13.2, -1.4, 13.2, 1.3, 13.3, -1.4, 15.2, 2.5, 16.6, -1.2, 16.6, 1.2, 16.7, 0.2, 21, 0.3, 20.9)
        .box(GLOW, -1, 4, -0.5, 16, 0.5)),
    ENERGY_SWORD("Energy Sword", Shot.HUM, 8, false, 0.5, 0, 0, 0x9AA0AA, 0x50B0FF, s -> s
        .rod(BODY, 0, -5, 0, 2.4, 0.9, 0.9).rod(METAL, 0, 2.4, 0, 3.4, 1.2, 1).rod(GRIP, 0, -4, 0, 0, 1.05, 1.05).box(METAL, 0.8, 0.6, 1.3, 1.8, 0.3).rod(METAL, 0, -5.8, 0, -5, 1.1, 1.1).rod(GLOW, 0, 3.4, 0, 23, 0.75, 0.7).rod(GLOW, 0, 23, 0, 24, 0.7, 0.1)),
    DOUBLE_ENERGY_SWORD("Double Energy Sword", Shot.HUM, 8, false, 0.5, 0, 0, 0x50555E, 0xFF3030, s -> s
        .rod(BODY, 0, -4.4, 0, 4.4, 0.9, 0.9).rod(GRIP, 0, -2, 0, 2, 1.1, 1.1).rod(METAL, 0, 4.4, 0, 5.2, 1.2, 1).rod(METAL, 0, -5.2, 0, -4.4, 1, 1.2).rod(GLOW, 0, 5.2, 0, 21, 0.75, 0.7).rod(GLOW, 0, -21, 0, -5.2, 0.7, 0.75).rod(GLOW, 0, 21, 0, 22, 0.7, 0.1).rod(GLOW, 0, -22, 0, -21, 0.1, 0.7)),
    CHAINSAW("Chainsaw", Shot.SAW, 8, true, 0.5, 0, 0, 0xD86A20, 0xFFC040, s -> chain(s)
        .box(BODY, -3, 0, 3, 7, 2).bar(GRIP, -3.2, -2.6, 3.2, -2.6, 1.2, 0.8).bar(GRIP, -3.4, -3, -3, 2, 1, 0.8).bar(GRIP, 3.4, -3, 3, 2, 1, 0.8).plate(METAL, 0.35, -1.7, 7, 1.7, 7, -1.7, 22, 1.7, 22, -0.8, 23.6, 0.8, 23.6).box(METAL, -2, 2, 2, 5, 2.2).box(GLOW, -2.4, 5.6, 2.4, 6.2, 2.1)),
    CLAWS("Claws", Shot.SWING, 5, false, 0.5, 0, 0, 0xC4C9D0, 0xFF5040, s -> claws(s)
        .box(GRIP, -1.4, -4, -1.6, 1.4, 1.6, 1.6).box(METAL, -1.7, 1, -1.9, 1.7, 2.4, 1.9).box(GLOW, 1.2, -2, -1, 1.5, 0.4, 1)),
    // On a pole.
    SCYTHE("Scythe", Shot.HEAVY_SWING, 12, false, 0.8, 0, 0, 0xB4BAC4, 0xA050FF, s -> s
        .rod(GRIP, 0, -10, 0, 17, 0.7, 0.7).rod(METAL, 0, 15.4, 0, 18.6, 1.1, 1.1).blade(BODY, 0.45, -1, 18.4, -1, 15.6, 3, 19.4, 3.4, 16.4, 8, 18.6, 7.6, 15.8, 12, 15.4, 11, 13.4, 14.6, 10.6, 14.5, 10.5).box(METAL, -1, -10.8, 1, -10, 1).box(GLOW, -0.9, 13.6, 0.9, 14.2, 0.9).bar(GRIP, 0, 3, 2.4, 3.6, 0.9, 0.5)),
    REAPER("Reaper Scythe", Shot.HEAVY_SWING, 12, false, 0.8, 0, 0, 0x3A3644, 0x50FFC0, s -> s
        .rod(GRIP, 0, -10, 0.6, 4, 0.7, 0.7).rod(GRIP, 0.6, 4, -0.4, 17, 0.7, 0.8).ball(METAL, -0.4, 17.4, 2).ball(GLOW, 0.9, 17.8, 0.8).blade(BODY, 0.5, 0, 20, 0.4, 16, 5, 21.4, 5, 17.6, 10.4, 19.4, 9.4, 16.2, 14, 15, 12.6, 13, 15.6, 9, 15.4, 9)
        .blade(GLOW, 0.52, 0.4, 16.4, 0.4, 15.8, 5, 17.9, 5, 17.3, 9.5, 16.5, 9.3, 15.9, 12.8, 13.2, 12.5, 12.8).blade(BODY, 0.4, -1.6, 19, -1.6, 16.4, -5.4, 19.6, -5.3, 19.4)),
    SICKLE("Sickle", Shot.SWING, 7, false, 0.6, 0, 0, 0xB4BAC4, 0x80D040, s -> s
        .rod(GRIP, 0, -4, 0, 4, 0.8, 0.8).rod(METAL, 0, 4, 0, 5, 1, 0.9).blade(BODY, 0.35, -0.8, 5, 0.6, 5, -1.4, 9, 0.6, 8.6, 0.6, 13, 2, 11.4, 5, 14.6, 5, 12.4, 9, 12.4, 8.2, 11, 10.6, 8.4, 10.5, 8.4)),
    SPEAR("Spear", Shot.SWING, 9, false, 0.7, 0, 0, 0xC2C8D0, 0xFF5040, s -> s
        .rod(GRIP, 0, -12, 0, 15, 0.6, 0.6).rod(METAL, 0, 14, 0, 16, 1, 0.8).sword(BODY, 0.6, -0.6, 16, 0.6, 16, -2, 18.4, 2, 18.4, 0, 25, 0.1, 25).bar(GLOW, 0.3, 14, 2.4, 9.4, 1.2, 0.15).rod(METAL, 0, -13, 0, -12, 0.3, 0.8)),
    TRIDENT("Trident", Shot.SWING, 10, false, 0.8, 0, 0, 0x4FA39A, 0x80FFF0, s -> s
        .rod(GRIP, 0, -12, 0, 13, 0.6, 0.6).plate(BODY, 0.6, -4.4, 15, -4.4, 13.6, 0, 14.4, 0, 12.6, 4.4, 15, 4.4, 13.6).sword(BODY, 0.5, -5, 14.4, -3.6, 14.4, -4.9, 20, -3.9, 20, -4.5, 22.6, -4.4, 22.6).sword(BODY, 0.5, 3.6, 14.4, 5, 14.4, 3.9, 20, 4.9, 20, 4.4, 22.6, 4.5, 22.6)
        .sword(BODY, 0.6, -0.8, 14, 0.8, 14, -0.7, 21, 0.7, 21, 0, 25, 0.1, 25).ball(GLOW, 0, 13.6, 1.1)),
    HALBERD("Halberd", Shot.HEAVY_SWING, 12, false, 0.8, 0, 0, 0xAEB4BE, 0xFFC040, s -> s
        .rod(GRIP, 0, -12, 0, 17, 0.65, 0.65).rod(METAL, 0, 11, 0, 18, 1, 0.9).blade(BODY, 0.45, 0.6, 12.4, 4.6, 10.4, 0.6, 14, 5.8, 14, 0.6, 15.6, 4.6, 17.6).sword(BODY, 0.5, -1, 18, 1, 18, 0, 25, 0.1, 25).blade(BODY, 0.45, -0.6, 15, -0.6, 13, -4.6, 12.4, -4.5, 12.3).box(GLOW, -0.95, 13.6, 0.95, 14.4, 0.95)),
    // Heavy ones.
    BATTLE_AXE("Battle Axe", Shot.HEAVY_SWING, 12, false, 0.9, 0, 0, 0xAEB4BE, 0xFF5040, s -> s
        .rod(GRIP, 0, -6, 0, 15, 0.8, 0.8).box(METAL, -1.4, 10.4, 1.4, 14.6, 1.2).blade(BODY, 0.8, 1.2, 11, 4.4, 8, 1.2, 12.4, 6.6, 12.4, 1.2, 14, 4.8, 17.4).box(METAL, -2.8, 11.4, -1.4, 13.6, 0.9).box(METAL, -1, -7, 1, -6, 1).box(GLOW, -0.9, 9.2, 0.9, 9.8, 0.9)),
    DOUBLE_AXE("Double Axe", Shot.HEAVY_SWING, 13, false, 1, 0, 0, 0x99A0AC, 0xFF6030, s -> s
        .rod(GRIP, 0, -7, 0, 16, 0.8, 0.8).box(METAL, -1.3, 10, 1.3, 15, 1.2).blade(BODY, 0.8, 1, 10.6, 5, 7.4, 1, 12.5, 7.2, 12.5, 1, 14.4, 5, 17.6).blade(BODY, 0.8, -1, 10.6, -5, 7.4, -1, 12.5, -7.2, 12.5, -1, 14.4, -5, 17.6).sword(METAL, 0.5, -0.9, 16, 0.9, 16, 0, 20, 0.1, 20).ball(GLOW, 0, 12.5, 1.5)),
    WAR_HAMMER("War Hammer", Shot.BONK, 14, false, 1.2, 0, 0, 0x7E858F, 0xFFC040, s -> s
        .rod(GRIP, 0, -7, 0, 13, 0.9, 0.9).box(BODY, -5.4, 12, 5.4, 18, 2.6).box(METAL, -6.2, 11.4, -4.6, 18.6, 3).box(METAL, 4.6, 11.4, 6.2, 18.6, 3).box(GLOW, -2, 14, 2, 16, 2.7).box(METAL, -1.1, -8, 1.1, -7, 1.1).box(METAL, -1.3, 11, 1.3, 12, 1.3)),
    MACE("Mace", Shot.BONK, 11, false, 0.9, 0, 0, 0x8A919B, 0xFF5040, s -> flanges(s)
        .rod(GRIP, 0, -5, 0, 10, 0.8, 0.8).ball(BODY, 0, 13, 2).rod(METAL, 0, 15, 0, 18, 0.9, 0.1).rod(METAL, 0, 9, 0, 11, 1.2, 1.2).ball(METAL, 0, -5.6, 1.1)),
    FLAIL("Flail", Shot.BONK, 11, false, 0.9, 0, 0, 0x777E88, 0xFF5040, s -> spikes(flail(s), 6.5, 9.4)
        .ring(METAL, 1, 12, 0.5, 0.9, 0.25).ring(METAL, 2.5, 12.8, 0.5, 0.9, 0.25).ring(METAL, 4, 12.8, 0.5, 0.9, 0.25).ring(METAL, 5.4, 12.2, 0.5, 0.9, 0.25).ball(BODY, 6.5, 9.4, 2.4)),
    NUNCHUCKS("Nunchucks", Shot.SWING, 7, false, 0.5, 0, 0, 0x6A4226, 0xFFC040, s -> nunchuck(s)
        .ring(METAL, 0.6, 6.4, 0.4, 0.75, 0.2).ring(METAL, 1.8, 7.2, 0.4, 0.75, 0.2).ring(METAL, 3.2, 7.4, 0.4, 0.75, 0.2).ring(METAL, 4.5, 6.8, 0.4, 0.75, 0.2).rod(BODY, 5.2, 5.6, 7.6, -4, 0.8, 0.95).rod(METAL, 5, 6, 5.3, 5, 1, 1)),
    BAT("Baseball Bat", Shot.BONK, 10, false, 0.8, 0, 0, 0xB98A54, 0xFF5040, s -> s
        .rod(GRIP, 0, -5, 0, 1, 0.7, 0.75).rod(METAL, 0, -5.8, 0, -5, 1.2, 1.1).rod(BODY, 0, 1, 0, 9, 0.75, 1.4).rod(BODY, 0, 9, 0, 17, 1.4, 1.7).rod(BODY, 0, 17, 0, 18, 1.7, 1)),
    SPIKED_BAT("Spiked Bat", Shot.BONK, 10, false, 0.8, 0, 0, 0x8C6238, 0xC02020, s -> nails(s)
        .rod(GRIP, 0, -5, 0, 1, 0.7, 0.75).rod(METAL, 0, -5.8, 0, -5, 1.2, 1.1).rod(BODY, 0, 1, 0, 9, 0.75, 1.4).rod(BODY, 0, 9, 0, 17, 1.4, 1.7).rod(BODY, 0, 17, 0, 18, 1.7, 1).ring(METAL, 0, 9, 0, 0.1, 1.5)),
    CROWBAR("Crowbar", Shot.BONK, 9, false, 0.7, 0, 0, 0xB02A24, 0xFF5040, s -> s
        .rod(BODY, 0, -7, 0, 14, 0.65, 0.65).plate(BODY, 0.6, -0.65, 14, 0.65, 14, 0, 16.6, 1, 15.4, 2.2, 17.4, 2.2, 16, 4.4, 16.4, 3.8, 15.4).sword(METAL, 0.5, 4.3, 16.6, 3.6, 15.2, 6, 14.4, 5.6, 14).bar(METAL, 0, -7, 1, -9, 1.2, 0.4)),
    // For fun.
    FRYING_PAN("Frying Pan", Shot.BONK, 9, false, 0.9, 0, 0, 0x3A3C40, 0xFFD040, s -> s
        .rod(GRIP, 0, -4, 0, 5, 0.8, 0.7).bar(METAL, 0, 4, 0, 8, 1, 0.4).ring(BODY, 0, 13, 0, 5, 0.3).ring(BODY, 0, 13, 4.6, 5.3, 1).ring(METAL, 0, -4.6, 0.4, 0.9, 0.3)),
    GUITAR("Electric Guitar", Shot.TWANG, 8, false, 0.8, 0, 0, 0xC42A34, 0xFFE060, s -> s
        .box(GRIP, -0.9, 1, 0.9, 16, 0.5).plate(METAL, 0.4, -1.2, 16, 1.2, 16, -1.8, 20, 1.4, 19).plate(BODY, 0.9, -2.4, 4, 2.4, 3, -3, 0, 2.6, 0, -4.4, -4, 4.4, -4, -4.2, -7, 4.2, -7, -2, -8.6, 2, -8.6).sword(BODY, 0.9, -4, 6, -2.4, 3, -3, 3, -2.4, 1.4)
        .sword(BODY, 0.9, 2.4, 3, 4, 5, 2.4, 1.4, 3, 2).box(METAL, -1.5, -2.4, 1.5, -1.4, 1.1).box(METAL, -1.5, -5.4, 1.5, -4.4, 1.1).box(GLOW, -0.5, -6, -0.4, 19, 0.6).box(GLOW, 0.1, -6, 0.2, 19, 0.6).box(GLOW, 0.6, -6, 0.7, 18, 0.6)),
    LOLLIPOP("Lollipop", Shot.BONK, 9, false, 0.7, 0, 0, 0xFF6FA8, 0xFFF0F8, s -> s
        .rod(METAL, 0, -7, 0, 9, 0.5, 0.5).ring(BODY, 0, 13.4, 0, 4.8, 0.9).ring(GLOW, 0, 13.4, 3.6, 4.2, 1).ring(GLOW, 0, 13.4, 2.1, 2.7, 1).ring(GLOW, 0, 13.4, 0.2, 1, 1).plate(GRIP, 0.3, -2.4, 8.8, -2.4, 6.4, 0, 7.8, 0, 7.4, 2.4, 8.8, 2.4, 6.4)),
    SWORDFISH("Swordfish", Shot.SPLASH, 9, false, 0.7, 0, 0, 0x4F86B8, 0xE8F4FF, s -> s
        .sword(BODY, 1.5, -0.5, -4, 0.5, -4, -2, 0, 2, 0, -2.6, 5, 2.6, 5, -1.6, 10, 1.6, 10, -0.5, 12.6, 0.5, 12.6).rod(METAL, 0, 12, 0, 23, 0.5, 0.06).sword(BODY, 0.4, -0.5, -4, 0.5, -4, -3.8, -8, 3.8, -8).blade(BODY, 0.3, -2.2, 1, -2.2, 6.4, -5.4, 2, -5, 3).ball(GLOW, 0, 9, 1.35).box(GRIP, -0.5, 8.6, 0.5, 9.4, 1.4)),
    CANDY_CANE("Candy Cane", Shot.BONK, 9, false, 0.7, 0, 0, 0xF0F0F0, 0xE02030, s -> cane(s)),
    // Magic.
    STAFF("Magic Staff", Shot.MAGIC, 8, false, 0.6, 0, 19, 0x6B4A30, 0x70C0FF, s -> s
        .rod(BODY, 0, -12, 0.4, 2, 0.6, 0.7).rod(BODY, 0.4, 2, 0, 14, 0.7, 0.8).plate(BODY, 0.6, -0.8, 13, 0.8, 13, -3.4, 16, -1.8, 15.4, -3.8, 20, -2.6, 19.4, -1.4, 23, -1, 22).plate(BODY, 0.6, -0.8, 13, 0.8, 13, 1.8, 15.4, 3.4, 16, 2.6, 19.4, 3.8, 20, 1, 22, 1.4, 23)
        .ball(GLOW, 0, 18, 1.8).rod(METAL, 0, 11.6, 0, 12.6, 1.1, 1.1).rod(METAL, 0, -13, 0, -12, 0.4, 0.9)),
    CRYSTAL_STAFF("Crystal Staff", Shot.MAGIC, 8, false, 0.6, 0, 20, 0xC8CCD6, 0xFF70E0, s -> s
        .rod(BODY, 0, -12, 0, 13, 0.55, 0.55).ring(METAL, 0, 18, 3.6, 4.4, 0.4).sword(GLOW, 1.2, -0.1, 14.4, 0.1, 14.4, -1.8, 18, 1.8, 18, -0.1, 22.4, 0.1, 22.4).rod(METAL, 0, 12.4, 0, 14, 1.2, 0.7).sword(METAL, 0.4, -4.4, 17, -4.4, 19, -7.4, 19.8, -7.4, 20).sword(METAL, 0.4, 4.4, 17, 4.4, 19, 7.4, 19.8, 7.4, 20)),
    WAND("Wand", Shot.MAGIC, 6, false, 0.4, 0, 11, 0x4A3424, 0xFFE070, s -> s
        .rod(GRIP, 0, -4, 0, 1, 0.8, 0.7).rod(METAL, 0, 1, 0, 1.8, 1, 0.9).rod(BODY, 0, 1.8, 0, 10, 0.6, 0.35).ball(GLOW, 0, 10.8, 0.9).ball(METAL, 0, -4.4, 0.9)),
    STAR_WAND("Star Wand", Shot.MAGIC, 6, false, 0.4, 0, 14, 0xFFB6DA, 0xFFE860, s -> star(s)
        .rod(BODY, 0, -6, 0, 10, 0.55, 0.55).ball(GRIP, 0, -6.4, 0.9).plate(GRIP, 0.3, -2.6, 10.4, -2.6, 8, 0, 9.4, 0, 9, 2.6, 10.4, 2.6, 8));

    private record Layer(Supplier<SoundEvent> sound, float volume, float pitch) {
        /** Some of them are found by a holder. */
        static Layer of(Holder<SoundEvent> sound, double volume, double pitch) {
            return new Layer(sound::value, (float) volume, (float) pitch);
        }

        static Layer of(SoundEvent sound, double volume, double pitch) {
            return new Layer(() -> sound, (float) volume, (float) pitch);
        }
    }

    /** How it sounds, out of sounds of the game. */
    enum Shot {
        LIGHT(true, Layer.of(SoundEvents.FIREWORK_ROCKET_BLAST, 0.8, 1.6), Layer.of(SoundEvents.GENERIC_EXPLODE, 0.12, 2)),
        RIFLE(true, Layer.of(SoundEvents.FIREWORK_ROCKET_BLAST, 0.9, 1.1), Layer.of(SoundEvents.GENERIC_EXPLODE, 0.16, 1.9)),
        HEAVY(true, Layer.of(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1, 1.1), Layer.of(SoundEvents.GENERIC_EXPLODE, 0.3, 1.6)),
        SHOTGUN(true, Layer.of(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1, 0.8), Layer.of(SoundEvents.GENERIC_EXPLODE, 0.35, 1.8)),
        CANNON(true, Layer.of(SoundEvents.GENERIC_EXPLODE, 0.45, 1.1), Layer.of(SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8, 0.7)),
        ARROW(true, Layer.of(SoundEvents.CROSSBOW_SHOOT, 0.9, 1.1)),
        LASER(true, Layer.of(SoundEvents.NOTE_BLOCK_BIT, 0.5, 2), Layer.of(SoundEvents.BLAZE_SHOOT, 0.25, 2)),
        THUNDER(true, Layer.of(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6, 1.5), Layer.of(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.2, 1.6)),
        AIR(true, Layer.of(SoundEvents.GENERIC_EXPLODE, 0.5, 0.55), Layer.of(SoundEvents.WARDEN_SONIC_BOOM, 0.45, 1.25), Layer.of(SoundEvents.WIND_CHARGE_BURST, 1, 0.6)),
        FIRE(true, Layer.of(SoundEvents.FIRECHARGE_USE, 0.3, 1.2)),
        MAGIC(true, Layer.of(SoundEvents.EVOKER_CAST_SPELL, 0.4, 1.6), Layer.of(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9, 1.3)),
        SWING(false, Layer.of(SoundEvents.PLAYER_ATTACK_SWEEP, 0.7, 1.5)),
        HEAVY_SWING(false, Layer.of(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8, 0.8)),
        HUM(false, Layer.of(SoundEvents.BEACON_POWER_SELECT, 0.25, 2), Layer.of(SoundEvents.PLAYER_ATTACK_SWEEP, 0.4, 0.6)),
        SAW(false, Layer.of(SoundEvents.GRINDSTONE_USE, 0.3, 1.9)),
        BONK(false, Layer.of(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.7, 0.8), Layer.of(SoundEvents.PLAYER_ATTACK_SWEEP, 0.4, 0.9)),
        TWANG(false, Layer.of(SoundEvents.NOTE_BLOCK_GUITAR, 1, 0.8), Layer.of(SoundEvents.NOTE_BLOCK_GUITAR, 1, 1.2)),
        SPLASH(false, Layer.of(SoundEvents.PLAYER_ATTACK_SWEEP, 0.5, 1), Layer.of(SoundEvents.COD_FLOP, 1, 0.9));

        /** Something flies out of it, and it kicks. */
        final boolean shoots;
        private final List<Layer> layers;

        Shot(boolean shoots, Layer... layers) {
            this.shoots = shoots;
            this.layers = List.of(layers);
        }

        interface Player {
            void play(SoundEvent sound, float volume, float pitch);
        }

        void play(Player player) {
            for (Layer layer : layers) player.play(layer.sound.get(), layer.volume, layer.pitch);
        }
    }

    final String label;
    final Shot shot;
    /** Ticks from one shot to the next, and whether it goes on while you hold the button. */
    final int delay;
    final boolean auto;
    final float recoil;
    /** Where the shots come out. */
    final Vector3f muzzle;
    /** The colours of its own. */
    final int tone;
    final int glow;
    private final Supplier<Shape> shape;
    private final Supplier<List<Shape.Quad>> quads;

    Weapon(String label, Shot shot, int delay, boolean auto, double recoil, double x, double y, int tone, int glow, Consumer<Shape> build) {
        this.label = label;
        this.shot = shot;
        this.delay = delay;
        this.auto = auto;
        this.recoil = (float) recoil;
        muzzle = new Vector3f((float) x, (float) y, 0);
        this.tone = Stage.bright(0xFF000000 | tone, 1.3f);
        this.glow = 0xFF000000 | glow;
        shape = Suppliers.memoize(() -> {
            Shape made = new Shape();
            build.accept(made);
            return made;
        });
        quads = Suppliers.memoize(() -> shape.get().quads());
    }

    /** It points ahead and not up. */
    boolean isGun() {
        return shot.shoots && shot != Shot.MAGIC;
    }

    /** Where the other hand takes it, or null when one is enough. */
    Vector3f support() {
        if (isGun()) return Motion.isHandgun(this) ? null : new Vector3f(Math.min(9, shape().most.x / 2), 1, 0);
        return shot == Shot.HEAVY_SWING || Motion.isPole(this) ? new Vector3f(0, -5, 0) : null;
    }

    Shape shape() {
        return shape.get();
    }

    List<Shape.Quad> quads() {
        return quads.get();
    }

    static Weapon named(String label) {
        for (Weapon weapon : values()) if (weapon.label.equalsIgnoreCase(label)) return weapon;
        return null;
    }

    // What many have, or what there is many times.

    private static Shape handle(Shape s) {
        return s.plate(GRIP, 0.7, -1.7, 1.6, 1.3, 1.6, -2.4, -1.6, 0.4, -1.4, -3.2, -4.2, -0.4, -4.2);
    }

    private static Shape guard(Shape s) {
        return s.box(METAL, 1, -0.9, 4, -0.5, 0.35).box(METAL, 3.6, -0.9, 4, 1.4, 0.35).bar(METAL, 1.9, 1.4, 2.3, -0.1, 0.4, 0.2);
    }

    private static Shape minigun(Shape s) {
        for (int i = 0; i < 6; i++) s.rod(METAL, 7, 1 + 1.7 * Math.sin(i * Math.PI / 3), 25, 1 + 1.7 * Math.sin(i * Math.PI / 3), 0.55, 0.55, 1.7 * Math.cos(i * Math.PI / 3));
        return s;
    }

    private static Shape chain(Shape s) {
        for (int i = 0; i < 9; i++) s.box(METAL, -2.3, 7.6 + i * 1.7, -1.7, 8.5 + i * 1.7, 0.45).box(METAL, 1.7, 7.6 + i * 1.7, 2.3, 8.5 + i * 1.7, 0.45);
        return s;
    }

    private static Shape claws(Shape s) {
        for (int i = -1; i <= 1; i++) for (int k = 0; k < 4; k++) s.box(BODY, 0.2 + k * k * 0.25, 2 + k * 2.6, i * 1.3 - 0.35 + k * 0.05, 1.5 + k * k * 0.25 - k * 0.2, 4.7 + k * 2.6, i * 1.3 + 0.35 - k * 0.05);
        return s;
    }

    private static Shape flanges(Shape s) {
        return s.sword(BODY, 0.5, -1, 9.8, 1, 9.8, -3.6, 13, 3.6, 13, -1, 16.2, 1, 16.2).box(BODY, -0.4, 10.4, -3, 0.4, 15.6, 3);
    }

    // What you hold of a weapon with a chain.
    static Shape flail(Shape s) {
        return s.rod(GRIP, 0, -5, 0, 10, 0.8, 0.8).rod(METAL, 0, 10, 0, 11, 1.1, 1);
    }

    static Shape nunchuck(Shape s) {
        return s.rod(BODY, 0, -5, 0, 5, 0.95, 0.8).rod(METAL, 0, 4.4, 0, 5.6, 1, 1).box(GLOW, -1, -3.6, 1, -3, 1);
    }

    static Shape spikes(Shape s, double x, double y) {
        for (int i = 0; i < 8; i++) s.rod(METAL, x + 2.1 * Math.cos(i * Math.PI / 4), y + 2.1 * Math.sin(i * Math.PI / 4), x + 4 * Math.cos(i * Math.PI / 4), y + 4 * Math.sin(i * Math.PI / 4), 0.6, 0.05);
        return s.box(METAL, x - 0.4, y - 0.4, -3.4, x + 0.4, y + 0.4, 3.4);
    }

    private static Shape nails(Shape s) {
        for (int i = 0; i < 5; i++) s.bar(METAL, i % 2 == 0 ? 1 : -1, 8.6 + i * 1.9, i % 2 == 0 ? 3.4 : -3.4, 9.2 + i * 1.9, 0.35, 0.15).box(METAL, -0.15, 9 + i * 1.8, -2.9, 0.15, 9.3 + i * 1.8, 2.9);
        return s;
    }

    private static Shape cane(Shape s) {
        for (int i = 0; i < 10; i++) s.rod(i % 2 == 0 ? BODY : GLOW, 0, -7 + i * 2, 0, -5 + i * 2, 1, 1);
        for (int i = 0; i < 6; i++) {
            double from = Math.PI - i * Math.PI / 5;
            double to = Math.PI - (i + 1) * Math.PI / 5;
            s.rod(i % 2 == 0 ? BODY : GLOW, 3 + 3 * Math.cos(from), 13 + 3 * Math.sin(from), 3 + 3 * Math.cos(to), 13 + 3 * Math.sin(to), 1, 1);
        }
        return s;
    }

    private static Shape star(Shape s) {
        for (int i = 0; i < 5; i++) {
            double turn = Math.PI / 2 + i * Math.PI * 0.4;
            s.sword(GLOW, 1, 1.5 * Math.cos(turn + 0.63), 13.6 + 1.5 * Math.sin(turn + 0.63), 1.5 * Math.cos(turn - 0.63), 13.6 + 1.5 * Math.sin(turn - 0.63), 4.2 * Math.cos(turn), 13.6 + 4.2 * Math.sin(turn), 4.25 * Math.cos(turn), 13.6 + 4.25 * Math.sin(turn));
        }
        return s.ball(GLOW, 0, 13.6, 1.3);
    }
}
