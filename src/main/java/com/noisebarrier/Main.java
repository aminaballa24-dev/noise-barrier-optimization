package com.noisebarrier;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class Main {

    // Experimental settings used for the Bucharest demonstration.
    private static final double REDUCTION_DB = 10.0;
    private static final double MAIN_BUDGET_METRES = 300.0;
    private static final int TIMING_RUNS = 1;
    private static final String RULE =
            "------------------------------------------------------------------------";

    public static void main(String[] args) throws IOException {
        System.out.println("========================================================================");
        System.out.println("                NOISE BARRIER PLACEMENT - PROJECT DEMO");
        System.out.println("========================================================================");
        System.out.println("A simplified model using OpenStreetMap data. Results are simulated.");

        runSyntheticComparison();
        runBucharestExample();

        System.out.println();
        System.out.println("========================================================================");
        System.out.println("Demo complete.");
        System.out.println("========================================================================");
    }

    private static void printSection(String title) {
        System.out.println();
        System.out.println(RULE);
        System.out.println(title);
        System.out.println(RULE);
    }

    private static void runSyntheticComparison() {
        printSection("1. SMALL TEST SCENARIO");

        List<Road> roads = List.of(new Road("R1", 0, 0, 10, 0, 60, 10));
        List<ResidentialArea> areas = List.of(
                new ResidentialArea("H1", 5, 15, 3),
                new ResidentialArea("H2", 5, -15, 1));
        TrafficScenario scenario = new TrafficScenario("S1", "Normal", 1.0);
        List<BarrierSegment> candidates = new CandidateBarrierGenerator()
                .generateCandidates(roads, areas, 3, 30);

        System.out.printf(Locale.US,
                "Roads: %d  |  Residential points: %d  |  Candidates: %d%n",
                roads.size(), areas.size(), candidates.size());
        System.out.printf(Locale.US, "Barrier-length budget: %.0f m%n", 10.0);
        System.out.println();
        runComparison(roads, areas, scenario, candidates, 10.0);
    }

    private static void runBucharestExample() throws IOException {
        GeoJsonRoadImporter roadImporter = new GeoJsonRoadImporter();
        GeoJsonResidentialImporter residentialImporter = new GeoJsonResidentialImporter();
        List<Road> allRoads = roadImporter.loadRoads(
                Path.of("bucharest.roads.geojson"));
        List<ResidentialArea> allAreas = residentialImporter.loadResidentialAreas(
                Path.of("bucharest.residential.geojson"), 1.0);

        // The current study area uses the same 300 x 300 m selection as before.
        List<Road> roads = allRoads.stream()
                .filter(r -> Math.abs(r.getStartX()) <= 150
                        && Math.abs(r.getEndX()) <= 150
                        && Math.abs(r.getStartY()) <= 150
                        && Math.abs(r.getEndY()) <= 150)
                .collect(Collectors.toList());

        // Use the source weights, including one explicitly documented
        // analysis override in the imported GeoJSON data.
        List<ResidentialArea> studyAreas = allAreas.stream()
                .filter(a -> Math.abs(a.getX()) <= 150
                        && Math.abs(a.getY()) <= 150)
                .collect(Collectors.toList());

        if (studyAreas.isEmpty()) {
            throw new IllegalStateException("No residential buildings in study area.");
        }

        List<Double> sortedWeights = studyAreas.stream()
                .map(ResidentialArea::getWeight)
                .sorted()
                .collect(Collectors.toList());
        int middle = sortedWeights.size() / 2;
        double medianWeight = sortedWeights.size() % 2 == 0
                ? (sortedWeights.get(middle - 1) + sortedWeights.get(middle)) / 2.0
                : sortedWeights.get(middle);

        // Scale all weights by the same median for readable numbers.
        // Scaling alone preserves the relative importance of every building.
        List<ResidentialArea> areas = studyAreas.stream()
                .map(a -> new ResidentialArea(a.getId(), a.getX(), a.getY(),
                        a.getWeight() / medianWeight))
                .collect(Collectors.toList());

        if (roads.isEmpty() || areas.isEmpty()) {
            throw new IllegalStateException(
                    "The study area must contain roads and residential areas.");
        }

        TrafficScenario scenario = new TrafficScenario("S1", "Normal", 1.0);
        List<BarrierSegment> candidates = new CandidateBarrierGenerator()
                .generateCandidates(roads, areas, 3, 80);

        printSection("2. BUCHAREST DATA AND EXPERIMENT SETTINGS");
        System.out.println("Study area           : 300 x 300 m");
        System.out.printf(Locale.US, "Road segments        : %d%n", roads.size());
        System.out.printf(Locale.US, "Residential buildings: %d%n", areas.size());
        System.out.printf(Locale.US, "Candidate barriers   : %d%n", candidates.size());
        System.out.println("Building priority    : imported footprint area x floor count");
        System.out.println("Data adjustment      : Bl. D1 weight capped at 2nd-largest");
        System.out.println("Weight display       : normalized so median = 1");
        System.out.println("Candidate search     : within 80 m of residential points");
        System.out.printf(Locale.US, "Barrier-length budget: %.0f m%n", MAIN_BUDGET_METRES);
        System.out.printf(Locale.US, "Assumed attenuation  : %.0f dB per blocked road contribution%n",
                REDUCTION_DB);
        System.out.println("Noise levels are estimated, not measured in the city.");

        List<BarrierSegment> shuffled = new ArrayList<>(candidates);
        Collections.shuffle(shuffled, new Random(44));
        List<BarrierSegment> comparisonCandidates = new ArrayList<>(
                shuffled.subList(0, Math.min(10, shuffled.size())));

        printSection("3. ALGORITHM CHECK - SAME 10 CANDIDATES");
        System.out.println("Reproducible candidate selection (random seed 44).");
        runComparison(roads, areas, scenario, comparisonCandidates,
                MAIN_BUDGET_METRES);

        printSection("4. FULL BUCHAREST COMPARISON");
        System.out.printf(Locale.US, "Candidates available to each algorithm: %d%n%n",
                shuffled.size());
        printSearchHeader();
        SearchResult greedy = timeSearch(GreedySearch::new,
                roads, areas, scenario, shuffled, MAIN_BUDGET_METRES);
        SearchResult annealingResult = timeSearch(SimulatedAnnealing::new,
                roads, areas, scenario, shuffled, MAIN_BUDGET_METRES);
        printSearchResult("Greedy Search", greedy, roads, areas, scenario);
        printSearchResult("Simulated Annealing", annealingResult, roads, areas, scenario);
        System.out.println("Time is measured for one run; it can vary between executions.");

        printSection("5. RESIDENTIAL NOISE BEFORE AND AFTER BARRIERS");
        System.out.println("Greedy Search using the full candidate set and 300 m budget.");
        System.out.println("Results are calculated at each building's representative point.");
        System.out.println("Weights are imported and median-normalized; Building 5 has an outlier cap.");
        System.out.println();
        printResidentialComparison("GREEDY SEARCH", roads, areas, scenario,
                greedy.barriers, true);

        printSection("6. SIMULATED ANNEALING - RESIDENTIAL SUMMARY");
        printResidentialComparison("SIMULATED ANNEALING", roads, areas, scenario,
                annealingResult.barriers, false);

        printSection("7. NOISE COMPARISON ON THE 40 x 40 GRID");
        NoiseGridCalculator calculator = new NoiseGridCalculator();
        CityGrid before = new CityGrid(40, 40, 7.5, -150, -150);
        CityGrid after = new CityGrid(40, 40, 7.5, -150, -150);
        calculator.calculateNoise(before, roads, scenario, List.of(), REDUCTION_DB);
        calculator.calculateNoise(after, roads, scenario, greedy.barriers, REDUCTION_DB);
        printGridComparison(before, after);
        System.out.println("Grid averages describe the study area, not just the buildings.");

        printSection("8. FINAL GREEDY BARRIER PLAN");
        printBudgetRow(MAIN_BUDGET_METRES, greedy.barriers,
                roads, areas, scenario);
        System.out.println("This is a hypothetical barrier scenario, not a field prediction.");
    }

    private static void printSearchHeader() {
        System.out.println("Algorithm               Barriers   Length (m)   Benefit    Time (ms)");
        System.out.println("---------------------------------------------------------------------");
    }

    private static void runComparison(List<Road> roads,
                                      List<ResidentialArea> areas,
                                      TrafficScenario scenario,
                                      List<BarrierSegment> candidates,
                                      double maxLength) {
        printSearchHeader();
        if (candidates.size() <= 15) {
            printSearchResult("Exhaustive Search",
                    timeSearch(ExhaustiveSearch::new, roads, areas,
                            scenario, candidates, maxLength),
                    roads, areas, scenario);
        }
        printSearchResult("Greedy Search",
                timeSearch(GreedySearch::new, roads, areas,
                        scenario, candidates, maxLength),
                roads, areas, scenario);
        printSearchResult("Simulated Annealing",
                timeSearch(SimulatedAnnealing::new, roads, areas,
                        scenario, candidates, maxLength),
                roads, areas, scenario);
    }

    private static SearchResult timeSearch(Supplier<BarrierOptimizer> factory,
                                           List<Road> roads,
                                           List<ResidentialArea> areas,
                                           TrafficScenario scenario,
                                           List<BarrierSegment> candidates,
                                           double maxLength) {
        double[] durationsMs = new double[TIMING_RUNS];
        List<BarrierSegment> firstResult = List.of();
        for (int i = 0; i < TIMING_RUNS; i++) {
            BarrierOptimizer optimizer = factory.get();
            long start = System.nanoTime();
            List<BarrierSegment> result = optimizer.findBest(
                    roads, areas, scenario, candidates, maxLength, REDUCTION_DB);
            durationsMs[i] = (System.nanoTime() - start) / 1_000_000.0;
            if (i == 0) {
                firstResult = new ArrayList<>(result);
            }
        }
        Arrays.sort(durationsMs);
        return new SearchResult(firstResult, durationsMs[TIMING_RUNS / 2]);
    }

    private static void printSearchResult(String label, SearchResult result,
                                          List<Road> roads,
                                          List<ResidentialArea> areas,
                                          TrafficScenario scenario) {
        double benefit = new BarrierEvaluator().calculateBenefit(
                roads, areas, scenario, result.barriers, REDUCTION_DB);
        System.out.printf(Locale.US, "%-24s %5d %12.2f %9.2f %12.2f%n",
                label, result.barriers.size(), totalLength(result.barriers),
                benefit, result.medianMilliseconds);
    }

    private static void printBudgetRow(double budget,
                                       List<BarrierSegment> barriers,
                                       List<Road> roads,
                                       List<ResidentialArea> areas,
                                       TrafficScenario scenario) {
        double benefit = new BarrierEvaluator().calculateBenefit(
                roads, areas, scenario, barriers, REDUCTION_DB);
        ResidentialStats stats = calculateResidentialStats(
                roads, areas, scenario, barriers, false);
        System.out.printf(Locale.US, "Barriers selected       : %d%n", barriers.size());
        System.out.printf(Locale.US, "Total barrier length    : %.2f m of %.0f m budget%n",
                totalLength(barriers), budget);
        System.out.printf(Locale.US, "Weighted benefit score  : %.2f%n", benefit);
        System.out.printf(Locale.US, "Average residential drop: %.3f dB%n", stats.mean);
        System.out.printf(Locale.US, "Maximum residential drop: %.3f dB%n", stats.maximum);
    }

    private static double totalLength(List<BarrierSegment> barriers) {
        double sum = 0.0;
        for (BarrierSegment barrier : barriers) {
            sum += barrier.getLength();
        }
        return sum;
    }

    private static void printResidentialComparison(String label,
                                                   List<Road> roads,
                                                   List<ResidentialArea> areas,
                                                   TrafficScenario scenario,
                                                   List<BarrierSegment> barriers,
                                                   boolean showIndividualAreas) {
        System.out.println(label);
        ResidentialStats stats = calculateResidentialStats(
                roads, areas, scenario, barriers, showIndividualAreas);
        System.out.println();
        System.out.printf(Locale.US, "Average reduction across buildings : %.3f dB%n", stats.mean);
        System.out.printf(Locale.US, "Weighted average reduction        : %.3f dB%n", stats.weightedMean);
        System.out.printf(Locale.US, "Largest reduction at one building : %.3f dB%n", stats.maximum);
        System.out.printf(Locale.US, "Buildings with at least 0.1 dB    : %d/%d%n",
                stats.atLeastPointOne, areas.size());
        System.out.printf(Locale.US, "Buildings with at least 1 dB      : %d/%d%n",
                stats.atLeastOne, areas.size());
        System.out.printf(Locale.US, "Buildings with at least 5 dB      : %d/%d%n",
                stats.atLeastFive, areas.size());
        if (showIndividualAreas) {
            System.out.println();
            System.out.println("Note: the 5 dB value above is a reporting threshold, not the");
            System.out.println("      assumed attenuation applied to a blocked road contribution.");
        }
    }

    private static ResidentialStats calculateResidentialStats(
            List<Road> roads, List<ResidentialArea> areas,
            TrafficScenario scenario, List<BarrierSegment> barriers,
            boolean showIndividualAreas) {
        NoiseModel model = new NoiseModel();
        ResidentialStats stats = new ResidentialStats();
        double totalReduction = 0.0;
        double weightedReduction = 0.0;
        double totalWeight = 0.0;
        stats.maximum = Double.NEGATIVE_INFINITY;

        if (showIndividualAreas) {
            System.out.println("----------------------------------------------------------------------------");
            System.out.println("Building     Weight     Before (dB)     After (dB)     Reduction (dB)");
            System.out.println("----------------------------------------------------------------------------");
        }
        for (int i = 0; i < areas.size(); i++) {
            ResidentialArea area = areas.get(i);
            double before = model.estimateCombinedNoiseAtPointDb(
                    roads, area.getX(), area.getY(), scenario, List.of(), REDUCTION_DB);
            double after = model.estimateCombinedNoiseAtPointDb(
                    roads, area.getX(), area.getY(), scenario, barriers, REDUCTION_DB);
            double reduction = before - after;
            totalReduction += reduction;
            weightedReduction += reduction * area.getWeight();
            totalWeight += area.getWeight();
            stats.maximum = Math.max(stats.maximum, reduction);
            if (reduction >= 0.1) {
                stats.atLeastPointOne++;
            }
            if (reduction >= 1.0) {
                stats.atLeastOne++;
            }
            if (reduction >= 5.0) {
                stats.atLeastFive++;
            }
            if (showIndividualAreas) {
                System.out.printf(Locale.US,
                        "  %2d %12.2f %15.3f %14.3f %18.3f%n",
                        i + 1, area.getWeight(), before, after, reduction);
            }
        }
        if (showIndividualAreas) {
            System.out.println("----------------------------------------------------------------------------");
        }
        stats.mean = totalReduction / areas.size();
        stats.weightedMean = totalWeight > 0 ? weightedReduction / totalWeight : 0.0;
        return stats;
    }

    private static void printGridComparison(CityGrid before, CityGrid after) {
        double totalReduction = 0.0;
        double largestReduction = Double.NEGATIVE_INFINITY;
        int improvedCells = 0;
        int atLeastPointOne = 0;
        int atLeastOne = 0;
        int cellCount = before.getRows() * before.getColumns();

        for (int row = 0; row < before.getRows(); row++) {
            for (int col = 0; col < before.getColumns(); col++) {
                double reduction = before.getNoiseLevel(row, col)
                        - after.getNoiseLevel(row, col);
                totalReduction += reduction;
                largestReduction = Math.max(largestReduction, reduction);
                if (reduction > 1e-9) {
                    improvedCells++;
                }
                if (reduction >= 0.1) {
                    atLeastPointOne++;
                }
                if (reduction >= 1.0) {
                    atLeastOne++;
                }
            }
        }
        System.out.printf(Locale.US, "Average grid-cell reduction : %.3f dB%n",
                totalReduction / cellCount);
        System.out.printf(Locale.US, "Largest grid-cell reduction : %.3f dB%n",
                largestReduction);
        System.out.printf(Locale.US, "Cells with any reduction    : %d/%d%n",
                improvedCells, cellCount);
        System.out.printf(Locale.US, "Cells reduced by >= 0.1 dB : %d/%d%n",
                atLeastPointOne, cellCount);
        System.out.printf(Locale.US, "Cells reduced by >= 1.0 dB : %d/%d%n",
                atLeastOne, cellCount);
    }

    private static class SearchResult {
        final List<BarrierSegment> barriers;
        final double medianMilliseconds;

        SearchResult(List<BarrierSegment> barriers, double medianMilliseconds) {
            this.barriers = barriers;
            this.medianMilliseconds = medianMilliseconds;
        }
    }

    private static class ResidentialStats {
        double mean;
        double weightedMean;
        double maximum;
        int atLeastPointOne;
        int atLeastOne;
        int atLeastFive;
    }
}
