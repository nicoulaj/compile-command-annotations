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
package net.nicoulaj.compilecommand.testcases;

import net.nicoulaj.compilecommand.annotations.Inline;

/** Constructors with parameters added by the compiler. */
public class Test27 {

    class Inner {

        @Inline
        Inner(int arg1) {
        }

        class Deeper {

            @Inline
            Deeper() {
            }
        }
    }

    static class Nested {

        @Inline
        Nested(int arg1) {
        }
    }

    enum Enum {
        A(1);

        @Inline
        Enum(int arg1) {
        }
    }

    interface Interface {

        class ImplicitlyStatic {

            @Inline
            ImplicitlyStatic(int arg1) {
            }
        }
    }
}
