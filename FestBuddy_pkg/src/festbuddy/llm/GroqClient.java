package festbuddy.llm;

import festbuddy.exceptions.ApiException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * The one place FestBuddy talks to the outside world: a single HTTP POST
 * to the Groq chat completions endpoint (OpenAI compatible). Given a
 * system prompt (the grounding context) and the user prompt, it returns
 * the model's reply text.
 *
 * All failures (bad key, network down, rate limit, non-200 response) are
 * wrapped in a custom {@link ApiException} so the rest of the app handles
 * them uniformly (slide 8).
 */
public class GroqClient {

    private static final String ENDPOINT =
            "https://api.groq.com/openai/v1/chat/completions";

    private final String apiKey;
    private final String model;

    public GroqClient(String apiKey, String model) {
        this.apiKey = apiKey;
        this.model = model;
    }

    /**
     * Sends one chat completion request and returns the assistant reply.
     *
     * @param systemPrompt grounding instructions plus retrieved context
     * @param userPrompt   the user's actual question
     * @throws ApiException on any network or API error
     */
    public String complete(String systemPrompt, String userPrompt) throws ApiException {
        String requestBody = buildRequestBody(systemPrompt, userPrompt);
        HttpURLConnection connection = null;
        try {
            URL url = URI.create(ENDPOINT).toURL();
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(30_000);
            connection.setDoOutput(true);

            // write the request body
            try (OutputStream os = connection.getOutputStream()) {
                os.write(requestBody.getBytes(StandardCharsets.UTF_8));
            }

            int status = connection.getResponseCode();
            String response = readStream(status < 400
                    ? connection.getInputStream()
                    : connection.getErrorStream());

            if (status == 401) {
                throw new ApiException(
                        "Groq rejected the API key (401). Check config.properties.");
            }
            if (status == 429) {
                throw new ApiException(
                        "Groq rate limit reached (429). Wait a minute and retry.");
            }
            if (status >= 400) {
                throw new ApiException(
                        "Groq returned HTTP " + status + ": " + response);
            }

            String content = JsonUtil.extractContent(response);
            if (content == null || content.isBlank()) {
                throw new ApiException("Groq response contained no message content.");
            }
            return content.trim();

        } catch (IOException e) {
            throw new ApiException(
                    "Could not reach Groq. Check your internet connection.", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /** Builds the JSON request body for the chat completions endpoint. */
    private String buildRequestBody(String systemPrompt, String userPrompt) {
        return "{"
                + "\"model\":\"" + JsonUtil.escape(model) + "\","
                + "\"temperature\":0.3,"
                + "\"max_tokens\":500,"
                + "\"messages\":["
                + "{\"role\":\"system\",\"content\":\""
                + JsonUtil.escape(systemPrompt) + "\"},"
                + "{\"role\":\"user\",\"content\":\""
                + JsonUtil.escape(userPrompt) + "\"}"
                + "]"
                + "}";
    }

    /** Reads an input stream fully into a string. */
    private String readStream(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }
}
