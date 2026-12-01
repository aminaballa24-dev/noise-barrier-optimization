
package com.noisebarrier;

import java.util.ArrayList;
import java.util.List;

public class GreedySearch extends BarrierOptimizer {

    @Override
    public List<BarrierSegment> findBest(
            List<Road> roads,
            List<ResidentialArea> areas,
            TrafficScenario scenario,
            List<BarrierSegment> candidates,
            double maxLength,
            double barrierReductionDb) {

        if (roads == null || roads.isEmpty()
                || areas == null || areas.isEmpty()
                || scenario == null || candidates == null
                || !Double.isFinite(maxLength) || maxLength < 0
                || !Double.isFinite(barrierReductionDb) || barrierReductionDb < 0) {
            throw new IllegalArgumentException("Invalid search inputs.");
        }

        if (candidates.stream().anyMatch(b -> b == null)) {
            throw new IllegalArgumentException("Invalid candidate.");
        }

        // Precompute fixed road contributions and which paths each candidate blocks.
        BarrierEvaluator.PreparedEvaluation fastEvaluator = evaluator.prepare(
                roads, areas, scenario, candidates, barrierReductionDb);

        List<BarrierSegment> selected = new ArrayList<>();
        double usedLength = 0;
        double currentBenefit = 0;

        while (true) {
            BarrierSegment bestBarrier = null;
            double bestRatio = 0;
            double bestBenefit = currentBenefit;

            for (BarrierSegment barrier : candidates) {
                if (selected.contains(barrier)
                        || usedLength + barrier.getLength() > maxLength + 1e-9) {
                    continue;
                }

                List<BarrierSegment> trial = new ArrayList<>(selected);
                trial.add(barrier);

                double benefit = fastEvaluator.calculateBenefit(trial);

                double ratio = (benefit - currentBenefit)
                        / barrier.getLength();

                if (ratio > bestRatio + 1e-9) {
                    bestRatio = ratio;
                    bestBarrier = barrier;
                    bestBenefit = benefit;
                }
            }

            if (bestBarrier == null) {
                break;
            }

            selected.add(bestBarrier);
            usedLength += bestBarrier.getLength();
            currentBenefit = bestBenefit;
        }

        return selected;
    }
}
