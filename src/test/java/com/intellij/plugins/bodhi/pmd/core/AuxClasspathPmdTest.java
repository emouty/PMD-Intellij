package com.intellij.plugins.bodhi.pmd.core;

import net.sourceforge.pmd.PMDConfiguration;
import net.sourceforge.pmd.PmdAnalysis;
import net.sourceforge.pmd.reporting.Report;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the behaviour of PMD (7.27+) that {@link AuxClasspath} works around.
 */
class AuxClasspathPmdTest {

    @TempDir
    Path tmp;

    @Test
    void pmdRejectsMissingJarOnAuxClasspath() {
        String missingJar = tmp.resolve("missing.jar").toString();

        assertThrows(IllegalArgumentException.class, () -> new PMDConfiguration().prependAuxClasspath(missingJar));
    }

    @Test
    void pmdAcceptsBuiltClasspathWithCurrentJdk() {
        String missingJar = tmp.resolve("missing.jar").toString();
        String javaHome = System.getProperty("java.home");

        AuxClasspath cp = AuxClasspath.build(List.of(missingJar), javaHome);
        PMDConfiguration config = new PMDConfiguration();
        config.prependAuxClasspath(cp.getClasspath());

        assertEquals(List.of(Path.of(javaHome, "lib", "jrt-fs.jar").toString()), cp.getEntries());
        assertTrue(config.getAuxClasspath().endsWith("jrt-fs.jar"));
        assertTrue(!config.getAuxClasspath().contains(File.pathSeparator));
    }

    @Test
    void pmdAnalysisCacheIgnoresInvalidJar() throws IOException {
        // issue #322: ZipFileFingerprinter failed on invalid archives before PMD 7.29.0 (pmd/pmd#7156)
        Path invalidJar = Files.writeString(Files.createFile(tmp.resolve("invalid.jar")), "not a zip");

        PMDConfiguration config = createConfigWithAnalysisCache();
        config.prependAuxClasspath(invalidJar.toString());

        assertEquals(1, runAnalysis(config).getViolations().size());
    }

    @Test
    void pmdAnalysisSucceedsWithBuiltClasspathAndInvalidJar() throws IOException {
        Path invalidJar = Files.writeString(Files.createFile(tmp.resolve("invalid.jar")), "not a zip");

        PMDConfiguration config = createConfigWithAnalysisCache();
        AuxClasspath cp = AuxClasspath.build(List.of(invalidJar.toString()), System.getProperty("java.home"));
        config.prependAuxClasspath(cp.getClasspath());

        assertEquals(1, runAnalysis(config).getViolations().size());
    }

    private PMDConfiguration createConfigWithAnalysisCache() throws IOException {
        Path source = Files.writeString(Files.createFile(tmp.resolve("Foo.java")),
                "public class Foo { private int unused; }");
        PMDConfiguration config = new PMDConfiguration();
        config.setAnalysisCacheLocation(tmp.resolve("pmd.cache").toString());
        config.addRuleSet("category/java/bestpractices.xml/UnusedPrivateField");
        config.addInputPath(source);
        return config;
    }

    private static Report runAnalysis(PMDConfiguration config) {
        try (PmdAnalysis pmd = PmdAnalysis.create(config)) {
            return pmd.performAnalysisAndCollectReport();
        }
    }
}
