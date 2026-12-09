import com.eyecrasher.lazodiscs.voice.AudioPlaybackPreparation;
import com.sedmelluq.discord.lavaplayer.player.AudioPlayer;
import com.sedmelluq.discord.lavaplayer.player.event.AudioEventListener;
import com.sedmelluq.discord.lavaplayer.player.event.TrackEndEvent;
import com.sedmelluq.discord.lavaplayer.player.event.TrackExceptionEvent;
import com.sedmelluq.discord.lavaplayer.tools.FriendlyException;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackEndReason;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackState;
import com.sedmelluq.discord.lavaplayer.track.InternalAudioTrack;
import com.sedmelluq.discord.lavaplayer.track.playback.AudioFrameBuffer;
import com.sedmelluq.discord.lavaplayer.track.playback.AudioTrackExecutor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.function.BooleanSupplier;

/** Exercises the published playback observer with controllable decoder events. */
public final class AudioPlaybackCompletionSmoke {
    public static void main(String[] args) throws InterruptedException {
        Decoder natural = new Decoder();
        BooleanSupplier completed = natural.prepare();
        natural.end(AudioTrackEndReason.FINISHED);
        require(!completed.getAsBoolean(), "The buffer drained while the decoder was still running");
        natural.state = AudioTrackState.FINISHED;
        require(completed.getAsBoolean(), "A natural completion was lost");

        Decoder failed = new Decoder();
        BooleanSupplier failedCompletion = failed.prepare();
        failed.end(AudioTrackEndReason.FINISHED);
        failed.listener.onEvent(new TrackExceptionEvent(failed.player, failed.track,
                new FriendlyException("Decoder failed after emitting audio", FriendlyException.Severity.FAULT, null)));
        failed.state = AudioTrackState.FINISHED;
        require(failed.errors == 1, "A late error was not reported");
        require(!failedCompletion.getAsBoolean(), "A late decoder error was treated as natural completion");

        Decoder stopped = new Decoder();
        BooleanSupplier stoppedCompletion = stopped.prepare();
        stopped.end(AudioTrackEndReason.STOPPED);
        stopped.state = AudioTrackState.FINISHED;
        require(!stoppedCompletion.getAsBoolean(), "A stopped track was treated as natural completion");
        System.out.println("PASS playback completion after decoder exit, late failure and manual stop");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }

    private static final class Decoder {
        private AudioTrackState state = AudioTrackState.PLAYING;
        private AudioEventListener listener;
        private boolean detached;
        private int errors;

        private final AudioFrameBuffer buffer = proxy(AudioFrameBuffer.class, (self, method, args) -> {
            if (method.getName().equals("hasReceivedFrames")) return true;
            throw new AssertionError(method);
        });
        private final AudioTrackExecutor executor = proxy(AudioTrackExecutor.class, (self, method, args) -> {
            return switch (method.getName()) {
                case "getAudioBuffer" -> buffer;
                case "getState" -> state;
                default -> throw new AssertionError(method);
            };
        });
        private final InternalAudioTrack track = proxy(InternalAudioTrack.class, (self, method, args) -> {
            return switch (method.getName()) {
                case "getState" -> detached ? AudioTrackState.INACTIVE : state;
                case "getActiveExecutor" -> {
                    require(!detached, "The track detached its decoder when the buffer drained");
                    yield executor;
                }
                default -> throw new AssertionError(method);
            };
        });
        private final AudioPlayer player = proxy(AudioPlayer.class, (self, method, args) -> {
            switch (method.getName()) {
                case "addListener" -> listener = (AudioEventListener) args[0];
                case "playTrack" -> require(args[0] == track, "Unexpected track");
                default -> throw new AssertionError(method);
            }
            return null;
        });

        private BooleanSupplier prepare() throws InterruptedException {
            return AudioPlaybackPreparation.startObserved(player, track, error -> errors++, () -> false);
        }

        private void end(AudioTrackEndReason reason) {
            listener.onEvent(new TrackEndEvent(player, track, reason));
            detached = true;
        }
    }
}
