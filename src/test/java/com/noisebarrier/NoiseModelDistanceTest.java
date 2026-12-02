package com.noisebarrier;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;

class NoiseModelDistanceTest {

    @Test
    void finiteRoadSegmentLosesAboutSixDbWhenDistanceDoubles() {
        Road road = new Road("R1", 0, 0, 10, 0, 60, 10);
        TrafficScenario traffic = new TrafficScenario("S1", "Normal", 1.0);
        NoiseModel model = new NoiseModel();

        double near = model.estimateCombinedNoiseAtPointDb(
                List.of(road), 5, 10, traffic, List.of(), 5.0);
        double far = model.estimateCombinedNoiseAtPointDb(
                List.of(road), 5, 20, traffic, List.of(), 5.0);

        assertEquals(20.0 * Math.log10(2.0), near - far, 0.000001);
    }

    @Test
    void blockedSingleSegmentIsReducedByAssumedFiveDb() {
        Road road = new Road("R1", 0, 0, 10, 0, 60, 10);
        BarrierSegment barrier = new BarrierSegment("B1", 0, 3, 10, 3, 10);
        TrafficScenario traffic = new TrafficScenario("S1", "Normal", 1.0);
        NoiseModel model = new NoiseModel();

        double before = model.estimateCombinedNoiseAtPointDb(
                List.of(road), 5, 15, traffic, List.of(), 5.0);
        double after = model.estimateCombinedNoiseAtPointDb(
                List.of(road), 5, 15, traffic, List.of(barrier), 5.0);

        assertEquals(5.0, before - after, 0.000001);
    }
}
