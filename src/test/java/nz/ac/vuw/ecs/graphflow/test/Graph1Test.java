package nz.ac.vuw.ecs.graphflow.test;

import nz.ac.vuw.ecs.graphflow.connection.connect;
import nz.ac.vuw.ecs.graphflow.model.Neo4jInfoFlowGraph;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.neo4j.driver.*;
import org.neo4j.driver.Record;
import java.util.List;
import java.io.FileWriter;
import java.io.IOException;


import static org.junit.jupiter.api.Assertions.*;

/**
 * Test case for trivial information flow graph with < 5 nodes.
 * Tests safe reachability and path finding.
 */
public class Graph1Test {


    private Session session;
    private Neo4jInfoFlowGraph graph;

    private static final Driver driver = GraphDatabase.driver(
            "bolt://localhost:7687",
            AuthTokens.basic("neo4j", "northwind1") // Use your actual password
    );

    @BeforeEach
    public void setUp() {
        // Connect to Neo4j
        //driver = connect.getDriver();
        session = driver.session();
        graph = new Neo4jInfoFlowGraph();

        // Clear any existing data
        session.run("MATCH (n) DETACH DELETE n");

        // Create a trivial graph with safe path
        createGraph();
    }
    // Cleans up after each test
    @AfterEach
    public void tearDown() {
        if (session != null) {
            session.close();
        }

    }

    // Close the driver after all tests
    @AfterAll
    public static void closeDriver() {
        driver.close();
    }

    /**
     * Creates a trivial graph with:
     * userInput (Source) -> validator (Sanitizer) -> database (Sink)
     */
    private void createGraph() {
        // Create nodes
        session.run("CREATE (input:Component:Source {name: 'userInput'})");
        session.run("CREATE (process:Component:Sanitizer {name: 'validator'})");
        session.run("CREATE (output:Component:Sink {name: 'database'})");

        // Create flows
        session.run("MATCH (a:Component {name: 'userInput'}), (b:Component {name: 'validator'}) " +
                "CREATE (a)-[:FLOWS_TO]->(b)");
        session.run("MATCH (a:Component {name: 'validator'}), (b:Component {name: 'database'}) " +
                "CREATE (a)-[:FLOWS_TO]->(b)");

        System.out.println("Created trivial graph with 3 nodes and 2 flows");
    }

    /**
     * Test if any path exists from source to sink
     */
    @Test
    public void testPathExists() {
        // Test through Neo4j directly
        Result pathResult = session.run(
                "MATCH path = (source:Component {name: 'userInput'})-[:FLOWS_TO*]->(target:Component {name: 'database'}) " +
                        "RETURN count(*) > 0 AS exists");
        boolean pathExists = pathResult.single().get("exists").asBoolean();

        assertTrue(pathExists, "A path should exist from userInput to database");

        // Test through Neo4jInfoFlowGraph
        assertTrue(graph.pathExists("userInput", "database"),
                "Graph should find path from userInput to database");
    }

    /**
     * Test that no direct unsafe path exists
     */
    @Test
    public void testNoDirectUnsafePath() {
        // Test through Neo4j directly
        Result directPathResult = session.run(
                "MATCH (source:Component {name: 'userInput'})-[:FLOWS_TO]->(target:Component {name: 'database'}) " +
                        "RETURN count(*) > 0 AS exists");
        boolean directPathExists = directPathResult.single().get("exists").asBoolean();

        assertFalse(directPathExists, "No direct path should exist from userInput to database");

        // Test through Neo4jInfoFlowGraph
        assertFalse(graph.directPathExists("userInput", "database"),
                "Graph should not find direct path from userInput to database");
    }

    /**
     * Test to find all paths (should be one safe path)
     */
    @Test
    public void testFindAllPaths() {
        // Test through Neo4j directly
        Result allPathsResult = session.run(
                "MATCH path = (source:Source)-[:FLOWS_TO*]->(sink:Sink) " +
                        "RETURN [node in nodes(path) | node.name] AS pathNodes");

        List<Record> paths = allPathsResult.list();
        assertEquals(1, paths.size(), "There should be exactly one path from source to sink");

        List<String> pathNodes = paths.get(0).get("pathNodes").asList(Value::asString);
        assertEquals(3, pathNodes.size(), "Path should contain 3 nodes");
        assertEquals("userInput", pathNodes.get(0), "Path should start with userInput");
        assertEquals("validator", pathNodes.get(1), "Path should go through validator");
        assertEquals("database", pathNodes.get(2), "Path should end at database");

        // Test through Neo4jInfoFlowGraph
        List<List<String>> graphPaths = graph.findAllPaths("userInput", "database");
        assertEquals(1, graphPaths.size(), "Graph should find exactly one path");
        assertEquals(List.of("userInput", "validator", "database"), graphPaths.get(0),
                "Graph should find the correct path");
    }

    /**
     * Test to find safe paths (through sanitizer)
     */
    @Test
    public void testFindSafePaths() {
        Result safePathsResult = session.run(
                "MATCH path = (source:Source)-[:FLOWS_TO*]->(sink:Sink) " +
                        "WHERE ANY(node IN nodes(path) WHERE node:Sanitizer) " +
                        "RETURN [node in nodes(path) | node.name] AS pathNodes");

        List<Record> paths = safePathsResult.list();
        assertEquals(1, paths.size(), "There should be exactly one safe path from source to sink");

        List<String> pathNodes = paths.get(0).get("pathNodes").asList(Value::asString);
        assertTrue(pathNodes.contains("validator"), "Safe path should go through sanitizer");
    }

    /**
     * Test to find unsafe paths (bypassing sanitizer)
     */
    @Test
    public void testFindUnsafePaths() {
        Result unsafePathsResult = session.run(
                "MATCH path = (source:Source)-[:FLOWS_TO*]->(sink:Sink) " +
                        "WHERE NONE(node IN nodes(path) WHERE node:Sanitizer) " +
                        "RETURN [node in nodes(path) | node.name] AS pathNodes");

        List<Record> paths = unsafePathsResult.list();
        assertEquals(0, paths.size(), "There should be no unsafe paths in the trivial graph");
    }

    @Test
    public void testExportGraphML() {
        try {
            // Check if APOC is available
            session.run("CALL apoc.help('export')").consume();

            // Use streaming instead of file export
            Result result = session.run(
                    "CALL apoc.export.graphml.all(null, {stream: true})"
            );

            // Get the streamed content
            String graphmlContent = result.single().get("data").asString();

            // Saving the file
            try (FileWriter writer = new FileWriter("graph1.graphml")) {
                writer.write(graphmlContent);
            }

            System.out.println("Streamed and saved GraphML content");

        } catch (Exception e) {
            System.out.println("Error exporting GraphML: " + e.getMessage());
        }
    }


}