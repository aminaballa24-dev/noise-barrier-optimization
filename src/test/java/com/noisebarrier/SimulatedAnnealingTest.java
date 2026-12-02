
package com.noisebarrier;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SimulatedAnnealingTest {

    @Test
    void findsUsefulBarrierWithinBudget() {
        Road road = new Road("R1", 0, 0, 10, 0, 60, 10);
        ResidentialArea house =
                new ResidentialArea("H1", 5, 15, 2);

        TrafficScenario scenario =
                new TrafficScenario("S1", "Normal", 1);

        BarrierSegment useful =
                new BarrierSegment("B1", 0, 3, 10, 3, 10);

        BarrierSegment ineffective =
                new BarrierSegment("B2", 0, -3, 10, -3, 10);

        SimulatedAnnealing search = new SimulatedAnnealing();

        List<BarrierSegment> result = search.findBest(
                List.of(road),
                List.of(house),
                scenario,
                List.of(useful, ineffective),
                10,
                5
        );

        assertEquals(1, result.size());
        assertSame(useful, result.get(0));
        assertTrue(BarrierBudget.isWithinBudget(result, 10));
    }

    @Test
    void zeroBudgetReturnsEmptySolution() {
        Road road = new Road("R1", 0, 0, 10, 0, 60, 10);
        ResidentialArea house =
                new ResidentialArea("H1", 5, 15, 2);

        TrafficScenario scenario =
                new TrafficScenario("S1", "Normal", 1);

        BarrierSegment barrier =
                new BarrierSegment("B1", 0, 3, 10, 3, 10);

        SimulatedAnnealing search = new SimulatedAnnealing();

        List<BarrierSegment> result = search.findBest(
                List.of(road),
                List.of(house),
                scenario,
                List.of(barrier),
                0,
                5
        );

        assertTrue(result.isEmpty());
    }
}
