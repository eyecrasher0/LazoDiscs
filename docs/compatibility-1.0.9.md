# LazoDiscs 1.0.9 compatibility

Choose the JAR for your exact Minecraft version and mod loader. [Official Voice and optional jukebox variant versions](../compatibility.json).

## Minecraft 26.4

| Loader | Requirements |
| --- | --- |
| Fabric | Java 25, Fabric Loader 0.20.1 or later, [Fabric API 0.169.3+26.4](https://modrinth.com/mod/fabric-api/version/QTMtwM7B), [Plasmo Voice 2.2.0](https://modrinth.com/plugin/plasmo-voice/version/YLuuqbp0) |
| NeoForge | Java 25, NeoForge 26.4.0.0-beta, [Plasmo Voice 2.2.0](https://modrinth.com/plugin/plasmo-voice/version/R7qWJSjm) |

Place a single chest directly above the jukebox to make a playlist. The next disc starts when the current recording finishes. With default settings, a recording repeats if it stays in the jukebox and there is no next disc. [Minecraft 26.4 jukebox playlists](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-4).

## Fabric with More Jukebox/Noteblock Variants

LazoDiscs 1.0.9 supports the variant jukeboxes on **1.20.1, 1.20.4, 1.20.6, 1.21–1.21.11, 26.1, 26.1.1, 26.1.2 and 26.2**. Use the matching optional mod file. [More Jukebox/Noteblock Variants releases](https://modrinth.com/mod/more-jukebox-noteblock-variants/versions).

On these Fabric builds, a recording repeats after it finishes while the same disc remains in the jukebox. Works on the vanilla jukebox and supported wooden variants.

When `requirePermissionForPlay` is enabled, an authorized player must insert a recorded disc to start playback. Automation can still move recordings and play ordinary Minecraft music discs. In Minecraft 26.4, SophisticatedCore jukebox upgrades play recordings only when this setting is disabled. Automatic recording playback and repeat are enabled with the default setting.

The [1.0.9 plugin guide](plugin-compatibility-1.0.9.md) covers Paper, Spigot, Purpur and Folia. The [1.0.8 compatibility guide](compatibility-1.0.8.md) covers the other existing mod targets.
