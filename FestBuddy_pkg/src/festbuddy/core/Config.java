package festbuddy.core;

import festbuddy.exceptions.FestBuddyException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Loads settings from config.properties. Keeps the Groq API key OUT of
 * the source code (slide friendly and good practice): the key lives in a
 * gitignored properties file, not in any committed .java file.
 */
public class Config {

    private final Properties properties = new Properties();

    public Config(String path) throws FestBuddyException {
        Path file = Path.of(path);
        if (!Files.exists(file)) {
            throw new FestBuddyException(
                    "Missing config file: " + path
                    + "\nCopy config.properties.example to config.properties "
                    + "and add your free Groq API key.");
        }
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        } catch (IOException e) {
            throw new FestBuddyException("Could not read config file: " + path, e);
        }
    }

    public String getApiKey() throws FestBuddyException {
        String key = properties.getProperty("groq.api.key", "").trim();
        if (key.isEmpty() || key.equals("YOUR_GROQ_API_KEY_HERE")) {
            throw new FestBuddyException(
                    "No Groq API key set in config.properties. "
                    + "Get a free key at https://console.groq.com and paste it in.");
        }
        return key;
    }

    public String getModel() {
        return properties.getProperty("groq.model", "llama-3.3-70b-versatile").trim();
    }

    public String getDataDir() {
        return properties.getProperty("data.dir", "data").trim();
    }
}
