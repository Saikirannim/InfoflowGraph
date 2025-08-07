package nz.ac.vuw.ecs.graphflow.test;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.neo4j.driver.*;
import org.neo4j.driver.Record;
import org.neo4j.driver.types.Path;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * test case.
 * UNSAFE GRAPH
 * Imports a GraphML file and tests basic path finding.
 */
public class UnSafeGraphTest {

    private static Driver driver;
    private static Session session;

    private static final String GRAPHML_FILENAME = "g.10.0.graphml";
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

        // Mark nodes in graph to represent information flow
        markNodes();
    }

    /**
     * Importing the GraphML file into Neo4j using APOC
     * Graph from <a href="https://visdunneright.github.io/gd_benchmark_sets/">...</a>
     */
    private static void importGraphML(String filename) {
        try {
            // Get the file path using ClassLoader
            ClassLoader classLoader = UnSafeGraphTest.class.getClassLoader();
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
            System.out.println("g.10.0.graphml import complete:");
            System.out.println("- Nodes: " + record.get("nodes").asInt());
            System.out.println("- Relationships: " + record.get("relationships").asInt());
        } catch (Exception e) {
            System.err.println("Error importing GraphML: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Marking nodes as Sources, Sinks, and Sanitisers
     */
    private static void markNodes() {
        try {
            // Mark entry nodes (no incoming edges) as Sources
            Result sourceResult = session.run(
                    "MATCH (n) " +
                            "WHERE NOT ()-[]->(n) " +
                            "SET n:Source, " +
                            "    n.displayName = 'SOURCE', " +
                            "    n.nodeType = 'SOURCE', " +
                            "    n.color = '#ff4444' " +
                            "RETURN count(n) AS sourceCount"
            );
            int sourceCount = sourceResult.single().get("sourceCount").asInt();

            // Mark exit nodes (no outgoing edges) as Sinks
            Result sinkResult = session.run(
                    "MATCH (n) " +
                            "WHERE NOT (n)-[]->() " +
                            "SET n:Sink, " +
                            "    n.displayName = 'SINK', " +
                            "    n.nodeType = 'SINK', " +
                            "    n.color = '#4444ff' " +
                            "RETURN count(n) AS sinkCount"
            );
            int sinkCount = sinkResult.single().get("sinkCount").asInt();

            // Marking 0 sanitisers as we are trying to make unsafe graph
            Result sanitiseResult = session.run(
                    "MATCH (n) " +
                            "WHERE NOT n:Source AND NOT n:Sink " +
                            "WITH n, rand() AS r " +
                            "ORDER BY r " +
                            "LIMIT 0 " +
                            "SET n:Sanitiser, " +
                            "    n.displayName = 'SANITISER', " +
                            "    n.nodeType = 'SANITISER', " +
                            "    n.color = '#44ff44' " +
                            "RETURN count(n) AS sanitiserCount"
            );
            int sanitiserCount = sanitiseResult.single().get("sanitiserCount").asInt();

            System.out.println("Node classification complete:");
            System.out.println("- Sources: " + sourceCount);
            System.out.println("- Sinks: " + sinkCount);
            System.out.println("- Sanitisers: " + sanitiserCount);

        } catch (Exception e) {
            System.err.println("Error marking nodes: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Test to find all paths from Sources to Sinks
     * This demonstrates basic Cypher path finding syntax
     */
    @Test
    public void testAllPaths() {
        Result result = session.run(
                "MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) " +
                        "RETURN count(*) AS pathCount"
        );

        // Process and print the results
        int pathCount = result.single().get("pathCount").asInt();
        System.out.println("\nTotal paths found: " + pathCount);

        // Simple assertion to verify we found at least one path
        assertTrue(pathCount > 0, "Should find at least one path from Source to Sink");
    }

    /**
     * Test case that finds unsafe paths
     * Any flow that thats go through a sanitiser
     */
    @Test
    public void testUnsafePaths() {
        //Cypher query to find unsafe paths
        Result result = session.run(
                "MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) " +
                        "WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) " +
                        "RETURN count(*) AS pathCount"
        );

        // Output results
        int pathCount = result.single().get("pathCount").asInt();
        System.out.println("Found " + pathCount + " unsafe paths");


        // Assertion that unsafe paths were found
        assertTrue(pathCount > 0, "Should find at least one unsafe information flow path");

    }

    /**
     * Test case that finds safe paths
     * Safe paths are identified if they go through a sanitiser node
     */
    @Test
    public void testSafePaths(){
        Result result = session.run(
                "MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) " +
                        "WHERE ANY(node IN nodes(path) WHERE node:Sanitiser) " +
                        "RETURN count(*) AS pathCount"
        );

        int pathCount = result.single().get("pathCount").asInt();
        System.out.println("Found " + pathCount + " safe paths");

        assertFalse(pathCount > 0, "Should not find any safe information flow path");
    }

    /**
     * Test to find all paths from Sources to Sinks - on-demand
     */
    @Test
    public void testOnDemandAllPaths() {
        System.out.println("All Paths - On-Demand");

        // Query all paths but process them one by one
        Result result = session.run(
                "MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) " +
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
                "MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) " +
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
                "MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) " +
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
        assertFalse(safeCount > 0, "Should not find any safe information flow path");
    }


    @Test
    public void exportGraphForVisualization() {
        System.out.println("\n--- Starting JSON Export for Visualization ---");

        // This query builds a single, valid JSON object with 'nodes' and 'links' arrays,
        // which is exactly what D3's force simulation needs. This is the most robust method.
        String exportQuery =
                "MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) " +
                        "WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) " +
                        "WITH { " +
                        "    nodes: [n IN nodes(path) | {id: elementId(n), color: n.color, displayName: coalesce(n.displayName, 'Node')}], " +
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