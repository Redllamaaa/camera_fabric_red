# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A Fabric port of henkelmax's Camera Mod (originally NeoForge) for Minecraft **26.4**, Java **25**. Mod id `camera_fabric`, but all game content (items, recipes, assets, payload ids) lives in the `camera` namespace — use `CameraMod.id(...)`, which builds `camera:<path>`. Only the mod icon is under `assets/camera_fabric/`.

Some NeoForge-era names remain (e.g. `LecternTileEntityMixin`).

## Commands

There is no `gradlew` and no system `gradle` on PATH (only `gradle/wrapper/gradle-wrapper.properties` is committed); the project is built from IntelliJ. To build from a shell, generate the wrapper first or ask the user. Task names:

```bash
gradle build          # jar in build/libs/
gradle runClient      # dev client (JEI is on the runtime classpath)
gradle runServer
gradle runDatagen     # Fabric datagen is configured (client = true)
```

There are no tests.

## Build notes

- Minecraft 26.4 is unobfuscated: dependencies use plain `implementation`/`compileOnly`/`runtimeOnly`, not Loom's `mod*` configurations. Mojang names are used throughout (`yarn_mappings` in gradle.properties is unused).
- JEI, Jade and Mod Menu are optional integrations (`integration/jei`, `integration/waila`, `integration/modmenu`); YACL is a hard dependency.

## Architecture

**Entrypoints.** `CameraMod` (common) registers everything as static fields — entity type, items, menus, recipe serializer, data components (`IMAGE_DATA_COMPONENT`, `ACTIVE_DATA_COMPONENT`, `SHADER_DATA_COMPONENT`) — and then payloads. `CameraClientMod` registers keybinds, renderers, screens and client-side payload receivers.

**Common → client calls** go through `ClientHooks`: common code (items, entities) calls `ClientHooks.openImage/openAlbum/...`, and `CameraClientMod` installs the real implementations. Don't reference client classes from common code.

**Networking.** Each `net/Message*` is a `CustomPacketPayload` record with its own `TYPE`, `CODEC` and a static `register()` that registers the payload type *and* (for serverbound) the server receiver. Clientbound receivers are registered in `CameraClientMod`. Add new messages to `CameraMod.registerPayloads()`.

**Photo flow:**
1. `CameraItem.use` (server): checks cooldown, `PacketManager.authorizeUpload` reserves a UUID, then sends `MessageTakeImage` to the client.
2. `ImageTaker` (client): hides HUD, waits 2 ticks, screenshots the main render target. Filters are vanilla post effects (`assets/camera/post_effect/*.json`, mapped by name in `Shaders`): `GameRendererMixin` appends `ClientEvents.getActiveShader()` to `GameRenderer.requestedPostEffects` every frame, so the viewfinder shows the filter and the screenshot already contains it.
3. `ImageProcessor` resizes/compresses to JPEG under `maxImageSize` and sends it in 30 KB `MessagePartialImage` chunks.
4. `PacketManager.addBytes` (server) reassembles, validates ownership/size/timeouts, consumes paper, writes `<world>/camera_images/<uuid>.jpg` on a virtual thread, then gives an `ImageItem` with `ImageData` on the server thread.
Custom image upload (`MessageRequestUploadCustomImage` → `MessageUploadCustomImage` → same chunk path) reuses the same authorization.

**Client registration (26.4).** Renderers, menu screens and special item renderers are registered with `Registry.register` on `BuiltInClientRegistries` (no Fabric `EntityRendererRegistry`/`MenuScreens.register`). GUI blits must use `GuiPipeline.TEXTURED`; `DEFAULT` draws a solid fill. Command `.requires` needs `Commands.hasPermission(...)`, not a lambda.

**Viewing.** Clients request images by UUID (`MessageRequestImage`); the server answers with `MessageImage` or `MessageImageUnavailable`, and the client stores them in `TextureCache`. `PacketManager` holds a 256-entry LRU server-side image cache.

`PacketManager` is a security boundary (per-player upload limits, ownership, timeouts, max size). Keep its checks intact when changing the upload path.

**Config.**
- Server: `ServerConfig` → `config/camera_fabric_red.json`, a hand-rolled Gson loader with dotted keys. To add a setting: add a `ConfigValue` field and a matching `read`/`write` line. Ops edit it in-game via `/camera config` (YACL screen `CameraConfigScreen`, synced by `ConfigNetworking`/`ConfigSyncPayload`); clients get `allowImageUpload` on join. Mod Menu's button edits the local file directly from the main menu or singleplayer (`ConfigNetworking.apply`), and on a remote server runs `/camera config`.
- Client: `ClientConfig` → `config/camera_fabric-client.properties` (only the last image path).

**Mixins** (`camera_fabric.mixins.json`): `LecternTileEntityMixin` (albums on lecterns, plus `data/minecraft/tags/item/lectern_books.json`) and client-only `CameraFovMixin` (zoom) and `GameRendererMixin` (filters).

`org.redllamaaa.util` only holds `config/ConfigValue`. GUI screens that hold no items extend plain `Screen`, not `AbstractContainerScreen`. Prefer vanilla helpers (`ByteBufCodecs`, `ARGB`) over adding new ones there.
