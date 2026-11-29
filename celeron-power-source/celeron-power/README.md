# CELERON POWER — Fabric 1.20.1 client optimizer

Client-side mod for low-end PCs (dual-core CPUs, Intel iGPUs, 4 GB RAM). It sits *next to* Sodium and
FerriteCore: it does not replace the renderer, it trims work Sodium does not trim and adds measurement,
presets and an in-game control panel. Original code, Fabric API only, MIT licensed.

## Status — read this first

| Item | Status |
|---|---|
| Pure logic (frame stats, adaptive controller, presets, hardware heuristics, GC sampler, settings validation) | **Compiled and tested** — 42 checks, `./run-logic-tests.sh` |
| Syntax of all 28 source files | **Verified** (parse-only, `tools/SyntaxCheck.java`) |
| Compilation against Minecraft 1.20.1 / Yarn / Fabric API | **NOT done** — the build sandbox could not reach Mojang/Fabric servers |
| Mixins attaching, GUI rendering, in-game FPS effect, Sodium/FerriteCore co-existence | **NOT tested** — needs a real game run |

So: **no FPS number is claimed.** Use the built-in profiler (below) to measure on your own machine.

## Build

Requirements: JDK 17+, Gradle 8.6+ (or let GitHub Actions do it).

```
gradle wrapper --gradle-version 8.7     # once
./gradlew build
```
JAR: `build/libs/celeron-power-1.0.0.jar` (ignore `-sources`).
No Gradle locally? Push this folder to GitHub — `.github/workflows/build.yml` runs the logic tests, builds, and uploads the JAR as an artifact.

If a dependency version isn't found, check <https://fabricmc.net/develop> and edit `gradle.properties`.

### If compilation fails
Most likely spots (Yarn names I could not check offline):
`ParticleManager#getDebugString` (ParticleBudget), `GameOptions#getAo` value type (VanillaOptions),
`Entity#isConnectedThroughVehicle` (CullingHooks), `ClickableWidget#renderButton` visibility (gui/Flat*).
All are one-line fixes.

## Install
Fabric Loader 0.15+, Fabric API 0.92.x for 1.20.1, drop the JAR into `mods/`. Sodium / FerriteCore optional.
Open the panel with **F8** in-game, or the **Celeron Power** button on the title / pause screen.
Config: `config/celeron_power.json`.

## What it does

1. **Chunk visibility** — Sodium and vanilla already do frustum + occlusion culling; duplicating it would be fake gain. Instead: *adaptive render distance* (below) and presets for render/simulation distance.
2. **Entity / block-entity culling** — hooks `EntityRenderDispatcher#shouldRender` and `BlockEntityRenderDispatcher#render`. Distance-based, tighter than vanilla, with a stricter radius for small entities (items, orbs, arrows). Never culls: the camera entity or its vehicle, players, glowing entities, entities > 3 blocks, beacons, end portals/gateways, pistons. Purely visual.
3. **CPU work** — fewer rendered entities/particles; integrated-server load reduced via the preset's simulation distance.
4. **Particles** — drops spawns beyond a radius or above a live-particle budget (hook returns `null`, as vanilla does when no factory exists).
5. **Memory / GC** — a mod cannot change the JVM's GC after launch. The System tab shows GC rate/time share, and suggests JVM arguments for your RAM/cores. Mipmap/render-distance presets reduce footprint.
6. **Background tasks on dual-core** — optional "Lower worker priority" drops Minecraft's `Worker-Main-*` threads and the integrated server thread one priority step so the render thread wins contention. Honoured by Windows; a no-op on most Linux setups. For chunk-builder thread count use **Sodium's own setting** (set to 1 on dual-core).
7. **Render calls** — entity/block-entity/particle culling above; Sodium handles batching.
8. **Adaptive render distance** — steps ±1 chunk inside your min/max, with warm-up, 2-sample confirmation and cooldowns (8 s down / 25 s up). Simulated in tests: converges and stops. Needs FPS limit off or above target to ever step *up*.
9. **Low-end GPU** — presets apply fast graphics, no clouds, AO off, biome blend, mipmaps, entity distance scaling, shadows. iGPU detected via `GL_RENDERER`; a preset is *suggested*, never forced.
10. **Frame pacing** — user FPS limiter + 15 fps background cap (both only ever *lower* vanilla's limit), frame-time graph, 1 % lows, spike counter. These tell you whether stutter is GPU, GC or chunk work. I did not add a custom pacing algorithm: without testing it would be guesswork.

Presets: **Potato** (most savings) → Low → **Balanced** → **Extreme** (most headroom, lightest intervention). Applying a preset also writes vanilla video options. *Restore Defaults* resets Celeron settings only.

Not implemented: GPU usage readout (Java has no portable API), custom chunk meshing, changing GC at runtime.

## How to verify it helps (do this before trusting it)

1. Enable **Live FPS overlay**. Open one world, stand at a busy spot (village / farm), wait 60 s, note avg FPS, 1 % low, max ms, spikes, GC/min.
2. Toggle **Celeron Power enabled** off, wait 60 s, note the same numbers. Same spot, same view direction.
3. **System tab → Hook diagnostics**: each hook should show a non-zero count; a 0 means that mixin did not attach (check `logs/latest.log`) — the mod still runs, that feature just isn't active.
4. Repeat with Sodium installed, and with FerriteCore.

## Layout
```
src/main/java/com/celeronpower/core    pure logic (tested)
src/main/java/com/celeronpower/mixin   4 mixins, all require=0 (a missing target disables that feature, it can't crash the game)
src/main/java/com/celeronpower/gui     settings screen
tools/LogicTests.java, SyntaxCheck.java
```
