# LazoDiscs 1.0.11 compatibility

Mod builds for Fabric, Forge and NeoForge, Minecraft 1.16.5 through 26.4.1. Requirements did not change: use the same Java, loader and Plasmo Voice versions as before.

- [1.0.10 guide](compatibility-1.0.10.md): Minecraft 26.4 and 26.4.1. One JAR per loader works on both.
- [1.0.9 guide](compatibility-1.0.9.md): looping, chest playlists and variant jukeboxes on Fabric.
- [1.0.8 guide](compatibility-1.0.8.md): all other versions.

The Paper and Bukkit plugins stay at 1.0.9.

## YouTube sign-in

YouTube blocks some servers, mostly in data centers, with "requires sign-in". You can connect a Google account:

1. Set `youtubeSignIn = true` in the `[lavaplayer]` section of the LazoDiscs config and restart the server.
2. Load any YouTube track. The console prints a page and a code.
3. Open the page, enter the code and sign in with a **spare** Google account. YouTube may block accounts used this way.

The sign-in is saved in `config/lazodiscs/youtube-sign-in.txt`. Anyone who has this file can use the account, so do not share it. To sign out, delete the file, turn the setting off and remove access in your Google account.

The account is used only when a track cannot be loaded without it. Search, playlists without a selected video and SoundCloud do not use it.
