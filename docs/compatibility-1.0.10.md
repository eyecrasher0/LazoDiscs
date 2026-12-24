# LazoDiscs 1.0.10 compatibility

These builds are for Minecraft 26.4 and 26.4.1. The same JAR works on both versions. [Official Voice versions](../compatibility.json).

| Loader | Requirements |
| --- | --- |
| Fabric | Java 25, Fabric Loader 0.20.1 or later, Fabric API for your Minecraft version ([0.170.1+26.4.1](https://modrinth.com/mod/fabric-api/version/PBs6hru1) supports both), [Plasmo Voice 2.2.1](https://modrinth.com/plugin/plasmo-voice/version/bh1YIAbU) |
| NeoForge | Java 25, NeoForge 26.4.0.34-beta for 26.4 or 26.4.1.3-beta for 26.4.1, [Plasmo Voice 2.2.1](https://modrinth.com/plugin/plasmo-voice/version/gAcnXXPN) |

Plasmo Voice 2.2.1 is not compatible with NeoForge 26.4.1.4-beta and 26.4.1.5-beta. NeoForge changed its permission API there, and the server crashes when a player joins. Stay on 26.4.1.3-beta until Plasmo Voice is updated.

The [1.0.9 guide](compatibility-1.0.9.md) covers playlists, looping and the other Fabric versions. The [1.0.8 guide](compatibility-1.0.8.md) covers the remaining targets.
