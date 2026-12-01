
package com.noisebarrier;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CityTest {

    @Test
    void cityStoresCorrectData() {
        City city = new City();

        Road road = new Road("R1", 0, 0, 10, 0, 60, 10);
        ResidentialArea area = new ResidentialArea("A1", 5, 8, 2.0);
        CandidateLocation location = new CandidateLocation("C1", 5, 3);

        city.addRoad(road);
        city.addResidentialArea(area);
        city.addCandidateLocation(location);

        assertEquals(1, city.getRoads().size());
        assertEquals(1, city.getResidentialAreas().size());
        assertEquals(1, city.getCandidateLocations().size());

        assertSame(road, city.getRoads().get(0));
        assertSame(area, city.getResidentialAreas().get(0));
        assertSame(location, city.getCandidateLocations().get(0));
    }
}
