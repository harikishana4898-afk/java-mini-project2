import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Computes Jaccard similarity over contiguous k-word shingles.
 * Effective at catching direct copy-pasting and lightly edited sentences.
 */
public class JaccardShingleMetric implements SimilarityMetric {

    private final int shingleSize;
    private final TextPreprocessor preprocessor;

    public JaccardShingleMetric(int shingleSize, TextPreprocessor preprocessor) {
        if (shingleSize < 1) {
            throw new IllegalArgumentException("Shingle size must be at least 1.");
        }
        this.shingleSize = shingleSize;
        this.preprocessor = preprocessor;
    }

    public int getShingleSize() {
        return shingleSize;
    }

    @Override
    public String getName() {
        return "Jaccard (" + shingleSize + "-gram)";
    }

    @Override
    public double compute(List<String> tokensA, List<String> tokensB) {
        Set<String> shinglesA = preprocessor.generateShingles(tokensA, shingleSize);
        Set<String> shinglesB = preprocessor.generateShingles(tokensB, shingleSize);

        if (shinglesA.isEmpty() || shinglesB.isEmpty()) {
            return 0.0;
        }

        Set<String> intersection = new HashSet<>(shinglesA);
        intersection.retainAll(shinglesB);

        Set<String> union = new HashSet<>(shinglesA);
        union.addAll(shinglesB);

        return (double) intersection.size() / union.size();
    }

    /**
     * Returns a sorted list of matching k-word phrases shared by both documents.
     */
    public List<String> findMatchingShingles(List<String> tokensA, List<String> tokensB, int limit) {
        Set<String> shinglesA = preprocessor.generateShingles(tokensA, shingleSize);
        Set<String> shinglesB = preprocessor.generateShingles(tokensB, shingleSize);

        shinglesA.retainAll(shinglesB);
        List<String> matches = new ArrayList<>(shinglesA);
        Collections.sort(matches);

        if (limit > 0 && matches.size() > limit) {
            return matches.subList(0, limit);
        }
        return matches;
    }
}
