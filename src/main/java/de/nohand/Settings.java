package de.nohand;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Die Einstellungen aus config/nohand.properties. */
public final class Settings {
    private static final Logger LOG = LoggerFactory.getLogger("NoHand");
    private static final float MAX_SIZE = 2;

    private static final String TEMPLATE = """
            # Einstellungen für NoHand
            # Nach dem Ändern Minecraft neu starten.

            # Schwingt die Hand beim Abbauen? (an / aus)
            abbau-animation=aus

            # Größe der Hand: 1.0 = normal, 0.5 = halb so groß, 0 = unsichtbar, höchstens 2.0
            handgroesse=0.5

            # Sind beim Abbauen Risse im Block zu sehen? (an / aus)
            risse=an
            """;

    /** Schwingt die Hand beim Abbauen? */
    public static boolean miningAnimation = false;
    /** Größe der Hand, 1 ist normal. */
    public static float handSize = 0.5F;
    /** Sind beim Abbauen Risse im Block zu sehen? */
    public static boolean cracks = true;

    private Settings() {
    }

    /** Liest die Datei. Fehlt sie, wird sie mit den Standardwerten angelegt. */
    public static void load(Path file) {
        Properties values = new Properties();
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, TEMPLATE);
            }
            values.load(new StringReader(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)));
        } catch (IOException | IllegalArgumentException e) {
            LOG.warn("{} ist nicht lesbar, es gelten die Standardwerte.", file, e);
            return;
        }
        miningAnimation = onOff(values, "abbau-animation", miningAnimation);
        handSize = size(values, "handgroesse", handSize);
        cracks = onOff(values, "risse", cracks);
    }

    private static boolean onOff(Properties values, String key, boolean standard) {
        String text = values.getProperty(key, "").trim().toLowerCase(Locale.ROOT);
        return switch (text) {
            case "an", "ja", "on", "true" -> true;
            case "aus", "nein", "off", "false" -> false;
            default -> {
                LOG.warn("\"{}\" muss \"an\" oder \"aus\" sein, nicht \"{}\".", key, text);
                yield standard;
            }
        };
    }

    private static float size(Properties values, String key, float standard) {
        String text = values.getProperty(key, "").trim();
        try {
            float size = Float.parseFloat(text.replace(',', '.'));
            if (size >= 0 && size <= MAX_SIZE) {
                return size;
            }
        } catch (NumberFormatException e) {
            // Die Warnung unten reicht.
        }
        LOG.warn("\"{}\" muss eine Zahl von 0 bis 2 sein, nicht \"{}\".", key, text);
        return standard;
    }
}
