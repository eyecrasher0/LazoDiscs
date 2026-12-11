# LazoDiscs 1.0.10 plugin compatibility

The table links the compatible stable server build of Plasmo Voice for each plugin target, checked on 2026-12-11. An em dash marks an unsupported combination.

- **Paper** uses the native `lazodiscs-paper-1.0.10+<minecraft>.jar` where listed in the [native Paper guide](../paper/README.md#supported-targets). Keep the native plugin when upgrading an existing native Paper installation.
- **Spigot, Purpur, Folia and other Paper versions in the table** use `lazodiscs-bukkit-1.0.10.jar`. Install one LazoDiscs file in `plugins/`.
- **Plasmo Voice 2** requires only the matching Plasmo Voice client mod. **Voice 1** listeners also use the client mod or 1.0.8 Voice 1 helper for their Minecraft version. [Voice 1 client files and setup](compatibility-1.0.8.md#choosing-the-lazodiscs-file).

Paper 26.4 uses Java 25 and was tested on Paper Alpha build 64 with Plasmo Voice 2.2.0. Place a single chest directly above the jukebox to play its discs in order. When a recording finishes, the jukebox swaps discs or repeats the current one if the chest is empty.

On other plugin targets, a recording repeats when its disc stays in the jukebox after playback. On Minecraft versions with jukebox hoppers, a lower hopper can still extract the disc when the track finishes.

Use the Java version and exact file checksums in [compatibility.json](../compatibility.json). The [1.0.9 mod guide](compatibility-1.0.9.md) covers Fabric and NeoForge 26.4 and the More Jukebox/Noteblock Variants integration.

| Minecraft | Paper | Spigot | Purpur | Folia |
| --- | --- | --- | --- | --- |
| 1.16.5 | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | — |
| 1.17 | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | — |
| 1.17.1 | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | — |
| 1.18 | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | — |
| 1.18.1 | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | — |
| 1.18.2 | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | — |
| 1.19 | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | — |
| 1.19.1 | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | [1.0.11](https://modrinth.com/plugin/plasmo-voice/version/NtkK86vk) | — |
| 1.19.2 | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | — |
| 1.19.3 | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | — |
| 1.19.4 | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) |
| 1.20 | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | — |
| 1.20.1 | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) |
| 1.20.2 | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) |
| 1.20.3 | — | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | — | — |
| 1.20.4 | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) |
| 1.20.5 | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | — | — |
| 1.20.6 | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) | [2.0.10](https://modrinth.com/plugin/plasmo-voice/version/oD2bUPCy) |
| 1.21 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | — |
| 1.21.1 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | — |
| 1.21.2 | — | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | — | — |
| 1.21.3 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | — |
| 1.21.4 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) |
| 1.21.5 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) |
| 1.21.6 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) |
| 1.21.7 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | — |
| 1.21.8 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) |
| 1.21.9 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | — |
| 1.21.10 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | — |
| 1.21.11 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) |
| 26.1 | — | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | — | — |
| 26.1.1 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | — | — |
| 26.1.2 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) |
| 26.2 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) |
| 26.3 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) |
| 26.4 | [2.2.0](https://modrinth.com/plugin/plasmo-voice/version/SJZs01tC) | — | — | — |
