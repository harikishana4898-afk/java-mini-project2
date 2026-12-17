import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Coordinates pairwise and folder-wide similarity checks across project reports
 * and exports structured CSV audit summaries.
 */
public class ReportAnalyzer {

    private static final double JACCARD_WEIGHT = 0.55;
    private static final double COSINE_WEIGHT = 0.45;

    private final TextPreprocessor preprocessor;
    private int shingleSize;

    public ReportAnalyzer(int shingleSize) {
        this.preprocessor = new TextPreprocessor();
        this.shingleSize = shingleSize;
    }

    public int getShingleSize() {
        return shingleSize;
    }

    public void setShingleSize(int shingleSize) {
        if (shingleSize < 2 || shingleSize > 7) {
            throw new IllegalArgumentException("Shingle size must be between 2 and 7.");
        }
        this.shingleSize = shingleSize;
    }

    /**
     * Compares two individual project report files.
     */
    public ComparisonResult compareFiles(Path fileA, Path fileB, int maxPhrases) throws IOException {
        String textA = preprocessor.readFile(fileA);
        String textB = preprocessor.readFile(fileB);

        List<String> rawTokensA = preprocessor.tokenize(textA, false);
        List<String> rawTokensB = preprocessor.tokenize(textB, false);

        List<String> filteredA = preprocessor.tokenize(textA, true);
        List<String> filteredB = preprocessor.tokenize(textB, true);

        JaccardShingleMetric jaccard = new JaccardShingleMetric(shingleSize, preprocessor);
        CosineTfIdfMetric cosine = new CosineTfIdfMetric(List.of(filteredA, filteredB));

        double jaccardScore = jaccard.compute(rawTokensA, rawTokensB);
        double cosineScore = cosine.compute(filteredA, filteredB);
        double combinedScore = (JACCARD_WEIGHT * jaccardScore) + (COSINE_WEIGHT * cosineScore);

        List<String> matches = jaccard.findMatchingShingles(rawTokensA, rawTokensB, maxPhrases);

        return new ComparisonResult(
                fileA.getFileName().toString(),
                fileB.getFileName().toString(),
                jaccardScore,
                cosineScore,
                combinedScore,
                matches
        );
    }

    /**
     * Scans all .txt and .md files in a directory and compares every unique pair,
     * sorted from highest to lowest combined similarity.
     */
    public List<ComparisonResult> scanDirectory(Path directory, int maxPhrases) throws IOException {
        List<Path> reportFiles = listReportFiles(directory);
        if (reportFiles.size() < 2) {
            return List.of();
        }

        Map<Path, List<String>> rawTokensMap = new LinkedHashMap<>();
        Map<Path, List<String>> filteredTokensMap = new LinkedHashMap<>();

        for (Path file : reportFiles) {
            String content = preprocessor.readFile(file);
            rawTokensMap.put(file, preprocessor.tokenize(content, false));
            filteredTokensMap.put(file, preprocessor.tokenize(content, true));
        }

        JaccardShingleMetric jaccard = new JaccardShingleMetric(shingleSize, preprocessor);
        CosineTfIdfMetric cosine = new CosineTfIdfMetric(filteredTokensMap.values());

        List<ComparisonResult> results = new ArrayList<>();
        for (int i = 0; i < reportFiles.size(); i++) {
            for (int j = i + 1; j < reportFiles.size(); j++) {
                Path pathA = reportFiles.get(i);
                Path pathB = reportFiles.get(j);

                double jaccardScore = jaccard.compute(rawTokensMap.get(pathA), rawTokensMap.get(pathB));
                double cosineScore = cosine.compute(filteredTokensMap.get(pathA), filteredTokensMap.get(pathB));
                double combinedScore = (JACCARD_WEIGHT * jaccardScore) + (COSINE_WEIGHT * cosineScore);
                List<String> matches = jaccard.findMatchingShingles(
                        rawTokensMap.get(pathA), rawTokensMap.get(pathB), maxPhrases);

                results.add(new ComparisonResult(
                        pathA.getFileName().toString(),
                        pathB.getFileName().toString(),
                        jaccardScore,
                        cosineScore,
                        combinedScore,
                        matches
                ));
            }
        }

        results.sort(Comparator.comparingDouble(ComparisonResult::getCombinedScore).reversed());
        return results;
    }

    public void exportToCsv(List<ComparisonResult> results, Path outputCsv) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("Report_A,Report_B,Jaccard_Percent,Cosine_Percent,Combined_Percent,Risk_Level,Sample_Matched_Phrase\n");
        for (ComparisonResult r : results) {
            sb.append(r.toCsvRow()).append('\n');
        }
        Files.writeString(outputCsv, sb.toString(), StandardCharsets.UTF_8);
    }

    private List<Path> listReportFiles(Path directory) throws IOException {
        List<Path> files = new ArrayList<>();
        try (Stream<Path> stream = Files.list(directory)) {
            stream.filter(Files::isRegularFile)
                  .filter(p -> {
                      String name = p.getFileName().toString().toLowerCase();
                      return name.endsWith(".txt") || name.endsWith(".md");
                  })
                  .sorted()
                  .forEach(files::add);
        }
        return files;
    }
}
