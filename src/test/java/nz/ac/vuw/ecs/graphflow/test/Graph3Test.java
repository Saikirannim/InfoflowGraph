package nz.ac.vuw.ecs.graphflow.test;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.neo4j.driver.*;
import org.neo4j.driver.Record;
import org.neo4j.driver.types.Path;

import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * test case.
 * Imports a GraphML file and tests basic path finding.
 */
public class Graph3Test {

    private static Driver driver;
    private static Session session;

    private static final String GRAPHML_FILENAME = "flamingo.graphml";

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
            System.out.println("GraphML import complete:");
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
                            "SET n:Source " +
                            "RETURN count(n) AS sourceCount"
            );
            int sourceCount = sourceResult.single().get("sourceCount").asInt();

            // Mark exit nodes (no outgoing edges) as Sinks
            Result sinkResult = session.run(
                    "MATCH (n) " +
                            "WHERE NOT (n)-[]->() " +
                            "SET n:Sink " +
                            "RETURN count(n) AS sinkCount"
            );
            int sinkCount = sinkResult.single().get("sinkCount").asInt();

            // Mark 100 random internal nodes as Sanitisers since this is a bigger complex graph
            Result sanitiseResult = session.run(
                    "MATCH (n) " +
                            "WHERE NOT n:Source AND NOT n:Sink " +
                            "WITH n, rand() AS r " +
                            "ORDER BY r " +
                            "LIMIT 100 " +
                            "SET n:Sanitiser " +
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

        assertTrue(pathCount > 0, "Should find at least one safe information flow path");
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