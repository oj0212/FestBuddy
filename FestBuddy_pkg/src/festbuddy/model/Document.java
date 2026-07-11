package festbuddy.model;

import java.io.Serializable;

/**
 * One retrievable unit of knowledge (an event, an FAQ, a venue, or an
 * announcement). The Retriever scores these against the user query and
 * the top-ranked ones become the grounding context for the LLM.
 *
 * category  = which file it came from ("event", "faq", "venue", "announcement")
 * title     = short label, shown to the model as a heading
 * content   = the full text that gets both searched and sent as context
 * mapsLink  = optional Google Maps URL (venues only); empty for other types
 */
public class Document implements Serializable {

    private static final long serialVersionUID = 2L;

    private final String category;
    private final String title;
    private final String content;
    private final String mapsLink;

    public Document(String category, String title, String content) {
        this(category, title, content, "");
    }

    public Document(String category, String title, String content, String mapsLink) {
        this.category = category;
        this.title = title;
        this.content = content;
        this.mapsLink = mapsLink == null ? "" : mapsLink;
    }

    public String getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getMapsLink() {
        return mapsLink;
    }

    public boolean hasMapsLink() {
        return !mapsLink.isEmpty();
    }

    /** Everything searchable about this document, lowercased by the caller. */
    public String searchableText() {
        return title + " " + content;
    }

    @Override
    public String toString() {
        return "[" + category + "] " + title + ": " + content;
    }
}
