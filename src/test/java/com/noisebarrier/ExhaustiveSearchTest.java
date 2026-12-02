
package com.noisebarrier;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExhaustiveSearchTest {

    @Test
    void findsBestBarrierWithinBudget() {

        Road road = new Road("R1", 0, 0, 10, 0, 60, 10);
        ResidentialArea house =
                new ResidentialArea("H1", 5, 15, 2.0);

        TrafficScenario scenario =
                new TrafficScenario("S1", "Normal", 1.0);

        // This barrier blocks the road-to-house path.
        BarrierSegment useful =
                new BarrierSegment("B1", 0, 3, 10, 3, 10);

        // This barrier is on the opposite side of the road.
        BarrierSegment ineffective =
                new BarrierSegment("B2", 0, -3, 10, -3, 10);

        ExhaustiveSearch search = new ExhaustiveSearch();

        List<BarrierSegment> result = search.findBest(
                List.of(road),
                List.of(house),
                scenario,
                List.of(useful, ineffective),
                10.0,
                5.0
        );

        assertEquals(1, result.size());
        assertSame(useful, result.get(0));
        assertTrue(BarrierBudget.isWithinBudget(result, 10.0));
    }

    @Test
    void zeroBudgetSelectsNoBarriers() {

        Road road = new Road("R1", 0, 0, 10, 0, 60, 10);
        ResidentialArea house =
                new ResidentialArea("H1", 5, 15, 2.0);

        TrafficScenario scenario =
                new TrafficScenario("S1", "Normal", 1.0);

        BarrierSegment barrier =
                new BarrierSegment("B1", 0, 3, 10, 3, 10);

        ExhaustiveSearch search = new ExhaustiveSearch();

        List<BarrierSegment> result = search.findBest(
                List.of(road),
                List.of(house),
                scenario,
                List.of(barrier),
                0.0,
                5.0
        );

        assertTrue(result.isEmpty());
    }
}
