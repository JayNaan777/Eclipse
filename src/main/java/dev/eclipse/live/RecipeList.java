package dev.eclipse.live;

/** What DragSim's items are made of, from its /recipe and /forge menus: the item, how many it makes, and the parts. Code and not a file, because a live update only brings code. */
final class RecipeList {
    static final String ALL = """
        Abyssal Mace=1=1 Crystal Mace Head,8 Brine Core,1 Tidebrand
        Abyssalite Mixture=1=6 Fine Abyssalite,1 Flawless Abyssalite,2 Refined Obsidian
        Abyssalwalker Boots=1=4 Fine Abyssalite,8 Rift Coagulant
        Abyssalwalker Chestplate=1=8 Fine Voidglass,8 Rift Coagulant
        Abyssalwalker Helmet=1=5 Fine Umbrite,8 Rift Coagulant
        Abyssalwalker Leggings=1=7 Fine Fractalite,8 Rift Coagulant
        Abyssreaver=1=2 Worldshard,32 Rift Coagulant,1 Voidfang Cleaver,16 Cystblob,4 End Sludgestone
        Aegis Plating=1=4 Golden Fleece,1 Gorgon Scale,16 Laurel Leaf
        Ambrosia=1=2 Gorgon Scale,1 Phoenix Feather,48 Laurel Leaf
        Amethyst Boots=1=32 Fine Amethyst,1 Crying Obsidian Boots
        Amethyst Chestplate=1=64 Fine Amethyst,1 Crying Obsidian Chestplate
        Amethyst Fuel Tank=1=10 Amethyst Mixture,1 Obsidian-Infused Fuel Tank,4 Obsidian Plate
        Amethyst Gauntlet=1=8 Fine Amethyst,16 Refined Obsidian
        Amethyst Geode=1=16 Flawed Amethyst,64 Enchanted End Stone
        Amethyst Helmet=1=40 Fine Amethyst,1 Crying Obsidian Helmet
        Amethyst Jewel=1=16 Flawed Amethyst,4 Refined Obsidian
        Amethyst Leggings=1=56 Fine Amethyst,1 Crying Obsidian Leggings
        Amethyst Mixture=1=16 Flawed Amethyst,32 Enchanted Obsidian
        Amethyst-Polished Engine=1=5 Drill Motor,4 Obsidian Plate,1 Obsidian-Plated Engine,1 Fine Amethyst
        Anchorbreaker=1=1 Riftstring,1 Runaan's Bow,32 Null Atom
        Apocalypse=1=1 Judgement Core,64 Cystblob,1 Rift Apex,2 Mysterious Handle,1 Riftspirit
        Arcane Artifact=1=100 Arcane Dragon Fragment,7 Ancestral Scale,2 Arcane Heart,1 Arcane Ring
        Arcane Dragon Boots=1=48 Arcane Dragon Fragment
        Arcane Dragon Chestplate=1=96 Arcane Dragon Fragment
        Arcane Dragon Helmet=1=60 Arcane Dragon Fragment
        Arcane Dragon Leggings=1=84 Arcane Dragon Fragment
        Arcane Ring=1=48 Arcane Dragon Fragment,5 Ancestral Scale,2 Arcane Heart,1 Arcane Talisman
        Arcane Talisman=1=48 Arcane Dragon Fragment
        Argonaut Boots=1=4 Laurel Wreath,4 Gorgon Scale,3 Fleece Spool,4 Phoenix Feather,2 Scale Bundle
        Argonaut Chestplate=1=8 Laurel Wreath,7 Fleece Spool,8 Phoenix Feather,5 Scale Bundle
        Argonaut Helmet=1=5 Laurel Wreath,5 Phoenix Feather,4 Fleece Spool,3 Scale Bundle
        Argonaut Leggings=1=7 Laurel Wreath,7 Phoenix Feather,6 Fleece Spool,4 Scale Bundle
        Aspect of the Draconic=1=80 Berserk Dragon Fragment,1 Berserk Fang,5 Ancestral Scale,1 Aspect of the Dragons,1 Dragon Claw
        Aspect of the Void=1=32 Null Ovoid,1 Aspect of the End
        Astraea=1=6 Jolly Pink Rock,1 Giant's Core,1 Necron's Blade (Unrefined),1 Warden Core
        Astralite=1=4 Dimensional Core,2 Rift Crystal
        Atomsplit Katana=1=144 Null Ovoid,32 Null Atom,1 Vorpal Katana
        Average Greed=1=2 Golden Droplet,1 Low Greed
        Axe of the Shredded=1=128 Revenant Viscera,4 Shard of the Shredded,1 Reaper Falchion
        Barbed Gaff=1=1 Gaffpole,1 Enchanted Inkscale,1 Enchanted Bloom Pearl,64 Sunken Scrap,1 Squatter Shell,1 Lantern Bulb
        Bejeweled Handle=1=4 Enchanted Obsidian
        Berserk Artifact=1=100 Berserk Dragon Fragment,7 Ancestral Scale,2 Berserk Fang,1 Berserk Ring
        Berserk Dragon Boots=1=48 Berserk Dragon Fragment
        Berserk Dragon Chestplate=1=96 Berserk Dragon Fragment
        Berserk Dragon Helmet=1=60 Berserk Dragon Fragment
        Berserk Dragon Leggings=1=84 Berserk Dragon Fragment
        Berserk Ring=1=48 Berserk Dragon Fragment,5 Ancestral Scale,2 Berserk Fang,1 Berserk Talisman
        Berserk Talisman=1=48 Berserk Dragon Fragment
        Big Loan=1=1 Scythe Blade,1 Shard of the Shredded,1 Small Loan,1 Judgement Core,1 High Class Archfiend Dice
        Bigger Teeth=1=5 Big Teeth
        Blazing Omelette=1=1 Fine Amethyst,96 Enchanted Crying Obsidian,1 Ender Omelette
        Blinding Sword=1=6 Golden Droplet,1 Mysterious Handle
        Blood Lust Artifact=1=1 Blood Lust Talisman
        Boneguard Crest=1=1 Boneguard Emblem
        Bonemerang=1=3 Flesh Fang
        Boots of the Void=1=4 Void Fragment,8 Fine Amethyst
        Bouquet of Lies=1=4 Endstone Rose Bush,2 Rose of Lies,1 Flower of Truth
        Bronze Xiphos=1=2 Gorgon Scale,8 Golden Fleece,64 Laurel Leaf,12 Burrow Shard
        Cape of the Night=1=8 Enchanted Gold Block,3 Puppeteer's Thread,64 Enchanted Obsidian,2 Bound Soul
        Catacombs Expert Ring=1=24 Wither Catalyst,1 Withered Orb
        Chaotic Artifact=1=100 Chaotic Dragon Fragment,7 Ancestral Scale,2 Chaotic Stinger,1 Chaotic Ring
        Chaotic Dragon Boots=1=48 Chaotic Dragon Fragment
        Chaotic Dragon Chestplate=1=96 Chaotic Dragon Fragment
        Chaotic Dragon Helmet=1=60 Chaotic Dragon Fragment
        Chaotic Dragon Leggings=1=84 Chaotic Dragon Fragment
        Chaotic Ring=1=48 Chaotic Dragon Fragment,5 Ancestral Scale,2 Chaotic Stinger,1 Chaotic Talisman
        Chaotic Talisman=1=48 Chaotic Dragon Fragment
        Chestplate of the Void=1=8 Fine Amethyst,12 Void Fragment
        Chimera's Heart=1=4 Chimera Charm,4 Dwarf Turtle Shelmet,4 Lucky Clover
        Chimera's Soul=1=1 Labyrinth Core,1 Chimera Charm,4 Phoenix Feather
        Collapsed Portal Fragment=1=8 Rift Fragment,1 Eye of the Watcher,2 Spatial Tear
        Collapsing Wormhole=1=12 Ender Fossil,8 Wormhole Residue,1 Fractured End Crystal,16 Void Dust,48 Slimeball
        Commander's Focus=1=4 Puppeteer's Thread,64 Enchanted Iron Block,2 Shattered Reflection,1 Livid Fragment,2 Bound Soul
        Compressed Voidstone=1=16 Obsidian Shard,4 Void Ooze
        Core Compass=1=1 Eye of the Wormhole,10 Wormhole Core,1 Rift Compass,4 Dimensional Core
        Crest of the Deep=1=32 Drowned Sigil,1 Paladin's Crest
        Crown of Nihility=1=2 Flawless Umbrite,1 Empyrean,1 Sovereign Crown,2 Worldshard
        Crying Drill CD-12=1=1 Drill Motor,1 Fuel Tank,24 Flawed Amethyst,6 Amethyst Mixture,1 Fine Amethyst,5 Refined Crying Obsidian
        Crying Obsidian Boots=1=4 Refined Crying Obsidian,1 Obsidian Miner Boots
        Crying Obsidian Chestplate=1=8 Refined Crying Obsidian,1 Obsidian Miner Chestplate
        Crying Obsidian Helmet=1=5 Refined Crying Obsidian,1 Obsidian Miner Helmet
        Crying Obsidian Leggings=1=7 Refined Crying Obsidian,1 Obsidian Miner Leggings
        Crying Obsidian Pickaxe=1=2 Refined Crying Obsidian,1 Refined Obsidian Pickaxe,8 Flawed Amethyst
        Crying-Polished Engine=1=16 Refined Crying Obsidian,5 Drill Motor,1 Amethyst-Polished Engine,3 Fine Amethyst,8 Obsidian Plate
        Crystal Boots=1=40 Crystal Fragment
        Crystal Chestplate=1=80 Crystal Fragment
        Crystal Cluster=1=50 Crystal Fragment
        Crystal Helmet=1=50 Crystal Fragment
        Crystal Leggings=1=70 Crystal Fragment
        Crystallized Heart=1=32 Revenant Viscera
        Dark Claymore=1=32 Wither Catalyst,1 Hardened Clay,3 Withered Orb,1 Giant's Sword
        Dawnwarden Boots=1=1 Abyssal Seal,1 Oathguard Boots
        Dawnwarden Chestplate=1=1 Abyssal Seal,1 Oathguard Chestplate
        Dawnwarden Helmet=1=1 Abyssal Seal,1 Oathguard Helmet
        Dawnwarden Leggings=1=1 Abyssal Seal,1 Oathguard Leggings
        Delver's Talisman=1=64 Enchanted End Stone,64 Enchanted Obsidian,16 Ender Fossil,2 Fractured End Crystal,8 Compressed Voidstone,2 Portal Rune,1 Dimensional Core,2 Spatial Tear
        Devourer's Heart=1=12 Devour Essence,6 Rift Crystal
        Devourer's Scythe=1=1 Devourer's Heart,2 Rift Crystal,4 Stalker Fang,8 Void Essence
        Diamond Livid Head=1=8 Enchanted Diamond Block,1 Golden Livid Head
        Diamond Necron Head=1=8 Enchanted Diamond Block,1 Golden Necron Head
        Diamond Sadan Head=1=8 Enchanted Diamond Block,1 Golden Sadan Head
        Dimensional Anchor=1=7 Dimensional Core,8 Compressed Voidstone,2 Dimensional Sigil
        Dormant Rift Eye=1=2 Corrupted Pearl,1 Stalker's Eye,4 Unstable Core
        Draconic Artifact=1=1 Golden Droplet,1 Draconic Ring
        Draconic Ring=1=1 Dragon Horn,1 Draconic Talisman
        Draconic Talisman=1=48 Dragon Scale,24 Dragon Claw
        Dragon Sack=1=56 Old Dragon Fragment
        Dragon Seasoning=1=64 Enchanted Obsidian,16 Null Atom
        Dreadlord Sword=1=40 Arcane Dragon Fragment,1 Arcane Heart,3 Ancestral Scale,1 End Sword,10 Crystal Fragment
        Drill Motor=1=4 Refined End Stone,2 Refined Obsidian,8 Null Ovoid
        Eclipsed Stone=1=1 Umbrite Mixture
        Eclipsed Voidrender=1=4 Worldshard,1 Riftspirit,1 Empyrean,1 Abyssreaver,1 Peak of the Void,2 Rune-etched Blade
        Edible Mace=1=50 Frozen Fragment
        Enchanted Bloom Pearl=1=160 Bloom Pearl
        Enchanted Bone=1=160 Bone
        Enchanted Clinker Slag=1=160 Clinker Slag
        Enchanted Coal=1=160 Coal
        Enchanted Coal Block=1=160 Enchanted Coal
        Enchanted Crying Obsidian=1=160 Crying Obsidian
        Enchanted Diamond=1=160 Diamond
        Enchanted Diamond Block=1=160 Enchanted Diamond
        Enchanted Emerald=1=160 Emerald
        Enchanted Emerald Block=1=160 Enchanted Emerald
        Enchanted End Stone=1=160 End Stone
        Enchanted Gold Block=1=160 Enchanted Gold Ingot
        Enchanted Gold Ingot=1=160 Gold Ingot
        Enchanted Hollow Scale=1=160 Hollow Scale
        Enchanted Inkscale=1=160 Inkscale
        Enchanted Iron Block=1=160 Enchanted Iron Ingot
        Enchanted Iron Ingot=1=160 Iron Ingot
        Enchanted Obsidian=1=160 Obsidian
        Enchanted Rotten Flesh=1=160 Rotten Flesh
        Enchanted Slime Ball=1=160 Slimeball
        Enchanted Slime Block=1=160 Enchanted Slime Ball
        Enchanted Sunken Scrap=1=160 Sunken Scrap
        Enchanted Void Thread=1=160 Void Thread
        End-Infused Fuel Tank=1=10 Refined End Stone,5 Flawed Amethyst,5 Fuel Tank
        End-Plated Engine=1=2 Drill Motor,1 Void Plate
        Ender Artifact=1=16 Null Atom,1 Ender Ring
        Ender Omelette=1=96 Enchanted End Stone,16 Null Ovoid
        Ender Relic=1=32 Null Atom,1 Ender Artifact
        Ender Ring=1=256 Null Ovoid,1 Ender Talisman
        Ender Talisman=1=128 Null Ovoid
        Enderite Boots=1=4 Refined End Stone,1 Prospector's Boots
        Enderite Chestplate=1=8 Refined End Stone,1 Prospector's Chestplate
        Enderite Drill EX-226=1=3 Refined End Stone,1 Drill Motor,1 Fuel Tank
        Enderite Drill EX-326=1=5 Void Plate,1 Enderite Drill EX-226,1 Obsidian Plate
        Enderite Helmet=1=5 Refined End Stone,1 Prospector's Helmet
        Enderite Leggings=1=7 Refined End Stone,1 Prospector's Leggings
        Enderite Pickaxe=1=3 Refined End Stone,2 Bejeweled Handle
        Endstone Artifact=1=288 Enchanted End Stone,12 Refined End Stone,1 Endstone Ring
        Endstone Relic=1=384 Enchanted End Stone,24 Refined End Stone,1 Endstone Artifact
        Endstone Ring=1=192 Enchanted End Stone,6 Refined End Stone,1 Endstone Talisman
        Endstone Rose Bush=1=50 End Stone Rose
        Endstone Talisman=1=96 Enchanted End Stone,2 Refined End Stone
        Eternal Reservoir=1=12 Amethyst Mixture,32 Wormhole Residue,256 Slimeball,1 Perfectly-Cut Fuel Tank,16 Void Canister,2 Unstable Dimensional Core,80000000 Coins
        Ethereal Boots=1=64 Slimeball,20 Portal Rune,1 Boots of the Void,4 Wormhole Core,32 Wormhole Residue,6000000 Coins
        Ethereal Chestplate=1=96 Riftbound Gel,1 Chestplate of the Void,64 Void Essence,8 Rift Crystal,4 Wormhole Core,14000000 Coins
        Ethereal Core=1=12 Devour Essence,12 Rift Crystal,4 Dimensional Core,1 Gemstone Core,8 Wormhole Core
        Ethereal Drill=1=4 Rift Crystal,4 Dimensional Core,1 Void Drill,1 Ethereal Core,12 Unstable Slime Core,160000000 Coins
        Ethereal Helmet=1=80 Ender Fossil,20 Rift Fragment,1 Helmet of the Void,4 Wormhole Core,8000000 Coins
        Ethereal Leggings=1=12 Spatial Tear,3 Dimensional Core,1 Leggings of the Void,4 Wormhole Core,24 Compressed Voidstone,12000000 Coins
        Eye of the Livid=1=5 Shattered Reflection,128 Enchanted Diamond Block,6 Livid Fragment,1 Shadow Core,2 Bound Soul
        False King's Binding=1=10 Shattered Reflection,8 Bound Soul,16 Livid Fragment,4 Shadow Core,6 Puppeteer's Thread
        Final Destination Boots=1=64 Null Ovoid
        Final Destination Chestplate=1=128 Null Ovoid
        Final Destination Helmet=1=80 Null Ovoid
        Final Destination Leggings=1=112 Null Ovoid
        Fine Abyssalite=1=80 Flawed Abyssalite
        Fine Amethyst=1=80 Flawed Amethyst
        Fine Fractalite=1=80 Flawed Fractalite
        Fine Umbrite=1=80 Flawed Umbrite
        Fine Voidglass=1=80 Flawed Voidglass
        Flawed Abyssalite=1=80 Rough Abyssalite
        Flawed Amethyst=1=80 Rough Amethyst
        Flawed Fractalite=1=80 Rough Fractalite
        Flawed Umbrite=1=80 Rough Umbrite
        Flawed Voidglass=1=80 Rough Voidglass
        Flawless Abyssalite=1=80 Fine Abyssalite
        Flawless Amethyst=1=80 Fine Amethyst
        Flawless Fractalite=1=80 Fine Fractalite
        Flawless Umbrite=1=80 Fine Umbrite
        Flawless Voidglass=1=80 Fine Voidglass
        Fleece Spool=1=16 Golden Fleece
        Fleshrend Dagger=1=1 Flesh Fang,128 Revenant Viscera,1 Axe of the Shredded,16 Null Atom
        Flower of Truth=1=8 Endstone Rose Bush,1 End Stone Rose
        Forge Catalyst=1=6 Golden Fleece,1 Gorgon Scale,32 Laurel Leaf
        Fractured End Crystal=1=8 Endermite Mandible,8 Ender Fossil,16 Void Dust
        Frozen Blaze Boots=1=40 Frozen Fragment
        Frozen Blaze Chestplate=1=80 Frozen Fragment
        Frozen Blaze Helmet=1=50 Frozen Fragment
        Frozen Blaze Leggings=1=70 Frozen Fragment
        Frozen Scythe=1=100 Frozen Fragment
        Frozen Urn=1=35 Frozen Fragment
        Fuel Tank=1=2 Refined Obsidian,32 Enchanted End Stone
        Gaffhand Boots=1=38 Inkscale,19 Sunken Scrap,2 Gloomray Wing
        Gaffhand Chestplate=1=61 Inkscale,31 Sunken Scrap,3 Gloomray Wing
        Gaffhand Helmet=1=38 Inkscale,19 Sunken Scrap,2 Gloomray Wing
        Gaffhand Leggings=1=54 Inkscale,27 Sunken Scrap,2 Gloomray Wing
        Gaffpole=1=48 Inkscale,24 Sunken Scrap,2 Gloomray Wing
        Gelatinous Soul=1=6 Unstable Slime Core,1 Corrupted Core,1 Gelatinous Heart,1 Heart of the Slime Rift
        Gemstone Mining Sack=1=112 Flawed Amethyst
        Giant's Sword=1=1 Giant's Core,3 Endstone Rose Bush,1 Livid Dagger
        Gilded Ring=1=8 Midas Jewel,1 Golden Hot Potato Book
        Glacial Scythe=1=4 Golden Droplet,1 Frozen Core,192 Golden Fragment,1 Frozen Scythe
        Glacial Urn=1=140 Frozen Fragment,1 Frozen Core,1 Frozen Urn
        Gleaning Aura=1=1 Empyrean,128 Cystblob,1 Riftspirit,1 Rune-etched Blade
        Gloomlure Rod=1=48 Inkscale,24 Sunken Scrap,2 Gloomray Wing
        Gold Claws=1=5 Iron Claws
        Golden Cannon=1=3 Mysterious Handle,3 Golden Droplet,1 Golden Gun
        Golden Dragon Boots=1=40 Golden Fragment
        Golden Dragon Chestplate=1=80 Golden Fragment
        Golden Dragon Helmet=1=50 Golden Fragment
        Golden Dragon Leggings=1=70 Golden Fragment
        Golden Hot Potato Book=1=64 Golden Fragment,1 Hot Potato Book
        Golden Sceptre=1=3 Golden Droplet,2 Mysterious Handle
        Goldor's Boots=1=2 Jolly Pink Rock,1 Frozen Blaze Boots
        Goldor's Chestplate=1=2 Jolly Pink Rock,1 Frozen Blaze Chestplate
        Goldor's Helmet=1=2 Jolly Pink Rock,1 Frozen Blaze Helmet
        Goldor's Leggings=1=2 Jolly Pink Rock,1 Frozen Blaze Leggings
        Gooey Artifact=1=320 Rift Goo,1 Gooey Ring,2 Goop
        Gooey Relic=1=7 Goop,1 Heart of the Slime Rift,1 Gooey Artifact
        Gooey Ring=1=160 Rift Goo,1 Gooey Talisman,8 Null Atom
        Goop=1=160 Rift Goo
        Goop Bait=1=48 Rift Goo
        Gorgon's Edge=1=7 Laurel Wreath,5 Phoenix Feather,3 Scale Bundle,1 Bronze Xiphos,6 Fleece Spool,4 Gorgon Scale,64 Burrow Relic
        Gravebinder Boots=1=1 Abyssal Seal,1 Necromancer Lord Boots
        Gravebinder Chestplate=1=1 Abyssal Seal,1 Necromancer Lord Chestplate
        Gravebinder Helmet=1=1 Abyssal Seal,1 Necromancer Lord Helmet
        Gravebinder Leggings=1=1 Abyssal Seal,1 Necromancer Lord Leggings
        Heart of Nihility=1=2 Flawless Voidglass,1 Empyrean,128 Rift Coagulant,1 Sovereign Plate,2 Worldshard
        Helmet of the Void=1=6 Void Fragment,8 Fine Amethyst
        High Greed=1=1 Scythe Blade,1 Tier Boost,1 Average Greed,1 Void Upgrade Stone
        Holy Dragon Boots=1=40 Holy Dragon Fragment
        Holy Dragon Chestplate=1=80 Holy Dragon Fragment
        Holy Dragon Helmet=1=50 Holy Dragon Fragment
        Holy Dragon Leggings=1=70 Holy Dragon Fragment
        Hoverhook Rod=1=1 Gloomlure Rod,1 Enchanted Inkscale,1 Enchanted Bloom Pearl,64 Sunken Scrap,1 Squatter Shell,1 Lantern Bulb
        Hydra Venom=1=6 Golden Fleece,1 Phoenix Feather,12 Burrow Relic
        Hyperion=1=6 Storm's Wand,64 Frozen Fragment,2 Frozen Core,1 Necron's Blade (Unrefined)
        Icy Stone=1=40 Frozen Adventurer Fragment,10 Frozen Fragment
        Katana of the Stars=1=32 Cystblob,1 Scimitar of the Eclipse,2 End Sludgestone
        Labyrinth Artifact=1=6 Laurel Wreath,5 Fleece Spool,1 Labyrinth Ring,4 Scale Bundle,12 Phoenix Feather
        Labyrinth Relic=1=14 Laurel Wreath,12 Fleece Spool,1 Labyrinth Artifact,9 Scale Bundle,4 Labyrinth Core,30 Phoenix Feather
        Labyrinth Ring=1=3 Laurel Wreath,1 Fleece Spool,1 Labyrinth Talisman,4 Gorgon Scale,40 Burrow Relic
        Labyrinth Talisman=1=24 Laurel Leaf,4 Burrow Shard
        Lament=1=8 Endstone Rose Bush,2 Golden Droplet
        Laurel Wreath=1=64 Laurel Leaf
        Leggings of Nihility=1=2 Flawless Fractalite,1 Empyrean,64 Rift Coagulant,1 Sovereign Greaves,2 Worldshard
        Leggings of the Void=1=6 Void Fragment,8 Fine Amethyst
        Livid's Prism=1=10 Enchanted Diamond Block,128 Enchanted Obsidian,1 Eye of the Livid,2 Shattered Reflection,4 Livid Fragment
        Low Greed=1=1 Lucky Clover,1 Weak Greedness
        Magmatic Gear=1=192 Enchanted Obsidian,2 Magma Core
        Mask of the False King=1=256 Enchanted Obsidian,32 Enchanted Diamond Block,1 False King's Binding
        Maxor's Boots=1=2 Maxor's Wand,1 Frozen Blaze Boots
        Maxor's Chestplate=1=2 Maxor's Wand,1 Frozen Blaze Chestplate
        Maxor's Helmet=1=2 Maxor's Wand,1 Frozen Blaze Helmet
        Maxor's Leggings=1=2 Maxor's Wand,1 Frozen Blaze Leggings
        Midas Staff=1=6 Golden Droplet,3 Mysterious Handle
        Mineral Omelette=1=4 Flawless Amethyst,64 Riftbound Gel,192 Slimeball,1 Void Omelette,8 Refined Crying Obsidian,15000000 Coins
        Mirror of Deception=1=8 Shattered Reflection,4 Livid Fragment,128 Enchanted Obsidian,1 Shadow Core,2 Bound Soul
        Mosquito Shortbow=1=80 Chaotic Dragon Fragment,1 Chaotic Stinger,5 Ancestral Scale,1 Mosquito Bow,1 Dragon Claw
        Mostly Repaired Pickaxe=1=1 Slightly Repaired Pickaxe,32 Amethyst Mixture
        Necron Boots=1=2 Necron Aegis,1 Frozen Blaze Boots
        Necron Chestplate=1=2 Necron Aegis,1 Frozen Blaze Chestplate
        Necron Helmet=1=2 Necron Aegis,1 Frozen Blaze Helmet
        Necron Leggings=1=2 Necron Aegis,1 Frozen Blaze Leggings
        Necron's Blade (Unrefined)=1=64 Rift Goo,1 Corrupted Core,1 Necron's Handle
        Nightfall Boots=1=1 Abyssal Seal,1 Shadow Assassin Boots
        Nightfall Chestplate=1=1 Abyssal Seal,1 Shadow Assassin Chestplate
        Nightfall Helmet=1=1 Abyssal Seal,1 Shadow Assassin Helmet
        Nightfall Leggings=1=1 Abyssal Seal,1 Shadow Assassin Leggings
        Null Atom=1=40 Null Ovoid
        Obsidian Artifact=1=10 Refined Obsidian,128 Enchanted Obsidian,1 Obsidian Ring
        Obsidian Drill OD-355=1=6 Void Plate,8 Refined Obsidian,1 Drill Motor,8 Refined End Stone,1 Fuel Tank
        Obsidian Drill OD-455=1=4 Fine Amethyst,12 Refined Obsidian,1 Obsidian Drill OD-355,5 Obsidian Plate
        Obsidian Drill OD-555=1=8 Fine Amethyst,10 Obsidian Plate,1 Obsidian Drill OD-455,8 Refined Crying Obsidian,16 Refined Obsidian
        Obsidian Drill OD-655=1=1 Flawless Amethyst,16 Amethyst Mixture,1 Obsidian Drill OD-555,30 Null Atom,10 Obsidian Plate,12 Refined Obsidian
        Obsidian Miner Boots=1=4 Refined Obsidian,1 Enderite Boots
        Obsidian Miner Chestplate=1=8 Refined Obsidian,1 Enderite Chestplate
        Obsidian Miner Helmet=1=5 Refined Obsidian,1 Enderite Helmet
        Obsidian Miner Leggings=1=7 Refined Obsidian,1 Enderite Leggings
        Obsidian Pickaxe=1=3 Refined Obsidian,2 Bejeweled Handle
        Obsidian Plate=1=5 Refined Obsidian,1 Void Plate,1 Refined Crying Obsidian
        Obsidian Relic=1=18 Refined Obsidian,128 Enchanted Obsidian,1 Obsidian Artifact
        Obsidian Ring=1=4 Refined Obsidian,48 Enchanted Obsidian,1 Obsidian Talisman
        Obsidian Talisman=1=39 Enchanted Obsidian,1 Bejeweled Handle
        Obsidian-Infused Fuel Tank=1=10 Refined Obsidian,5 Flawed Amethyst,1 End-Infused Fuel Tank,5 Fuel Tank
        Obsidian-Plated Engine=1=8 Refined Obsidian,1 End-Plated Engine,2 Drill Motor
        Old Dragon Boots=1=40 Old Dragon Fragment
        Old Dragon Chestplate=1=80 Old Dragon Fragment
        Old Dragon Helmet=1=50 Old Dragon Fragment
        Old Dragon Leggings=1=70 Old Dragon Fragment
        Olympus Charm=1=6 Fleece Spool,8 Phoenix Feather,1 Spark of Olympus,4 Scale Bundle,5 Laurel Wreath
        Ooze Scepter=1=16 Gelatinous Membrane,4 Gelatinous Glob,1 Corrupted Core,64 Rift Goo
        Oozeplate Boots=1=8 Gelatinous Membrane
        Oozeplate Chestplate=1=16 Gelatinous Membrane
        Oozeplate Helmet=1=10 Gelatinous Membrane
        Oozeplate Leggings=1=14 Gelatinous Membrane
        Oracle's Arcana=1=6 Golden Fleece,2 Phoenix Feather,6 Gorgon Scale
        Overlord Sigil=1=32 Soulfire Shard,1 Colossus Core
        Perfect Abyssalite=1=5 Flawless Abyssalite
        Perfect Amethyst=1=5 Flawless Amethyst
        Perfect Fractalite=1=5 Flawless Fractalite
        Perfect Umbrite=1=5 Flawless Umbrite
        Perfect Voidglass=1=5 Flawless Voidglass
        Perfectly-Cut Fuel Tank=1=32 Refined Crying Obsidian,25 Amethyst Mixture,1 Amethyst Fuel Tank,16 Obsidian Plate
        Permafrost Wand=1=1 Icy Stone,1 Ice Spray Wand
        Personal Compactor 4000=1=56 Enchanted End Stone,1 Refined End Stone
        Personal Compactor 5000=1=7 Refined End Stone,1 Personal Compactor 4000
        Personal Compactor 6000=1=7 Refined Obsidian,1 Personal Compactor 5000
        Personal Compactor 7000=1=7 Refined Crying Obsidian,1 Personal Compactor 6000
        Prismatic Omelette=1=1 Gemstone Core,1 Perfect Voidglass,1 Heart of the Slime Rift,256 Slimeball,1 Blazing Omelette,100000000 Coins
        Pristine Alloy=1=1 Perfect Amethyst,1 Perfect Fractalite,1 Perfect Abyssalite,1 Perfect Voidglass,1 Perfect Umbrite
        Prospector's Boots=1=16 Enchanted End Stone
        Prospector's Chestplate=1=32 Enchanted End Stone
        Prospector's Helmet=1=20 Enchanted End Stone
        Prospector's Leggings=1=28 Enchanted End Stone
        Protector Dragon Boots=1=40 Protector Dragon Fragment
        Protector Dragon Chestplate=1=80 Protector Dragon Fragment
        Protector Dragon Helmet=1=50 Protector Dragon Fragment
        Protector Dragon Leggings=1=70 Protector Dragon Fragment
        Protector's Shield=1=1 Giant's Core,1 Defender Talisman
        Puppeteer's Grimoire=1=4 Shattered Reflection,128 Enchanted Obsidian,8 Puppeteer's Thread,2 Shadow Core,4 Bound Soul
        Pure Obsidian=1=2 Refined Obsidian
        Purpur Reed Rod=1=1 Endstone Whittle,48 Inkscale,24 Sunken Scrap,2 Gloomray Wing
        Quantum Stone=1=4 Flawless Amethyst,4 Flawless Fractalite,4 Flawless Abyssalite,4 Flawless Voidglass,4 Flawless Umbrite,5 Refined End Stone,3 Refined Obsidian,1 Refined Crying Obsidian
        Rapier of the Void=1=32 Enchanted End Stone,12 Rift Coagulant
        Reaper Boots=1=128 Revenant Viscera,1 Revenant Boots
        Reaper Chestplate=1=128 Revenant Viscera,1 Revenant Chestplate
        Reaper Falchion=1=1 Revived Heart,1 Revenant Catalyst,1 Revenant Falchion
        Reaper Leggings=1=128 Revenant Viscera,1 Revenant Leggings
        Reaper Mask=1=64 Revenant Viscera,1 Revived Heart,1 Beheaded Horror
        Reaper Orb=1=6 Scythe Blade,1 Shard of the Shredded
        Reaper Scythe=1=2 Scythe Blade,64 Revenant Viscera,1 Reaper Falchion
        Refined Crying Obsidian=1=16 Enchanted Crying Obsidian
        Refined End Stone=1=16 Enchanted End Stone
        Refined Enderite Pickaxe=1=2 Refined End Stone,1 Enderite Pickaxe
        Refined Obsidian=1=16 Enchanted Obsidian
        Refined Obsidian Pickaxe=1=1 Refined Obsidian,1 Obsidian Pickaxe
        Reflective Glass=1=1 Reflective Shard,1 Flawless Fractalite,1 Flawless Abyssalite,1 Flawless Voidglass,1 Flawless Umbrite,1 Gemstone Core,3 Unstable Dimensional Core,60000000 Coins
        Reflective Shard=1=1 Flawless Amethyst,1 Flawless Fractalite,2 Dimensional Core,1 Abyssal Pearl,10000000 Coins
        Refurbished Pickaxe=1=1 Mostly Repaired Pickaxe,8 Jolly Pink Rock
        Reinforced Mining Sack=1=7 Refined Obsidian
        Reinforced Scales=1=5 Hardened Scales
        Relic Shard=1=64 Enchanted End Stone,8 Ancient Relic Fragment
        Resonant Engine=1=12 Void Plate,24 Void Fragment,1 Volcanic Engine,2 Resonance Core,1 Perfect Fractalite,2 Gemstone Core,150000000 Coins
        Resonating Crystal=1=128 Fine Amethyst,2 Resonance Core
        Revenant Artifact=1=256 Revenant Viscera,16 End Stone Rose,1 Revenant Ring,16 Beheaded Horror
        Revenant Boots=1=16 Revenant Viscera,2 Zombie Heart
        Revenant Chestplate=1=32 Revenant Viscera,4 Zombie Heart
        Revenant Falchion=1=1 Crystallized Heart,1 Undead Catalyst,1 Dragon Claw
        Revenant Leggings=1=24 Revenant Viscera,4 Zombie Heart
        Revenant Ring=1=128 Revenant Viscera,8 Beheaded Horror,1 Revenant Talisman,8 End Stone Rose
        Revenant Talisman=1=4 Undead Catalyst,2 Revenant Catalyst
        Revived Heart=1=8 Zombie Heart,1 Crystallized Heart
        Rift Compass=1=2 Watcher's Lens,1 Dimensional Sigil,4 Rift Fragment,1 Spatial Tear
        Rift Sack=1=56 Rift Goo
        Rift Stabilizer=1=8 Dimensional Tear,2 Wormhole Residue,2 Portal Rune,1 Dimensional Core
        Riftbound Emblem=1=1 Riftspirit,1 Voidbound Wormhole Cell,1 Enquickening,1 Rune-etched Blade
        Riftbound Gel=1=3 Void Ooze,2 Corrupted Carapace
        Riftrender Katana=1=16 Seraph Plating,4 Void Fang,4 Riftstring,1 Atomsplit Katana,4 Flesh Fang
        Riftwalker Boots=1=2 Seraph Plating,1 Final Destination Boots,12 Null Atom
        Riftwalker Chestplate=1=5 Seraph Plating,1 Final Destination Chestplate,24 Null Atom
        Riftwalker Helmet=1=3 Seraph Plating,1 Final Destination Helmet,16 Null Atom
        Riftwalker Leggings=1=4 Seraph Plating,1 Final Destination Leggings,20 Null Atom
        Ring of the Forgotten=1=3 Puppeteer's Thread,64 Enchanted Gold Block,2 Bound Soul,2 Shattered Reflection
        Ritualist's Artifact=1=24 Ritual Residue,1 Ritualist's Ring
        Ritualist's Relic=1=1 Ritualist's Artifact,24 Ritual Residue,1 Sovereign Crest
        Ritualist's Ring=1=8 Ritual Residue,1 Ritualist's Talisman
        Rose Artifact=1=8 Endstone Rose Bush,1 Rose Ring
        Rose Relic=1=4 Tier Boost Core,8 Endstone Rose Bush,1 Rose Artifact
        Rose Ring=1=32 End Stone Rose,1 Rose Talisman
        Rose Talisman=1=9 End Stone Rose
        Scale Bundle=1=8 Gorgon Scale
        Scarf's Grimoire=1=4 Scarf's Thesis
        Scarf's Thesis=1=4 Scarf's Studies
        Scatha Attunement=1=2 Flawless Amethyst,6 Rift Crystal,1 Wormhole Cell,1 Resonance Core
        Scimitar of the Eclipse=1=64 Rift Coagulant,1 Rapier of the Void,8 Cystblob
        Scrapper's Rod=1=24 Inkscale,24 Bloom Pearl,24 Sunken Scrap,1 Gloomray Wing,1 Leech Tooth
        Scylla=1=6 Maxor's Wand,2 Void Upgrade Stone,2 Judgement Core,1 Necron's Blade (Unrefined)
        Seraph's Notebook=1=6 Seraph Quill
        Serrated Claws=1=5 Sharpened Claws
        Shadow Ribbon=1=4 Puppeteer's Thread,64 Enchanted Diamond Block,1 Livid Fragment,3 Shattered Reflection
        Shulkerline Caster=1=1 Purpur Reed Rod,1 Enchanted Inkscale,1 Enchanted Bloom Pearl,64 Sunken Scrap,1 Squatter Shell,1 Lantern Bulb
        Sinkline Rod=1=1 Enchanted Hollow Scale,64 Sunken Scrap,2 Slipstream Fin
        Skeletal Goggles=1=1 Skeletal Lens,1 Wither Goggles
        Slagwhip Rod=1=1 Enchanted Clinker Slag,64 Sunken Scrap,2 Cinder Ember
        Slayer Sack=1=7 Revenant Viscera
        Slightly Repaired Pickaxe=1=1 Swallowed Pickaxe,4 Spatial Tear,4 Void Plate
        Small Loan=1=64 Null Atom,2 Etherwarp Conduit,1 Spare Change Talisman,2 Transmission Tuner
        Snorkeler Boots=1=38 Inkscale,19 Sunken Scrap,2 Gloomray Wing
        Snorkeler Chestplate=1=61 Inkscale,31 Sunken Scrap,3 Gloomray Wing
        Snorkeler Helmet=1=38 Inkscale,19 Sunken Scrap,2 Gloomray Wing
        Snorkeler Leggings=1=54 Inkscale,27 Sunken Scrap,2 Gloomray Wing
        Sorrow Boots=1=1 Lament,2 Golden Droplet,1 Superior Dragon Boots,8 Endstone Rose Bush
        Sorrow Chestplate=1=1 Lament,2 Golden Droplet,1 Superior Dragon Chestplate,8 Endstone Rose Bush
        Sorrow Helmet=1=1 Lament,2 Golden Droplet,1 Superior Dragon Helmet,8 Endstone Rose Bush
        Sorrow Leggings=1=1 Lament,2 Golden Droplet,1 Superior Dragon Leggings,8 Endstone Rose Bush
        Soulflow Battery=1=36 Null Ovoid,1 Soulflow Pile
        Soulflow Supercell=1=16 Null Atom,1 Soulflow Battery
        Soulrend=1=1 Peak of the Void,1 Riftspirit,2 Mysterious Handle
        Sovereign Crown=1=1 Worldshard,64 Cystblob,1 Abyssalwalker Helmet
        Sovereign Greaves=1=1 Worldshard,80 Rift Coagulant,1 Abyssalwalker Leggings
        Sovereign Plate=1=1 Worldshard,96 Rift Coagulant,1 Abyssalwalker Chestplate
        Sovereign Treads=1=1 Worldshard,32 Rift Coagulant,1 Abyssalwalker Boots
        Spare Change Talisman=1=256 Revenant Viscera,4 Beheaded Horror,4 Revenant Catalyst,1 Shard of the Shredded,4 Undead Catalyst,4 End Stone Rose
        Staff of Displacement=1=1 Core of Displacement,2 Spatial Tear,2 Eye of the Wormhole,1 Dimensional Core
        Starforge=1=1 Rune-etched Blade,1 Katana of the Stars,1 Slimy Engraving
        Starsmash=1=1 Riftspirit,48 Cystblob,2 Mysterious Handle
        Starter Mining Sack=1=7 Enchanted End Stone
        Steadfast Charm=1=7 Goop,1 Voidstalker Carapace,1 Dwarf Turtle Shelmet
        Steps of Nihility=1=1 Empyrean,1 Sovereign Treads,1 Worldshard
        Storm Boots=1=2 Storm's Wand,1 Frozen Blaze Boots
        Storm Chestplate=1=2 Storm's Wand,1 Frozen Blaze Chestplate
        Storm Helmet=1=2 Storm's Wand,1 Frozen Blaze Helmet
        Storm Leggings=1=2 Storm's Wand,1 Frozen Blaze Leggings
        Strong Dragon Boots=1=40 Strong Dragon Fragment
        Strong Dragon Chestplate=1=80 Strong Dragon Fragment
        Strong Dragon Helmet=1=50 Strong Dragon Fragment
        Strong Dragon Leggings=1=70 Strong Dragon Fragment
        Superior Dragon Boots=1=40 Superior Dragon Fragment
        Superior Dragon Chestplate=1=80 Superior Dragon Fragment
        Superior Dragon Helmet=1=50 Superior Dragon Fragment
        Superior Dragon Leggings=1=70 Superior Dragon Fragment
        Terminator=1=32 Null Atom,256 Null Ovoid,1 Judgement Core,1 Golden Cannon
        The Greediest of Them All=1=4 Midas Jewel,1 Golden Egg,3 Golden Droplet,1 High Greed
        Tide Sounder Mk I=1=36 Inkscale,18 Sunken Scrap,2 Gloomray Wing
        Tidebrand=1=16 Brine Core,64 Drowned Sigil
        Tidewalker Boots=1=38 Inkscale,19 Sunken Scrap,2 Gloomray Wing
        Tidewalker Chestplate=1=61 Inkscale,31 Sunken Scrap,3 Gloomray Wing
        Tidewalker Helmet=1=38 Inkscale,19 Sunken Scrap,2 Gloomray Wing
        Tidewalker Leggings=1=54 Inkscale,27 Sunken Scrap,2 Gloomray Wing
        Tier Boost=1=4 Endstone Rose Bush,1 Tier Boost Core
        Timeless Stone=1=1 Abyssalite Mixture
        Trailfinder Ring=1=8 Burrow Inlay,1 Trailfinder Talisman
        Treasure Artifact=1=9 Treasure Ring
        Treasure Ring=1=8 Treasure Talisman
        Umbrite Mixture=1=6 Fine Umbrite,1 Flawless Umbrite,2 Refined Crying Obsidian
        Unstable Dragon Boots=1=40 Unstable Dragon Fragment
        Unstable Dragon Chestplate=1=80 Unstable Dragon Fragment
        Unstable Dragon Helmet=1=50 Unstable Dragon Fragment
        Unstable Dragon Leggings=1=70 Unstable Dragon Fragment
        Unstable Tear=1=12 Distorted Chorus Seed,3 Rift-Touched Petal,4 Dimensional Tear
        Valkyrie=1=6 Necron Aegis,2 Shard of the Shredded,2 Warden Heart,1 Necron's Blade (Unrefined)
        Void Alloy=1=2 Perfect Amethyst,16 Refined Crying Obsidian,1 Void Core,8 Obsidian Plate,8 Void Fragment
        Void Artifact=1=64 Null Atom,1 Void Ring
        Void Canister=1=128 Enchanted End Stone,1 Null Ovoid
        Void Cell=1=5 Void Canister,3 Enchanted Crying Obsidian
        Void Drill=1=1 Void Alloy,1 Obsidian Drill OD-655,5000000000 Coins
        Void Omelette=1=1 Fine Amethyst,96 Enchanted Obsidian,1 Ender Omelette
        Void Plate=1=2 Refined End Stone,1 Refined Obsidian,5 Flawed Amethyst
        Void Powder Coating=1=16 Amethyst Mixture,16 Refined Crying Obsidian,5 Void Fragment
        Void Purifier=1=8 Void Essence,4 Void Dust,2 Rift-Touched Petal
        Void Relic=1=1 Void Upgrade Stone,1 Void Artifact
        Void Ring=1=32 Null Atom,1 Void Talisman
        Void Shard=1=1 Fine Amethyst,1 Refined End Stone,2 Refined Obsidian
        Void Talisman=1=16 Null Atom
        Void Upgrade Stone=1=128 Null Atom,1 Shard of the Shredded
        Void-Polished Engine=1=32 Refined Crying Obsidian,5 Drill Motor,1 Crying-Polished Engine,1 Perfect Amethyst,16 Obsidian Plate
        Voidedge Katana=1=1 Shard of the Shredded,8 Null Ovoid,1 Mysterious Handle
        Voidfang Cleaver=1=3 End Sludgestone,16 Cystblob,16 Rift Coagulant
        Voidfang Dagger=1=1 Void Fang,128 Null Ovoid,1 Atomsplit Katana,16 Null Atom
        Voidforge=1=2 Rune-etched Blade,2 Slimy Engraving,1 Starforge,2 Enquickening,2 Mana Soulstone
        Voidspawn Egg=3=8 Ender Fossil,1 Spatial Tear,8 Riftbound Gel
        Volcanic Engine=1=32 Refined Crying Obsidian,2 Magma Core,1 Void-Polished Engine,8 Unstable Slime Core,8 Void Fragment,25000000 Coins
        Voodoo Doll=1=50 Frozen Fragment
        Vorpal Katana=1=2 Null Atom,48 Null Ovoid,1 Voidedge Katana
        Wand of Atonement=1=1 Revenant Catalyst,64 Revenant Viscera,1 Wand of Restoration
        Wand of Healing=1=24 Revenant Viscera
        Wand of Mending=1=16 Revenant Viscera,1 Wand of Healing
        Wand of Restoration=1=32 Revenant Viscera,1 Wand of Mending
        Warden Helmet=1=2 Shard of the Shredded,1 Warden Heart,8 Summoning Eye,1 Warden Core,128 Revenant Viscera,1 Revived Heart
        Warden Talisman=1=1 Golem Upgrader,1 Defender Talisman
        Warden's Blade=1=1 Warden Core,1 Defender Talisman
        Weak Greedness=1=4 Golden Droplet
        Weeping Fragment=1=192 Enchanted Crying Obsidian,4 Refined Crying Obsidian
        Weird Tuba=1=20 Frozen Fragment
        Wilted Rose Artifact=1=16 Rose of Lies,1 Wilted Rose Ring
        Wilted Rose Ring=1=8 Rose of Lies,1 Wilted Rose Talisman
        Wilted Rose Talisman=1=4 Rose of Lies
        Wise Dragon Boots=1=40 Wise Dragon Fragment
        Wise Dragon Chestplate=1=80 Wise Dragon Fragment
        Wise Dragon Helmet=1=50 Wise Dragon Fragment
        Wise Dragon Leggings=1=70 Wise Dragon Fragment
        Wither Goggles=1=1 Wither Lens,1 Shadow Goggles
        Wither Relic=1=2 Withered Orb,16 Wither Catalyst,1 Wither Artifact
        Witherbound Charm=1=16 Wither Catalyst,1 Withered Orb
        Wormhole Blade=1=2 Stalker Fang,4 Rift Fragment,2 Dimensional Tear,1 Portal Rune
        Wormhole Boots=1=12 Stalker Fang,64 Slimeball,1 Ethereal Boots,10 Wormhole Core,24 Compressed Voidstone,25000000 Coins
        Wormhole Charm=1=24 Abyssal Pearl,1 Wormhole Core,12 Rift Crystal
        Wormhole Chestplate=1=16 Abyssal Pearl,48 Wormhole Residue,1 Ethereal Chestplate,16 Wormhole Core,50000000 Coins
        Wormhole Core=1=24 Devour Essence
        Wormhole Drill=1=24 Wormhole Core,2 Devourer's Heart,12 Abyssal Pearl,1 Ethereal Drill,4 Eye of the Wormhole,1 Soul of the Void,2 Flawless Abyssalite,450000000 Coins
        Wormhole Extender=1=8 Wormhole Residue,4 Dimensional Tear,2 Riftbound Gel
        Wormhole Helmet=1=1 Watcher's Lens,6 Eye of the Wormhole,1 Ethereal Helmet,10 Wormhole Core,30000000 Coins
        Wormhole Leggings=1=8 Dimensional Core,24 Spatial Tear,1 Ethereal Leggings,12 Wormhole Core,45000000 Coins
        Wormhole Sack=1=28 Riftbound Gel
        Wrath of Olympus=1=20 Laurel Wreath,36 Phoenix Feather,14 Scale Bundle,16 Fleece Spool,1 Gorgon's Edge,128 Burrow Relic,3 Manticore Fang,1 Sovereign Crest
        Young Dragon Boots=1=40 Young Dragon Fragment
        Young Dragon Chestplate=1=80 Young Dragon Fragment
        Young Dragon Helmet=1=50 Young Dragon Fragment
        Young Dragon Leggings=1=70 Young Dragon Fragment
        Zealot Artifact=1=7 Golden Eye,1 InfiniEye,1 Zealot Ring
        Zealot Ring=1=112 Summoning Eye,1 Golden Eye,1 Zealot Talisman
        Zealot Talisman=1=72 Summoning Eye
        Zombie Artifact=1=160 Revenant Viscera,16 Revenant Catalyst,1 Zombie Ring,4 Beheaded Horror,4 Rose of Lies
        Zombie Heart=1=32 Revenant Viscera,1 Crystallized Heart
        Zombie Relic=1=448 Revenant Viscera,1 Shard of the Shredded,1 Zombie Artifact
        Zombie Ring=1=112 Revenant Viscera,1 Zombie Talisman,32 Undead Catalyst
        [Lvl 1] Endermite=1=256 End Stone,1 Null Ovoid
        [Lvl 1] Golden Dragon=1=4 Golden Droplet,1 Golden Egg,192 Golden Fragment,1 [Lvl 1] Ender Dragon
        [Lvl 1] Goldor=1=4 Withered Orb,4 Jolly Pink Rock,1 Wither Core
        [Lvl 1] Illusionist=1=5 Shattered Reflection,4 Puppeteer's Thread,128 Enchanted Obsidian,3 Shadow Core,6 Livid Fragment
        [Lvl 1] Livid=1=4 Livid Fragment,1 Shadow Core,64 Enchanted Obsidian
        [Lvl 1] Maxor=1=4 Withered Orb,4 Maxor's Wand,1 Wither Core
        [Lvl 1] Necron=1=4 Withered Orb,4 Necron Aegis,1 Wither Core
        [Lvl 1] Obsidian Golem=1=256 Obsidian,1 Null Ovoid
        [Lvl 1] Phantom=1=4 Shattered Reflection,128 Enchanted Diamond Block,2 Shadow Core,1 Livid Fragment,4 Bound Soul
        [Lvl 1] Silverfish=1=64 Enchanted End Stone,1 Null Ovoid
        [Lvl 1] Storm=1=4 Withered Orb,4 Storm's Wand,1 Wither Core
        """;

    private RecipeList() {}
}
