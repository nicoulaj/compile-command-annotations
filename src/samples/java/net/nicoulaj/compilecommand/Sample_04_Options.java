/*
 * compile-command-annotations - https://github.com/nicoulaj/compile-command-annotations
 * Copyright © 2014-2026 compile-command-annotations contributors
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

import net.nicoulaj.compilecommand.annotations.Options;

public class Sample_04_Options {

    // This sample demonstrates how to use compiler options.
    //
    // To list available options:
    //   $ java -XX:CompileCommand=help
    //
    // Since Java 22, the JVM does not start if an option is not in this list. Since Java 25, it does not start either if
    // a diagnostic option, like PrintIntrinsics, is used without -XX:+UnlockDiagnosticVMOptions. The annotation processor
    // warns about these.
    //
    // To run:
    //   $ mvn clean test
    //   $ java -cp target/test-classes \
    //          -XX:+UnlockDiagnosticVMOptions \
    //          -XX:+PrintCompilation \
    //          -XX:+LogCompilation \
    //          -XX:+PrintInlining \
    //          -XX:CompileCommandFile=src/samples/resources/net/nicoulaj/compilecommand/Sample_04_Options \
    //          net.nicoulaj.compilecommand.Sample_04_Options

    public static void main(String... args) {
    }

    @SuppressWarnings("compile-command") // -XX:+UnlockDiagnosticVMOptions is used, see above.
    @Options({"Vectorize",
              "PrintIntrinsics",
              "BlockLayoutByFrequency"})
    private static void method01() {
    }
}
