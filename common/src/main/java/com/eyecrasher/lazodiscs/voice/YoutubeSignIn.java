package com.eyecrasher.lazodiscs.voice;

import com.eyecrasher.lazodiscs.LazoDiscs;
import com.sedmelluq.discord.lavaplayer.tools.FriendlyException;
import com.sedmelluq.discord.lavaplayer.tools.JsonBrowser;
import com.sedmelluq.discord.lavaplayer.tools.io.HttpInterface;
import com.sedmelluq.discord.lavaplayer.track.AudioItem;
import dev.lavalink.youtube.CannotBeLoaded;
import dev.lavalink.youtube.YoutubeAudioSourceManager;
import dev.lavalink.youtube.clients.AndroidVr;
import dev.lavalink.youtube.clients.AndroidVrWithThumbnail;
import dev.lavalink.youtube.clients.skeleton.Client;
import dev.lavalink.youtube.track.format.TrackFormats;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Arrays;

/** Optional YouTube sign-in through Google's device page, for servers that YouTube blocks. */
public final class YoutubeSignIn {
    private static final long RETRY_MS = 60_000L;

    private YoutubeSignIn() {}

    /** Anonymous clients stay first, so the account is used only when all of them fail. */
    public static YoutubeAudioSourceManager createSource(boolean signIn, Path tokenFile, Client... anonymous) {
        Client[] clients = Arrays.copyOf(anonymous, anonymous.length + (signIn ? 1 : 0));
        for (int i = 0; i < anonymous.length; i++) {
            // The library's own VR client would use the account whenever one is connected.
            if (clients[i] instanceof AndroidVr) clients[i] = new AnonymousVr();
        }
        if (!signIn) return new YoutubeAudioSourceManager(true, clients);
        clients[anonymous.length] = new SignedInVr();
        YoutubeAudioSourceManager source = new YoutubeAudioSourceManager(true, clients);
        String saved = read(tokenFile);
        // A saved account is ready before the first track; everything slower runs in the background.
        Result result = saved.isEmpty() ? Result.REJECTED : useToken(source, saved);
        if (result != Result.READY) {
            boolean rejected = !saved.isEmpty() && result == Result.REJECTED;
            if (rejected) {
                LazoDiscs.LOGGER.warn("YouTube no longer accepts the saved sign-in. Sign in again.");
            }
            Thread thread = new Thread(() -> finish(source, tokenFile, rejected ? "" : saved),
                    "LazoDiscs-YouTube-sign-in");
            thread.setDaemon(true);
            thread.start();
        }
        return source;
    }

    private static void finish(YoutubeAudioSourceManager source, Path tokenFile, String saved) {
        try {
            while (!saved.isEmpty()) {
                Thread.sleep(RETRY_MS);
                Result result = useToken(source, saved);
                if (result == Result.READY) return;
                if (result == Result.REJECTED) {
                    LazoDiscs.LOGGER.warn("YouTube no longer accepts the saved sign-in. Sign in again.");
                    saved = "";
                }
            }
            String token = requestToken(source);
            if (token == null) return;
            // The account works until restart even if the file cannot be written.
            while (useToken(source, token) == Result.UNREACHABLE) Thread.sleep(RETRY_MS);
            write(tokenFile, token);
            LazoDiscs.LOGGER.info("YouTube sign-in completed and saved to {}. Keep this file private.",
                    tokenFile.getFileName());
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        } catch (Exception error) {
            LazoDiscs.LOGGER.warn("YouTube sign-in failed: {}. Restart the server to try again.", error.toString());
        }
    }

    private static String requestToken(YoutubeAudioSourceManager source) throws InterruptedException {
        JsonBrowser code = source.getVrOauth2Handler().fetchDeviceCode();
        String deviceCode = code.get("device_code").text();
        String userCode = code.get("user_code").text();
        String page = code.get("verification_url").text();
        if (deviceCode == null || userCode == null || page == null) {
            throw new IllegalStateException("YouTube did not return a sign-in code");
        }
        long seconds = code.get("expires_in").asLong(1800);
        // Log redaction shortens complete URLs, so print the page without its scheme.
        LazoDiscs.LOGGER.warn("YouTube sign-in: open {} and enter the code {} within {} minutes. "
                        + "Use a spare Google account: YouTube may block accounts used this way.",
                page.replaceFirst("^https?://", ""), userCode, seconds / 60);
        long interval = Math.max(5L, code.get("interval").asLong(5)) * 1000L;
        long deadline = System.nanoTime() + seconds * 1_000_000_000L;
        while (System.nanoTime() - deadline < 0) {
            Thread.sleep(interval);
            JsonBrowser answer;
            try {
                answer = source.getVrOauth2Handler().fetchRefreshToken(deviceCode);
            } catch (IOException | RuntimeException temporary) {
                LazoDiscs.LOGGER.debug("YouTube sign-in check failed: {}", temporary.toString());
                continue;
            }
            String error = answer.get("error").text();
            if (error == null) {
                String token = answer.get("refresh_token").text();
                if (token != null && !token.isEmpty()) return token;
                throw new IllegalStateException("YouTube did not return a refresh token");
            }
            if (error.equals("slow_down")) interval += 5000L;
            else if (!error.equals("authorization_pending")) {
                LazoDiscs.LOGGER.warn("YouTube sign-in was not completed ({}). Restart the server to try again.", error);
                return null;
            }
        }
        LazoDiscs.LOGGER.warn("The YouTube sign-in code expired. Restart the server to get a new one.");
        return null;
    }

    private enum Result { READY, REJECTED, UNREACHABLE }

    private static Result useToken(YoutubeAudioSourceManager source, String token) {
        try {
            source.useVrOauth2(token, true);
            LazoDiscs.LOGGER.info("YouTube sign-in is active");
            return Result.READY;
        } catch (RuntimeException error) {
            for (Throwable cause = error; cause != null; cause = cause.getCause()) {
                String message = String.valueOf(cause.getMessage());
                if (message.contains("invalid_grant") || message.matches("(?s).*\\b40[01]\\b.*")) return Result.REJECTED;
            }
            LazoDiscs.LOGGER.warn("Could not reach YouTube to sign in, retrying in a minute: {}", error.toString());
            return Result.UNREACHABLE;
        }
    }

    private static String read(Path file) {
        try {
            return Files.exists(file) ? new String(Files.readAllBytes(file), StandardCharsets.UTF_8).trim() : "";
        } catch (IOException error) {
            LazoDiscs.LOGGER.warn("Could not read the saved YouTube sign-in: {}", error.toString());
            return "";
        }
    }

    private static void write(Path file, String token) {
        try {
            Files.createDirectories(file.getParent());
            Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
            Files.deleteIfExists(temporary);
            if (Files.getFileStore(file.getParent()).supportsFileAttributeView("posix")) {
                Files.createFile(temporary,
                        PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            }
            Files.write(temporary, token.getBytes(StandardCharsets.UTF_8));
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) {
            LazoDiscs.LOGGER.warn("Could not save the YouTube sign-in: {}", error.toString());
        }
    }

    private static final class AnonymousVr extends AndroidVrWithThumbnail {
        @Override public boolean supportsOAuth() { return false; }
    }

    /** The VR client returns plain stream links. TV links need a cipher that the library cannot solve. */
    private static final class SignedInVr extends AndroidVrWithThumbnail {
        @Override public boolean canHandleRequest(String identifier) {
            return !identifier.startsWith(YoutubeAudioSourceManager.SEARCH_PREFIX)
                    && !identifier.startsWith(YoutubeAudioSourceManager.MUSIC_SEARCH_PREFIX);
        }

        @Override public AudioItem loadVideo(YoutubeAudioSourceManager source, HttpInterface http, String videoId)
                throws CannotBeLoaded, IOException {
            requireSignIn(source);
            return super.loadVideo(source, http, videoId);
        }

        @Override public TrackFormats loadFormats(YoutubeAudioSourceManager source, HttpInterface http, String videoId)
                throws CannotBeLoaded, IOException {
            requireSignIn(source);
            return super.loadFormats(source, http, videoId);
        }

        /** Until an account is connected, report the refusal of the anonymous clients unchanged. */
        private static void requireSignIn(YoutubeAudioSourceManager source) {
            if (!source.getVrOauth2Handler().hasAccessToken()) {
                throw new FriendlyException("This video requires login.", FriendlyException.Severity.COMMON, null);
            }
        }

        @Override public AudioItem loadPlaylist(YoutubeAudioSourceManager source, HttpInterface http,
                String playlistId, String videoId) {
            return selected(source, http, videoId);
        }

        @Override public AudioItem loadMix(YoutubeAudioSourceManager source, HttpInterface http,
                String mixId, String videoId) {
            return selected(source, http, videoId);
        }

        /** A recorded disc holds one track, so a playlist link needs only its selected video. */
        private AudioItem selected(YoutubeAudioSourceManager source, HttpInterface http, String videoId) {
            if (videoId == null) return null;
            try {
                return loadVideo(source, http, videoId);
            } catch (CannotBeLoaded | IOException error) {
                throw new IllegalStateException(error.getMessage(), error);
            }
        }
    }
}
