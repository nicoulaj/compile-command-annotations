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

import net.nicoulaj.compilecommand.annotations.*;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.Processor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.NestingKind;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.SimpleElementVisitor6;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;
import javax.tools.FileObject;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.lang.annotation.Annotation;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

import static java.lang.String.format;
import static java.util.Arrays.asList;
import static javax.tools.Diagnostic.Kind.*;
import static javax.tools.StandardLocation.CLASS_OUTPUT;

/**
 * {@link Processor} that generates a <code>hotspot_compiler</code> file for using with <code>-XX:CompileCommandFile</code>.
 *
 * @author <a href="https://github.com/nicoulaj">Julien Nicoulaud</a>
 * @see <a href="https://docs.oracle.com/en/java/javase/25/docs/specs/man/java.html"><code>CompileCommand</code>/<code>CompileCommandFile</code> documentation</a>
 */
@SuppressWarnings("unused")
public final class CompileCommandProcessor extends AbstractProcessor {

    public static final String COMPILE_COMMAND_FILE_CHARSET_OPTION = "compile.command.file.output.charset";
    public static final String COMPILE_COMMAND_FILE_CHARSET_DEFAULT = "UTF-8";

    public static final String COMPILE_COMMAND_FILE_PATH_OPTION = "compile.command.file.output.path";
    public static final String COMPILE_COMMAND_FILE_PATH_DEFAULT = "META-INF/hotspot_compiler";

    public static final String COMPILE_COMMAND_INCREMENTAL_OUTPUT_OPTION = "compile.command.incremental.output";

    /** Value of {@link SuppressWarnings} to disable the warnings of this processor. */
    public static final String SUPPRESS_WARNINGS = "compile-command";

    /** Options which prevent the JVM from starting without -XX:+UnlockDiagnosticVMOptions, since Java 25. */
    private static final Set<String> DIAGNOSTIC_OPTIONS = new HashSet<String>(asList(
            "controlintrinsic",
            "incrementalinlineforcecleanup",
            "printassembly",
            "printcompilation2",
            "printinlining",
            "printintrinsics",
            "printnmethods",
            "printoptoassembly",
            "repeatcompilation",
            "tracespilling"
    ));

    private String compileCommandsDir;
    private String charset;

    private final SortedSet<Line> lines;

    public CompileCommandProcessor() {
        lines = new TreeSet<Line>();
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latest();
    }

    @Override
    public Set<String> getSupportedAnnotationTypes() {
        return new HashSet<String>(asList(
                Break.class.getName(),
                CompileOnly.class.getName(),
                DontInline.class.getName(),
                Exclude.class.getName(),
                Inline.class.getName(),
                Log.class.getName(),
                Option.class.getName(),
                Options.class.getName(),
                Print.class.getName(),
                Quiet.class.getName()
        ));
    }

    @Override
    public Set<String> getSupportedOptions()
    {
        Set<String> supportedOptions = new HashSet<String>();
        supportedOptions.add(COMPILE_COMMAND_FILE_CHARSET_OPTION);
        supportedOptions.add(COMPILE_COMMAND_FILE_PATH_OPTION);
        supportedOptions.add(COMPILE_COMMAND_INCREMENTAL_OUTPUT_OPTION);
        return supportedOptions;
    }

    @Override
    public boolean process(final Set<? extends TypeElement> annotations, final RoundEnvironment roundEnv) {

        message(NOTE, "Processing compiler hints annotations");

        this.compileCommandsDir = processingEnv.getOptions().get(COMPILE_COMMAND_INCREMENTAL_OUTPUT_OPTION);
        this.charset = processingEnv.getOptions().get(COMPILE_COMMAND_FILE_CHARSET_OPTION);
        if (this.charset == null)
            this.charset = COMPILE_COMMAND_FILE_CHARSET_DEFAULT;

        processBreak(roundEnv);
        processCompileOnly(roundEnv);
        processDontInline(roundEnv);
        processExclude(roundEnv);
        processInline(roundEnv);
        processLog(roundEnv);
        processOptions(roundEnv);
        processOption(roundEnv);
        processPrint(roundEnv);
        processQuiet(roundEnv);

        // According to java -XX:CompileCommand=help, the behavior is undefined if they are applied to the same method.
        checkConflict(roundEnv, CompileOnly.class, DontInline.class);
        checkConflict(roundEnv, CompileOnly.class, Exclude.class);
        checkConflict(roundEnv, CompileOnly.class, Inline.class);
        checkConflict(roundEnv, DontInline.class, Exclude.class);
        checkConflict(roundEnv, DontInline.class, Inline.class);
        checkConflict(roundEnv, Exclude.class, Inline.class);

        if (!roundEnv.processingOver())
            return true;

        final String outputPath = processingEnv.getOptions().get(COMPILE_COMMAND_FILE_PATH_OPTION);
        generateCompileCommandFile(
            outputPath != null ? outputPath : COMPILE_COMMAND_FILE_PATH_DEFAULT
        );

        message(NOTE, "Done processing compiler hints annotations");

        return true;
    }

    private void processBreak(RoundEnvironment roundEnv) {
        processSimpleMethodAnnotation(Break.class, roundEnv);
    }

    private void processCompileOnly(RoundEnvironment roundEnv) {
        processSimpleMethodAnnotation(CompileOnly.class, roundEnv);
    }

    private void processDontInline(RoundEnvironment roundEnv) {
        processSimpleMethodAnnotation(DontInline.class, roundEnv);
    }

    private void processExclude(RoundEnvironment roundEnv) {
        processSimpleMethodAnnotation(Exclude.class, roundEnv);
    }

    private void processInline(RoundEnvironment roundEnv) {
        processSimpleMethodAnnotation(Inline.class, roundEnv);
    }

    private void processLog(RoundEnvironment roundEnv) {
        processSimpleMethodAnnotation(Log.class, roundEnv);
    }

    private void processOptions(RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(Options.class))
            for (String option : element.getAnnotation(Options.class).value())
                processOption(element, option, roundEnv);
    }

    private void processOption(RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(Option.class))
            processOption(element, element.getAnnotation(Option.class).value(), roundEnv);
    }

    private void processOption(final Element element, String option, RoundEnvironment roundEnv) {
        // Formats: "Name", "Name=value", "type Name value"
        for (String word : option.split("[\\s,=]+"))
            if (DIAGNOSTIC_OPTIONS.contains(word.toLowerCase(Locale.ROOT)))
                warn(element, "Option %s requires -XX:+UnlockDiagnosticVMOptions, without it Java 25 and later fail to start", word);

        addLine(element.accept(new SimpleElementVisitor6<Line, String>() {

            @Override
            public Line visitExecutable(final ExecutableElement e, final String option) {
                return new Line(getDescriptor(e) + " " + option, Option.class);
            }

        }, option), element);
    }

    private void processPrint(RoundEnvironment roundEnv) {
        processSimpleMethodAnnotation(Print.class, roundEnv);
    }

    private void processQuiet(RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(Quiet.class))
            addLine(element.accept(new SimpleElementVisitor6<Line, RoundEnvironment>() {
                @Override
                public Line visitPackage(PackageElement e, RoundEnvironment roundEnvironment)
                {
                    return new Line("quiet", e.getQualifiedName().toString(), Quiet.class);
                }

                @Override
                public Line visitType(TypeElement e, RoundEnvironment roundEnvironment)
                {
                    return new Line("quiet", getDescriptor(e), Quiet.class);
                }

                @Override
                public Line visitExecutable(final ExecutableElement e, final RoundEnvironment roundEnvironment) {
                    return new Line("quiet", getDescriptor(e), Quiet.class);
                }
            }, roundEnv), element);
    }

    private void checkConflict(RoundEnvironment roundEnv, Class<? extends Annotation> first, Class<? extends Annotation> second) {
        for (Element element : roundEnv.getElementsAnnotatedWith(first))
            if (element.getAnnotation(second) != null)
                warn(element, "@%s and @%s should not be used together, the behavior of the JVM is undefined", first.getSimpleName(), second.getSimpleName());
    }

    private void processSimpleMethodAnnotation(final Class<? extends Annotation> clazz, RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(clazz))
            addLine(element.accept(new SimpleElementVisitor6<Line, RoundEnvironment>() {
                @Override
                public Line visitExecutable(final ExecutableElement e, final RoundEnvironment roundEnvironment) {
                    return new Line(getDescriptor(e), clazz);
                }
            }, roundEnv), element);
    }

    private String getDescriptor(TypeElement element) {
        return processingEnv.getElementUtils().getBinaryName(element).toString();
    }

    private String getDescriptor(ExecutableElement element) {
        return getDescriptor((TypeElement) element.getEnclosingElement())
               + "::" + element.getSimpleName()
               + " " + getSignature(element);
    }

    private String getSignature(ExecutableElement element) {
        final StringBuilder sb = new StringBuilder("(").append(getImplicitParameters(element));
        for (VariableElement p : element.getParameters())
            sb.append(getSignature(p.asType()));
        return sb.append(")")
                 .append(getSignature(element.getReturnType()))
                 .toString();
    }

    /** The parameters javac adds before the declared ones: they are part of the signature seen by the JVM. */
    private String getImplicitParameters(ExecutableElement element) {
        if (element.getKind() != ElementKind.CONSTRUCTOR)
            return "";
        final TypeElement type = (TypeElement) element.getEnclosingElement();
        if (type.getKind() == ElementKind.ENUM)
            return "Ljava.lang.String;I"; // name and ordinal
        if (type.getNestingKind() == NestingKind.MEMBER && !type.getModifiers().contains(Modifier.STATIC))
            return "L" + getDescriptor((TypeElement) type.getEnclosingElement()) + ";"; // enclosing instance
        return "";
    }

    private String getSignature(TypeMirror type) {
        switch (type.getKind()) {
            case BOOLEAN: return "Z";
            case BYTE: return "B";
            case CHAR: return "C";
            case DOUBLE: return "D";
            case FLOAT: return "F";
            case INT: return "I";
            case LONG: return "J";
            case SHORT: return "S";
            case VOID: return "V";
            case ARRAY: return "[" + getSignature(((ArrayType) type).getComponentType());
            default:
                final Types types = processingEnv.getTypeUtils();
                return "L" + getDescriptor((TypeElement) types.asElement(types.erasure(type))) + ";";
        }
    }

    private void addLine(Line line, Element element) {
        lines.add(line);
        if (compileCommandsDir != null) {
            String p = compileCommandsDir + "/" + makeFileName(line);
            PrintWriter pw = null;
            try {
                final FileObject file = processingEnv.getFiler().createResource(CLASS_OUTPUT, "", p, element);
                pw = new PrintWriter(new OutputStreamWriter(file.openOutputStream(), charset));
                pw.println(line.line);
                pw.flush();
            } catch (IOException e) {
                throw new RuntimeException("Failed writing incremental-compile-compatible fragment at " + p, e);
            } finally {
                if (pw != null)
                    pw.close();
            }
        }
    }

    private String makeFileName(Line line) {
        String fn = line.annotation.getSimpleName().toLowerCase() + '-' + line.descriptor;
        int l = fn.length();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l; i++) {
            char c = fn.charAt(i);
            if (Character.isLetterOrDigit(c) || c == '.' || c == '_' || c == '-')
                sb.append(c);
            else
                sb.append(Integer.toHexString(c & 0xffff));
        }
        return sb.toString();
    }

    private void generateCompileCommandFile(String path) {
        if (compileCommandsDir != null) {
            message(NOTE, "Wrote incremental-compile-compatible fragments for the hotspot_compiler file to %s.", compileCommandsDir);
            return;
        }

        message(NOTE, "Writing compiler command file at %s", path);
        PrintWriter pw = null;
        try {
            final FileObject file = processingEnv.getFiler().createResource(CLASS_OUTPUT, "", path);
            pw = new PrintWriter(new OutputStreamWriter(file.openOutputStream(), charset));
            boolean quiet = false;
            for (Line value : lines) {
                if (value.annotation != Quiet.class) {
                    pw.println(value.line);
                    continue;
                }

                if (!quiet)
                    pw.println(value.line);
                quiet = true;
            }
            pw.flush();
        } catch (IOException e) {
            throw new RuntimeException("Failed writing compiler command file at " + path, e);
        } finally {
            if (pw != null)
                pw.close();
        }
    }

    private void warn(Element element, String msg, Object... args) {
        for (Element e = element; e != null; e = e.getEnclosingElement()) {
            final SuppressWarnings suppressed = e.getAnnotation(SuppressWarnings.class);
            if (suppressed != null && asList(suppressed.value()).contains(SUPPRESS_WARNINGS))
                return;
        }
        processingEnv.getMessager().printMessage(WARNING, format(msg, args), element);
    }

    private void message(Diagnostic.Kind level, String msg, Object... args) {
        processingEnv.getMessager().printMessage(level, format(msg, args));
    }

    private static class Line implements Comparable<Line> {
        final String line;
        final String descriptor;
        final Class annotation;

        Line(String descriptor, Class annotation) {
            this(annotation.getSimpleName().toLowerCase() + " " + descriptor, descriptor, annotation);
        }

        Line(String line, String descriptor, Class annotation) {
            this.line = line;
            this.descriptor = descriptor;
            this.annotation = annotation;
        }

        @Override
        public int compareTo(Line o)
        {
            if (this.annotation == Quiet.class && o.annotation != Quiet.class)
                return -1;
            if (this.annotation != Quiet.class && o.annotation == Quiet.class)
                return 1;
            return this.line.compareTo(o.line);
        }
    }
}
