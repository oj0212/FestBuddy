package festbuddy.rag;

import festbuddy.exceptions.KnowledgeBaseException;
import festbuddy.model.Document;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads the knowledge base from CSV files on disk and turns each row
 * into a {@link Document}. Demonstrates file I/O (BufferedReader,
 * try-with-resources) and custom exception handling for missing or
 * corrupted data.
 *
 * CSV format for every file: a header line "title,description" followed
 * by one row per fact. A very small hand written parser is used instead
 * of a library so the code stays inside course taught Java.
 */
public class DocumentManager {

    private final Path dataDir;

    public DocumentManager(String dataDirPath) {
        this.dataDir = Path.of(dataDirPath);
    }

    /**
     * Loads a single CSV file and tags every row with the given category.
     *
     * @throws KnowledgeBaseException if the file is missing or unreadable
     */
    public List<Document> loadFile(String fileName, String category)
            throws KnowledgeBaseException {

        Path file = dataDir.resolve(fileName);
        List<Document> documents = new ArrayList<>();

        // try-with-resources guarantees the reader is closed even on error
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (firstLine) {          // skip the header row
                    firstLine = false;
                    continue;
                }
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = splitCsvLine(line);
                if (parts.length < 2) {
                    // corrupted / malformed row: skip it rather than crash
                    continue;
                }
                String link = parts.length >= 3 ? parts[2].trim() : "";
                documents.add(new Document(
                        category, parts[0].trim(), parts[1].trim(), link));
            }
        } catch (IOException e) {
            throw new KnowledgeBaseException(
                    "Could not read knowledge file: " + file, e);
        }

        if (documents.isEmpty()) {
            throw new KnowledgeBaseException(
                    "Knowledge file had no usable rows: " + file);
        }
        return documents;
    }

    /**
     * Splits one CSV line into title, description, and an optional link.
     * The title is everything before the first comma. If the line ends
     * with a ",https://..." link, that trailing URL becomes the third
     * field and everything between is the description. This lets
     * descriptions contain commas without full CSV quoting, while still
     * supporting the venues file's maps_link column.
     */
    private String[] splitCsvLine(String line) {
        int firstComma = line.indexOf(',');
        if (firstComma < 0) {
            return new String[]{line};
        }
        String title = line.substring(0, firstComma);
        String rest = line.substring(firstComma + 1);

        // detect a trailing ,https://... link as the last field
        int linkComma = rest.lastIndexOf(",http");
        if (linkComma >= 0) {
            String description = rest.substring(0, linkComma);
            String link = rest.substring(linkComma + 1);
            return new String[]{title, description, link};
        }
        return new String[]{title, rest};
    }
}
