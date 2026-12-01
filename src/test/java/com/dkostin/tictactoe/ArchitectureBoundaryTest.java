package com.dkostin.tictactoe;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Architectural guardrail ensuring pure-Java core packages (model, engine, ai, config)
 * remain 100% free of JavaFX and wall-clock coupling, and all project files stay 100% English.
 */
class ArchitectureBoundaryTest {

    private static final List<String> PURE_PACKAGES = List.of("model", "engine", "ai", "config");
    private static final Pattern CYRILLIC_PATTERN = Pattern.compile("[\\u0400-\\u04FF]");

    @Test
    void corePackagesDoNotDependOnJavaFx() throws IOException {
        Path base = Paths.get("src/main/java/com/dkostin/tictactoe");
        List<String> violations = new ArrayList<>();

        for (String pkg : PURE_PACKAGES) {
            Path pkgDir = base.resolve(pkg);
            try (Stream<Path> files = Files.walk(pkgDir)) {
                files.filter(p -> p.toString().endsWith(".java")).forEach(file -> {
                    try {
                        String source = Files.readString(file, StandardCharsets.UTF_8);
                        if (source.contains("javafx.")) {
                            violations.add(file + " references javafx.*");
                        }
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                });
            }
        }

        assertTrue(
            violations.isEmpty(),
            "Core packages must remain JavaFX-free, but found: " + violations
        );
    }

    @Test
    void modelEngineAndAiDoNotCallSystemCurrentTimeMillis() throws IOException {
        Path base = Paths.get("src/main/java/com/dkostin/tictactoe");
        List<String> violations = new ArrayList<>();

        for (String pkg : List.of("model", "engine", "ai")) {
            Path pkgDir = base.resolve(pkg);
            try (Stream<Path> files = Files.walk(pkgDir)) {
                files.filter(p -> p.toString().endsWith(".java")).forEach(file -> {
                    try {
                        String source = Files.readString(file, StandardCharsets.UTF_8);
                        if (source.contains("System.currentTimeMillis")) {
                            violations.add(file + " calls System.currentTimeMillis()");
                        }
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                });
            }
        }

        assertTrue(
            violations.isEmpty(),
            "Model/engine/AI must not depend on wall-clock millis, but found: " + violations
        );
    }

    @Test
    void projectSourcesAndDocsContainNoCyrillicCharacters() throws IOException {
        List<String> violations = new ArrayList<>();
        List<Path> roots = List.of(Paths.get("src"), Paths.get("README.md"));

        for (Path root : roots) {
            if (!Files.exists(root)) {
                continue;
            }
            try (Stream<Path> walk = Files.walk(root)) {
                walk.filter(Files::isRegularFile).forEach(file -> {
                    try {
                        String content = Files.readString(file, StandardCharsets.UTF_8);
                        if (CYRILLIC_PATTERN.matcher(content).find()) {
                            violations.add(file.toString());
                        }
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                });
            }
        }

        assertTrue(
            violations.isEmpty(),
            "Expected 100% English sources and README, found Cyrillic characters in: " + violations
        );
    }
}
