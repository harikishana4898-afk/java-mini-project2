# Document Similarity & Plagiarism Checker (Java)

A zero-dependency Java mini-project for detecting text overlap and potential plagiarism across student project reports (`.txt` / `.md`).

## Features
- **Dual-Metric Detection**:
  - **Jaccard Similarity (k-word Shingles)** — detects copy-pasted sentences and lightly edited passages.
  - **Cosine Similarity (Smooth TF-IDF)** — detects paraphrased or reordered content by weighting domain-specific terms higher than generic words.
- **Evidence Extraction** — lists concrete overlapping phrases between two reports.
- **Batch Folder Scan** — compares every pair of reports in a folder, ranks suspicious pairs from highest to lowest risk, and exports results to CSV.
- **Clean OOP Design** — Strategy pattern (`SimilarityMetric`), immutable result model (`ComparisonResult`), separation of preprocessing, scoring, and CLI presentation.

## Project Structure
```text
report-plagiarism-checker/
├── README.md
├── src/
│   ├── TextPreprocessor.java      # Normalization, tokenization, stop-words, shingling
│   ├── SimilarityMetric.java      # Strategy interface for similarity algorithms
│   ├── JaccardShingleMetric.java  # k-gram Jaccard similarity + matched phrases
│   ├── CosineTfIdfMetric.java     # Smooth TF-IDF vector cosine similarity
│   ├── ComparisonResult.java      # Immutable score, risk level, and CSV formatter
│   ├── ReportAnalyzer.java        # Pairwise & folder batch analyzer + CSV export
│   └── PlagiarismCheckerApp.java  # Interactive menu + CLI flags
└── sample_reports/
    ├── report_a_smart_parking.txt
    ├── report_b_smart_parking_copy.txt
    ├── report_c_parking_original.txt
    └── report_d_weather_station.txt
```

## Compile & Run (JDK 11+)

From the `report-plagiarism-checker/` directory:

```bash
# 1. Compile all Java sources into out/
javac -d out src/*.java

# 2. Run interactive menu
java -cp out PlagiarismCheckerApp
```

### Quick CLI Commands
```bash
# Run built-in demo on sample_reports/
java -cp out PlagiarismCheckerApp --demo

# Compare two specific reports
java -cp out PlagiarismCheckerApp --compare sample_reports/report_a_smart_parking.txt sample_reports/report_b_smart_parking_copy.txt

# Batch-scan a folder and export a CSV summary
java -cp out PlagiarismCheckerApp --folder sample_reports --csv similarity_report.csv
```

## How the Scoring Works
1. **Preprocessing**: Lowercases text and strips punctuation. For shingles, stop words are kept so matched phrases read naturally. For TF-IDF cosine similarity, common English stop words are removed so filler words do not inflate scores.
2. **Smooth IDF**: Uses `ln((N + 1) / (df + 1)) + 1` so pairwise comparisons (`N = 2`) never zero out shared terms, while folder scans automatically down-weight words common across all reports.
3. **Combined Score**: `0.55 * Jaccard + 0.45 * Cosine`
   - **HIGH RISK**: Combined >= 55% or Jaccard >= 45%
   - **MODERATE RISK**: Combined >= 25% or Jaccard >= 15%
   - **LOW RISK**: Below moderate threshold
