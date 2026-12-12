package com.emergency.config;

import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.OperationalZone;
import com.emergency.service.intake.EmergencyService.AppRequestCommand;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmbeddedDatabasePersistenceTest {

    @Test
    void sqlScriptRunnerHandlesSemicolonsInsideStringsAndComments() {
        String script = """
                -- Comment with semicolon; should be ignored
                CREATE TABLE demo (id INT, note VARCHAR(200));
                /* Block comment ; ignored */
                INSERT INTO demo VALUES (1, 'First part; second part; third');
                """;
        List<String> statements = SqlScriptRunner.splitStatements(script);
        assertEquals(2, statements.size());
        assertTrue(statements.get(1).contains("'First part; second part; third'"));
    }

    @Test
    void embeddedDatabaseAutoBootstrapsAndPersistsAcrossRestarts() throws IOException {
        Path testRoot = Paths.get("target", "persist-test-" + UUID.randomUUID().toString().substring(0, 8));
        Path dataDir = testRoot.resolve("db-data");
        Path binDir = testRoot.resolve("db-bin");

        try {
            String createdCode;
            try (AppContext firstRun = new AppContext(DatabaseConfig.embeddedAt(dataDir, binDir, false))) {
                firstRun.getAuthenticationService().login("tanvir@gmail.com", "bubt1234");
                EmergencyCase created = firstRun.getEmergencyService().createAppRequest(new AppRequestCommand(
                        "Tanvir Ahmed", "01811111101", "Persist Patient", 45, true,
                        EmergencyCategory.CARDIAC, "Persistence check across restart", 5,
                        OperationalZone.DHAKA_METRO, "House 99, Road 12, Dhanmondi", "Near Star Kabab"));
                createdCode = created.getCaseCode();
                firstRun.getAuthenticationService().logout();
            }

            // Second start on the exact same dataDir must preserve new case without re-seeding errors
            try (AppContext secondRun = new AppContext(DatabaseConfig.embeddedAt(dataDir, binDir, false))) {
                secondRun.getAuthenticationService().login("inteshar@gmail.com", "bubt1234");
                List<EmergencyCase> queue = secondRun.getEmergencyPriorityService().getPrioritizedPendingQueue();
                assertTrue(queue.stream().anyMatch(c -> createdCode.equals(c.getCaseCode())),
                        "Created emergency case must persist after embedded DB restart");
                secondRun.getAuthenticationService().logout();
            }
        } finally {
            deleteQuietly(testRoot);
        }
    }

    private static void deleteQuietly(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    // Best-effort cleanup of temp test dir.
                }
            });
        }
    }
}
