import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Handles file reading, text normalization, tokenization, stop-word filtering,
 * and k-word shingle (n-gram) generation for project reports.
 */
public class TextPreprocessor {

    private static final Set<String> STOP_WORDS = Set.of(
        "a", "an", "and", "are", "as", "at", "be", "been", "being", "by",
        "can", "could", "did", "do", "does", "for", "from", "had", "has",
        "have", "he", "her", "here", "him", "his", "how", "i", "if", "in",
        "into", "is", "it", "its", "may", "might", "more", "most", "must",
        "no", "not", "of", "on", "or", "our", "out", "over", "should", "so",
        "some", "such", "than", "that", "the", "their", "them", "then",
        "there", "these", "they", "this", "those", "through", "to", "too",
        "under", "up", "use", "used", "using", "very", "was", "we", "were",
        "what", "when", "where", "which", "while", "who", "will", "with",
        "would", "you", "your"
    );

    public String readFile(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    /**
     * Normalizes text to lowercase alphanumeric words.
     *
     * @param text            raw report text
     * @param removeStopWords true for TF-IDF/Cosine; false to preserve phrasing for shingles
     * @return list of normalized tokens
     */
    public List<String> tokenize(String text, boolean removeStopWords) {
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }
        String cleaned = text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        if (cleaned.isEmpty()) {
            return Collections.emptyList();
        }

        String[] parts = cleaned.split(" ");
        List<String> tokens = new ArrayList<>(parts.length);
        for (String word : parts) {
            if (word.length() < 2) {
                continue;
            }
            if (removeStopWords && STOP_WORDS.contains(word)) {
                continue;
            }
            tokens.add(word);
        }
        return tokens;
    }

    /**
     * Generates a set of contiguous k-word shingles (n-grams).
     */
    public Set<String> generateShingles(List<String> tokens, int k) {
        if (k <= 0) {
            throw new IllegalArgumentException("Shingle size k must be positive.");
        }
        if (tokens.size() < k) {
            return Collections.emptySet();
        }
        Set<String> shingles = new HashSet<>();
        for (int i = 0; i <= tokens.size() - k; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < k; j++) {
                if (j > 0) {
                    sb.append(' ');
                }
                sb.append(tokens.get(i + j));
            }
            shingles.add(sb.toString());
        }
        return shingles;
    }
}
