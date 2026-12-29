# LazoDiscs 1.0.11 for Paper

[English](#installation) · [Русский](#установка)

Record music links onto vanilla Minecraft discs and play positional audio through
Plasmo Voice. YouTube, YouTube Music, SoundCloud, Spotify track matching and direct
audio URLs use the shared LazoDiscs audio engine.

## Installation

1. Pick the JAR for your **exact Paper version** from the table below.
2. Use Java **17** for 1.17.1–1.20.4, **21** for 1.21–1.21.11, or **25** for 26.x.
3. Install the Plasmo Voice server build listed for your version in the
   [plugin compatibility guide](../docs/plugin-compatibility-1.0.11.md), then LazoDiscs in `plugins/`.
4. Restart the server. Players need the **Plasmo Voice client mod** and a working
   voice connection. They do not need a LazoDiscs client mod or a resource pack.

This directory describes the **native Paper** distribution. The separate
[Bukkit adapter](../docs/plugin-compatibility-1.0.11.md) covers Spigot, Purpur, Folia and additional Paper versions. Install the shaded release JAR.

## Supported targets

The 23 native Paper targets use Plasmo Voice 2.1.17 through 1.20.4 and 2.2.2 from
Minecraft 1.21 onward. [Server build IDs and download checksums](targets.json).

| Paper | Java runtime | Jukebox adapter |
| --- | ---: | --- |
| 1.17.1, 1.18.2 | 17 | Legacy item PDC |
| 1.19.2, 1.19.4, 1.20.1, 1.20.4 | 17 | Legacy item PDC |
| 1.21, 1.21.1, 1.21.3 | 21 | Legacy item PDC |
| 1.21.4, 1.21.5, 1.21.6, 1.21.7, 1.21.8, 1.21.9, 1.21.10, 1.21.11 | 21 | Silent song datapack |
| 26.1.1, 26.1.2, 26.2 | 25 | Silent song datapack |
| 26.3 | 25 | Song registry |
| 26.4 Alpha, 26.4.1 Beta | 25 | Song registry and native chest playlists |

Files are named `lazodiscs-paper-1.0.11+<minecraft>.jar`.

Paper 1.16.5 uses the separate Bukkit adapter with Voice 1 and Java 16.
The [full compatibility guide](../docs/plugin-compatibility-1.0.11.md) links the exact
Voice build for all 34 Paper targets.

## Commands and permissions

Hold **one** vanilla music disc in your main hand.

| Command/action | Permission | Default |
| --- | --- | --- |
| `/lazodisc burn <url> [title]` | `lazodiscs.burn` | Operators |
| `/lazodisc search <song name>` | `lazodiscs.search` | Operators |
| `/lazodisc erase` | `lazodiscs.erase` | Operators |
| Insert a recorded disc | `lazodiscs.play` | Everyone |

Search results suggest a recording command when clicked. Keep holding the disc
until recording finishes. Moving it, changing slots, dropping it, swapping hands
or disconnecting cancels the operation. Ejection, destruction, chunk/world unload
and plugin shutdown stop custom audio and pending loads. A recording repeats
after it finishes while its disc stays in the jukebox. Minecraft 26.4 and later
play discs in order from a chest above the jukebox, and recordings work there too.
On older versions, [Jukebox Playlists](https://github.com/eyecrasher0/Jukebox-Playlists) adds this.
The `lazodiscs.play` permission applies to direct player insertion. Hoppers
and native chest playlists operate automatically.

## Configuration and compatibility

Configure `plugins/LazoDiscs/config.yml`: command alias, language, volume/range,
audio load concurrency and timeout, Spotify matching, and HTTP/HTTPS/domain policy.
HTTP is disabled by default. Language files in `plugins/LazoDiscs/lang/` reload
automatically; other settings require a restart. Players can adjust **Discs** in
their Plasmo Voice volume settings. See the [detailed configuration guide](26.3/README.md).

Signed links remain intact on discs. Media session cookies belong to one recording's
load/playback and are not shared with other recordings or persisted on discs.
Spotify matching requires an equal normalized song title after known display labels
are removed; an unrelated longer title is rejected. A custom disc title remains a
display label and cannot replace missing Spotify metadata.

Paper 1.21.4+ replaces the vanilla song with a silent, long-lived registry entry,
preserving comparator strength and the native playing state until custom audio ends.
The bundled datapack on 1.21.4–26.2 is installed and enabled by the plugin bootstrap.

On 1.17.1–1.21.3, the plugin keeps the original item type and stops vanilla audio.
Native hopper insertion/extraction is supported from **1.19.4**, including retaining
the disc while custom audio loads/plays. Earlier game versions have no vanilla
jukebox inventory. Legacy playback does not keep the native "playing" redstone
signal for the custom track's duration; a hopper insertion can briefly begin the
vanilla sound before it is stopped on the next tick. Manual insertion sends its
start/stop in the same tick. A real-client listening test is still recommended.

Recordings are separate from Fabric/Forge/NeoForge recordings. This release does
not migrate modded-world discs. When moving legacy recordings to a modern Paper
adapter, erase and re-burn them to install the silent song. Erase recordings before
removing the modern plugin/datapack. LazoBoombox, Sophisticated Backpacks and
Sable/Create Aeronautics integrations belong to the mod builds.

## Build and verification

The build module remains in `paper/26.3`; it shares audio sources with Fabric 26.3
and selects only the relevant Paper adapters. With a **JDK 25**:

```sh
./paper/26.3/gradlew -p paper/26.3 --project-cache-dir paper/26.3/build/1.21.4/gradle-cache -PminecraftTarget=1.21.4 build integrationPlugin
python3 paper/26.3/tools/integration.py --minecraft 1.21.4 --java /path/to/java21/bin/java
python3 tools/test-release-verification.py
python3 paper/26.3/tools/matrix.py --jobs 2
```

For the matrix, set `JAVA_17_HOME`, `JAVA_21_HOME` and `JAVA_25_HOME` (or the standard
`JAVA_HOME_17_X64` etc.). `--plasmo beta --versions 26.3 --test-only` tests existing JARs with Plasmo
Voice 2.2.0-beta.4 on the selected 26.3 target.

The integration runner accepts the [Minecraft EULA](https://www.minecraft.net/eula)
only for disposable test servers, binds game/voice/fixture HTTP to loopback, creates
its own WAV, and stops the server. Tests cover real item serialization, vanilla
discs, recording repeat, 26.4 and 26.4.1 chest playlists, URL policy, HTTP-to-Opus decoding, exact world lookup, extraction during
pending loads, failure/unload cleanup and plugin shutdown. Modern adapters also
test native playing/comparator data and hopper cancellation; legacy adapters test
permissions, protected insertion, inventory consumption, duplicate hand events and
native hoppers where available. Logs and results remain under `build/<version>/`.
These checks do not replace listening with a game client or guarantee availability
of public music services.

## Установка

Нужны Paper точной версии из таблицы, указанная версия Java и серверный
Plasmo Voice из [таблицы совместимости](../docs/plugin-compatibility-1.0.11.md).
Положи `lazodiscs-paper-1.0.11+<версия>.jar` в `plugins/`
и перезапусти сервер. Игрокам нужен только клиентский Plasmo Voice.

Держи одну пластинку в основной руке: `/lazodisc burn <ссылка> [название]` — запись,
`/lazodisc search <песня>` — поиск, `/lazodisc erase` — стирание. Права и настройки
приведены выше. Настройки — в `plugins/LazoDiscs/config.yml`.

Запись повторяется, пока пластинка остаётся в проигрывателе. В Minecraft 26.4 и новее
есть плейлисты: игра берёт пластинки по очереди из одинарного сундука прямо над
проигрывателем, и LazoDiscs их поддерживает. На более старых версиях это делает мод
[Jukebox Playlists](https://github.com/eyecrasher0/Jukebox-Playlists).

На 1.21.4+ используются бесшумные песни; на старых версиях плагин останавливает
ванильный звук. Воронки поддерживаются с 1.19.4; на старом адаптере ванильный сигнал
«проигрывается» не удерживается на всю длительность трека, а при вставке воронкой
ванильная песня может кратко начаться до остановки. При переносе старых Paper-
пластинок на современный адаптер сотри и запиши их заново. Перенос модовых
пластинок и интеграции LazoBoombox/рюкзаков/подвижных платформ в этот плагин не входят.
