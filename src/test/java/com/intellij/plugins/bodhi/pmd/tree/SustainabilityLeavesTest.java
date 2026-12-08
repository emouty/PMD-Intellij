package com.intellij.plugins.bodhi.pmd.tree;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SustainabilityLeavesTest {

    @Test
    void leafCountPerLevel() {
        int[] expected = {3, 2, 1, 1, 2, 3};
        for (int level = 0; level < 6; level++) {
            assertEquals(expected[level], SustainabilityLeaves.count(level), "level " + level);
        }
    }

    @Test
    void freshForBestThreeLevels() {
        for (int level = 0; level < 6; level++) {
            assertEquals(level <= 2, SustainabilityLeaves.isFresh(level), "level " + level);
        }
    }

    @Test
    void svgResourcePerLevelAndTheme() {
        assertEquals("/icons/leafWithered_dark.svg", SustainabilityLeaves.svgResource(4, true));
        assertEquals("/icons/leafFresh.svg", SustainabilityLeaves.svgResource(0, false));
        for (int level : new int[]{0, 5}) {
            for (boolean dark : new boolean[]{false, true}) {
                assertNotNull(SustainabilityLeaves.class.getResource(SustainabilityLeaves.svgResource(level, dark)), SustainabilityLeaves.svgResource(level, dark));
            }
        }
    }
}
