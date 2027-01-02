# Eclipse
A Fabric mod for DragSim (Minecraft 26.1.2, Java 25, needs Fabric API).

**Right Shift** or `/eclipse` opens the menu: pick one of the categories on the left, click a group such as **Slayer** or **Item prices** to see its modules, and click a module to switch it or open its screen. A group says how many of its switches are on. The search box finds modules on every page and says which page and group they are in. Right-click a module to put it into **Favourites**, the first category, and again to take it out. The other categories are HUD, Chat, Players, Alerts, Slayer, Combat, World, Mining, Items, Market, Looks, Arcade, Game and Developer. Everything about one thing is in one place: the tiles of your slayer are in Slayer, those of the Rift in World under Rift. The small button beside the search switches the whole menu to your other **Colour scheme**, which you pick under **Settings and news** in the Game category. **Default settings** under a module puts its settings back. `/eclipse toggle fullbright` switches a module without the menu, so a command key can do it too. A **+** shows its settings, such as the size and colour of a tile or the sound of an alert. Every number has a slider, and a box for an exact one. **Move HUD** lets you drag the tiles, which snap to each other, or put them back. `/eclipse who warp` tells which mod adds a command such as `/warp`, and which file that mod is. Right-click a setting to go back to the choice before. Chat suggests what can follow `/eclipse`, such as the names of modules, items and players, and knows your short commands.

## HUD

The tiles hide while the F3 screen is open. With **Translucent blocks** they stay, and those behind its text fade to an opacity from 1 to 100%. **All tiles** in the menu hides them all, and sets where their border is (left, right, top, bottom, two sides, all around or none), what colour is behind them (dark, Amber, Red, Pink, Blue, Green or none) and how strong that is. Each tile can have its own **Border** and **Background colour**. While you have the settings of a tile open, you see it beside the menu. Click a tile in **Move HUD** to move it with the arrow keys (with Shift ten at a time) or to switch it off and on with Delete. Ctrl+Z takes back the last 50 changes. **Examples** in **Move HUD** fills the tiles that have nothing to show with made-up content, so you see how big they get: **My tiles** does it for those you have on, and **All tiles** shows every tile there is, also those that are off. What a tile really shows stays. **Move HUD** has a grid you can switch on: scroll there to change its size, and tiles snap to its lines. Scroll over a tile to make it bigger or smaller. **Inventory** can hide while there is nothing in it.

**HUD Customizer** gives the tiles your own look, all at once or one by one, with a preview in front of sky and grass. Open it in the menu, with a right-click on a tile in **Move HUD**, or in the settings of a tile. Border, background, name and text can each have any colour, or a gradient from one colour into another, downwards or across. Every tile with a name can have an icon: any item of the game or your own picture. Drop a PNG, JPG, GIF or BMP onto the window, or put it into the folder `config/eclipse-icons`. With an icon you can hide the name. The games of the arcade can have another icon than their own. Letters the server or a tile colours itself, such as a profit in green, keep their colour.

The Profit, Session, CPS, Keys, TPS, Skill, Dragon, Drill, Second chat, Third chat, Party, Music, Disturbed, Zealots, Protector, Inventory, Cooldowns, Pet, Active armor, Magic Find, Health and Mana tiles are off until you switch them on. Health and Mana are bars. Profit counts the coins in your purse from that moment. Active armor shows the names of what you wear, the textures or both, below each other or side by side with small names above. The Party tile asks the server with `/p list` when messages do not tell who is in your party, and keeps that answer out of chat.

Click the **Party** tile while the chat or an inventory is open, or type `/eclipse party`, to see everyone's Combat and slayer levels and to manage your party: promote, demote, transfer, kick, and invite a player or an online friend. **Leave** and **Disband** are at the top, and Disband is only there for the leader, like Promote, Demote, Transfer and Kick. When you are neither leader nor moderator, Invite writes `!invite name` in the party chat, and the leader's Eclipse sends the invite. Transfer, Kick, Leave and Disband ask **Sure?** first.

**Music** shows the song you listen to, with its cover, artist, time and lyrics. You can switch each part off. There is no login: Windows and Linux know what Spotify, YouTube, YouTube Music, SoundCloud or any other player or browser plays, and Eclipse asks them once a second. Not on macOS yet. Lyrics come from [lrclib.net](https://lrclib.net), which gets the name of the song and its artist. When a video starts later than the song, change **Lyrics earlier or later**. **Lyrics light up** letter by letter, word by word or line by line. For many songs the site knows when each word is sung, for the others Eclipse works it out from the time of the line. Switch **Lyrics** off and nothing is sent there. When your player gives no cover, or one Eclipse cannot read, Eclipse looks for it in [Apple's song search](https://itunes.apple.com), which gets the name of the song and its artist too. Switch **Cover** off and nothing is sent there.

The Ping tile measures how long the server takes to answer, every two seconds.

The Boss tile times a fight while the boss bar is up, with the health left, then shows how long ago it ended.

The Slayer tile times each quest from the sidebar: time until the boss spawns, then time to kill it.

**Timers** are your own countdowns. Type `20m Forge` or `1h 30m` in the settings of the Timers tile; a banner and a sound tell you when one is done, and they carry on while the game is closed. `every 30m Potion` starts again each time. **Goop Bait timer** is a tile of its own that always stays there: what is left of your bait, or none.

**Dark Auction** counts down to the next one, which starts every two hours from midnight in Germany. A banner and a sound remind you 1 hour, 30, 15, 5 and 1 minute before, each with its own switch, and **Your own reminders** takes any other number of minutes.

## Chat

Chat tabs above the chat box show only party, guild or private messages. What you type goes to the chat of the tab: Eclipse switches with `/chat party` and the like and hides the server's answer, and in the private tab it starts a reply with `/r`. The chosen tab stays active after chat closes, until you join again. A red dot on another tab means that a message came there that you have not seen. The search box next to them shows only messages with your words until you close the chat.

Type a sum such as `=1.5m*3` in the chat box to see the result. Enter puts the result in the box instead of sending the sum.

**Custom executables** sends a command of yours when something happens: chat says something, a mob appears or dies near you, you enter or leave an area, equip a pet, hold, wear or have an item, use a slot of the wardrobe, mine a block, use a profile, open a menu, your health falls under a percentage, or the sidebar says something. A mob within 24 blocks can also set it off when its health falls under a percentage or a number, when it comes near, attacks, gets hit or teleports, or when its name tag says something. The button with the dots has a list to pick from: mobs around you and the known ones, items, blocks, wardrobe slots and profiles. A text with a `!` in front is no command: it shows as a banner with a sound, only to you, such as `!Jump now`. Each waits a few seconds before it can run again. Chat includes what other players write, so choose words only the server uses. DragSim has rules against automated gameplay, and what you let run is up to you.

**Chat customizer** sets how wide the chat is, and how high while you type and while you play, also far beyond the limits of the game.

**Long chat** keeps the last 20,000 messages instead of 100, so you can scroll and search much further back. Closing the game forgets them.

**Keep chat** brings the old messages back when you join again.

A message that repeats within a minute (adjustable) becomes one line with a counter.

**Spam filter** hides chat messages that contain a phrase you add. They come back when you delete the phrase. `[BOSS]` hides what bosses say, and `blocks in the way` the ability warnings.

**Hidden drops** keeps the rare drops of items you name out of chat. The profit trackers still count them.

**Own alerts** shows the same banner for chat messages that contain a phrase you add.

Codes such as `:heart:` turn into symbols while you type.

Right-click a chat message to copy it.

**Short commands** lets `/w` stand for `/warp`.

**Chat commands** answers `!ping`, `!tps`, `!time`, `!holding`, `!cf` and `!8ball` from your party (and guild or private messages if you like), and `!coords`, `!location` or `!loc` with your coordinates at that moment, only in your party. `!warp` (or `!w`) in your party runs `/p warp`, which works while you lead it. `!invite Alex` (or `!inv Alex`) invites Alex to your party, and without a name in guild or private messages whoever wrote it. **Your own** in its settings adds more, such as `discord > our invite link` for `!discord`. It is on for your party, answers what you type yourself in every chat, also the public one, and sends at most one message every 2.5 seconds.

Rare drops show a banner and play a sound. Another sound plays when someone says your name in chat.

## SkyBlock

**Prices:** Eclipse shows what an item is worth. Your own prices, such as `summoning eye > 1.2m`, come first, then what DragSim's market says: the best buy order in the bazaar, or the lowest price in the auction house. For everything else it is the lowest price of the last day you saw yourself.

The **Mining** category has everything for mining and the forge. **Corpse waypoints**, **Wormhole Core** and **Portals** mark a corpse you have seen until it is searched, the core until it is gone, and the way out of a wormhole. The core and the portal have a box too, and Portals puts one around every Gate Tendril you have seen. All of these go when you leave the Wormhole Cave. **Wormhole alert** tells you when one opens near you. **Hide Orion texts** takes away CONSTELLATION COMPLETE, the names and phases of the bosses in the stars, and the sign over a fallen star. It also hides what the chat says about the stars and their bosses, each kind with its own switch; the profit tracker still counts them. The titles of Ophion go too, and a banner says who spawned it instead. **Orion stars**, in the Combat category, marks your next fallen star and draws a path along the ground to it; its settings have a straight line and the colour too. **Drill** is a tile with the fuel of the drill in your hand and how long until its ability is ready, and a banner says when it is. A ~ means the tool does not say how long its ability takes.

**Crafting cost:** Eclipse knows over 500 recipes of `/recipe` and `/forge`. A recipe you open in `/recipe` counts more than the built-in one. When DragSim's site lists one Eclipse does not know, it learns that itself: after you stood still for five seconds it opens `/recipe item_name` for a moment and closes it again. **Not learned yet** in the settings lists those that are left, with a button to learn one right away, and **Learn them on its own** switches it off. The item says what crafting it costs with the prices Eclipse knows, and with Shift what goes in. **Worth crafting** in its settings lists what sells for more than its parts cost. **Goal** next to a recipe puts it on the Goals tile. **From what you own** lists what you can craft right now without buying anything, and what that earns over selling the parts.

**Kills** counts what you kill by name and how many that makes per hour. It counts while you get Combat XP.

**Today** is a checklist: add what you do every day in the settings of the tile, and press Done there. At midnight on your computer all of it is open again. **Notes** puts your own lines on the screen. `/eclipse timer 20m Forge` starts a countdown. **Only in some areas**, in the settings of every tile, hides it everywhere else. **Tab lines** does the same with lines of the tab list: pick them by a word, such as Gems. **Effects** shows your potion effects with their icons and how long they last, red in the last 30 seconds (or as many as you set). Its settings hide the icons, the names, or the effects without an end. **Hide effects beside the inventory** takes away the ones the game draws to the right of it.

**Item page:** `/eclipse item null ovoid` tells what an item does, what it is worth, who drops it, its recipe and what it is used in. Click a part to go on to its page. The market key opens it too when you set it to Item page.

**Goals:** set how many of an item you want, such as `null ovoid > 500`, in the settings of the Goals tile. It counts your inventory, sacks and storages. If Eclipse knows the recipe, it also lists the parts you still need. `coins > 50m` counts your purse. The last line says what everything that is missing costs.

**Cheap offers:** an item in the auction house or bazaar gets a green frame when it costs much less than it usually sells for, than what others ask for it, or than your own price. Look at the item before you buy: a pet or a weapon with fewer upgrades can have the same name.

**Price history:** hold Shift over an item to see its lowest price on the last seven days you looked at the market.

**Compare:** hold Shift over armor or a weapon to see what it changes compared with what you wear or hold.

**Fishing alert** shows a banner and plays a sound when something bites.

**Keep cursor** leaves the mouse where it was when one menu follows another within a second, instead of in the middle.

**Glass inventory** makes your inventory, chests and the menus of the server see-through. Its settings change how dark it is, the outline and whether you see the slots.

**Slot search:** press Ctrl+F in a chest or menu and type. Everything that does not fit goes dark, also on the next pages. Esc ends it.

**Tooltip scroll:** the mouse wheel moves an item description that is too long for the screen up and down. With Shift it moves any description left and right.

**Sacks:** items say how much of them is in your sacks. Eclipse asks DragSim for that when you join, with `/zenith on` and `/zenith sacks`, and adds what drops into them afterwards. Neither the commands nor the answers show up in chat. With **Ask DragSim, also for profit** off, or on another server, open a sack once instead. The settings list everything in your sacks, the most valuable first.

**Sack preview:** point at a sack to see its items beside the menu, like a page of /pv. It is a tile: in Move HUD you put it where you want it, resize it and give it other colours, and there it shows while you point at a sack. Choose between what you have and all that fit in it, with the missing ones dark. Open each sack once, so Eclipse knows all of its items and how they look, because DragSim's own list has no picture of many.

**Storage view:** `/pv` and `/ec` open one menu with the ender chest and all your storage pages side by side, and your inventory below. The open page works as always, the others show what was in them when you last closed them. So open each page once, and from then on you see all of them at once, also after a restart. The menu stays while the next page opens, and pages that have scrolled out of view are not drawn. Click one to open it, or type on the right to find an item in all of them. **Pages in a row** in its settings says how many are beside each other before the next line starts, and they shrink to fit. **Normal menu** brings the server's own back until you close it.

**Wardrobe view:** the wardrobe opens as one menu with all your armor sets side by side, each on a figure of you with its four pieces beside it. Click a set to put it on, also one from another page. Open each page once, and from then on you see all sets, also after a restart. **Normal menu** brings the server's own back until you close it, to put armor in, take it out or take a set off.

**Storage preview**, for when the view is off: point at a page in the Storage menu to see what was in it when you last closed it.

**Trade total** shows above a trade what you give and what you get, and how many items have no known price.

**Drop sources** tells in an item's description who drops it. Open the drop pages in `/bestiary` or `/slayer` and it also knows the chances. **Auction total** shows above your auctions what they make, and **Storage total** above an open storage what is in it. **Item notes** puts your own text into an item's description. **Also stored in** tells in an item's description which storages have more of it. **Eye guard** ignores more clicks on an altar for a moment after you put an eye in.

**Recent searches:** the search sign of the auction house has buttons for your last eight searches. `/eclipse price ovoid` tells you what Eclipse knows about an item without a menu, and `/eclipse worth` what everything you have is worth.

**Marked mobs** outlines the mobs you name, while you can see them.

**Sell price:** on the sign for an auction's price, a button types a little less than the lowest price Eclipse has seen. You still list it yourself.

**Rift names** turns backwards names around, and **Rift mob size** draws the mobs there as big as anywhere else. **Faded souls** shows raised souls as ghosts.

**End nodes** draws boxes around the shiny nodes in the End. **Mining spread** outlines the blocks that break together with the one you mine, once it has seen it happen a few times. It remembers that after a restart; pick Forget in its settings when you change your gear.

**Market key:** point at an item and press O to look it up in the auction house or the bazaar. DragSim has no command for that, so Eclipse opens the menu, clicks the search and types the name for you.

**Forge timers:** opening the forge sets a timer for everything in it. **Box on the screen** in its settings shows all of it with the time left. The **Inventory** tile can show your hotbar too, with the selected slot marked.

**Downtime alert:** when someone writes `!dt` or `!downtime` in your party, guild or a private message, everyone there with Eclipse sees a banner with their name, and the reason if there is one, such as `!dt selling`. It works without Chat commands.

**Party invite alert** and **Trade alert** show a banner when someone invites you or wants to trade. With **Accept key** on, press Y within a minute to say yes to the newest one. **Player notes** keeps what you write about a player, in the menu or with `/eclipse note Alex good tank`. You see it in the party menu and in the banner when they join your party, invite you or want to trade. **Party joins** shows who came into your party and their Combat and slayer levels, once you switch it on. **Broadcasts** does it for giveaways and other news, once you switch it on.

**Chat heads** puts the head of whoever wrote a message in front of it. Copies, the search and alerts still see only the message. For players on other servers of DragSim the game looks up the skin by their name.

**Sidebar**, once you switch it on, turns the sidebar of the server into a tile: move it, size it, and hide lines by a word such as `www`. The old one is back when you switch it off.

**Hide server chatter** keeps who joins and leaves, the advent calendar, boss talk, mana messages and loot rolls out of the chat, each with its own switch. Loot rolls can also stay when they missed by only a little. Alerts and timers still read them. **Hide slayer messages** does the same for what your slayer says, from the boss spawning to its streak, each message with its own switch. **Death hider** hides who was killed by what, except yourself. **Golden Dragon math** shows the answer to its question.

**Nukekubi heads** draws boxes that walls hide. **Dragon hitboxes** shows the parts of a dragon that you can hit, and nothing on other mobs.

The Target tile has a bar with the name and health of the mob you look at, up to 32 blocks away, and keeps it for three seconds. It is off at first.

The Boss health tile has a bar for the health of your slayer boss, with how long it takes at this pace and how far away it is, and one for each miniboss you can see, the closest first. A banner tells its phase.

**Slayer boss outline** outlines the boss you spawned. Its box and line show where it will appear about a second before it does, and then glide onto the boss. **Slayer minibosses** shows a banner when a miniboss of your quest comes and outlines it while you can see it (those of Revenant, Sven, Voidgloom and Voidbound, and any other the chat says has appeared during your quest). Both modules have **Line to it** and **Hitbox** in their settings, on from the start. **Yang Glyphs** marks the beacons a Seraph puts down, and **Radiation beams** its beams and the ring you have to stay in. **Event alerts** shows a banner for a dragon's fireball, "don't move", heart radiation, the Endstone Protector, a special Zealot, a restart and a fire sale. **Rift alert** tells you to use your Phoenix 30 seconds before the Rift closes. **Chat timers** counts down to the next Dragon Egg and the end of your Goop Bait.

**Slayer alert** shows a banner when your boss spawns. The Boss tile keeps your best kill times. The Dragon tile counts the eyes, and during the fight it shows how much health the dragon has left, how long it takes at this pace, and your part of the damage. Afterwards it tells your place and, when you were there from the start, your reward score.

**Pet keys:** type a pet, click the button next to it and press a key. That key then opens the pet menu and picks the pet. It goes through the pages until it finds it.

**Auto clicker** clicks while you hold the mouse button, but not while you mine a block. It goes up to 10 clicks per second, the most DragSim allows. It is off until you switch it on. It plays for you, so make sure your server allows it.

**Slot lock:** point at a slot of your own inventory and press L. Items in it cannot be moved, swapped or dropped until you press L again. That works for your armor too.

**Etherwarp outline** marks the block you would land on while you sneak: green when there is room, red when not.

**Charms** hang from a weapon on a small chain and swing when you turn, walk or strike: any item, or any of the helmet skins as a little head. Open **Charm** on the page of the looks, or **Charms** in the settings of Weapons, click your weapon and then the charm. Like a look, it can be for one item or for all of its kind, and outfits save it. **Charm size** is in the settings of Weapons. Only you see it.

**Kill counter** counts what you kill with each sword, bow, axe and wand, from now on and for all time. The number is in the description of the item, and on the side of the weapon in your hand while **Weapons** is on. Its colour goes from white over bronze (100), silver (1,000), gold (5,000) and diamond (25,000) to mythic (100,000). A new reforge or star does not start it over, but two of the same item share one number. **All your weapons** lists them. A kill counts when you get Combat XP and a mob dies near you, so what someone else kills right beside you can count too.

**Weapons** turns your weapons into others: 68 of them, such as an assault rifle, a minigun, a Thundergun, a ray blaster, a karambit, a katana, a chainsaw, an energy sword, a scythe or an electric guitar, each in 34 paints, half of them animated. They show in your hand, on others, in menus and on the ground, and work with the viewmodel, the animations and the mod Punchy. While you hold or click the right or left button they make a sound out of Minecraft's own, guns kick, flash and draw a line to where you aim. Once it is on, every sword, bow, axe and wand gets one that fits its name or kind. To choose, click **Choose weapons**, one of your items, and a weapon or paint; **For this item** switches to all of its kind ("every bow") or to every weapon, and **No weapon** keeps an item as it is. To move one in your hand, see **Viewmodel**. An item that looks like a weapon strikes in the way of that weapon, with slashes, thrusts, chops or spins in turn, whatever **Animation** says; all other items keep your animation. A Frozen or Glacial Scythe that looks like something else shoots like that, without its **Scythe Beam**. All models, paints and sounds are made in code. Only you see it: it makes no clicks and sends nothing.

**Item looks** draws an item as another one: click it in your inventory, then click what it should look like. **Dye** has every dye of SkyBlock and DragSim for armour, the animated ones too, and mixes your own from up to eight colours. The Devil Clover Dye is Eclipse's own and matches the Green Demon skin, which is in the list as well. **Skin** has every helmet skin of [SkyTrim](https://kamawarskrew.com), with its colours and animations, and takes any other head by the text under "Value" on its page, for example on minecraft-heads.com. The names and pictures come from [NotEnoughUpdates-REPO](https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO) (MIT); the colours are looked up on SkyTrim when you open the page. Dyes and skins show on you as well, and beside the list you see yourself with the look the mouse is on. **Outfits** saves all your looks and runes under a name, and **Wear** changes into them. What you wore before is saved too if it was no outfit yet. **Rune** puts a rune on an item you hold or wear, next to its look: all 69 of SkyBlock and 30 of our own: Embertrail, Ghostlight, Snowfall, eight for swords, bows and wands that play a short animation where something you killed stood (Black Hole, Tornado, Firework, Dissolve, Thunder, Frozen, Coins and Souls), eleven auras and eight for pickaxes and drills. The auras are around you all the time in third person: Halo and Star Crown for helmets, Helix, Orbit, Atom, Angel Wings and Demon Wings for chestplates, Vortex and Saturn for leggings, Summoning Circle and Ripples for boots. Those for pickaxes and drills show while you mine a block and when it breaks: Gem Burst, Molten Core, Crystal, Prism, Meteor, Storm, Permafrost and Rift. It only shows the runes that go on the item you clicked: a bow has others than a sword, a pickaxe or a piece of armour. A rune that is on the wrong kind of item does nothing. Most of those of SkyBlock for chestplates and helmets show while you stand still. What arrows, axes and kills look like is our own idea, because SkyTrim only shows the runes of armour. Only you see all of it.

**Scythe Beam** draws a line where a Frozen or Glacial Scythe shoots, in place of its clouds and snowflakes. Yours starts at the head of the scythe, wherever a texture pack or another mod puts it. Set how wide and high it is, and its colour.

Slots are coloured by the rarity of the item, in your inventory, every menu, the auction house and all pages of the storage view. Choose one of 14 backgrounds (full, circle, glow, outlines, corners, lines and more) and its opacity. While its settings are open, the menu shows a slot of each rarity.

**Damage numbers** are shortened (`1,234,567` becomes `1.2M`, or one of five other ways), left as they are or hidden, and you can keep only the critical hits, which stand out in a colour you choose. The DPS tile counts the hidden ones too.

**Warden/Protector waypoint** marks the Warden and the Endstone Protector while they are up, each with its own switch.

The screen edges turn red when your health is low, and a banner tells you when your inventory is full.

**Wardrobe keys** are the same for your armor: type the number of a set or an item in it, such as `necron`, and give it a key. That key opens the wardrobe and puts the set on. While the wardrobe is open, the hotbar keys (1 to 9) click the button of the armor set in that column.

**Hotbar cooldowns** shades an item on the hotbar until its ability is ready, with the seconds on it. An item can have a second ability for a right-click while you sneak, such as Astral Rift on a Hyperion with Wither Impact. Each one counts on its own.

**Low mana**, once you switch it on, shows a banner when your mana falls below 20%, or whatever you set. **Effect ending** does the same 30 seconds before one of your potion effects is over. **Break reminder** speaks up after an hour of play, or whatever you set. **Best RNG meter** goes through everything the meter of your slayer can be set on, at the live prices, and says in chat which one earns you the most and how long it takes. The meter keeps what is on it when you pick something else, so it also tells you when to change: a valuable item while it fills, for its higher chance, and a cheaper one as soon as the full meter gives that for sure. For Sven Packmaster IV and Fenrir, open their meter in `/rng` once, so it learns everything that is in there. It counts how much more often the meter gives it to you, with the odds of your tier, your Magic Find and, for pets, your Pet Luck, which counts five times as much, and what DragSim's shops, the bazaar (at once or with an offer) or the auction house pay, whichever you pick in its settings. A price from a single odd sale does not count. `/eclipse rng` shows the best of all meters, dragons, mining and the first dungeon floor included, and in the menu of `/rng` the best one is green. Beside each meter stands a list of everything it can be set on, the best first, with the coins it brings you for each boss and where to sell it (**List beside the meter** in its settings). Click one for its page, and right-click it for its price graph. On your meter, slayer bosses count at once, and everything else within about three minutes, because that comes from DragSim's site. `/eclipse rng 5 judgement core` tells how long five of them take with what is on your meter already, at your pace, or at the one you add, such as `at 60/h`. **Slayer levels** tells after a boss how many more like it the next slayer level takes, from the second one on. From the second boss on it also tells how long they take at the speed of your last ones.

**Status** writes whatever you like above your head, that of a player you name, or everyone's. In *You and your items* pick "Write texts": each text has its own colours (type them, such as `#FF8800 red`, or click the palette, with Shift for one more), a style (Plain, Fade, Flow, Rainbow, Pulse, Wave or Typing), and can be bold, italic, underlined, struck through or scrambled. Inside a text `&c`, `&l` and `&#FF8800` change what comes after them. Size, height, the dark plate behind it and from how far you see it can be set for all. Only you see them, your own in third person.

**Party outline** draws a coloured line around the players of your party, and around your friends if you like. Only around those you can see anyway, not through walls.

**What's new** lists what the last builds brought. A short banner tells you after an update.

**Friends** in the menu, or `/eclipse friends`, shows which of your friends are online and where, with buttons to message or invite them.

**Kill times** tells in chat how long a boss took and what your best is. `/eclipse help` lists the commands.

**Slot binds:** point at a slot of your inventory, press K, then do the same over a hotbar slot. Shift-click either one to swap them. K over a bound slot unties it. Lines show what belongs together.

**Profit trackers** count what something brings you, minus quest fees, eyes, goop and what the caches would have sold for. Each is a tile and a module of its own: Revenant, Voidgloom, Voidbound, Sven and Crypt Cache are in the Slayer category, Orion in Combat, Dragon, Warden (with Protectors), Zealot and Disturbed in World and Mining in Mining. A tile shows while you do it, or always. You choose what is in it: the first line, the profit with or without what it makes per hour, the kills, the costs, how long you did it, and how many drops, sorted by worth or by how many, with or without their worth and pictures. Each can have a goal for the session, a number of kills or millions of profit: the tile says how far you are and how long it takes at your pace, and a banner tells you when you are there. **See all trackers with an example** shows all of them with made-up numbers, and **This look for all trackers** copies the look of one. Those you have not moved stand one below the other. Each shows the session or all time; bazaar, auction or NPC prices are for all of them. NPC prices come from DragSim's own list, also for pets, and from the items you had or saw in a menu. What has none counts at its market price. `/eclipse profit` opens all of them with their loot and the reset buttons, and `/eclipse profit reset` starts a new session everywhere and keeps all time. `/eclipse recap` sums up what you did since the game started: the time, what your purse gained or lost, the profit of everything the trackers counted, also before a reset, and your rare drops. It is a card, also in the menu as **Recap**, and **Copy as picture** saves it to your screenshots and puts it on the clipboard. Click a drop to leave it out of the profit, for what you keep. **Past sessions** keeps the last 200, each ends when you reset it or close the game. **What pays most** compares everything you did by coins per hour. On DragSim the drops of bosses and Zealots, and the Zealots you kill, come from the data it sends for mods, so what you buy, trade or craft does not count. Without that data, Eclipse reads chat and your inventory, and loot that goes into a sack without a message is counted when you open the sack before and after. Point at a rare drop to see how many you should have had by now, once you opened its drop page in `/bestiary` or `/slayer`. **Kills per drop** says in chat how many kills a rare drop took.

**Hidden commands** keeps commands of the server out of the suggestions. **Auto sprint** holds the sprint key for you.

**Quick forge** puts your last picks, up to 12, beside `/forge` and its Select Process menu. In `/forge` a pick goes into the first free slot, and you only confirm it. The × takes one off the list. **Quest swap** cancels your old quest when you pick a new one, once for each pick; it is off until you switch it on.

**Inventory buttons** are your own commands above and below the inventory, such as `Hub > /warp hub`.

**Auto AFK** starts when you type `/afk` on DragSim. When you are not in the Village it goes to `/hub` first. It opens the menu again when the server closes it, and joins again after a lost connection. Close the menu yourself and it ends.

**AFK games** adds fourteen games beside the menu of `/afk`: Block Miner, Dungeon Run, Rock Simulator, Flappy Phantom, Snake, 2048, Falling Blocks, Slots, Blackjack, Poker, Roulette, Higher or Lower, Creeper Mines and Rocket. They are played for chips that exist only in Eclipse. Poker has three modes: five cards against the house, Texas hold'em against three others, and the same with eight powers that cost mana, such as another last card on the table or a Joker. Esc goes back to the list. The frame button at the top of a game keeps a small tile of it on your screen after you leave the menu, with your score, chips or what your crew mines. Move and resize it like any other tile, and click it while the chat or an inventory is open to go on playing, wherever you are. In Flappy Phantom you fly between towers of end stone, which turn into obsidian and then crying obsidian. Later end crystals sit in them, and some go off early and blow another way through. Boxes hold a laser beam, a fireball, a totem, a star, slow time or a rocket, used with E, and after every 35 towers you need them against the Ender Dragon. The Block Miner takes most of the screen and shows an island in the End in 3D: you start with end stone and obsidian, from layer 36 on you dig in a wormhole, through slime, amethyst, crying obsidian and its cores, and from layer 76 on in a star. Your crew works around the block on its own, each layer you break through gives a gem for the tools (crits, auto swing, a night shift for while the game is closed), gold veins start a rush, goals add 5% each, thirteen more are secret until you stumble over them (each has only a hint, and adds 2%), now and then a thief runs around the block who has to be hit eight times before he gets away with a twentieth of your blocks, and starting over gives stars that make everything 10% faster, a little less each after the first hundred. The block has a weak spot that moves: every hit there is a crit, and a row of them is worth more and more. Three skills (keys 1 to 3) blast the block, make your clicks five times as strong or call a gold vein, and jobs pay gems. Some gold veins hold one of twelve relics, which make everything faster for good. On every 25th layer stands a guardian, and the block does not break until it falls: hit it, best in its weak spot, and click the shield in time or it heals, or leave it to your crew for five minutes. Some leave an egg with one of eight pets, which you can also buy for gems. The one with you helps with each of its ten levels. Trials are new starts with a rule, such as no crew, no clicks or 15 minutes, in which stars do not count. There are five with five levels each, and every level adds 3% for good. With 100 stars you can be reborn: crew, stars, gems and tools go, but everything is three times as fast and you get souls for perks, like a foreman who hires on his own, as many as he can pay and the best for the price first. But each rebirth also makes the rock four times as hard, the crew four times as dear and the tools dearer, and the next one needs three times as many stars, so every one takes longer than the one before. The Dungeon Run is an RPG in 3D: gather a team of up to four (twenty-five heroes, called with Summoning Eyes, of which the mythic ones come with a chance of 1% and the divine ones with 0.5%, each with a skill of their own, and a page that shows it with all its numbers: press the i beside them, or click their card on the way down), walk down a hundred floors through twenty places, from the Crypts and the Dragon's Nest over the Wolf Den, a sunken temple, a copper works and a hall of mirrors to the Eclipse, and fight turn by turn, with a boss on every fifth floor. On two of every five floors stands an altar that gives you one of three blessings until you are back in the camp, such as sharper blades, thorns or a dark pact. Some groups are led by a champion, whom you see by the glow around it: it strikes twice, feels less, heals itself or makes you bleed, and leaves more behind. On most floors sits somebody who means no harm: bring them to the way down, recruit them, let them go, kill them, or hypnotise them if you have a mage in your team. That decides what helps you against the boss of floor 100, and which of six endings you see there. Each ending leaves you something for good, and the Story tab of the camp shows your goals. Sixteen secrets wait to be found, and each gives a Summoning Eye: the camp only shows a hint until you did it. You aim at a part of the body: without its arms a mob hardly hurts, without its legs it crawls and is easier to hit, without its head it is dead. You slash, thrust or smash: they cover a part of themselves, learn where you strike, and only a smash breaks a cover. They strike back in ways of their own, and a press of Space at the right moment blocks a blow. They take limbs from you too. When one gets ready for a terrible blow, guard, or call the coin. The bosses are far too strong, but the books on the floors before them tell a secret, other keys every time, that turns the fight. With one leg you hop, without legs you crawl, and every leg that anybody lost makes the whole team slower. While something hunts you, the team can trip and fall on one pile, and then the monster strikes first. A lost eye darkens half of what you see, and without both the screen stays black and you only hear what is around you, from where it is, until a crystal or a Summoning Eye helps. Between the floors are ten secret ones, each with mobs, a guardian and many chests of its own. Their hatches are always on the same floors, and come again every 40 floors. Some open once you have read all three books of a place and the heroes named on their back are still alive after the boss. Others want a keepsake: four of them lie in chests, are yours for good, and you wear one at a time, which also gives you a blessing. One only opens for somebody who has lost an eye. Each guardian that falls for the first time makes your team 2% stronger for good, and the Doors tab of the camp has the hints. V switches between your own eyes and the view from above. In the Rock Simulator the screen is black and the game is silent until you press Esc.

**Leaderboards** show the ten best at every game of the arcade and your own place: blocks mined, how much of the Block Miner or the Dungeon Run is done, rebirths, guardians, floors, levels, flights, snakes, scores, the longest time as a rock, biggest wins and most chips. Open them at the top of the list of games, with the helmet button of a game, in the menu, or with `/eclipse leaderboard`. You are only on them after you click "Put me on the boards", which shows your name and scores to everyone, and "Take me off" deletes both again. Mojang confirms once that the account is yours, so nobody can play under your name. The boards are in a small free database, so the mod asks for all of them at once, at most every ten minutes while you look, and sends better scores at most every half an hour after you played. What the database does is in the folder `supabase`.

**Command keys** give a key a command: type the command into the empty line, click **Set key** and press the key or an extra mouse button. The other way round works too. Escape keeps the old key. One press sends it once, and never while a menu or the chat is open. `{pos}` in any command becomes your coordinates, such as `/pc {pos}`.

**Achievements** gives medals, from Bronze to Mythic, for bosses, drops, coins and the arcade games. They are counted from what the profit trackers and the games have saved, so everything from before counts too. `/eclipse achievements` shows them with the way to the next one. A medal stays when a tracker is reset.

**Drop scenes** plays a short film for the rarest drops. Every drop has four, and each time a random one plays, never the same twice in a row. The first is its own: ash becomes a phoenix and falls apart into ash again, a scythe blade breaks out of the Atoned Horror's axe while you fight, a Scatha runs into a lasso, end crystals bring a dragon back to life. The items and pets have their real textures: heads as on Hypixel and DragSim, and everything else as your resource packs draw it. The Warden Heart, the scythe blade and the Shard of the Shredded are seen through your own eyes. An Archfiend Dice stops on a six, tips over once more and shows a seven, and what is left of it is an Archfiend Dye. The rare drops of Draco, Typhon, Python of Delphi, the Chimera and the Lernaean Hydra have one as well: Zeus strikes Typhon down with his thunderbolt, the Hydra loses head after head to your blade. The Astral Dragon, the Glacial Dragon, and Sven and Fenrir have them too: a constellation wakes up as a dragon, a whelp breaks out of its egg of ice, and Fenrir bites a piece out of the moon. The Antares, Labyrinth, Lionheart, Bronze and Starfall Dyes have one each. A Fallen Star has a quick one: it drops out of Orion's belt. The films of Orion's drops also play when the drop goes straight into a sack. The other three are chosen to fit the drop, in its own colours: a chest that cannot stay shut, all rare drops rolling past until yours stops in the middle, chains that break one by one, a hand out of a grave, a forge, a stone split with a pickaxe, a gate of twelve stones, a ritual, an enchanting table with its bookshelves, a new constellation, a storm, many small ones that become a big one, a serpent, three pots with a pet in one of them, a flower, a cauldron, and a brush that paints the air. **Every film** in its settings lists all drops: play each film, switch single films or all of a drop off, or remove them. Removing asks first, and a button brings back what you removed. A drop without any film left shows its message as usual. Backspace skips the one that plays (you can pick another key), and **Save a picture of it** takes a screenshot of each at its best moment, except for Fallen Stars. It goes to your other screenshots and not to your clipboard. The chat stays quiet during a film, the drop included, and shows everything when it is over.

- Items: Warden Heart, Warden Core, Giant's Core, Necron's Handle, Shard of the Shredded, Scythe Blade, Implosion Scroll, Wither Shield Scroll, Shadow Warp Scroll, Judgement Core, Golden Egg, Frozen Core, Void Core, Soul of the Void
- Voidbound Dragon: Empyrean, Voidstalker Carapace, Soul of the Forgotten, Eye of Nihility, Singularity Core, Peak of the Void, Rift Apex, Void Knight Skin, Eclipsed Knight Skin
- Astral Dragon: Astral Core, Astral Rune, Captured Starlight, Astral Orrery, Stagehand's Binding, Arcane Capacitor, Astral Dye, Astral Egg
- Glacial Dragon: Glacial Heart, Glacial Snow Globe, Glacial Whelp, Glacial Dye
- Sven and Fenrir: Howl Rune, Gleipnir Link, Red Claw Egg, Moonbitten Fang, Grizzly Salmon, High Class Archfiend Dice
- Dyes: every dye of SkyBlock and DragSim. The Archfiend, Astral and Glacial Dyes and those of Orion have a film of their own, the others share four in their own colours
- Pets: Phoenix, and only when they are legendary: Scatha, Bal, Obsidian Golem, Endermite, Silverfish, Ender Dragon, Glacial Whelp

**Storage search** finds an item in every ender chest page, backpack and sack you have opened, as it was when you last closed it. For two minutes after a search, matching items are marked in every storage you open. Click one in the list to open its page or its sack, with the item marked, or right-click it to forget that storage.

**Storage overview** shows all those storages side by side. Point at an item to read it, and click an ender chest page or a backpack to open it. It fills as you open your storages.

**Sign Enter** lets Enter finish a sign, for servers that ask for numbers on one. Shift + Enter still goes to the next line. It is off until you switch it on.

## Bazaar

**Outbid alert:** Eclipse asks DragSim's market every 30 seconds whether someone pays more than your buy order or asks less than your sell offer, and tells you with a banner, a sound and a line in chat. It learns your orders when you open them in the bazaar. A new one it finds by itself: when an order with the amount and the price you just had in the bazaar shows up in the market, it is yours. It also notices when one is gone from the market because it was filled. DragSim updates its market every 30 seconds, so all that can take up to a minute. The **Orders** tile lists them and says whether each one is still at the top. Nothing but the question itself is sent.

**Cancel when outbid** opens your orders and cancels the one that was beaten. **Open a new order** then goes to the page where you put in the next one, and leaves the amount and the price to you. Both are off at first, wait until you have no menu open, and stop when you close one. Together they cancel first and open the new one after that.

**Best price:** on the sign for an order's price, a button types one coin more than the best buy order, or one less than the lowest sell offer. **Filled alert** tells you when an order is complete, and the **Orders** tile keeps all of them on the screen: green at the top, red when outbid, with how many items are ahead of yours and how many yours still waits for, and "filled" once it is complete. When somebody else has the same price, the market does not tell how much is left of yours.

**Stack price** warns in red when the buyers of the bazaar do not want a whole stack for the best price. **Price movers** lists what rose or fell since the last day you played.

Eclipse asks DragSim's market for its prices every three minutes, so all the values Eclipse shows are right without opening a menu first. Your **Own prices** in the settings of **Prices** come before them. **Flips** lists what pays when you buy with an order and sell with an offer. Type what the market keeps into **Market fee** in its settings, and Flips and Worth crafting count it in. **Deal alert**, once you switch it on, tells you when something is listed that earns enough coins when you sell it on, and then asks the market every 30 seconds. **Auction deals** lists everything that does. Both take off the listing fee and the tax of the auction house. Items with upgrades and pets are left out of the auction prices, because they cost something else.

**Overprice guard** makes an auction ask for a second click when it costs far more than its item usually does; the item's description then says how many times. Upgrades on the item do not count, so some of those are fair.

**What you paid** remembers what you buy from now on. The item's description then says what you paid last, when, and how much more or less it is worth now, and **Your purchases** in its settings lists everything day by day.

**Missing accessories** lists those you do not have yet, the cheapest first, and whether to craft or to buy each one. Of accessories that are made out of each other it shows only the next one. DragSim's site tells what you have, so something new can take a while to count.

**Auction alerts** tells you when someone lists the same item for less than you, bids on your auction or buys it, and when nobody did. DragSim's market lists the sellers by name, so there is nothing to set up. **Your auctions** in its settings shows all of them. **Undercut items** makes them red in Manage Auctions while someone asks less; items with upgrades and pets are left out, because one can be better than the other.

`/eclipse graph null ovoid` draws the price of an item over the last days. The market key can do that too: set what it opens to Price graph.

**Price alerts** waits for a price: `null ovoid < 300k` tells you when you can buy one for less, and `null ovoid > 2m` when you get more for one. **Shop price** shows what a shop pays, in green when that is more than players pay. **Ironman prices** makes that the worth of every item, for players who cannot trade.

`/eclipse player` shows your own page, and `/eclipse player Alex` or only `/eclipse Alex` shows a player's skills, slayers, coins, networth, items, pets, kills and collections, as far as they let others see them.

`/eclipse networth Alex` asks DragSim's site what a player has. Without a name it looks you up.

Cancel when outbid and Open a new order click in menus for you, so check DragSim's rules before you use them.

`/eclipse player` opens your player page from DragSim's site, and with a name behind it that of someone else. It shows the player in their armor, their networth and how old all of it is, and has tabs for skills and progress, the inventory, the wardrobe with the set in use, the ender chest, every storage page, accessories, pets, and kills and collections. Items are in the slots they really are in, with their stats, stars, upgrades, dyes and prices. A player with several profiles has a button to switch between them.

## World

**Crosshair** draws your own one: its length, gap, thickness, dot and colour, and red on mobs. Minecraft's attack indicator is part of the old crosshair, so set that to Hotbar in the video settings to keep it. **Block outline** draws coloured lines around the block you point at. **Clear weather** and **Time of day** change only the sky you see.

**Own hands** shows your arms in first person without the mod Punchy: your items sit in your fist as others see them and move with it, both hands take big guns and poles, empty hands punch with the left and the right fist in turn, and they sway as you walk, run, jump and land. **How much they move** makes that weaker or stronger. It works with the viewmodel, the animations and the weapons, and stays off while Punchy is installed.

**Inspect** lets you look at what you hold, as in shooters: press V (or the key you choose) for one of the ways that fit it, such as both sides, a spin around the finger, a toss, a fan of the butterfly knife, a look through the scope or a solo on the guitar. Every weapon has four or five. An attack, a right click or another item ends it, and the hand goes back smoothly.

**Idle moves** let your weapon breathe in your hand, and about every 12 seconds without a blow or a click it does something small, such as a twirl, a new grip or a tap. Choose how often, whether it breathes, and whether that goes for everything you hold. With **Weapons** on, each gun also has its own shot, such as the pump of a shotgun or the bolt of a sniper, and everything else has three to five blows of its own and a move for a right click, which **Right click moves** there turns off. Each one also has two ways to come out when you swap to it, such as a sword from its sheath or a bat you catch. The Thundergun blasts a wave of air instead of a bullet, and after two shots it gets a new cell. **Draw moves** turns those off, and so does **No re-equip**. The flail and the nunchucks have a real chain: its links, and the ball or the other stick, swing with every move of your hand, a little stiffer than a charm. **Weapon speed** makes all those moves faster or slower, for all weapons at once and for each one on top of that.

**Viewmodel** moves, turns and sizes the item in your hand. With the **Punchy** mod, which draws the hands itself, it moves your arms and the item together. **What moves** does the same with any other mod, or without one. **Move only the item you hold** gives the item in your hand, a weapon or anything else, a card of its own: it moves, turns and sizes only this item, while your hands stay where they are. Two items with the same weapon look can have different places. A reforge or stars change nothing about it. In the hands of Punchy this works only for items that look like a weapon. **Animation** and the line of **Scythe Beam** do not change what Punchy draws. The line of **Scythe Beam** follows it. **Animation** sets how fast you swing, how far your hand goes in each direction and how it turns, on top of the normal swing or in place of it. Click **Add** next to **The item you hold** to give an item its own settings. Your hand swings while you change them. **No re-equip** changes the item at once when you swap. Only what you see changes, not your clicks or damage.

**Freelook**, **Camera**, **No fog**, **Hide explosions**, **Hide armor**, **Hide item name**, **Hide game bars** (hearts, hunger, armor, XP, air, effect icons and boss bars, each with a switch), **Hide close players**, **Hide players in the Hub** (your party and your friends stay if you like), **Player size**, **Hit marker** (lines at the crosshair when you hit a mob, red when it dies), **Block looks** (click a block in the list, then what it should look like), **Hide particles** (pick from those you just saw, or type part of a name such as `snowflake`) **Muted sounds** (pick from those you just heard, or type part of a name such as `anvil`) and **Swapped sounds** (such as `anvil.place > note_block.bell`) only change what you see and hear.

**Borderless window** fills the screen without a frame. The pause menu has buttons for the Eclipse menu and for quitting the game.

**Screenshots** shows your pictures. Click one to open it. Every new one is also copied to the clipboard, ready to paste, unless you switch that off in its settings. On Linux that needs `wl-copy` or `xclip`. **Screenshot preview** shows a new one for a moment at the side.

**Quick join** puts your last server on the title screen and shows how many are online.

**Auto reconnect** joins the last server again after a lost connection: up to five tries, with a longer wait each time, and never after a ban or a login from somewhere else. It is off until you switch it on.

**Route** leads you from spot to spot and starts over at the end. Switch it on, look at a block and press N to add it. You can also copy a route, or paste one from another mod that shares routes as `[{"x":1,"y":2,"z":3}, ...]`.

**Hide maxed skill XP** takes "+29,284 Combat (100.0%)" out of the text above the hotbar once a skill is at its highest level. Your health, mana and the skills you still level stay, and the kill counter and trackers work as before.

**Hide pop-ups** takes away those about recipes, advancements and the tutorial.

**Zoom:** hold C to look closer. Switch it on in the menu first.

**Import from another mod** (Game, Profiles) takes over what another mod kept, so you can remove it. The drops of Zenith, Dragsim Utils and Endsight come over by themselves from your config folder: when you join a server, and when you open this window. Eclipse then has the higher of the two numbers, so nothing counts twice, and **Drops when you join** turns the first one off. For anything else drop any `.json`, `.txt` or `.csv` file into the window, or copy a drop list such as `Voidgloom kills: 214`, `Null Ovoid x3` and press **Paste**. It shows what it found in those before it changes anything: drop totals and kills, hidden chat messages, command keys, short commands, inventory buttons, own replies and prices, and waypoints. What you have already stays. **Keep the higher number** is right when Eclipse and the other mod ran at the same time, **Add to my numbers** when Eclipse came later. How your totals were before is kept beside `config/eclipse-profit.json`.

**Profiles** save everything that is on, its settings and the places of the tiles under a name. `/eclipse mining` uses the profile called mining, and Command keys can send that for you. Your own lists are the same in all profiles. You can copy your settings to share them, or paste those of someone else as a new profile. **By area** in its settings uses a profile by itself while you are somewhere, such as `mines > mining`. **By armor, items or mining** does the same while you use a slot of the wardrobe, wear or hold something, have items in your inventory, have a pet out, or mine a block; the first line that is true wins, and comes before the areas. Open the wardrobe once, so Eclipse knows your sets. Mining ends half a minute after the last block, which you can change. What you change there stays in that profile, and your usual settings come back when you leave: they are the profile called Everywhere else.

**Waypoints** in the menu saves the spot you are standing on and shows it in the world with its distance and in the colour you pick, and with a line to it if you like. Coordinates another player posts in chat, such as `x: 12, y: 64, z: -300`, are marked for two minutes. **Share** puts a waypoint into your chat box in the same form.

## If something does not work

Eclipse knows how DragSim words most of its messages and menus. If something is missing, add boss names under **Boss** and storage page titles under **Storage search** in the menu.

If a module runs into an error, only that module stops, and a red chat message names it.

If something never shows up on your server, open **Developer, Copy server text**. It copies how the server words its sidebar, the names of mobs around you and what Eclipse found at the last miniboss, tab list, boss bars, held item, chest titles, bazaar and recipe menus, and messages, so the pattern can be corrected. Player chat should be left out, but read it before you share it, because names or a stray message can be in it.

## Developer mode
Every push to `main` builds the mod and replaces `eclipse.jar` in the `dev` release. With developer mode on, the game
fetches that build and swaps it in without a restart.

1. Install `eclipse.jar` from the [dev release](https://github.com/JayNaan777/Eclipse/releases/tag/dev).
2. Turn on **Developer mode** in the menu.

It looks for a new build every 75 seconds. With a GitHub token it does every 10 seconds: copy one and click
**Developer, Paste GitHub token** in the menu. It is stored as plain text in `config/eclipse.properties`, so never share that file.

Only code in `dev.eclipse.live` is swapped live. Changes elsewhere (mixins, hooks, the updater) need the new jar
and a restart; the game tells you when that happens.

Developer mode runs whatever this repository publishes, so anyone who can push here can run code in your game.
