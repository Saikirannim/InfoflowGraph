package nz.ac.vuw.ecs.graphflow.test;

import nz.ac.vuw.ecs.graphflow.analysis.Neo4jCypherAnalysis;
import nz.ac.vuw.ecs.graphflow.analysis.model.DashboardData;
import nz.ac.vuw.ecs.graphflow.io.GraphManager;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.neo4j.driver.*;

import java.io.File;
import java.net.URL;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Performance tests to measure analysis time for large graphs
 */
public class PerformanceTest {

    private static Driver driver;
    private static GraphManager graphManager;

    // Performance requirements
    private static final int MAX_ANALYSIS_TIME_MS = 4000; // 4 seconds
    private static final int MAX_PATH_LENGTH = 6;
    private static final String LARGE_GRAPH_FILE = "modeled_colt.graphml";

    @BeforeAll
    public static void setUp() {
        driver = GraphDatabase.driver(
                "bolt://localhost:7687",
                AuthTokens.basic("neo4j", "northwind1")
        );
        graphManager = new GraphManager(driver);
    }

    @Test
    @DisplayName("Performance Test: modeled_colt.graphml analysis under 4 seconds")
    public void testModeledColtPerformance() throws Exception {
        System.out.println("=== PERFORMANCE TEST: modeled_colt.graphml ===");

        // Setup phase - measure database setup time
        long setupStartTime = System.currentTimeMillis();
        System.out.println("Setting up database with " + LARGE_GRAPH_FILE + "...");
        graphManager.setUpDatabase(LARGE_GRAPH_FILE);
        long setupTime = System.currentTimeMillis() - setupStartTime;
        System.out.println("Database setup completed in: " + setupTime + "ms");

        // Analysis phase - measure analysis time (this is what counts for the 4-second requirement)
        long analysisStartTime = System.currentTimeMillis();
        System.out.println("Starting analysis with maxPathLength=" + MAX_PATH_LENGTH + "...");

        Neo4jCypherAnalysis analysis = new Neo4jCypherAnalysis(driver, MAX_PATH_LENGTH);
        DashboardData analysisData = analysis.runFullAnalysis();

        long analysisTime = System.currentTimeMillis() - analysisStartTime;
        long totalTime = System.currentTimeMillis() - setupStartTime;

        // Performance results
        System.out.println("=== PERFORMANCE RESULTS ===");
        System.out.println("Database setup time: " + setupTime + "ms");
        System.out.println("Analysis time: " + analysisTime + "ms");
        System.out.println("Total time: " + totalTime + "ms");
        System.out.println("Target: " + MAX_ANALYSIS_TIME_MS + "ms");

        // Verify analysis results are valid
        assertNotNull(analysisData, "Analysis should return valid data");
        assertTrue(analysisData.getUnsafePaths() >= 0, "Should have non-negative unsafe path count");
        assertTrue(analysisData.getSafePaths() >= 0, "Should have non-negative safe path count");
        assertNotNull(analysisData.getPathLengthDistribution(), "Should have path length distribution");

        // Print analysis statistics
        System.out.println("ANALYSIS STATISTICS");
        System.out.println("Total unsafe paths: " + analysisData.getUnsafePaths());
        System.out.println("Total safe paths: " + analysisData.getSafePaths());
        System.out.println("Path length distribution: " + analysisData.getPathLengthDistribution());


        // Performance assertions
        if (analysisTime > MAX_ANALYSIS_TIME_MS) {
            System.err.println("PERFORMANCE REQUIREMENT NOT MET!");
            System.err.println("Analysis took " + analysisTime + "ms, required < " + MAX_ANALYSIS_TIME_MS + "ms");
            fail("Analysis time (" + analysisTime + "ms) exceeds 4-second requirement (" + MAX_ANALYSIS_TIME_MS + "ms)");
        } else {
            System.out.println("PERFORMANCE REQUIREMENT MET!");
            System.out.println("Analysis completed in " + analysisTime + "ms (under " + MAX_ANALYSIS_TIME_MS + "ms target)");
        }

        // Additional performance checks
        assertTrue(analysisTime < MAX_ANALYSIS_TIME_MS,
            "Analysis should complete within " + MAX_ANALYSIS_TIME_MS + "ms, but took " + analysisTime + "ms");
    }


    @AfterAll
    public static void tearDown() {
        if (driver != null) {
            // Clean up test database
            try (Session session = driver.session()) {
                session.run("MATCH (n) DETACH DELETE n");
            }
            driver.close();
        }
    }
}