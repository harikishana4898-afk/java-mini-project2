import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;

/**
 * Interactive CLI entry point for the Project Report Similarity & Plagiarism Checker.
 * Supports both menu mode and quick CLI flags (--demo, --folder, --compare).
 */
public class PlagiarismCheckerApp {

    private static final int DEFAULT_SHINGLE_SIZE = 3;
    private static final int MAX_PHRASES_SHOWN = 6;

    public static void main(String[] args) {
        ReportAnalyzer analyzer = new ReportAnalyzer(DEFAULT_SHINGLE_SIZE);

        if (args.length > 0) {
            handleCommandLineArgs(args, analyzer);
            return;
        }

        runInteractiveMenu(analyzer);
    }

    private static void handleCommandLineArgs(String[] args, ReportAnalyzer analyzer) {
        try {
            switch (args[0]) {
                case "--demo" -> {
                    Path sampleDir = Path.of("sample_reports");
                    System.out.println("Running built-in demo on: " + sampleDir.toAbsolutePath());
                    List<ComparisonResult> results = analyzer.scanDirectory(sampleDir, MAX_PHRASES_SHOWN);
                    printBatchResults(results, analyzer.getShingleSize());
                }
                case "--folder" -> {
                    if (args.length < 2) {
                        System.out.println("Usage: --folder <directory_path> [--csv <output.csv>]");
                        return;
                    }
                    Path dir = Path.of(args[1]);
                    List<ComparisonResult> results = analyzer.scanDirectory(dir, MAX_PHRASES_SHOWN);
                    printBatchResults(results, analyzer.getShingleSize());
                    if (args.length >= 4 && "--csv".equals(args[2])) {
                        Path csvPath = Path.of(args[3]);
                        analyzer.exportToCsv(results, csvPath);
                        System.out.println("CSV report saved to: " + csvPath.toAbsolutePath());
                    }
                }
                case "--compare" -> {
                    if (args.length < 3) {
                        System.out.println("Usage: --compare <reportA.txt> <reportB.txt>");
                        return;
                    }
                    ComparisonResult result = analyzer.compareFiles(
                            Path.of(args[1]), Path.of(args[2]), MAX_PHRASES_SHOWN);
                    printSingleResult(result, analyzer.getShingleSize());
                }
                default -> {
                    System.out.println("Unknown option: " + args[0]);
                    System.out.println("Options: --demo | --folder <dir> [--csv <out.csv>] | --compare <fileA> <fileB>");
                }
            }
        } catch (IOException e) {
            System.err.println("File error: " + e.getMessage());
        }
    }

    private static void runInteractiveMenu(ReportAnalyzer analyzer) {
        Scanner scanner = new Scanner(System.in);
        List<ComparisonResult> lastResults = Collections.emptyList();

        System.out.println("=========================================================");
        System.out.println("   PROJECT REPORT SIMILARITY & PLAGIARISM CHECKER (Java)");
        System.out.println("=========================================================");

        boolean running = true;
        while (running) {
            System.out.println("\nCurrent Shingle Size: " + analyzer.getShingleSize() + " words");
            System.out.println("1. Compare two project reports");
            System.out.println("2. Batch-scan a folder of reports");
            System.out.println("3. Export last scan results to CSV");
            System.out.println("4. Change shingle size (2-7)");
            System.out.println("5. Run demo on sample_reports/");
            System.out.println("6. Exit");
            System.out.print("Choose an option (1-6): ");

            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> {
                        System.out.print("Enter path to first report (.txt/.md): ");
                        Path fileA = Path.of(scanner.nextLine().trim());
                        System.out.print("Enter path to second report (.txt/.md): ");
                        Path fileB = Path.of(scanner.nextLine().trim());
                        if (!Files.isRegularFile(fileA) || !Files.isRegularFile(fileB)) {
                            System.out.println("One or both files were not found. Please check the paths.");
                            break;
                        }
                        ComparisonResult result = analyzer.compareFiles(fileA, fileB, MAX_PHRASES_SHOWN);
                        lastResults = List.of(result);
                        printSingleResult(result, analyzer.getShingleSize());
                    }
                    case "2" -> {
                        System.out.print("Enter folder path containing reports: ");
                        Path dir = Path.of(scanner.nextLine().trim());
                        if (!Files.isDirectory(dir)) {
                            System.out.println("Directory not found: " + dir);
                            break;
                        }
                        lastResults = analyzer.scanDirectory(dir, MAX_PHRASES_SHOWN);
                        printBatchResults(lastResults, analyzer.getShingleSize());
                    }
                    case "3" -> {
                        if (lastResults.isEmpty()) {
                            System.out.println("No scan results available yet. Run option 1, 2, or 5 first.");
                            break;
                        }
                        System.out.print("Enter output CSV path (e.g., similarity_report.csv): ");
                        Path outCsv = Path.of(scanner.nextLine().trim());
                        analyzer.exportToCsv(lastResults, outCsv);
                        System.out.println("Exported " + lastResults.size() + " result(s) to " + outCsv.toAbsolutePath());
                    }
                    case "4" -> {
                        System.out.print("Enter new shingle size (2 to 7): ");
                        int k = Integer.parseInt(scanner.nextLine().trim());
                        analyzer.setShingleSize(k);
                        System.out.println("Updated shingle size to " + k + " words.");
                    }
                    case "5" -> {
                        Path sampleDir = Path.of("sample_reports");
                        if (!Files.isDirectory(sampleDir)) {
                            System.out.println("sample_reports/ folder not found in current working directory.");
                            break;
                        }
                        lastResults = analyzer.scanDirectory(sampleDir, MAX_PHRASES_SHOWN);
                        printBatchResults(lastResults, analyzer.getShingleSize());
                    }
                    case "6" -> {
                        running = false;
                        System.out.println("Goodbye!");
                    }
                    default -> System.out.println("Invalid option. Please enter a number from 1 to 6.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer.");
            } catch (IllegalArgumentException | IOException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static void printSingleResult(ComparisonResult r, int shingleSize) {
        System.out.println("\n---------------------------------------------------------");
        System.out.println("Comparison: " + r.getFileA() + "  vs  " + r.getFileB());
        System.out.println("---------------------------------------------------------");
        System.out.printf("Jaccard (%d-gram) Similarity : %6.2f%%%n", shingleSize, r.getJaccardScore() * 100.0);
        System.out.printf("Cosine (TF-IDF) Similarity  : %6.2f%%%n", r.getCosineScore() * 100.0);
        System.out.printf("Combined Similarity Score   : %6.2f%%%n", r.getCombinedScore() * 100.0);
        System.out.println("Verdict                     : " + r.getRiskLevel().getLabel());

        if (!r.getMatchedPhrases().isEmpty()) {
            System.out.println("\nSample Overlapping Phrases:");
            for (String phrase : r.getMatchedPhrases()) {
                System.out.println("  - \"" + phrase + "\"");
            }
        } else {
            System.out.println("\nNo overlapping " + shingleSize + "-word phrases detected.");
        }
        System.out.println("---------------------------------------------------------");
    }

    private static void printBatchResults(List<ComparisonResult> results, int shingleSize) {
        if (results.isEmpty()) {
            System.out.println("Need at least two .txt or .md files in the folder to compare.");
            return;
        }

        System.out.println("\n=========================================================================================");
        System.out.printf("%-28s %-28s %8s %8s %9s  %s%n",
                "Report A", "Report B", "Jaccard", "Cosine", "Combined", "Risk");
        System.out.println("=========================================================================================");

        for (ComparisonResult r : results) {
            System.out.printf("%-28s %-28s %7.1f%% %7.1f%% %8.1f%%  %s%n",
                    truncate(r.getFileA(), 28),
                    truncate(r.getFileB(), 28),
                    r.getJaccardScore() * 100.0,
                    r.getCosineScore() * 100.0,
                    r.getCombinedScore() * 100.0,
                    r.getRiskLevel().name());
        }
        System.out.println("=========================================================================================");

        ComparisonResult top = results.get(0);
        if (!top.getMatchedPhrases().isEmpty()) {
            System.out.println("\nHighest Overlap Pair: " + top.getFileA() + " vs " + top.getFileB());
            System.out.println("Sample Matched " + shingleSize + "-gram Phrases:");
            for (String phrase : top.getMatchedPhrases()) {
                System.out.println("  - \"" + phrase + "\"");
            }
        }
    }

    private static String truncate(String text, int maxLen) {
        if (text.length() <= maxLen) {
            return text;
        }
        return text.substring(0, maxLen - 3) + "...";
    }
}
