# Baby Companion

Client-side Fabric mod for **Minecraft 26.3**: a little baby animal follows you around. Only you can see it — nothing is sent to the server, so it also works on any multiplayer server.

## Features
- 8 baby animals: kitten, puppy, fox kit, chick, piglet, lamb, bunny, panda cub (textures from resource packs are used automatically)
- Roams freely around you, uses real block collision and vanilla path finding (no glitching through blocks)
- Sits on chests, lies on beds (sleeps there at night), prefers carpets over plain ground
- Follows you when you walk away, sprints when you are far, teleports when you are very far
- Right-click to pet it (hearts, squish animation, sound). Sneak + right-click works as normal.
- Name tag and collar colour (cat and wolf use their vanilla collar, all others get a simple coloured collar)
- Settings screen via ModMenu, stored in `config/baby-companion.json`

## Install
Download `baby-companion-*.jar` from the **Releases** page and put it into your `mods` folder together with Fabric API. ModMenu is optional (needed to open the settings screen).

## Building
`./gradlew build` — the jar ends up in `build/libs`. Every push to `main` is built by GitHub Actions and published as the `latest` release. `./gradlew runClientGameTest` starts the game and runs the in-game test (screenshots in `build/run/clientGameTest/screenshots`).
