package cosmos.audio;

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
 * Low-latency WAV audio engine with seamless looping cosmic ambient pad.
 */
public final class SoundEngine {
    public enum Sfx {
        TICK("ui_tick.wav"),
        INSPECT("inspect_open.wav"),
        CHIME("realm_chime.wav"),
        FANFARE("solar_fanfare.wav");

        final String fileName;
        Sfx(String fileName) { this.fileName = fileName; }
    }

    private final Map<Sfx, Clip> clips = new HashMap<>();
    private Clip droneClip;
    private boolean enabled = false;

    public SoundEngine() {
        for (Sfx s : Sfx.values()) {
            clips.put(s, loadClip(s.fileName, 0.72f));
        }
        // Ambient drone (~0.5 MB) is loaded only if the user enables audio.
    }

    private Clip loadClip(String fileName, float vol) {
        try {
            AudioInputStream ais = openStream(fileName);
            if (ais == null) return null;
            Clip c = AudioSystem.getClip();
            c.open(ais);
            setGain(c, vol);
            ais.close();
            return c;
        } catch (Exception ignored) {
            return null;
        }
    }

    private AudioInputStream openStream(String fileName) {
        try {
            InputStream is = SoundEngine.class.getResourceAsStream("/sounds/" + fileName);
            if (is != null) return AudioSystem.getAudioInputStream(new BufferedInputStream(is));
            File f = new File("resources/sounds/" + fileName);
            if (f.exists()) return AudioSystem.getAudioInputStream(f);
        } catch (Exception ignored) {}
        return null;
    }

    private void setGain(Clip clip, float vol) {
        if (clip == null) return;
        try {
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gc = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float dB = (float) (20.0 * Math.log10(Math.max(0.0001f, Math.min(1.0f, vol))));
                gc.setValue(Math.max(gc.getMinimum(), Math.min(gc.getMaximum(), dB)));
            }
        } catch (Exception ignored) {}
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public synchronized void setEnabled(boolean on) {
        this.enabled = on;
        if (on && droneClip == null) {
            droneClip = loadClip("cosmic_drone.wav", 0.35f);
        }
        if (droneClip != null) {
            try {
                if (on) {
                    droneClip.setFramePosition(0);
                    droneClip.loop(Clip.LOOP_CONTINUOUSLY);
                    play(Sfx.TICK);
                } else {
                    droneClip.stop();
                }
            } catch (Exception ignored) {}
        }
    }

    public void play(Sfx sfx) {
        if (!enabled) return;
        Clip c = clips.get(sfx);
        if (c == null) return;
        try {
            if (c.isRunning()) c.stop();
            c.setFramePosition(0);
            c.start();
        } catch (Exception ignored) {}
    }

    public void dispose() {
        if (droneClip != null) {
            try { droneClip.stop(); droneClip.close(); } catch (Exception ignored) {}
        }
        for (Clip c : clips.values()) {
            if (c != null) {
                try { c.stop(); c.close(); } catch (Exception ignored) {}
            }
        }
        clips.clear();
    }
}
