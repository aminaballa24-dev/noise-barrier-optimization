
package com.noisebarrier;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NoiseModelTest {

    @Test
    void combinesTwoEqualNoiseLevelsCorrectly() {
        double result = NoiseModel.combineNoiseLevels(
                List.of(60.0, 60.0)
        );

        assertEquals(63.01, result, 0.02);
    }

    @Test
    void splittingRoadDoesNotChangeNoiseAtTestPoint() {
        NoiseModel model = new NoiseModel();
        TrafficScenario scenario =
                new TrafficScenario("S1", "Normal", 1.0);

        Road wholeRoad = new Road("R1", 0, 0, 10, 0, 60, 10);

        Road firstHalf = new Road("R2", 0, 0, 5, 0, 60, 10);
        Road secondHalf = new Road("R3", 5, 0, 10, 0, 60, 10);

        double wholeNoise = model.estimateCombinedNoiseAtPointDb(
                List.of(wholeRoad), 5, 15, scenario, List.of(), 5);

        double splitNoise = model.estimateCombinedNoiseAtPointDb(
                List.of(firstHalf, secondHalf), 5, 15,
                scenario, List.of(), 5);

        assertEquals(wholeNoise, splitNoise, 0.000001);
    }


    @Test
    void increasedTrafficRaisesNoiseLevel() {
        NoiseModel model = new NoiseModel();

        Road road = new Road("R1", 0, 0, 10, 0, 60, 10);

        TrafficScenario normal =
                new TrafficScenario("S1", "Normal", 1.0);

        TrafficScenario busy =
                new TrafficScenario("S2", "Busy", 2.0);

        double normalNoise = model.estimateCombinedNoiseAtPointDb(
                List.of(road), 5, 15, normal, List.of(), 5.0);

        double busyNoise = model.estimateCombinedNoiseAtPointDb(
                List.of(road), 5, 15, busy, List.of(), 5.0);

        // Doubling the traffic multiplier should add about 3 dB.
        assertEquals(10 * Math.log10(2.0),
                busyNoise - normalNoise, 0.000001);
    }

}
