package dev.movingcastle.gadomancy.jar;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * A mirrored jar network's name for its tooltip (original {@code ItemBlockRemoteJar.generateName}): two words of 4 to 8 letters picked
 * by a {@link Random} seeded with the id's low bits from a list of text, joined and capitalised ("Aspectsmirror"). The original drew its
 * words from every loaded language file; the port draws them from this mod's own English text (read from the jar, so common code
 * and the client agree). The same id always gives the same name.
 */
public final class JarNames {
    private static List<String> values;

    private JarNames() {
    }

    public static String generateName(UUID id) {
        return generateName(id, words());
    }

    /** The pure form (tests pass their own list). */
    public static String generateName(UUID id, List<String> list) {
        Random random = new Random(id.getLeastSignificantBits());
        StringBuilder result = new StringBuilder();
        int guard = 0;
        for (int i = 0; i < 2 && guard++ < 2000; i++) {
            String[] split = list.get(random.nextInt(list.size())).split(" ");
            String part = split[random.nextInt(split.length)];
            if (!isValid(part)) {
                i--;
            } else {
                String lower = part.toLowerCase(Locale.ROOT);
                result.append(Character.toUpperCase(lower.charAt(0))).append(lower.substring(1));
            }
        }
        return result.length() == 0 ? "Mirror" : result.toString().trim();
    }

    private static boolean isValid(String name) {
        if (name.length() > 8 || name.length() < 4) {
            return false;
        }
        for (char c : name.toCharArray()) {
            if (!Character.isAlphabetic(c)) {
                return false;
            }
        }
        return true;
    }

    private static synchronized List<String> words() {
        if (values == null) {
            List<String> list = new ArrayList<>();
            try (InputStream in = JarNames.class.getResourceAsStream("/assets/gadomancy/lang/en_us.json")) {
                if (in != null) {
                    JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    for (Map.Entry<String, com.google.gson.JsonElement> e : json.entrySet()) {
                        list.add(e.getValue().getAsString());
                    }
                }
            } catch (IOException | RuntimeException ignored) {
                // falls back to the built-in list below
            }
            if (list.isEmpty()) {
                list.add("mirror network essentia jar thaumaturge");
            }
            values = list;
        }
        return values;
    }
}
