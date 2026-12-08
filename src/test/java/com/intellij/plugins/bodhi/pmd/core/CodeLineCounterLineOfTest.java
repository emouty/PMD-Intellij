package com.intellij.plugins.bodhi.pmd.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CodeLineCounterLineOfTest {

    @Test
    void lineStartsHandleLfCrLfAndLoneCr() {
        assertArrayEquals(new int[]{0, 2, 5, 7}, CodeLineCounter.lineStarts("a\nb\r\nc\rd"));
    }

    @Test
    void lineOfFindsLineOfEachOffset() {
        int[] starts = CodeLineCounter.lineStarts("ab\ncd\n\nef");
        assertEquals(0, CodeLineCounter.lineOf(starts, 0));
        assertEquals(0, CodeLineCounter.lineOf(starts, 1));
        assertEquals(1, CodeLineCounter.lineOf(starts, 3));
        assertEquals(2, CodeLineCounter.lineOf(starts, 6));
        assertEquals(3, CodeLineCounter.lineOf(starts, 8));
    }
}
