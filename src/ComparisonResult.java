import java.util.Collections;
import java.util.List;

/**
 * Immutable data model holding the similarity metrics, risk classification,
 * and sample matched phrases for a pair of project reports.
 */
public class ComparisonResult {

    public enum RiskLevel {
        LOW("LOW RISK (Original)"),
        MODERATE("MODERATE RISK (Review Recommended)"),
        HIGH("HIGH RISK (Likely Plagiarized)");

        private final String label;

        RiskLevel(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final String fileA;
    private final String fileB;
    private final double jaccardScore;
    private final double cosineScore;
    private final double combinedScore;
    private final RiskLevel riskLevel;
    private final List<String> matchedPhrases;

    public ComparisonResult(
            String fileA,
            String fileB,
            double jaccardScore,
            double cosineScore,
            double combinedScore,
            List<String> matchedPhrases) {
        this.fileA = fileA;
        this.fileB = fileB;
        this.jaccardScore = jaccardScore;
        this.cosineScore = cosineScore;
        this.combinedScore = combinedScore;
        this.riskLevel = classify(combinedScore, jaccardScore);
        this.matchedPhrases = Collections.unmodifiableList(matchedPhrases);
    }

    private static RiskLevel classify(double combined, double jaccard) {
        if (combined >= 0.55 || jaccard >= 0.45) {
            return RiskLevel.HIGH;
        }
        if (combined >= 0.25 || jaccard >= 0.15) {
            return RiskLevel.MODERATE;
        }
        return RiskLevel.LOW;
    }

    public String getFileA() {
        return fileA;
    }

    public String getFileB() {
        return fileB;
    }

    public double getJaccardScore() {
        return jaccardScore;
    }

    public double getCosineScore() {
        return cosineScore;
    }

    public double getCombinedScore() {
        return combinedScore;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public List<String> getMatchedPhrases() {
        return matchedPhrases;
    }

    public String toCsvRow() {
        String sampleMatch = matchedPhrases.isEmpty() ? "" : matchedPhrases.get(0).replace("\"", "\"\"");
        return String.format(
                "\"%s\",\"%s\",%.2f,%.2f,%.2f,\"%s\",\"%s\"",
                fileA,
                fileB,
                jaccardScore * 100.0,
                cosineScore * 100.0,
                combinedScore * 100.0,
                riskLevel.name(),
                sampleMatch
        );
    }
}
