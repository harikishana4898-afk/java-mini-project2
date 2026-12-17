import java.util.List;

/**
 * Strategy interface for computing similarity between two tokenized documents.
 */
public interface SimilarityMetric {
    String getName();

    /**
     * Returns a similarity score in the range [0.0, 1.0].
     */
    double compute(List<String> tokensA, List<String> tokensB);
}
