package com.intellij.plugins.bodhi.pmd.core;

import com.intellij.ide.impl.OpenProjectTask;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.progress.EmptyProgressIndicator;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiDirectory;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.PsiRecursiveElementWalkingVisitor;
import com.intellij.testFramework.VfsTestUtil;
import com.intellij.testFramework.junit5.RunInEdt;
import com.intellij.testFramework.junit5.TestApplication;
import com.intellij.testFramework.junit5.fixture.FixturesKt;
import com.intellij.testFramework.junit5.fixture.TestFixture;
import net.sourceforge.pmd.lang.Language;
import net.sourceforge.pmd.lang.LanguageRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@TestApplication
@RunInEdt(writeIntent = true)
class CodeLineCounterTest {

    private static final TestFixture<Project> PROJECT =
            FixturesKt.projectFixture(FixturesKt.tempPathFixture(null, "IJ"), OpenProjectTask.build(), false);
    private static final TestFixture<PsiDirectory> SOURCE_ROOT = FixturesKt.sourceRootFixture(
            FixturesKt.moduleFixture(PROJECT, "main"), false, FixturesKt.tempPathFixture(null, "IJ"));

    private static PsiFile addFile(String name, String text) {
        VirtualFile file = VfsTestUtil.createFile(SOURCE_ROOT.get().getVirtualFile(), name, text);
        return PsiManager.getInstance(PROJECT.get()).findFile(file);
    }

    @Test
    void countsJavaCodeLines() {
        PsiFile file = addFile("A.java", """
                // header comment
                package p;

                /**
                 * Javadoc
                 */
                public class A { // trailing comment
                    /* block */ int x = 1;
                    String s = \"""
                        text
                        \""";
                }
                """);
        // code lines: the package line, the class line, the field x, the 3 lines of the text block and the closing brace
        assertEquals(7, CodeLineCounter.countCodeLines(file));
    }

    @Test
    void countsKotlinCodeLines() {
        PsiFile file = addFile("B.kt", """
                /** KDoc */
                fun f() {
                    // c
                    val x = 1
                }
                """);
        assertEquals(3, CodeLineCounter.countCodeLines(file));
    }

    @Test
    void emptyFileIsZero() {
        PsiFile file = addFile("C.java", "// only comment\n\n");
        assertEquals(0, CodeLineCounter.countCodeLines(file));
    }

    @Test
    void largeFileIsCountedInLinearTime() {
        int methods = 2_500;
        StringBuilder text = new StringBuilder("class Large {\n");
        for (int i = 0; i < methods; i++) {
            text.append("    // method ").append(i).append('\n')
                .append("    int m").append(i).append("() {\n")
                .append("        return ").append(i).append(";\n")
                .append("    }\n");
        }
        text.append("}\n");
        PsiFile file = addFile("Large.java", text.toString());
        // walk the whole tree first: method bodies parse lazily, and only the count should be timed
        file.accept(new PsiRecursiveElementWalkingVisitor() {});

        long start = System.nanoTime();
        int count = CodeLineCounter.countCodeLines(file);
        long millis = (System.nanoTime() - start) / 1_000_000;

        // per method 3 code lines (the comment line does not count), plus the class line and the closing brace
        assertEquals(3 * methods + 2, count);
        // about 10,000 lines: linear takes milliseconds, quadratic took seconds; the limit is generous so CI stays stable
        assertTrue(millis < 2_000, "counting " + count + " code lines took " + millis + " ms");
    }

    private static final Set<Language> JAVA = Set.of(LanguageRegistry.PMD.getLanguageById("java"));

    @Test
    void countsOnlyFilesOfGivenLanguages() {
        PsiFile javaFile = addFile("D.java", "class D {\n  int x;\n}\n");
        PsiFile kotlinFile = addFile("E.kt", "fun f() {\n}\n");
        assertEquals(3, CodeLineCounter.countCodeLines(List.of(javaFile, kotlinFile), JAVA, new EmptyProgressIndicator()));
    }

    @Test
    void skipsInvalidFiles() {
        PsiFile javaFile = addFile("F.java", "class F {\n}\n");
        PsiFile deleted = addFile("G.java", "class G {\n}\n");
        WriteCommandAction.runWriteCommandAction(PROJECT.get(), deleted::delete);
        assertEquals(2, CodeLineCounter.countCodeLines(List.of(javaFile, deleted), JAVA, new EmptyProgressIndicator()));
    }

    @Test
    void stopsWhenCancelled() {
        PsiFile javaFile = addFile("H.java", "class H {\n}\n");
        EmptyProgressIndicator indicator = new EmptyProgressIndicator();
        indicator.cancel();
        assertThrows(ProcessCanceledException.class,
                () -> CodeLineCounter.countCodeLines(List.of(javaFile), JAVA, indicator));
    }
}
