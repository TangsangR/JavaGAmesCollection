package baghchal.audio;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Low-latency preloaded WAV audio manager using Java Sound API.
 * Gracefully silent if no audio hardware is available.
 */
public final class SoundManager {
    public enum Sfx {
        PLACE("place.wav"),
        MOVE("move.wav"),
        CAPTURE("capture.wav"),
        SELECT("select.wav"),
        BUTTON("button.wav"),
        INVALID("invalid.wav"),
        WIN_TIGER("win_tiger.wav"),
        WIN_GOAT("win_goat.wav"),
        DRAW("draw.wav");

        final String fileName;
        Sfx(String fileName) {
            this.fileName = fileName;
        }
    }

    private final Map<Sfx, Clip> clips = new HashMap<>();
    private boolean muted = false;
    private float volume = 0.80f;

    public SoundManager() {
        preloadAll();
    }

    private void preloadAll() {
        for (Sfx sfx : Sfx.values()) {
            try {
                AudioInputStream ais = openAudioStream(sfx.fileName);
                if (ais == null) continue;
                Clip clip = AudioSystem.getClip();
                clip.open(ais);
                applyGain(clip, volume);
                clips.put(sfx, clip);
                ais.close();
            } catch (Exception ignored) {
                // Gracefully skip if audio device unavailable in headless environment
            }
        }
    }

    private AudioInputStream openAudioStream(String fileName) {
        try {
            InputStream res = SoundManager.class.getResourceAsStream("/sounds/" + fileName);
            if (res != null) {
                return AudioSystem.getAudioInputStream(new BufferedInputStream(res));
            }
            File f = new File("resources/sounds/" + fileName);
            if (f.exists()) {
                return AudioSystem.getAudioInputStream(f);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public void play(Sfx sfx) {
        if (muted) return;
        Clip clip = clips.get(sfx);
        if (clip == null) return;
        try {
            if (clip.isRunning()) {
                clip.stop();
            }
            clip.setFramePosition(0);
            clip.start();
        } catch (Exception ignored) {
        }
    }

    private void applyGain(Clip clip, float vol) {
        if (clip == null) return;
        try {
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float clamped = Math.max(0.0001f, Math.min(1.0f, vol));
                float dB = (float) (20.0 * Math.log10(clamped));
                dB = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
                gain.setValue(dB);
            }
        } catch (Exception ignored) {
        }
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public void toggleMute() {
        this.muted = !this.muted;
    }

    public float getVolume() {
        return volume;
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0f, Math.min(1f, volume));
        for (Clip c : clips.values()) {
            applyGain(c, this.volume);
        }
    }

    public void dispose() {
        for (Clip c : clips.values()) {
            try {
                c.stop();
                c.close();
            } catch (Exception ignored) {
            }
        }
        clips.clear();
    }
}
