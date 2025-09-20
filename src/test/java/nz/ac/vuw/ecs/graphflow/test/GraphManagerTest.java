package nz.ac.vuw.ecs.graphflow.test;

import nz.ac.vuw.ecs.graphflow.io.GraphManager;
import nz.ac.vuw.ecs.graphflow.analysis.model.PathVisualization;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.neo4j.driver.*;

import java.io.File;
import java.net.URL;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * tests for GraphManager class
 */
public class GraphManagerTest {

    private static Driver driver;
    private static Session session;
    private static GraphManager graphManager;

    @BeforeAll
    public static void setUp() {
        driver = GraphDatabase.driver(
                "bolt://localhost:7687",
                AuthTokens.basic("neo4j", "northwind1")
        );
        session = driver.session();
        session.run("MATCH (n) DETACH DELETE n");
        importGraphML("query_test.graphml");
        assignNodeLabels();
        graphManager = new GraphManager(driver);
    }

    private static void importGraphML(String filename) {
        try {
            URL resourceUrl = GraphManagerTest.class.getClassLoader().getResource(filename);
            String fileUrl = "file://" + new File(resourceUrl.toURI()).getAbsolutePath();
            session.run("CALL apoc.import.graphml($fileUrl, {storeNodeIds: true})", Map.of("fileUrl", fileUrl));
        } catch (Exception e) {
            throw new RuntimeException("Import failed", e);
        }
    }

    private static void assignNodeLabels() {
        session.run("MATCH (n {type: 'Source'}) SET n:Source");
        session.run("MATCH (n {type: 'Sink'}) SET n:Sink");
        session.run("MATCH (n {type: 'Sanitiser'}) SET n:Sanitiser");
    }

    @Test
    @DisplayName("Test GraphManager constructor")
    public void testConstructor() {
        assertNotNull(new GraphManager(driver));
    }

    @Test
    @DisplayName("Test getAllSourceIds")
    public void testGetAllSourceIds() {
        List<String> sourceIds = graphManager.getAllSourceIds();
        assertNotNull(sourceIds);
        assertEquals(1, sourceIds.size());
        assertTrue(sourceIds.contains("n0"));
    }

    @Test
    @DisplayName("Test getAllSinkIds")
    public void testGetAllSinkIds() {
        List<String> sinkIds = graphManager.getAllSinkIds();
        assertNotNull(sinkIds);
        assertEquals(1, sinkIds.size());
        assertTrue(sinkIds.contains("n3"));
    }

    @Test
    @DisplayName("Test getUnsafePathsTotalCount")
    public void testGetUnsafePathsTotalCount() {
        assertEquals(2, graphManager.getUnsafePathsTotalCount(5, null, null, null, null));
        assertEquals(2, graphManager.getUnsafePathsTotalCount(5, 3, null, null, null));
        assertEquals(0, graphManager.getUnsafePathsTotalCount(5, 2, null, null, null));
        assertEquals(2, graphManager.getUnsafePathsTotalCount(5, null, "n0", null, null));
        assertEquals(0, graphManager.getUnsafePathsTotalCount(5, null, "n999", null, null));
    }

    @Test
    @DisplayName("Test getUnsafePathsPaginated")
    public void testGetUnsafePathsPaginated() {
        List<PathVisualization> paths = graphManager.getUnsafePathsPaginated(0, 10, 5, null, null, null, null);
        assertNotNull(paths);
        assertEquals(2, paths.size());

        PathVisualization path = paths.get(0);
        assertNotNull(path.getNodes());
        assertNotNull(path.getLinks());
        assertEquals(4, path.getNodes().size());
        assertEquals(3, path.getLinks().size());

        List<PathVisualization> limited = graphManager.getUnsafePathsPaginated(0, 1, 5, null, null, null, null);
        assertEquals(1, limited.size());
    }

    @Test
    @DisplayName("Test getTopVulnerabilities")
    public void testGetTopVulnerabilities() {
        Map<String, Object> vulnerabilities = graphManager.getTopVulnerabilities(5);
        assertNotNull(vulnerabilities);
        assertTrue(vulnerabilities.containsKey("riskiestSource"));
        assertTrue(vulnerabilities.containsKey("mostVulnerableSink"));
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