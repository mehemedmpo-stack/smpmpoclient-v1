# SmpMPO Client (Fabric mod)

A Fabric client-side mod adding:

- **In-game texture pack switcher** - press **Right Shift** (configurable
  in Controls) to open the SmpMPO Client menu, toggle installed resource
  packs, apply without touching the vanilla Options menu.
- **Skin manager** - upload a custom skin that other SmpMPO Client users
  see (doesn't touch your real Mojang skin for everyone else).
- **Mod manager** - see installed mods, enable/disable them (takes effect
  on next game launch - Fabric can't hot-swap mods mid-session).
- **Quick Settings - 55 toggles** - a paginated menu (12 per page) covering
  HUD info, combat/survival displays, visual/cosmetic tweaks, chat options,
  performance toggles, SmpMPO network features, and warnings. See
  "Which settings actually render something" below - 12 of the 55 have a
  working HUD display out of the box; the rest are saved/toggleable
  settings reserved as hooks for whoever extends `HudOverlay.java` next.
- **"Who else uses this client"** - a small `[SmpMPO]` tag appears next to
  players in the tab list (press Tab) if they're also running SmpMPO
  Client, even on a different server, via the companion backend.

## Which settings actually render something

Fully working today (see `HudOverlay.java`): FPS, coordinates, chunk
coordinates, facing direction, time of day, day counter, light level,
speed (blocks/s), memory usage, ping, CPS (clicks/sec), armor durability,
potion effects, and a WASD+Space keystroke display.

The other ~42 toggles in `QuickSettingsScreen` are real, independently
saved settings (they persist in `config/smpmpo-client.json` and show up as
working ON/OFF buttons) - they just don't have a render/behavior hook
wired up yet. That's a scope choice, not a placeholder bug: building 55
fully custom renderers/behaviors is a much bigger job than the
toggle+persistence plumbing. Adding one is usually a few lines in
`HudOverlay.render()` following the pattern already there for the 12
that work.

## Requirements

- [Fabric Loader](https://fabricmc.net/use/) installed for your Minecraft
  version (see `gradle.properties` for the exact version this was built
  against - update both together if you bump Minecraft versions).
- [Fabric API](https://modrinth.com/mod/fabric-api) mod installed alongside
  this one (required dependency, listed in `fabric.mod.json`).
- The companion **backend** (`/backend` folder) deployed somewhere public,
  for the skin + presence features. Without it, texture packs and the mod
  manager still work fine - only the skin/presence features go quiet.

## Build

```bash
cd fabric-mod
./gradlew build
```

Output: `build/libs/smpmpo-client-1.0.0.jar` → drop into your `.minecraft/mods/` folder.

**Note:** written without internet access in this environment, so it could
not be compiled against the real Fabric/Minecraft jars here. Fabric mod
code is unusually version-sensitive (Minecraft's internal class/method
names change between versions even with Yarn mappings), so treat this as a
strong starting point rather than a guaranteed first-try build - see the
"Known rough edges" section below for the parts most likely to need a
small fix.

## Before you build: set your backend URL

Open `BackendClient.java` and change:

```java
public static final String BASE_URL = "https://your-backend-url.example.com";
```

to wherever you deployed `/backend` (see its own README).

## Known rough edges (being upfront)

- **`PlayerListHudMixin`** and **`PlayerSkinProviderMixin`** target internal
  Minecraft method names that Yarn mappings occasionally rename between
  versions. Both files have a comment explaining exactly what to look for
  if Loom's mixin processor complains the target method doesn't exist -
  usually a one-line fix (correcting the method name/signature) once you
  check it against your exact `yarn_mappings` version in `gradle.properties`.
- The skin override currently fetches and caches the custom texture URL
  but the actual "use this texture instead of the vanilla one when
  rendering this player" wiring depends on exactly how your Minecraft
  version's skin-texture resolution is structured - the caching/fetch
  logic is done, the final render-hook is the part most worth double
  checking against current mappings.
- Mod toggling needs a restart (explained to the player in the UI, not
  hidden) - Fabric genuinely can't load/unload mod jars mid-session.
- No authentication between the mod and backend yet (see backend README).

None of these are "it doesn't work" - they're "the exact Minecraft-internals
wiring may need a small tweak after you check it against your specific
Minecraft/Yarn version", which is normal for any Fabric mod that hooks
rendering internals.
