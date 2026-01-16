# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Important Guidelines

- **Never include "Claude" in commit messages** - No co-authored-by lines, no mentions of Claude or AI assistance.
- **Always use WebSearch when working with Hytale APIs** - Hytale is in early access and APIs change frequently. Search for current documentation, correct package paths, and community best practices before writing or modifying code. Verify class signatures against the actual `HytaleServer.jar` when in doubt.

## Project Overview

VanitySlots is a Hytale plugin that adds Terraria-style vanity armor slots. Players can equip cosmetic armor that visually overrides their equipped armor without affecting stats. The plugin uses packet interception to modify equipment visuals before sending to clients.

**Status:** Hytale and this plugin are in early access. APIs may change.

## Build Commands

```bash
# Build the plugin JAR
./gradlew build

# Output: build/libs/VanitySlots-{version}.jar

# Push to GitHub (local branch 'plugin' pushes to remote 'main')
git push hytalevanity plugin:main
```

The build automatically updates `manifest.json` with version and `IncludesAssetPack` from gradle.properties.

## Running the Development Server

1. Run the `HytaleServer` configuration in IntelliJ IDEA
2. First run requires authentication: `auth login device` in server console
3. Optional persistence: `auth persistence Encrypted`
4. Connect via "Local Server" in Hytale client (or manually add `127.0.0.1`)

## Architecture

### Packet Interception Pattern

The core visual override mechanism works by wrapping the player's `IPacketReceiver`:

1. `PlayerReadyEvent` fires when player spawns
2. `VanitySlotsPlugin` wraps `EntityViewer.packetReceiver` with `VanityPacketReceiver`
3. `VanityPacketReceiver` intercepts outgoing `EntityUpdates` packets
4. When `ComponentUpdate.equipment` is present, armor IDs are replaced with vanity items
5. Modified packet is forwarded to client

### Key Classes

- **VanitySlotsPlugin**: Entry point, extends `JavaPlugin`. Registers commands and event listeners.
- **VanityPacketReceiver**: Implements `IPacketReceiver`. Intercepts and modifies equipment packets using lazy-cloning (only clones when modifications needed).
- **VanityManager**: Thread-safe storage (`ConcurrentHashMap`) for per-player vanity loadouts.
- **VanityCommand**: Command collection with `set`, `clear`, `show` subcommands.
- **VanitySlot**: Enum mapping slot names (HELM, CUIRASS, GAUNTLET, GREAVES) to indices 0-3.
- **ItemValidator**: Validates items exist in registry and are armor type.

### Threading Model

- Entity/world operations must be wrapped in `world.execute(() -> { ... })`
- Packet receiver runs on network thread
- Use `ConcurrentHashMap` for shared player data

### Hytale API Packages

Key imports from `HytaleServer.jar`:
- `com.hypixel.hytale.protocol.*` - Packet structures (EntityUpdates, ComponentUpdate, Equipment)
- `com.hypixel.hytale.server.core.receiver.IPacketReceiver` - Packet receiver interface
- `com.hypixel.hytale.server.core.modules.entity.tracker.EntityTrackerSystems.EntityViewer` - Player's packet receiver component
- `com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent` - Player spawn event
- `com.hypixel.hytale.server.core.command.system.*` - Command framework

## Configuration Files

- **gradle.properties**: Version, maven group, Java version (25), patchline (release/pre-release), includes_pack flag
- **manifest.json**: Plugin metadata (Main class, Group, Name, Dependencies). Version and IncludesAssetPack auto-updated by build.
- **settings.gradle**: Project name

## Asset Pack

When `includes_pack=true`, assets in `src/main/resources/Server/` are loaded as a content pack. Directory structure mirrors Hytale's asset format.
