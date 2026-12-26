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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.stream.Stream;

import static net.nicoulaj.compilecommand.CompileCommandProcessor.COMPILE_COMMAND_FILE_PATH_DEFAULT;
import static net.nicoulaj.compilecommand.TestCases.readFile;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link CompileCommandProcessor}.
 *
 * @author <a href="http://github.com/nicoulaj">Julien Nicoulaud</a>
 */
class CompileCommandProcessorTest {

    private static final JavaCompilationTester JAVAC = new JavaCompilationTester();

    static Stream<Arguments> testcases() throws IOException {
        return Stream.concat(TestCases.find(Path.of("src/test/java/net/nicoulaj/compilecommand/testcases"),
                                            Path.of("src/test/resources/net/nicoulaj/compilecommand/testcases")),
                             TestCases.find(Path.of("src/samples/java/net/nicoulaj/compilecommand"),
                                            Path.of("src/samples/resources/net/nicoulaj/compilecommand")));
    }

    @ParameterizedTest
    @MethodSource("testcases")
    void generatesFile(Path source, Path expected) throws IOException {
        final Report compilation = JAVAC.compile(source.toFile());
        assertTrue(compilation.isSuccessful(), "compilation failed");
        assertFalse(compilation.hasWarnings(), "compilation has warnings");
        assertEquals(readFile(expected),
                     readFile(compilation.getClassesDirectory().toPath().resolve(COMPILE_COMMAND_FILE_PATH_DEFAULT)));
    }
}
