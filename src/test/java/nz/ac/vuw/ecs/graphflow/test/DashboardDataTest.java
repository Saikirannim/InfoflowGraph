package nz.ac.vuw.ecs.graphflow.test;

import nz.ac.vuw.ecs.graphflow.analysis.model.DashboardData;
import nz.ac.vuw.ecs.graphflow.analysis.model.PathVisualization;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * tests for DashboardData class
 */
public class DashboardDataTest {

    @Test
    @DisplayName("Test basic getters and setters")
    public void testBasicGettersSetters() {
        DashboardData data = new DashboardData();

        data.setTotalNodes(8);
        assertEquals(8, data.getTotalNodes());

        data.setTotalRelationships(9);
        assertEquals(9, data.getTotalRelationships());

        data.setAverageDegree(2.25);
        assertEquals(2.25, data.getAverageDegree(), 0.001);

        data.setSourceCount(1);
        assertEquals(1, data.getSourceCount());

        data.setSinkCount(1);
        assertEquals(1, data.getSinkCount());

        data.setSanitiserCount(1);
        assertEquals(1, data.getSanitiserCount());

        data.setUnsafePaths(2);
        assertEquals(2, data.getUnsafePaths());
    }

    @Test
    @DisplayName("Test path length distribution")
    public void testPathLengthDistribution() {
        DashboardData data = new DashboardData();
        Map<Integer, Integer> distribution = new HashMap<>();
        distribution.put(3, 2);

        data.setPathLengthDistribution(distribution);
        assertNotNull(data.getPathLengthDistribution());
        assertEquals(1, data.getPathLengthDistribution().size());
        assertEquals(2, data.getPathLengthDistribution().get(3));
    }

    @Test
    @DisplayName("Test vulnerabilities")
    public void testVulnerabilities() {
        DashboardData data = new DashboardData();
        Map<String, Object> vulnerabilities = new HashMap<>();
        vulnerabilities.put("riskiestSource", "n0");

        data.setVulnerabilities(vulnerabilities);
        assertNotNull(data.getVulnerabilities());
        assertEquals("n0", data.getVulnerabilities().get("riskiestSource"));
    }

    @Test
    @DisplayName("Test visualization paths with automatic count update")
    public void testVisualizationPaths() {
        DashboardData data = new DashboardData();

        List<PathVisualization> paths = Arrays.asList(
                new PathVisualization(new ArrayList<>(), new ArrayList<>()),
                new PathVisualization(new ArrayList<>(), new ArrayList<>())
        );

        data.setVisualizationPaths(paths);
        assertEquals(paths, data.getVisualizationPaths());
        assertEquals(2, data.getVisualizationPathsReturned());

        data.setVisualizationPaths(null);
        assertNull(data.getVisualizationPaths());
        assertEquals(0, data.getVisualizationPathsReturned());
    }

    @Test
    @DisplayName("Test total unsafe paths found")
    public void testTotalUnsafePathsFound() {
        DashboardData data = new DashboardData();
        data.setTotalUnsafePathsFound(100);
        assertEquals(100, data.getTotalUnsafePathsFound());
    }

    @Test
    @DisplayName("Test toString method")
    public void testToString() {
        DashboardData data = new DashboardData();
        data.setTotalNodes(8);
        data.setTotalRelationships(9);
        data.setAverageDegree(2.25);
        data.setUnsafePaths(2);

        String result = data.toString();
        assertTrue(result.contains("Total Nodes: 8"));
        assertTrue(result.contains("Total Relationships: 9"));
        assertTrue(result.contains("Unsafe Paths: 2"));
    }

    @Test
    @DisplayName("Test default values")
    public void testDefaultValues() {
        DashboardData data = new DashboardData();

        assertEquals(0, data.getTotalNodes());
        assertEquals(0, data.getTotalRelationships());
        assertEquals(0.0, data.getAverageDegree(), 0.001);
        assertEquals(0, data.getUnsafePaths());
        assertEquals(0, data.getTotalUnsafePathsFound());
        assertEquals(0, data.getVisualizationPathsReturned());
        assertNull(data.getPathLengthDistribution());
        assertNull(data.getVulnerabilities());
        assertNull(data.getVisualizationPaths());
    }
}