package com.npctranslator.speech;

import com.npctranslator.speech.AudioPlayer.Outcome;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AudioPlayerTest {

    @Test
    void aMissingPlayerIsNotTheSameAsOneThatFails() throws InterruptedException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        assertEquals(Outcome.PLAYED, AudioPlayer.run(List.of(java, "-version")));
        assertEquals(Outcome.FAILED, AudioPlayer.run(List.of(java, "--no-such-option")));
        assertEquals(Outcome.NOT_INSTALLED, AudioPlayer.run(List.of("npctranslator-no-such-player")));
    }
}
