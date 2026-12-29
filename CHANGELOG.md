# LazoDiscs Changelog

## 1.0.11

### Server plugins

- Add optional YouTube sign-in, as in the mods. Set `youtubeSignIn: true` in the `lavaplayer` section of `plugins/LazoDiscs/config.yml` and restart. It is off by default. [Setup](docs/plugin-compatibility-1.0.11.md#youtube-sign-in).
- Update the YouTube library.
- Support Minecraft 26.4.1 with a native Paper plugin, including the chest playlists built into the game. It also works on Purpur 26.4.1.
- Work with [Jukebox Playlists](https://github.com/eyecrasher0/Jukebox-Playlists) again. In 1.0.9, a playlist stayed on the first LazoDiscs recording.
- Spigot 1.21.11: start with recent Spigot builds. Plasmo Voice 2.1.17 did not start on them.
- Paper 1.20.5: a hopper below the jukebox no longer takes a disc while it is playing.
- Folia 1.19.4: a hopper below the jukebox takes the disc when the recording ends.
- One Bukkit JAR covers every supported Spigot version up to 26.4.1.
- Test with Plasmo Voice 2.2.2 on Paper, Purpur and Folia 1.21 and later. See [plugin compatibility](docs/plugin-compatibility-1.0.11.md).

### Mods

Builds for every supported Fabric, Forge and NeoForge version, Minecraft 1.16.5 through 26.4.1.

- Add optional YouTube sign-in for servers that YouTube blocks with "requires sign-in". Set `youtubeSignIn = true` in `[lavaplayer]` and restart. The first YouTube track prints a page and a code to the console. Use a spare Google account, because YouTube may block accounts used this way. The account is used only when a track cannot be loaded without it. It is off by default.
- Update the YouTube library.
- Forge 1.21: start at all. Earlier builds crashed on Forge 51.0.33 while loading. The server process also exits after `stop` now.
- Fabric: read `allowedDomains` written over several lines on all versions. It was read as an empty list, which allows every domain.
- Fabric 1.21.5–26.3: hide the original song line, such as "C418 - Cat", on recorded discs. Record or erase existing discs again to update them.
- Forge and NeoForge: read `allowPlaybackOnSablePlatforms` from `[playback]`, as documented. It was read from `[playback.playback]`; if you enabled it there, set it again.
- Stop pending audio loads when the server or singleplayer world closes, on the versions that did not do so.
- Minecraft 1.20.5 and later: erasing a disc returns it to exactly the same item as an unused disc.
- Run the finish callback of backpack jukeboxes separately, so a full load queue cannot start the next discs recursively.

## 1.0.10

Builds for Minecraft 26.4 and 26.4.1 on Fabric and NeoForge. One JAR per loader works on both Minecraft versions. Version 1.0.9 or 1.0.8 remains current for other targets.

- Support Minecraft 26.4.1.
- Fabric: read `allowedDomains` written over several lines. It was read as an empty list, which allows every domain. Entries in single quotes now work too.
- Fabric: hide the original song line, such as "C418 - Cat", on recorded discs. Record or erase existing discs again to update them.
- NeoForge: read `allowPlaybackOnSablePlatforms` from `[playback]`, as documented. It was read from `[playback.playback]`; if you enabled it there, set it again.
- NeoForge: stop pending audio loads when the server or singleplayer world closes.
- Erasing a disc returns it to exactly the same item as an unused disc.
- Queue the finish callback of backpack jukeboxes, so a full load queue cannot start the next discs recursively.

Plasmo Voice 2.2.1 crashes the server on NeoForge 26.4.1.4-beta and 26.4.1.5-beta when a player joins, with or without LazoDiscs. Plasmo Voice 2.2.2 fixes this.

## 1.0.9

### Server plugins

- Repeat finished LazoDiscs recordings on the Paper and Bukkit plugins while the disc stays in the jukebox. Ejecting the disc stops playback. A hopper can still take it when the recording ends.
- Add a native Minecraft 26.4 plugin for Paper Alpha and Plasmo Voice 2.2.0. Chest playlists advance after the recorded audio finishes and can mix custom recordings with vanilla discs.
- Select the latest compatible stable Plasmo Voice server build for each supported plugin target. See [plugin compatibility](docs/plugin-compatibility-1.0.9.md).

### Mods

- Add Minecraft 26.4 builds for Fabric and NeoForge with Plasmo Voice 2.2.0.
- Play LazoDiscs recordings in Minecraft 26.4 chest playlists. The jukebox advances when the recorded audio finishes.
- Repeat a finished recording while the same disc remains in the jukebox. This works on the supported Fabric ports and NeoForge 26.4. Removing the disc stops playback.
- Support wooden jukeboxes from More Jukebox/Noteblock Variants where that mod has a matching Fabric release.

## 1.0.8

- Suppress the vanilla song of a recorded disc when a player, hopper or dropper inserts it into a jukebox on Bukkit and legacy Paper. Hoppers and droppers use Minecraft's native item transfer.
- Preserve complete Spotify metadata titles containing `by` or a dash. Use the separate vanilla jukebox stop event on Minecraft 1.19.4–1.20.6 mod ports.
- Require an active official Voice 1 session and measure Bukkit hearing range from the emitted source center; keep cleanup packets for previous listeners. Correct Fabric 1.20.5/1.20.6 resource pack metadata.
- Isolate HTTP cookies and credentials per recording while preserving signed URLs through query-only and empty redirects. Reject malformed upstream BuildTools refs before refreshing the compatibility matrix.
- Return validated HTTP and M3U redirects to the registered streaming sources. Wake timed audio readers when frames or the end of the track arrive, and use the actual dimension key for Voice 1 on old Spigot.
- Initialize Voice 1's lazy sound context on the first disc frame and retire audio immediately when the listener changes dimensions. Preserve permitted HLS playlist/segment redirects and redact raw cookie warnings without hiding unrelated errors.
- Reclaim all consumed Voice 1 OpenAL buffers before resuming an underrun, preventing old audio from being replayed after a client stall.
- Preserve the last queued Voice 1 frames at natural EOF and let the client finish its PCM queue; extraction still stops immediately. Keep malformed redirect credentials out of logs while retaining named Java module stack frames.
- Bound and release Voice 1 client PCM storage and OpenAL buffers while keeping the official Voice decoder and engine. Retire sender pools without interrupting cold Forge archive reads.
- Enforce direct-media URL policy on HTTP probes, redirects, HLS playlists and segments. Keep complete signed links on portable discs while redacting media URLs from owned logs; suppress private HTTP protocol debug output.
- Apply the current hearing-range cap to stored recordings and stop only the affected jukebox's vanilla song. Reject Spotify candidates whose ordered title does not match.
- Observe held-source retirement and natural decoded timecodes in mod server checks, including a short-track control. Validate shipped LavaPlayer/HTTP logging and retain exact server, Voice and staged-artifact provenance when resuming checks.
- Prepare the first decoded frame before exposing playback and stop decoders cooperatively at buffer boundaries, preventing cancellation from interrupting shared archive reads on older Forge. Preserve the first frame and report decoding failures that arrive after playback starts.
- Use server-safe position logging on Minecraft 1.16.5 and exclude compile annotations that otherwise cause NeoForge module conflicts.
- Give archived Voice 2.1.8 ports the same explicit streaming sources, SoundCloud AAC support and Spotify title matching as the other distributions.
- Use Bukkit's native record-stop operation without sending a play event on modern clients. Scope retired Folia callbacks to the original request and login session.
- Apply the YouTube sign-in error fix to every release: players receive “YouTube requires sign-in. Please try another link.”, the console gets a short warning, and unrelated failures retain their causes and diagnostic logs.
- Prefer the newest compatible official stable Voice 2 release, including archived 2.0/2.1 targets. Add Voice 1 adapters where no compatible Voice 2 distribution can run.
- Add missing Fabric/Forge Minecraft 1.17/1.18/1.18.1 targets where those loaders exist, Fabric 1.20.5/1.20.6, and the Voice-compatible 1.21 patch targets.
- Add a universal Bukkit plugin for Spigot, Purpur, Folia and additional Paper versions. Preserve the native Paper distribution and silent-song registry for existing Paper upgrades.
- Voice 1 listeners need the matching client mod. Add small Fabric/Forge client helpers for Bukkit 1.16.5 and 1.19/1.19.1; use Voice 1's own audio engine, decoder and volume controls.
- Update the YouTube source snapshot, Jackson, Gson, JSON-java, Commons Codec, Rhino, Fabric Loader/API, and compatible Forge/NeoForge pins. Retain Rhino 1.7.15.1 on Java 8; validate old JVMs with executable audio and JavaScript checks.
- Share the error classifier and legacy transports, bound custom audio packets, and clean up filters, pending loads, audio sources and command aliases during shutdown.
- Keep first playback reliable on older Forge when a jukebox replaces a pending load; recreate Voice 1 client sources after changing the sound output device.
- Verify bundled Gson/Jackson with real JSON round trips from the final JAR, and use the current Plasmo dependency repository for clean builds.
- Publish an exact dependency matrix and pinned upstream server builds, with reproducible build, binary linkage, JVM audio and disposable server checks.

## [1.0.7 Paper] - 2026-11-10

### Added

- First Paper plugin release: 21 exact server targets from 1.17.1 through 26.3, matching available Paper builds in stable Plasmo Voice 2.1.17's compatibility list. The existing mod builds are unchanged.
- Normal server startup on the documented Java runtimes, without Java-version override flags. Paper 1.16.5 is excluded because its supported Java runtime is incompatible with the current Plasmo Voice plugin.
- Burn, search and erase commands with Bukkit permissions, persistent item recordings, configurable language and playback settings, and positional Plasmo Voice audio using the existing 1.0.7 audio engine.
- Version-specific jukebox adapters: legacy PDC items through 1.21.3, silent datapack songs from 1.21.4 through 26.2, and registry songs on 26.3. Native hopper insertion/extraction is supported where the game provides jukebox inventories (1.19.4+).
- Isolated, relocated audio libraries for old Paper servers, cancellation of pending playback on ejection/unload, protection checks, and cleanup of sources, workers and commands at shutdown.
- Hash-pinned disposable-server integration checks and a GitHub Actions compatibility matrix. See `paper/README.md` for requirements and legacy behavior differences.

## [1.0.7] - 2026-10-13

### Fixed

- Store the selected playable track URL when burning a Spotify disc, keeping repeated playback stable instead of repeating Spotify searches. Spotify matching now rejects unrelated track titles even when their duration is close.
- Fixed SoundCloud playback for AAC/fMP4 HLS streams, including shared on.soundcloud.com links, while retaining support for older audio formats.
- Restored custom-disc playback in Sophisticated Backpacks on Fabric versions that use SophisticatedCore's SoundHandler API. Recorded discs play their custom track instead of the original Minecraft song.
- Kept support for the earlier SophisticatedCore disc-handler API on Forge and NeoForge, including releases whose stop callback takes a server world.
- Kept backpack playback cleanup and track-finished callbacks working when stopping, replacing or finishing a recording.

### Changed

- Removed LavaPlayer's deprecated YouTube implementation and its third-party Google account authentication code from release files. YouTube playback and search continue to use youtube-source.
- Registered the remaining LavaPlayer sources explicitly, preserving SoundCloud and direct audio playback.

The 52 Minecraft/loader builds and the public interfaces used by LazoBoombox are unchanged. Requires Plasmo Voice; Fabric builds also require Fabric API.

## [1.0.6] - 2026-10-07

### Added

- Added Forge support.
- Added builds for more Minecraft versions, starting at 1.16.5, following stable Plasmo Voice 2.1.17 support. There are 52 builds: 25 Fabric, 15 Forge and 12 NeoForge.

### Fixed

- Fixed jukebox handling when inserting and removing custom discs on supported 1.21.x versions.
- Removed unnecessary music stops and restarts when an attempted disc removal leaves the disc in the jukebox.

### Changed

- Updated the mod icon to the new 256×256 image in mod menus and Plasmo Voice.
- Release builds now follow the Minecraft versions supported by stable Plasmo Voice 2.1.17. Versions supported only by old or beta Plasmo Voice releases are not included.

Requires Plasmo Voice. Fabric builds also require Fabric API.

## [1.0.5] - 2026-10-05

### Fixed

- Enforce configured burn, erase, search and playback permission levels, including the Minecraft 1.21.11 permission API. Failed permission lookups no longer grant access.
- Keep asynchronous burning bound to the original, unchanged disc and recheck permissions before writing the result.
- Validate stored URLs before audio loading, including Spotify URI conversion and configured scheme/domain restrictions.
- Prevent late callbacks and concurrent start/stop operations from stopping a replacement source or leaving audio resources behind.
- Drain buffered audio frames before finishing a track.
- Resume saved Fabric and NeoForge jukeboxes after chunk load when Plasmo Voice is ready; clear pending work on unload and server shutdown. NeoForge waits for fully loaded chunks without forcing loads or restarting an identical active track.
- Avoid consuming a disc before validating the jukebox block entity.
- Allow ordinary far-away jukeboxes when Sable is not installed.
- Close Spotify HTTP connections on success and failure.
- Register NeoForge client tooltip handling and reject non-finite Fabric volume settings.
- Validate language identifiers to prevent language files escaping their configuration directory; invalid values fall back to `en_us`.
- Stop Sophisticated backpack playback sources when the Plasmo Voice addon shuts down.

### Improved

- Bound pending audio-load requests; rejected requests show a localized retry message and finish playback callbacks instead of leaving them waiting.
- Cancel queued work during shutdown and keep executor reconfiguration restart-safe.
- Update LavaPlayer to 2.2.7 and the pinned YouTube-source snapshot to 2be8e542d3f6f178e048dca565892684c2e40177.
- Update privately relocated HttpClient to 4.5.14 and Jackson through BOM 2.21.7 without replacing Minecraft's library versions.
- Update bundled Rhino/rhino-engine to 1.7.15.1 and JSON-java to 20260719 for upstream security fixes, keeping these audio libraries off Minecraft's compile classpath.
- Align dependency metadata, resource/data pack formats and addon version identifiers across all source ports.
- Standardize Java formatting and improve lifecycle/compatibility comments.
- Add behavioral regressions, project/resource checks, full-matrix CI, reproducible archive settings and release packaging checks.
- Preserve complete bundled third-party licenses/notices, including colliding Jackson, Apache, Jsoup and Rhino resources, and verify their contents in final release JARs.

### Compatibility

Java 21; Plasmo Voice 2.1.8 or newer. Install matching Minecraft/loader builds. LazoBoombox 0.1.2 requires LazoDiscs 1.0.5 or newer.

Source ports exist for Minecraft 1.21.1–1.21.11 on Fabric and NeoForge. Official Plasmo Voice 2.1.17 metadata covers 1.21.1, 1.21.4, 1.21.6–1.21.8 and 1.21.11. Other ports require a separately compatible Plasmo Voice build; compilation alone does not establish runtime support.


## [1.0.2] - 2026-08-25

### Fixed
- **YouTube playback**: Fixed "Must find action functions from script" / "no actions match" error caused by YouTube player script changes
  - Updated `dev.lavalink.youtube:v2` to working commit `f45bbb7aebfcbc1c553769e04af6cd43afa8b7c3-SNAPSHOT` (same as working Fabric builds)
  - Added `mergeServiceFiles()` in ShadowJar to properly handle relocated Jackson ServiceLoader descriptors
  - Removed problematic `exclude 'META-INF/services/com.fasterxml.jackson.*'` that broke Jackson initialization
- **Jackson version conflicts**: Added proper excludes for Jackson in `dev.arbjerg:lavaplayer` to prevent conflicts with Minecraft's pinned Jackson 2.13.x

### Changed
- Repository restructured: all versions now in single `main` branch under `fabric/<version>/` and `neoforge/<version>/`
- GitHub Actions workflow added for automated matrix builds and releases
- NeoForge dependency versions updated to latest stable for each MC version:
  - 1.21.1: 21.1.10
  - 1.21.2: 21.2.1-beta
  - 1.21.3: 21.3.69
  - 1.21.4: 21.4.121
  - 1.21.5: 21.5.87
  - 1.21.6: 21.6.20-beta
  - 1.21.7: 21.7.25-beta
  - 1.21.8: 21.8.50
  - 1.21.9: 21.9.16-beta
  - 1.21.10: 21.10.50-beta
  - 1.21.11: 21.11.45

### Added
- All 11 Minecraft versions (1.21.1 – 1.21.11) for both Fabric and NeoForge in single repository
- Automated CI/CD via GitHub Actions (matrix build on tag push)
- Single release containing all 22 JARs (11 Fabric + 11 NeoForge)

## [1.0.1] - 2026-07-06

### Added
- Fabric builds for Minecraft 1.21.1–1.21.11
- NeoForge builds for Minecraft 1.21.1–1.21.11
- Improved Spotify and YouTube Music playback reliability
- Fixed custom discs not playing when YouTube rejects one playback client
- Improved jukebox playback stability and disc insert/eject handling

## [1.0.0] - 2026-06-19

### Added
- Initial release
- Burn custom audio links onto vanilla music discs
- Play through Plasmo Voice positional audio
- Spotify track link support via metadata lookup + YouTube Music matching
- YouTube, YouTube Music, SoundCloud, direct audio URLs via LavaPlayer streaming
- Russian/English server-side messages via `display.language`
- `/lazodisc burn`, `/lazodisc erase`, `/lazodisc search` commands
- Jukebox restart cooldown to prevent TPS harm from spam

### Note
Minecraft 1.21.2 not included in 1.0.0 (port not verified at the time)
