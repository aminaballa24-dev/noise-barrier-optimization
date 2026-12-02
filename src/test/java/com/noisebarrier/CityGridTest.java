
package com.noisebarrier;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CityGridTest {

    @Test
    void storesNoiseLevelsCorrectly() {
        CityGrid grid = new CityGrid(3, 3, 10, 0, 0);

        grid.setNoiseLevel(1, 2, 65.5);

        assertEquals(65.5, grid.getNoiseLevel(1, 2));
    }

    @Test
    void calculatesCellCentersCorrectly() {
        CityGrid grid = new CityGrid(3, 3, 10, 0, 0);

        assertEquals(5.0, grid.getX(0));
        assertEquals(15.0, grid.getY(1));
    }

    @Test
    void rejectsInvalidDimensions() {
        assertThrows(IllegalArgumentException.class, () ->
                new CityGrid(0, 3, 10, 0, 0));
    }

    @Test
    void rejectsOutOfBoundsAccess() {
        CityGrid grid = new CityGrid(3, 3, 10, 0, 0);

        assertThrows(IndexOutOfBoundsException.class, () ->
                grid.getNoiseLevel(5, 0));
    }
}
