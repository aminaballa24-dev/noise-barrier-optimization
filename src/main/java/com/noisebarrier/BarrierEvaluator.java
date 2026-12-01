
package com.noisebarrier;

import java.util.List;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.IdentityHashMap;

public class BarrierEvaluator {

    private final NoiseModel noiseModel = new NoiseModel();

    public double calculateBenefit(
            List<Road> roads,
            List<ResidentialArea> areas,
            TrafficScenario scenario,
            List<BarrierSegment> barriers,
            double barrierReductionDb) {

        if (roads == null || roads.isEmpty()
                || areas == null || areas.isEmpty()
                || scenario == null || barriers == null) {
            throw new IllegalArgumentException("Invalid evaluation inputs.");
        }

        double totalBenefit = 0.0;

        for (ResidentialArea area : areas) {

            double before = noiseModel.estimateCombinedNoiseDb(
                    roads, area, scenario, List.of(), barrierReductionDb);

            double after = noiseModel.estimateCombinedNoiseDb(
                    roads, area, scenario, barriers, barrierReductionDb);

            double reduction = before - after;

            totalBenefit += area.getWeight() * reduction;
        }

        return totalBenefit;
    }

    // Precalculate the noise contributions and barrier intersections for one search.
    // This leaves calculateBenefit() unchanged for other algorithms and existing tests.
    public PreparedEvaluation prepare(
            List<Road> roads,
            List<ResidentialArea> areas,
            TrafficScenario scenario,
            List<BarrierSegment> candidates,
            double barrierReductionDb) {

        if (roads == null || roads.isEmpty()
                || areas == null || areas.isEmpty()
                || scenario == null || candidates == null
                || !Double.isFinite(barrierReductionDb) || barrierReductionDb < 0
                || candidates.stream().anyMatch(b -> b == null)) {
            throw new IllegalArgumentException("Invalid evaluation inputs.");
        }
        return new PreparedEvaluation(roads, areas, scenario,
                candidates, barrierReductionDb);
    }

    public static final class PreparedEvaluation {
        private final double[] baselineDb;
        private final double[] residentialWeight;
        private final double[] originalEnergy;
        private final double[] blockedEnergy;
        private final BitSet[] candidateCoverage;
        private final IdentityHashMap<BarrierSegment, Integer> candidateIndex;
        private final int roadCount;

        private PreparedEvaluation(
                List<Road> roads,
                List<ResidentialArea> areas,
                TrafficScenario scenario,
                List<BarrierSegment> candidates,
                double barrierReductionDb) {

            NoiseModel model = new NoiseModel();
            roadCount = roads.size();
            int areaCount = areas.size();
            int pathCount = areaCount * roadCount;

            baselineDb = new double[areaCount];
            residentialWeight = new double[areaCount];
            originalEnergy = new double[pathCount];
            blockedEnergy = new double[pathCount];
            candidateCoverage = new BitSet[candidates.size()];
            candidateIndex = new IdentityHashMap<>();

            // These arrays describe the same road-to-residence paths used by NoiseModel.
            double[] fromX = new double[pathCount];
            double[] fromY = new double[pathCount];
            double[] toX = new double[pathCount];
            double[] toY = new double[pathCount];

            for (int a = 0; a < areaCount; a++) {
                ResidentialArea area = areas.get(a);
                residentialWeight[a] = area.getWeight();
                List<Double> levels = new ArrayList<>(roadCount);

                for (int r = 0; r < roadCount; r++) {
                    Road road = roads.get(r);
                    int path = a * roadCount + r;
                    double level = model.estimateRoadContributionDb(
                            road, area, scenario, List.of(), barrierReductionDb);
                    levels.add(level);
                    originalEnergy[path] = Math.pow(10.0, level / 10.0);
                    blockedEnergy[path] = Math.pow(
                            10.0, (level - barrierReductionDb) / 10.0);

                    double[] closest = model.closestPointOnRoad(
                            road, area.getX(), area.getY());
                    fromX[path] = closest[0];
                    fromY[path] = closest[1];
                    toX[path] = area.getX();
                    toY[path] = area.getY();
                }
                baselineDb[a] = NoiseModel.combineNoiseLevels(levels);
            }

            // Each candidate always intersects the same paths during this search.
            for (int c = 0; c < candidates.size(); c++) {
                BarrierSegment barrier = candidates.get(c);
                candidateIndex.put(barrier, c);
                BitSet coveredPaths = new BitSet(pathCount);
                for (int path = 0; path < pathCount; path++) {
                    if (Geometry.segmentIntersect(
                            fromX[path], fromY[path],
                            toX[path], toY[path],
                            barrier.getStartX(), barrier.getStartY(),
                            barrier.getEndX(), barrier.getEndY())) {
                        coveredPaths.set(path);
                    }
                }
                candidateCoverage[c] = coveredPaths;
            }
        }

        public double calculateBenefit(List<BarrierSegment> selectedBarriers) {
            if (selectedBarriers == null) {
                throw new IllegalArgumentException("Selected barriers cannot be null.");
            }

            BitSet blockedPaths = new BitSet(originalEnergy.length);
            for (BarrierSegment barrier : selectedBarriers) {
                Integer index = candidateIndex.get(barrier);
                if (index == null) {
                    throw new IllegalArgumentException(
                            "Selected barrier is not in the candidate set.");
                }
                blockedPaths.or(candidateCoverage[index]);
            }

            double benefit = 0.0;
            for (int a = 0; a < baselineDb.length; a++) {
                double totalEnergy = 0.0;
                for (int r = 0; r < roadCount; r++) {
                    int path = a * roadCount + r;
                    totalEnergy += blockedPaths.get(path)
                            ? blockedEnergy[path] : originalEnergy[path];
                }
                double afterDb = 10.0 * Math.log10(totalEnergy);
                benefit += residentialWeight[a] * (baselineDb[a] - afterDb);
            }
            return benefit;
        }
    }
}
