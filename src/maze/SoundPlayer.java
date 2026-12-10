/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #1
 * 1 - 5026251067 - Ezra Gavrila Simangunsong (TheOGNecker)
 * 2 - 5026251099 - Raditya Ananda Abe (radityand)
 */

package maze;

import java.io.IOException;
import java.nio.file.Path;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

final class SoundPlayer {
    private final Clip clip;

    SoundPlayer(String filename) {
        Path path = Path.of("assets", "audio", filename);
        try (AudioInputStream audio = AudioSystem.getAudioInputStream(path.toFile())) {
            clip = AudioSystem.getClip();
            clip.open(audio);
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException exception) {
            throw new IllegalStateException("Unable to load audio: " + path, exception);
        }
    }

    void play() {
        clip.stop();
        clip.setFramePosition(0);
        clip.start();
    }

    void play(int milliseconds) {
        play();
        javax.swing.Timer timer = new javax.swing.Timer(milliseconds, event -> clip.stop());
        timer.setRepeats(false);
        timer.start();
    }

    void loop() {
        clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    void stop() {
        clip.stop();
    }

    void setVolume(float decibels) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            throw new IllegalStateException("Audio volume control is unavailable.");
        }
        FloatControl volume = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        volume.setValue(Math.max(volume.getMinimum(), Math.min(volume.getMaximum(), decibels)));
    }
}

