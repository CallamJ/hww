package dev.cjomaa.hww.checks;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Compiles the wrong-on-purpose code in the two Cases files with HWW's build checks on. The compiler must report one
 * error on every line marked EXPECT, and none on any other line.
 */
class HwwChecksTest {
    private static final Pattern ERROR = Pattern.compile("Cases\\.java:(\\d+): error: ");

    @TempDir
    Path output;

    @Test
    void usedBeforeInitCheckReportsTheMarkedLines() throws Exception {
        assertReportsMarkedLines("hww.checks.UsedBeforeInitCheck", "UsedBeforeInitCases.java");
    }

    @Test
    void droppedCommandCheckReportsTheMarkedLines() throws Exception {
        assertReportsMarkedLines("hww.checks.DroppedCommandCheck", "DroppedCommandCases.java");
    }

    private void assertReportsMarkedLines(String check, String fileName) throws Exception {
        Path cases = Paths.get("src/test/java/dev/cjomaa/hww/checks", fileName);
        List<String> source = Files.readAllLines(cases);
        List<Integer> expected = new ArrayList<>();
        for (int i = 0; i < source.size(); i++) {
            if (source.get(i).contains("// EXPECT")) {
                expected.add(i + 1);
            }
        }

        // Run as a program, because Android unit tests can't use the compiler's own API (javax.tools).
        Process javac = new ProcessBuilder(
                Paths.get(System.getProperty("java.home"), "bin", "javac").toString(),
                "-J-Duser.language=en", "-d", output.toString(), "-cp", System.getProperty("java.class.path"),
                "-processor", check, cases.toString())
                .redirectErrorStream(true)
                .start();
        List<Integer> reported = new ArrayList<>();
        StringBuilder log = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(javac.getInputStream()))) {
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                log.append(line).append('\n');
                Matcher error = ERROR.matcher(line);
                if (error.find()) {
                    reported.add(Integer.parseInt(error.group(1)));
                }
            }
        }
        Collections.sort(reported);
        assertEquals(expected, reported, log::toString);
    }
}
