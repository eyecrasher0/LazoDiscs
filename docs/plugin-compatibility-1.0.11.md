# LazoDiscs 1.0.11 plugin compatibility

The table links the Plasmo Voice server build for each plugin target, checked on 2026-12-29. An em dash marks an unsupported combination.

- **Paper** uses the native `lazodiscs-paper-1.0.11+<minecraft>.jar` where listed in the [native Paper guide](../paper/README.md#supported-targets). Keep the native plugin when upgrading an existing native Paper installation.
- **Purpur 26.4 and 26.4.1** also use the native Paper JAR for that Minecraft version.
- **Spigot, Folia, older Purpur and other Paper versions in the table** use `lazodiscs-bukkit-1.0.11.jar`. Install one LazoDiscs file in `plugins/`.
- **Plasmo Voice 2** requires only the matching Plasmo Voice client mod. **Voice 1** listeners also use the client mod or 1.0.8 Voice 1 helper for their Minecraft version. [Voice 1 client files and setup](compatibility-1.0.8.md#choosing-the-lazodiscs-file).

Paper 26.4 and 26.4.1 use Java 25. Chest playlists are part of Minecraft 26.4: place a single chest directly above the jukebox to play its discs in order. When a recording finishes, the jukebox swaps discs or repeats the current one if the chest is empty. On older versions, install [Jukebox Playlists](https://github.com/eyecrasher0/Jukebox-Playlists) for the same behavior.

On other plugin targets, a recording repeats when its disc stays in the jukebox after playback. On Minecraft versions with jukebox hoppers, a lower hopper can still extract the disc when the track finishes.

Known limits of other software:

- **Spigot 1.21.11:** the newest build reports its version as "1.21.11 Unobfuscated". Plasmo Voice 2.1.17 does not start on it, and Plasmo Voice 2.2.2 supports only Paper and Folia. Use Paper for this version.
- **Paper 1.20.5:** this alpha release lets a hopper below the jukebox take a disc while it is playing. Use Paper 1.20.6.
- **Folia 1.19.4:** a hopper below the jukebox does not take discs. Recordings repeat normally.

Use the Java version in [compatibility.json](../compatibility.json). The [1.0.11 mod guide](compatibility-1.0.11.md) covers Fabric, Forge and NeoForge.

## YouTube sign-in

YouTube blocks some servers, mostly in data centers, with "requires sign-in". You can connect a Google account:

1. Set `youtubeSignIn: true` in the `lavaplayer` section of `plugins/LazoDiscs/config.yml` and restart the server. If you upgraded and the setting is missing, add it there.
2. Load any YouTube track. The console prints a page and a code.
3. Open the page, enter the code and sign in with a **spare** Google account. YouTube may block accounts used this way.

The sign-in is saved in `plugins/LazoDiscs/youtube-sign-in.txt`. Anyone who has this file can use the account, so do not share it. To sign out, delete the file, turn the setting off and remove access in your Google account.

The account is used only when a track cannot be loaded without it. Search, playlists without a selected video and SoundCloud do not use it.

## Plasmo Voice builds

| Minecraft | Paper | Spigot | Purpur | Folia |
| --- | --- | --- | --- | --- |
| 1.7.10 | — | — | — | — |
| 1.8.9 | — | — | — | — |
| 1.12.2 | — | — | — | — |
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
| 1.21 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | — |
| 1.21.1 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | — |
| 1.21.2 | — | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | — | — |
| 1.21.3 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | — |
| 1.21.4 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) |
| 1.21.5 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) |
| 1.21.6 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) |
| 1.21.7 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | — |
| 1.21.8 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) |
| 1.21.9 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | — |
| 1.21.10 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | — |
| 1.21.11 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) |
| 26.1 | — | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | — | — |
| 26.1.1 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | — | — |
| 26.1.2 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) |
| 26.2 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) |
| 26.3 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) |
| 26.4 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | — |
| 26.4.1 | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | [2.1.17](https://modrinth.com/plugin/plasmo-voice/version/DySKquus) | [2.2.2](https://modrinth.com/plugin/plasmo-voice/version/7lvSkWKW) | — |
