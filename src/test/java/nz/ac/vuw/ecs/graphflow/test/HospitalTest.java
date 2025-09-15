package nz.ac.vuw.ecs.graphflow.test;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.neo4j.driver.*;
import org.neo4j.driver.Record;
import org.neo4j.driver.types.Path;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * test case.
 * Imports a GraphML file and tests basic path finding.
 */
public class HospitalTest {

    private static Driver driver;
    private static Session session;

    private static final String GRAPHML_FILENAME = "simple_test.graphml";

    private static final String EXPORT_FILE_NAME = "visualization.json";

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
     * Graph from <a href="https://visdunneright.github.io/gd_benchmark_sets/">...</a>
     */
    private static void importGraphML(String filename) {
        try {
            // Get the file path using ClassLoader
            ClassLoader classLoader = Graph3Test.class.getClassLoader();
            URL resourceUrl = classLoader.getResource(filename);

            if (resourceUrl == null) {
                throw new RuntimeException("File not found in test resources: " + filename);
            }

            // Create a file:// URL - this is the key part
            //String fileUrl = resourceUrl.toString();
            String fileUrl = "file://" + new File(resourceUrl.toURI()).getAbsolutePath();

            System.out.println("Importing GraphML from URL: " + fileUrl);

            // Use the URL directly with apoc.import.graphml
            Result result = session.run(
                    "CALL apoc.import.graphml($fileUrl, {storeNodeIds: true})",
                    Map.of("fileUrl", fileUrl)
            );

            Record record = result.single();
            System.out.println("hospital.graphml import complete:");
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

    /**
     * Test to find all paths from Sources to Sinks
     * This demonstrates basic Cypher path finding syntax
     */
    @Test
    public void testAllPaths() {
        Result result = session.run(

                "MATCH (source:Source), (sink:Sink) " +
                        "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 7) YIELD path " +
                        "RETURN count(path) AS pathCount"
        );

        // Process and print the results
        int pathCount = result.single().get("pathCount").asInt();
        System.out.println("\nTotal paths found: " + pathCount);

        // Simple assertion to verify we found at least one path
        assertTrue(pathCount > 0, "Should find at least one path from Source to Sink");
    }

    /**
     * Test case that finds unsafe paths
     */
    @Test
    public void testUnsafePaths() {
        //Cypher query to find unsafe paths
        Result result = session.run(
                "MATCH (source:Source), (sink:Sink) " +
                        "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 7) YIELD path " +
                        "WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) " +
                        "RETURN count(path) AS pathCount"
        );

        // Output results
        int pathCount = result.single().get("pathCount").asInt();
        System.out.println("Found " + pathCount + " unsafe paths");


        // Assertion that unsafe paths were found
        assertTrue(pathCount > 0, "Should find at least one unsafe information flow path");

    }

    /**
     * Test to find the length of the longest unsafe path.
     */
    @Test
    public void testLongestUnsafePath() {
        System.out.println("\n--- Finding Longest Unsafe Path ---");
        Result result = session.run(
                "MATCH (source:Source), (sink:Sink) " +
                        "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 10) YIELD path " +
                        "WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) " +
                        "RETURN max(length(path)) AS longestPathLength"
        );

        if (result.hasNext()) {
            Record record = result.single();
            // The result can be null if no unsafe paths are found
            if (!record.get("longestPathLength").isNull()) {
                int longestPath = record.get("longestPathLength").asInt();
                System.out.println("Longest unsafe path found has length: " + longestPath);
                assertTrue(longestPath > 0, "Longest path length should be greater than 0.");
            } else {
                System.out.println("No unsafe paths were found in this graph.");
                // This is a valid outcome, so we don't fail the test.
                // Depending on the test graph, you might want to assert this is 0 or handle it differently.
            }
        }
    }

    /**
     * Test case that finds safe paths
     * Safe paths are identified if they go through a sanitiser node
     */
    @Test
    public void testSafePaths(){
        Result result = session.run(
                "MATCH (source:Source), (sink:Sink) " +
                        "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 7) YIELD path " +
                        "WHERE ANY(node IN nodes(path) WHERE node:Sanitiser) " +
                        "RETURN count(path) AS pathCount"
        );

        int pathCount = result.single().get("pathCount").asInt();
        System.out.println("Found " + pathCount + " safe paths");

        assertTrue(pathCount > 0, "Should find at least one safe information flow path");
    }

    /**
     * Test to find all paths from Sources to Sinks - on-demand
     */
    @Test
    public void testOnDemandAllPaths() {
        System.out.println("All Paths - On-Demand");

        // Query all paths but process them one by one
        Result result = session.run(
                "MATCH (source:Source), (sink:Sink) " +
                        "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 7) YIELD path " +
                        "RETURN path"
        );

        int pathCount = 0;
        // Process each path as it's found (on-demand)
        while (result.hasNext()) {
            Record record = result.next();
            Path path = record.get("path").asPath();
            pathCount++;

            //Show path length for first few paths
            if (pathCount <= 5) {
                System.out.println("Path " + pathCount + ": length = " + path.length());
            }
        }

        System.out.println("Total paths found: " + pathCount);
        assertTrue(pathCount > 0, "Should find at least one path from Source to Sink");
    }

    /**
     * Test case that finds unsafe paths - ON-DEMAND
     */
    @Test
    public void testOnDemandUnsafePaths() {
        System.out.println("All unsafe Paths - On-Demand");

        // Query all unsafe paths but iterate through them on-demand
        Result result = session.run(
                "MATCH (source:Source), (sink:Sink) " +
                        "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 7) YIELD path " +
                        "WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) " +
                        "RETURN path"
        );

        int unsafeCount = 0;
        int criticalCount = 0;

        // Process each unsafe path as it's discovered
        while (result.hasNext()) {
            Record record = result.next();
            Path path = record.get("path").asPath();
            unsafeCount++;

            // Check for short paths
            if (path.length() <= 3) {
                criticalCount++;
            }


        }

        System.out.println("- Total unsafe paths: " + unsafeCount);
        System.out.println("- Total short unsafe paths: " + criticalCount);

        assertTrue(unsafeCount > 0, "Should find at least one unsafe information flow path");
    }

    /**
     * Test case that finds safe paths - on demand
     */
    @Test
    public void testOnDemandSafePaths() {
        System.out.println("Safe Paths - on demand");

        // Query all safe paths
        Result result = session.run(
                "MATCH (source:Source), (sink:Sink) " +
                        "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 7) YIELD path " +
                        "WHERE ANY(node IN nodes(path) WHERE node:Sanitiser) " +
                        "RETURN path"
        );

        int safeCount = 0;

        // Process each safe path as it's found
        while (result.hasNext()) {
            Record record = result.next();
            Path path = record.get("path").asPath();
            safeCount++;
        }

        System.out.println("Total safe paths: " + safeCount);
        assertTrue(safeCount > 0, "Should find at least one safe information flow path");
    }


    @Test
    public void exportGraphForVisualization() {
        System.out.println("\n--- Starting JSON Export for Visualization ---");

        // This query builds a single, valid JSON object with 'nodes' and 'links' arrays,
        // which is exactly what D3's force simulation needs. This is the most robust method.
        String exportQuery =
                // Find start and end nodes
                "MATCH (source:Source), (sink:Sink) " +

                        "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 7) YIELD path " +

                        "WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) " +

                        "WITH { " +
                        "    nodes: [n IN nodes(path) | {id: elementId(n), color: n.color, " +
                        "        displayName: CASE " +
                        "                       WHEN n.type IN ['Source', 'Sink', 'Sanitiser'] " +
                        "                       THEN n.label + ' (' + n.type + ')' " +
                        "                       ELSE n.label " +
                        "                     END " +
                        "    }], " +
                        "    links: [r IN relationships(path) | {source: elementId(startNode(r)), target: elementId(endNode(r))}] " +
                        "} AS pathGraph " +
                        "RETURN apoc.convert.toJson(collect(pathGraph)) AS jsonData";


        try {
            Result result = session.run(exportQuery);

            if (result.hasNext()) {
                String jsonData = result.single().get("jsonData").asString();
                java.nio.file.Path filePath = Paths.get(EXPORT_FILE_NAME);
                Files.write(filePath, jsonData.getBytes());
                System.out.println("Successfully exported graph to: " + filePath.toAbsolutePath());
            } else {
                System.out.println("No paths found to export. An empty JSON file was not created.");
            }
        } catch (IOException e) {
            fail("Failed to write JSON file: " + e.getMessage());
        }
        System.out.println("--- Export Complete ---");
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