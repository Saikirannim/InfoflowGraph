package nz.ac.vuw.ecs.graphflow.test;

import nz.ac.vuw.ecs.graphflow.analysis.Neo4jCypherAnalysis;
import nz.ac.vuw.ecs.graphflow.analysis.model.DashboardData;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.neo4j.driver.*;
import org.neo4j.driver.Record;


import java.io.File;
import org.junit.jupiter.api.DisplayName;
import java.net.URL;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test case for all-safe graph.
 * Imports allsafe_test.graphml and tests that all paths contain sanitisers.
 */
public class AllSafeGraphTest {

    private static Driver driver;
    private static Session session;

    private static final String GRAPHML_FILENAME = "allsafe_test.graphml";


    @BeforeAll
    public static void setUp() {
        // Connect to Neo4j
        driver = GraphDatabase.driver(
                "bolt://localhost:7687",
                AuthTokens.basic("neo4j", "northwind1")
        );
        session = driver.session();

        // Clear any existing data
        session.run("MATCH (n) DETACH DELETE n");

        // Import GraphML file
        importGraphML(GRAPHML_FILENAME);

        assignNodeLabels();

    }

    /**
     * Importing the GraphML file into Neo4j using APOC
     */
    private static void importGraphML(String filename) {
        try {
            // Get the file path using ClassLoader
            ClassLoader classLoader = AllSafeGraphTest.class.getClassLoader();
            URL resourceUrl = classLoader.getResource(filename);

            if (resourceUrl == null) {
                throw new RuntimeException("File not found in test resources: " + filename);
            }

            // Create a file:// URL - this is the key part
            String fileUrl = "file://" + new File(resourceUrl.toURI()).getAbsolutePath();

            System.out.println("Importing GraphML from URL: " + fileUrl);

            // Use the URL directly with apoc.import.graphml
            Result result = session.run(
                    "CALL apoc.import.graphml($fileUrl, {storeNodeIds: true})",
                    Map.of("fileUrl", fileUrl)
            );

            Record record = result.single();
            System.out.println("allsafe_test.graphml import complete:");
            System.out.println("- Nodes: " + record.get("nodes").asInt());
            System.out.println("- Relationships: " + record.get("relationships").asInt());
        } catch (Exception e) {
            System.err.println("Error importing GraphML: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Assigns labels to nodes based on the 'type' property from the GraphML.
     */
    private static void assignNodeLabels() {
        try (Session session = driver.session()) {
            // Assign :Source label
            session.run("MATCH (n {type: 'Source'}) SET n:Source");

            // Assign :Sink label
            session.run("MATCH (n {type: 'Sink'}) SET n:Sink");

            // Assign :Sanitiser label
            session.run("MATCH (n {type: 'Sanitiser'}) SET n:Sanitiser");

            System.out.println("Node labels have been assigned based on the 'type' property.");
        }
    }

    @Test
    @DisplayName("Test Neo4jCypherAnalysis constructor")
    public void testConstructor() {
        // Test with valid parameters
        Neo4jCypherAnalysis analysis = new Neo4jCypherAnalysis(driver, 5);
        assertNotNull(analysis, "Analysis instance should not be null");

        // Test with different max path lengths
        Neo4jCypherAnalysis analysis2 = new Neo4jCypherAnalysis(driver, 10);
        assertNotNull(analysis2, "Analysis instance with different max path length should not be null");
    }

    @Test
    @DisplayName("Test source nodes query")
    public void testGetSourceNodes() {
        // Verify we can retrieve source nodes
        List<String> sourceIds = session.run("MATCH (s:Source) RETURN coalesce(s.id, toString(id(s))) AS id")
                .list(r -> r.get("id").asString());

        assertNotNull(sourceIds, "Source IDs list should not be null");
        assertEquals(1, sourceIds.size(), "Should find exactly one source node");

    }

    @Test
    @DisplayName("Test basic graph metrics queries")
    public void testBasicGraphMetrics() {
        // Test node count query
        int nodeCount = session.run("MATCH (n) RETURN count(n) AS c").single().get("c").asInt();
        assertEquals(10, nodeCount,"Graph should have 10 nodes" );

        // Test relationship count query
        int relationshipCount = session.run("MATCH ()-[r]->() RETURN count(r) AS c").single().get("c").asInt();
        assertTrue(relationshipCount > 0,"Graph should have relationships" );

        // Test source count query
        int sourceCount = session.run("MATCH (n:Source) RETURN count(n) AS c").single().get("c").asInt();
        assertEquals(1, sourceCount,"Should have 1 source node" );

        // Test sink count query
        int sinkCount = session.run("MATCH (n:Sink) RETURN count(n) AS c").single().get("c").asInt();
        assertEquals(2, sinkCount,"Should have 2 sink nodes" );

        // Test sanitiser count query
        int sanitiserCount = session.run("MATCH (n:Sanitiser) RETURN count(n) AS c").single().get("c").asInt();
        assertEquals(2, sanitiserCount,"Should have 2 sanitiser nodes" );

    }

    @Test
    @DisplayName("Test unsafe path detection - should find 0 unsafe paths")
    public void testUnsafePathDetection() {
        // Get a source node to test with
        String sourceId = session.run("MATCH (s:Source) RETURN coalesce(s.id, toString(id(s))) AS id LIMIT 1")
                .single().get("id").asString();

        // Test the unsafe path query for a single source
        String query = "MATCH (source) WHERE coalesce(source.id, toString(id(source))) = $sourceId " +
                "MATCH (sink:Sink) " +
                "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path " +
                "WHERE NONE(n IN nodes(path) WHERE n:Sanitiser) " +
                "RETURN count(path) AS unsafe";

        Record result = session.run(query, Map.of("sourceId", sourceId, "maxPathLength", 6)).single();
        int unsafeCount = result.get("unsafe").asInt();

        assertEquals(0, unsafeCount,"Should have 0 unsafe paths in all-safe graph" );
        System.out.println("Source " + sourceId + " has " + unsafeCount + " unsafe paths (expected: 0)");
    }

    @Test
    @DisplayName("Test safe path detection - should find safe paths")
    public void testSafePathDetection() {
        // Get a source node to test with
        String sourceId = session.run("MATCH (s:Source) RETURN coalesce(s.id, toString(id(s))) AS id LIMIT 1")
                .single().get("id").asString();

        // Test the safe path query for a single source
        String query = "MATCH (source) WHERE coalesce(source.id, toString(id(source))) = $sourceId " +
                "MATCH (sink:Sink) " +
                "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path " +
                "WHERE ANY(n IN nodes(path) WHERE n:Sanitiser) " +
                "RETURN count(path) AS safe";

        Record result = session.run(query, Map.of("sourceId", sourceId, "maxPathLength", 6)).single();
        int safeCount = result.get("safe").asInt();

        assertTrue(safeCount > 0,"Should have safe paths in all-safe graph" );
        System.out.println("Source " + sourceId + " has " + safeCount + " safe paths");
    }

    @Test
    @DisplayName("Test path length distribution query for safe paths only")
    public void testPathLengthDistribution() {
        String query = "MATCH (source:Source), (sink:Sink) " +
                "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path " +
                "WHERE ANY(n IN nodes(path) WHERE n:Sanitiser) " +
                "WITH length(path) AS pathLength " +
                "RETURN pathLength, count(*) AS count " +
                "ORDER BY pathLength";

        List<Record> results = session.run(query, Map.of("maxPathLength", 6)).list();

        assertNotNull(results, "Results should not be null");

        // Should have some safe paths
        assertTrue(results.size() > 0, "Should have safe paths with various lengths");

        // If we have results, verify the structure
        for (Record record : results) {
            int pathLength = record.get("pathLength").asInt();
            int count = record.get("count").asInt();

            assertTrue(pathLength > 0, "Path length should be positive");
            assertTrue(count > 0, "Count should be positive");
            assertTrue(pathLength <= 6, "Path length should not exceed max path length");

            System.out.println("Safe path length " + pathLength + ": " + count + " paths");
        }
    }

    @Test
    @DisplayName("Test full analysis execution - should show 0 unsafe paths")
    public void testRunFullAnalysis() {
        Neo4jCypherAnalysis analysis = new Neo4jCypherAnalysis(driver, 6);

        // Run the full analysis
        DashboardData result = analysis.runFullAnalysis();

        // Verify the result is not null
        assertNotNull(result, "Analysis result should not be null");

        // Verify basic metrics are set and reasonable
        assertEquals(10, result.getTotalNodes(), "Total nodes should be 10");
        assertTrue(result.getTotalRelationships() > 0, "Should have relationships");
        assertEquals(1, result.getSourceCount(), "Source count should be 1");
        assertEquals(2, result.getSinkCount(), "Sink count should be 2");
        assertEquals(2, result.getSanitiserCount(), "Sanitiser count should be 2");
        assertEquals(0, result.getUnsafePaths(), "Unsafe paths should be 0 in all-safe graph");

        // Verify average degree is calculated correctly
        if (result.getTotalNodes() > 0) {
            double expectedAvgDegree = (2.0 * result.getTotalRelationships()) / result.getTotalNodes();
            assertEquals(expectedAvgDegree, result.getAverageDegree(), 0.001, "Average degree should be calculated correctly");
        }

        // Verify path length distribution
        Map<Integer, Integer> distribution = result.getPathLengthDistribution();
        assertNotNull(distribution, "Path length distribution should not be null");

        // Log results for verification
        System.out.println("Full Analysis Results for All-Safe Graph:");
        System.out.println("- Total Nodes: " + result.getTotalNodes());
        System.out.println("- Total Relationships: " + result.getTotalRelationships());
        System.out.println("- Source Count: " + result.getSourceCount());
        System.out.println("- Sink Count: " + result.getSinkCount());
        System.out.println("- Sanitiser Count: " + result.getSanitiserCount());
        System.out.println("- Unsafe Paths: " + result.getUnsafePaths());
        System.out.println("- Average Degree: " + result.getAverageDegree());
        System.out.println("- Path Length Distribution: " + distribution);
    }

    @Test
    @DisplayName("Test analysis with different max path lengths - should consistently show 0 unsafe paths")
    public void testAnalysisWithDifferentMaxPathLengths() {
        // Test with max path length 3
        Neo4jCypherAnalysis analysis1 = new Neo4jCypherAnalysis(driver, 3);
        DashboardData result1 = analysis1.runFullAnalysis();

        // Test with max path length 8
        Neo4jCypherAnalysis analysis2 = new Neo4jCypherAnalysis(driver, 8);
        DashboardData result2 = analysis2.runFullAnalysis();

        assertNotNull(result1, "Result with max path length 3 should not be null");
        assertNotNull(result2, "Result with max path length 8 should not be null");

        // Basic metrics should be the same regardless of max path length
        assertEquals(result1.getTotalNodes(), result2.getTotalNodes(), "Node counts should be equal");
        assertEquals(result1.getSourceCount(), result2.getSourceCount(), "Source counts should be equal");
        assertEquals(result1.getSinkCount(), result2.getSinkCount(), "Sink counts should be equal");

        // Both should have 0 unsafe paths since all paths are safe
        assertEquals(0, result1.getUnsafePaths(), "Max path length 3 should have 0 unsafe paths");
        assertEquals(0, result2.getUnsafePaths(), "Max path length 8 should have 0 unsafe paths");

        System.out.println("Max path length 3: " + result1.getUnsafePaths() + " unsafe paths");
        System.out.println("Max path length 8: " + result2.getUnsafePaths() + " unsafe paths");
    }

    @AfterAll
    public static void close() {
        if (session != null) {
            session.close();
        }
        if (driver != null) {
            driver.close();
        }
    }
}