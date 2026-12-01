
package com.noisebarrier;

import java.util.List;

public abstract class BarrierOptimizer {

    protected final BarrierEvaluator evaluator =
            new BarrierEvaluator();

    public abstract List<BarrierSegment> findBest(
            List<Road> roads,
            List<ResidentialArea> areas,
            TrafficScenario scenario,
            List<BarrierSegment> candidates,
            double maxLength,
            double barrierReductionDb
    );
}
