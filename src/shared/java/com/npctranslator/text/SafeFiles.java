package com.npctranslator.text;

import com.npctranslator.NPCTranslatorClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** UTF-8 files that are replaced whole, so a crash mid-write cannot leave half a config behind. */
public final class SafeFiles {

    private SafeFiles() {
    }

    public static synchronized void write(Path file, String content) {
        try {
            // Temp files are private to the user on Linux and macOS, and the config holds API keys.
            Path temp = Files.createTempFile(file.toAbsolutePath().getParent(), file.getFileName().toString(), ".tmp");
            try {
                Files.writeString(temp, content);
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            NPCTranslatorClient.LOGGER.error("Could not write {}", file.getFileName(), e);
        }
    }

    public static void setAside(Path file) {
        Path copy = file.resolveSibling(file.getFileName() + ".broken");
        try {
            Files.move(file, copy, StandardCopyOption.REPLACE_EXISTING);
            NPCTranslatorClient.LOGGER.warn("{} could not be read and was kept as {}", file.getFileName(), copy.getFileName());
        } catch (IOException e) {
            NPCTranslatorClient.LOGGER.error("Could not set {} aside", file.getFileName(), e);
        }
    }
}
