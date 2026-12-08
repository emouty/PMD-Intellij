package com.intellij.plugins.bodhi.pmd.core;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SustainabilityLevelTest {

    @Test
    void readsLevelFromTags() {
        assertEquals(Optional.of(SustainabilityLevel.MEDIUM), SustainabilityLevel.ofTags("jpinpoint-rule,memory,sustainability-medium"));
    }

    @Test
    void highestLevelWins() {
        assertEquals(Optional.of(SustainabilityLevel.HIGH), SustainabilityLevel.ofTags("sustainability-low, sustainability-high"));
    }

    @Test
    void noSustainabilityTagGivesEmpty() {
        assertEquals(Optional.empty(), SustainabilityLevel.ofTags("memory"));
        assertEquals(Optional.empty(), SustainabilityLevel.ofTags(""));
        assertEquals(Optional.empty(), SustainabilityLevel.ofTags(null));
    }
}
