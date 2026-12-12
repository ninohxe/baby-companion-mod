# Baby Companion

Client-side Fabric mod for **Minecraft 26.4** (and 26.3, branch `mc-26.3`): a little baby animal keeps you company. Only you can see it — nothing is sent to the server, it has no collision with you or anything else but blocks, and it works on any multiplayer server.

## Features
- 9 baby animals (kitten, puppy, fox kit, chick, piglet, lamb, bunny, panda cub and a reindeer calf), each with all its vanilla looks (cat and wolf variants, fox and rabbit types, sheep colours, pig/chicken climates, panda genes — without the sneezing one). Option "Look": always the original Minecraft look (default, also against Fresh Animations / EMF), or the look from your resource packs.
- Roams freely around you with real block collision and vanilla path finding; walks around shelves, villager workstations, anvils, fences and open trapdoors, swims to the nearest shore
- Sits on chests, sleeps on beds, loves carpets and cushions/pillows from furniture mods; rarely pops up its own little cushion bed (stays in the world for a few minutes) or a ball to play with — left-click or walk into the ball to kick it. Sometimes (5 %) it brings the ball back to you, sits down and puts it in front of itself
- Own resting poses: loaf (legs tucked) and sploot (belly down, legs stretched) with slow breathing; switches between sitting and lying; naps for 30–60 seconds on beds and cushions with little rising "z z z" and closed eyes (eyes are found in the texture, so variants and resource packs work)
- Follows you, sprints when you are far, teleports when you are very far
- Right-click: pet it (hearts, squish). Shift + right-click: pick it up (cuddle in your arms or lift it up high), shift + right-click again to put it down (can be switched off)
- Collar (cat, wolf) or triangle neck scarf (all others except the chick) in 16 colours, picked from a colour wheel
- 13 hats, scaled to the size of the animal's head
- Reindeer calf: own chubby, fluffy model and texture made for this mod, about 1.3 blocks tall (head), with a matching hitbox. Gear chosen in the menu with its own wheel: harness with bell, scarf, fairy lights in the antlers and saddle blanket, each on or off (dyed with the colour wheel); variant "Red nose" with a softly glowing nose. Moves its neck and head (nodding while walking, looking around, grazing, tilting its head when you look at it), lies like a real deer, and every few minutes bounces around you for 5 seconds with floppy ears and a chiming bell. It can be petted every 10 seconds and happily shakes its head afterwards (no cushion, ball, carrying or hats)
- Settings screen via ModMenu (drop-down lists, colour wheel, live preview), stored in `config/baby-companion.json`

## Install
Download `baby-companion-*.jar` from the **Releases** page and put it into your `mods` folder together with Fabric API. ModMenu is optional (needed to open the settings screen).

## Credits
- Hat models and textures: from the "Custom Hats" resource pack by ninohxe (used with permission of the author). The large crown, the permits and the scarves of that pack are not included.
- All animations and the scarf/cushion models are made for this mod. No assets from other mods or resource packs are used.

## Building
`./gradlew build` — the jar ends up in `build/libs`. Every push to `main` is built by GitHub Actions and published as the `latest` release. `./gradlew runClientGameTest` starts the game and runs the in-game test (screenshots in `build/run/clientGameTest/screenshots`).
