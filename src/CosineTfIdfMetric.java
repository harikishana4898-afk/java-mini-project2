import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Computes TF-IDF weighted Cosine similarity between two documents.
 * Uses smooth IDF: ln((N + 1) / (df + 1)) + 1 so pairwise comparisons (N = 2)
 * remain well-defined while still down-weighting common corpus terms.
 */
public class CosineTfIdfMetric implements SimilarityMetric {

    private final Map<String, Double> idfScores;

    public CosineTfIdfMetric() {
        this.idfScores = new HashMap<>();
    }

    /**
     * Builds smooth IDF weights from a corpus of tokenized documents.
     */
    public CosineTfIdfMetric(Collection<List<String>> corpus) {
        this.idfScores = computeIdf(corpus);
    }

    @Override
    public String getName() {
        return "Cosine (TF-IDF)";
    }

    @Override
    public double compute(List<String> tokensA, List<String> tokensB) {
        if (tokensA.isEmpty() || tokensB.isEmpty()) {
            return 0.0;
        }

        Map<String, Double> activeIdf = idfScores.isEmpty()
                ? computeIdf(List.of(tokensA, tokensB))
                : idfScores;

        Map<String, Double> vecA = buildTfIdfVector(tokensA, activeIdf);
        Map<String, Double> vecB = buildTfIdfVector(tokensB, activeIdf);

        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (Map.Entry<String, Double> entry : vecA.entrySet()) {
            double weightA = entry.getValue();
            normA += weightA * weightA;
            Double weightB = vecB.get(entry.getKey());
            if (weightB != null) {
                dot += weightA * weightB;
            }
        }

        for (double weightB : vecB.values()) {
            normB += weightB * weightB;
        }

        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private Map<String, Double> computeIdf(Collection<List<String>> corpus) {
        Map<String, Integer> docFreq = new HashMap<>();
        int totalDocs = corpus.size();

        for (List<String> doc : corpus) {
            Set<String> uniqueTerms = new HashSet<>(doc);
            for (String term : uniqueTerms) {
                docFreq.merge(term, 1, Integer::sum);
            }
        }

        Map<String, Double> idf = new HashMap<>();
        for (Map.Entry<String, Integer> entry : docFreq.entrySet()) {
            double score = Math.log((double) (totalDocs + 1) / (entry.getValue() + 1)) + 1.0;
            idf.put(entry.getKey(), score);
        }
        return idf;
    }

    private Map<String, Double> buildTfIdfVector(List<String> tokens, Map<String, Double> idf) {
        Map<String, Integer> counts = new HashMap<>();
        for (String token : tokens) {
            counts.merge(token, 1, Integer::sum);
        }

        Map<String, Double> vector = new HashMap<>();
        double totalTokens = tokens.size();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            double tf = entry.getValue() / totalTokens;
            double weight = idf.getOrDefault(entry.getKey(), 1.0);
            vector.put(entry.getKey(), tf * weight);
        }
        return vector;
    }
}
