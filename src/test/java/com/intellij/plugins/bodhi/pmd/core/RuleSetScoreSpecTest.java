package com.intellij.plugins.bodhi.pmd.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RuleSetScoreSpecTest {

    private static final double[] DEFAULT_THRESHOLDS = {0, 5, 10, 15, 25};

    private static RuleSetScoreSpec parse(String description) {
        return RuleSetScoreSpec.parse(description).orElseThrow();
    }

    @Test
    void parsesFullMarker() {
        RuleSetScoreSpec spec = parse("""
                jPinpoint rules
                pmd-score: name=jPinpoint-score; weights=27,9,3,1,0; thresholds=0,5,10,15,25""");
        assertEquals("jPinpoint-score", spec.name());
        assertArrayEquals(new int[]{27, 9, 3, 1, 0}, spec.weights());
        assertArrayEquals(DEFAULT_THRESHOLDS, spec.thresholds(), 0.0);
    }

    @Test
    void appliesDefaults() {
        RuleSetScoreSpec spec = parse("pmd-score: weights=27,9");
        assertEquals("score", spec.name());
        assertArrayEquals(new int[]{27, 9, 0, 0, 0}, spec.weights());
        assertArrayEquals(DEFAULT_THRESHOLDS, spec.thresholds(), 0.0);
    }

    @Test
    void toleratesSpacesAndCase() {
        RuleSetScoreSpec spec = parse("pmd-score:  Name = x ;  Weights = 27, 9, 3");
        assertEquals("x", spec.name());
        assertArrayEquals(new int[]{27, 9, 3, 0, 0}, spec.weights());
    }

    @Test
    void noMarkerGivesEmpty() {
        assertTrue(RuleSetScoreSpec.parse("just rules").isEmpty());
        assertTrue(RuleSetScoreSpec.parse(null).isEmpty());
    }

    @Test
    void malformedGivesEmpty() {
        assertTrue(RuleSetScoreSpec.parse("pmd-score: weights=a,b").isEmpty());
        assertTrue(RuleSetScoreSpec.parse("pmd-score: name=x").isEmpty());
        assertTrue(RuleSetScoreSpec.parse("pmd-score: weights=1,2,3,4,5,6").isEmpty());
        assertTrue(RuleSetScoreSpec.parse("pmd-score: weights=1; thresholds=10,5").isEmpty());
    }

    @Test
    void grades() {
        RuleSetScoreSpec spec = parse("pmd-score: weights=1");
        assertEquals("A", spec.grade(0.0));
        assertEquals("B", spec.grade(0.1));
        assertEquals("B", spec.grade(4.99));
        assertEquals("C", spec.grade(5.0));
        assertEquals("D", spec.grade(14.1));
        assertEquals("E", spec.grade(24.9));
        assertEquals("F", spec.grade(25.0));
        assertEquals("F", spec.grade(1000));
    }

    @Test
    void stripsMarker() {
        assertEquals("""
                line1
                line3""",
                RuleSetScoreSpec.stripMarker("""
                        line1
                        pmd-score: weights=1
                        line3"""));
        assertEquals("", RuleSetScoreSpec.stripMarker("pmd-score: weights=1"));
        assertNull(RuleSetScoreSpec.stripMarker(null));
    }

    @Test
    void parsesSustainabilityMarkerWithDefaults() {
        RuleSetScoreSpec spec = RuleSetScoreSpec.parseSustainability("""
                rules
                pmd-sustainability: weights=9,3,1""").orElseThrow();
        assertEquals("Sustainability-score", spec.name());
        assertArrayEquals(new int[]{9, 3, 1}, spec.weights());
        assertArrayEquals(DEFAULT_THRESHOLDS, spec.thresholds(), 0.0);
    }

    @Test
    void sustainabilityMalformedGivesEmpty() {
        assertTrue(RuleSetScoreSpec.parseSustainability("pmd-sustainability: weights=1,2,3,4").isEmpty());
        assertTrue(RuleSetScoreSpec.parseSustainability("pmd-sustainability: weights=1; thresholds=0,5,10,15").isEmpty());
        assertTrue(RuleSetScoreSpec.parseSustainability("pmd-sustainability: weights=1; thresholds=0,5,10,15,25,30").isEmpty());
    }

    @Test
    void markersDoNotMix() {
        assertTrue(RuleSetScoreSpec.parse("pmd-sustainability: weights=9").isEmpty());
        assertTrue(RuleSetScoreSpec.parseSustainability("pmd-score: weights=9").isEmpty());
    }

    @Test
    void stripsBothMarkers() {
        assertEquals("""
                a
                b""",
                RuleSetScoreSpec.stripMarker("""
                        a
                        pmd-score: weights=1
                        pmd-sustainability: weights=1
                        b"""));
    }

    @Test
    void stripsUpgradeHintAtEndOfLine() {
        assertEquals("jPinpoint rules for responsible Kotlin coding, sponsored by Rabobank.",
                RuleSetScoreSpec.stripMarker("""
                        jPinpoint rules for responsible Kotlin coding, sponsored by Rabobank. Upgrade your plugin to see scores.
                        pmd-score: weights=27,9,3,1,0
                        pmd-sustainability: weights=9,3,1
                        """));
    }

    @Test
    void stripsUpgradeHintOnOwnLine() {
        assertEquals("""
                Some rules.
                More text.""",
                RuleSetScoreSpec.stripMarker("""
                        Some rules.
                          upgrade your plugin to see scores \s
                        More text."""));
    }

    @Test
    void specsWithSameContentAreEqual() {
        String marker = "pmd-score: name=x; weights=27,9,3,1,0; thresholds=0,5,10,15,25";
        assertEquals(parse(marker), parse(marker));
        assertEquals(parse(marker).hashCode(), parse(marker).hashCode());
        assertNotEquals(parse(marker), parse("pmd-score: name=x; weights=27,9,3,1,1"));
    }

    @Test
    void defaultThresholdsAreNotShared() {
        parse("pmd-score: weights=1").thresholds()[1] = 99;
        assertArrayEquals(DEFAULT_THRESHOLDS, parse("pmd-score: weights=1").thresholds(), 0.0);
    }

    @Test
    void specIsSerializable() {
        assertTrue(java.io.Serializable.class.isInstance(parse("pmd-score: weights=1")));
    }
}
