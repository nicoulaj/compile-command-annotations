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

import org.junit.jupiter.params.provider.Arguments;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import static java.util.stream.Collectors.toList;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * Finds the source files to compile and the files expected to be generated.
 */
final class TestCases {

    private TestCases() {
    }

    /** One set of arguments per source file: the file, then the file of the same name in each of the given directories. */
    static Stream<Arguments> find(Path sources, Path... expected) throws IOException {
        try (Stream<Path> files = Files.list(sources)) {
            return files.filter(file -> file.toString().endsWith(".java") && !file.endsWith("package-info.java"))
                        .sorted()
                        .map(file -> {
                            final String name = file.getFileName().toString().replace(".java", "");
                            return arguments(Stream.concat(Stream.of(named(name, file)),
                                                           Stream.of(expected).map(dir -> dir.resolve(name))).toArray());
                        })
                        .collect(toList())
                        .stream();
        }
    }

    /** The lines of each file of a directory, by file name. */
    static Map<String, String> readFiles(Path directory) throws IOException {
        final Map<String, String> contents = new TreeMap<>();
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.collect(toList()))
                contents.put(file.getFileName().toString(), readFile(file));
        }
        return contents;
    }

    /** The content of a file, whatever its line separator. */
    static String readFile(Path file) throws IOException {
        return String.join("\n", Files.readAllLines(file));
    }
}
