# DillyyXmas 2.0

## Requirements
- Paper 1.21.4 (Java 21)
- Citizens 2.0.44 or a compatible newer build
- Vault/economy and other integrations required by your existing server setup

## Install
1. Install Citizens on the server in addition to DillyyXmas. Citizens is a required dependency for the player-model Santa NPC.
2. Put the DillyyXmas JAR in `plugins/` and restart the server.
3. Stand where Santa should appear and run `/xmas adventnpc set`.
4. Santa uses the Minecraft skin belonging to `b9nja`, configured under `advent-npc.skin-owner` in `config.yml`.
5. Right-click Santa to open the Advent GUI. Use `/advent` as an alternative.
6. Run `/xmas adventnpc remove` to remove Santa and the physical calendar.

The physical calendar uses display entities, so it does not replace or permanently modify the blocks behind it.

## Build
GitHub Actions builds the plugin with Java 21 and Maven using `.github/workflows/build.yml`. The Citizens API is a `provided` dependency and is not bundled into the DillyyXmas JAR.
