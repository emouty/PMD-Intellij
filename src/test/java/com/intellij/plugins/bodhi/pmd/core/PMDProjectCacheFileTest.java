package com.intellij.plugins.bodhi.pmd.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PMDProjectCacheFileTest {

    @TempDir
    Path tmp;

    @Test
    void keepsCacheWhenStampUnchanged() throws IOException {
        Path file = Files.createFile(tmp.resolve("pmd.cache"));
        PMDProjectCacheFile cacheFile = new PMDProjectCacheFile(file);

        assertEquals(file.toString(), cacheFile.pathFor(1L));
        assertEquals(file.toString(), cacheFile.pathFor(1L));

        assertTrue(Files.exists(file));
    }

    @Test
    void deletesCacheWhenStampChanges() throws IOException {
        Path file = Files.createFile(tmp.resolve("pmd.cache"));
        PMDProjectCacheFile cacheFile = new PMDProjectCacheFile(file);
        cacheFile.pathFor(1L);

        assertEquals(file.toString(), cacheFile.pathFor(2L));

        assertFalse(Files.exists(file));
    }

    @Test
    void keepsCacheOnFirstUse() throws IOException {
        Path file = Files.createFile(tmp.resolve("pmd.cache"));

        new PMDProjectCacheFile(file).pathFor(1L);

        assertTrue(Files.exists(file));
    }
}
