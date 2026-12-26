/*
 * Hotspot compile command annotations - http://compile-command-annotations.nicoulaj.net
 * Copyright © 2014-2019 Hotspot compile command annotations contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package net.nicoulaj.compilecommand;

import net.nicoulaj.compilecommand.JavaCompilationTester.Report;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static net.nicoulaj.compilecommand.CompileCommandProcessor.COMPILE_COMMAND_FILE_PATH_DEFAULT;
import static net.nicoulaj.compilecommand.CompileCommandProcessor.COMPILE_COMMAND_INCREMENTAL_OUTPUT_OPTION;
import static net.nicoulaj.compilecommand.IncrementalCompilationHelper.mergeIncrementalFiles;
import static net.nicoulaj.compilecommand.TestCases.readFile;
import static net.nicoulaj.compilecommand.TestCases.readFiles;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IncrementalCompileTest {

    private static final JavaCompilationTester JAVAC = new JavaCompilationTester();

    private static final Path RESOURCES = Path.of("src/test/resources/net/nicoulaj/compilecommand");

    static Stream<Arguments> testcases() throws IOException {
        return TestCases.find(Path.of("src/test/java/net/nicoulaj/compilecommand/incrementaltests"),
                              RESOURCES.resolve("incrementaltests"),
                              RESOURCES.resolve("incrementaltests-merged"));
    }

    @ParameterizedTest
    @MethodSource("testcases")
    void generatesFragments(Path source, Path expected, Path expectedMerged) throws IOException {
        final Report compilation = JAVAC.compile(source.toFile(), "-A" + COMPILE_COMMAND_INCREMENTAL_OUTPUT_OPTION + "=FRAGMENTS");
        assertTrue(compilation.isSuccessful(), "compilation failed");
        assertFalse(compilation.hasWarnings(), "compilation has warnings");

        final Path classes = compilation.getClassesDirectory().toPath();
        assertFalse(Files.exists(classes.resolve(COMPILE_COMMAND_FILE_PATH_DEFAULT)), "default output file exists");
        assertEquals(readFiles(expected), readFiles(classes.resolve("FRAGMENTS")));

        final Path merged = classes.resolve("hotspot_compiler");
        mergeIncrementalFiles(classes.resolve("FRAGMENTS").toFile(), merged.toFile());
        assertEquals(readFile(expectedMerged), readFile(merged));
    }

    @Test
    void rejectsNullDirectory() {
        assertEquals("Input directory must not be null",
                     assertThrows(NullPointerException.class, () -> mergeIncrementalFiles(null, new File("f"))).getMessage());
    }

    @Test
    void rejectsNullFile() {
        assertEquals("Output file must not be null",
                     assertThrows(NullPointerException.class, () -> mergeIncrementalFiles(new File("."), null)).getMessage());
    }

    @Test
    void rejectsMissingDirectory() {
        assertEquals("Directory for incrementalFiles 'does_not_exist' does not exist",
                     assertThrows(FileNotFoundException.class,
                                  () -> mergeIncrementalFiles(new File("does_not_exist"), new File("f"))).getMessage());
    }
}
