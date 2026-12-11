# Onyx

External triggerbot for Roblox. It only reads memory (`ReadProcessMemory`) and clicks with `SendInput`. Nothing is written to or injected into the game.

## Build (Windows)

Requires Visual Studio 2022 (C++ workload) and CMake 3.20+.

```
cmake -B build -G "Visual Studio 17 2022" -A x64
cmake --build build --config Release
```

The exe lands in `build/Release/Onyx.exe` with `offsets.json` copied next to it. ImGui and nlohmann/json are downloaded by CMake on first configure.

## Offsets

On start (and on **Settings → Reload offsets**) Onyx loads offsets in this order:

1. Each URL in `offsetUrls` in `config.json` (default `https://projectone.lol/offsets.json`)
2. `offsets.json` next to the exe
3. The dump compiled in (`version-70bb79661b974de9`)

projectone.lol sits behind a Cloudflare challenge, so a plain HTTP request is usually refused. When that happens Onyx says so (hover **Reload offsets**) and falls back. After a Roblox update, drop the new `offsets.json` (decimal or hex dump) next to the exe and press **Reload offsets**. The Settings tab shows the dump version and the running client version, red when they differ.

Both dump formats are read: projectone.lol and [RbxDumperV2](https://git.imtheo.lol/theo/RbxDumperV2). For RbxDumperV2, copy `version-xxxxxxxx/Offsets.json` from its output folder next to `Onyx.exe`, rename it to `offsets.json` and press **Reload offsets**. Its separate `Primitive.Rotation` and `Primitive.Position`, `Player.ModelInstance` and `Instance.NameContainer` names are understood.

Fields a dump leaves at `0x0` keep their last known value. When a dump has no `Primitive.Rotation`, the rotation is assumed to sit 0x24 before the position. Either way the layout is checked against live parts (below).

## Part layout check

The offsets that place a part in the world (Primitive rotation, position and size) can't be taken on trust: projectone's dump leaves them at `0x0`. After attaching, Onyx reads your character's and other players' parts and checks the dump layout against them. A valid layout has a clean rotation matrix, a HumanoidRootPart that is 2 x 2 x 1, parts of one character close together, and each head above its root part along the root's up axis. If the dump layout fails, Onyx searches the part and primitive memory: rotation first, then size, then position. It never fires until a layout is verified.

**Settings → Offsets → Parts** shows the result. Hover it for the offsets in use. If it stays **not found**, press **Copy debug info** and send the text: it holds the addresses found and the raw memory around a live part.

## How a shot is decided

Every ~0.5 ms, while armed:

1. Read the view-projection matrix from the VisualEngine.
2. Build the exact pick ray through the aim pixel (cursor or screen centre). The camera position and ray direction come straight from the matrix, so they match what the renderer used.
3. Read every body part of every living player (rotation, position, size in one read each) and run a ray–oriented-box slab test.
4. Take the **nearest** part along the ray. Fire only if that part belongs to an enemy and its group is selected. A teammate or an unselected limb in front of the target blocks the shot.
5. **Wall check:** test the same ray against every map part between the camera and that hit. Each part uses its real shape: ball, cylinder, wedge or box. Parts with CanQuery off are skipped, as a raycast skips them. Two toggles also skip invisible parts (Transparency ≥ 0.99) and non-collidable parts. A ray that starts inside a part does not hit it, the same as a Roblox raycast. Characters, accessories, tools and everything under the Camera (first-person viewmodels) are never treated as walls.

The player list and part addresses are rebuilt every 100 ms, so respawns and joins are picked up quickly. Part data is range-checked on every read, so a freed part is skipped, never trusted.

The map is walked on its own thread every 3 s. Unanchored parts (doors, vehicles) are re-read every 100 ms. Anchored parts can't move, so they are only re-read on a walk. The footer shows how many map parts are loaded, and **(COVER)** next to a target when a wall stopped the shot.

## Limits

- **Terrain doesn't block shots.** The dump has no usable voxel layout, so hills, rocks and water made of Terrain are ignored by the wall check.
- **MeshParts, unions, trusses and corner wedges block as their box.** That box is bigger than the real mesh, so the bot can hold fire near their edges when a shot would have gone past. It never fires through them.
- **Game-specific ray filters aren't known.** Some games make their bullets ignore certain parts (glass, an "Ignore" folder). Use the two toggles to get close; anything else still counts as cover.
- **Moving parts can be up to 100 ms stale**, and parts that appear are picked up on the next 3 s walk.
- **Hitboxes are the parts' boxes.** This is exact for R6 and block parts. R15 MeshParts are slightly smaller than their boxes; lower **Hitbox scale** to tighten them.
- **Standard characters only.** Games with custom character models (no Humanoid, renamed parts) are not detected.
- Use **Show hitboxes** to see exactly what is being tested. The part under the aim point is drawn bright.

## Controls

| | |
|---|---|
| Insert | Show / hide menu (rebindable) |
| Trigger key | Default Mouse 5, used by Hold and Toggle modes |
| Backspace while binding | Clear the bind |
| Esc while binding | Cancel |
