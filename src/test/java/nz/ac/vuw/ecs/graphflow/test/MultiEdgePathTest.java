package nz.ac.vuw.ecs.graphflow.test;

import nz.ac.vuw.ecs.graphflow.model.InfoFlowGraph;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
/**
 * Test case for information flow analysis with multi-edge paths.
 * Tests reachability between nodes that require traversing multiple edges.
 */
public class MultiEdgePathTest {

    private InfoFlowGraph graph;

    @BeforeEach
    public void setUp() {
        graph = new InfoFlowGraph();
    }

    /**
     * Test case: Simple reachability with a path consisting of multiple edges.
     * Source -> Node1 -> Node2 -> Sink
     */
    @Test
    public void testMultiEdgePathReachability() {
        // Setup: Create a graph with nodes connected in sequence
        String source = "userInput";
        String node1 = "controller";
        String node2 = "service";
        String sink = "database";

        // Add nodes to the graph
        graph.markAsSource(source);
        graph.addNode(node1);
        graph.addNode(node2);
        graph.markAsSink(sink);

        // Connect nodes with directional flows
        graph.addFlow(source, node1);
        graph.addFlow(node1, node2);
        graph.addFlow(node2, sink);

        // Assertions to verify the graph structure
        assertEquals(4, graph.getAllNodes().size(),
                "Graph should contain exactly 4 nodes");

        // Test direct path existence (should be false for nodes not directly connected)
        assertFalse(graph.directPathExists(source, sink),
                "No direct path should exist from source to sink");

        // Test multi-edge path reachability
        assertTrue(graph.pathExists(source, sink),
                "Sink should be reachable from source through multiple edges");

        // Test path existence between adjacent nodes
        assertTrue(graph.pathExists(source, node1),
                "Node1 should be reachable from source");
        assertTrue(graph.pathExists(node1, node2),
                "Node2 should be reachable from node1");
        assertTrue(graph.pathExists(node2, sink),
                "Sink should be reachable from node2");

        // Test path non-existence in reverse direction
        assertFalse(graph.pathExists(sink, source),
                "Source should not be reachable from sink (reverse direction)");

        // Find all paths from source to sink
        List<List<String>> paths = graph.findAllPaths(source, sink);

        // Assert there is exactly one path
        assertEquals(1, paths.size(),
                "There should be exactly one path from source to sink");

        // Assert the path contains all nodes in the correct order
        List<String> expectedPath = List.of(source, node1, node2, sink);
        assertEquals(expectedPath, paths.get(0),
                "Path should contain all nodes in correct order");

        // Assert path length
        assertEquals(4, paths.get(0).size(),
                "Path should contain 4 nodes (source, node1, node2, sink)");
    }

    /**
     * Test case: Multiple possible paths between source and sink.
     * Source -> Node1 -> Node2 -> Sink
     * Source -> Node3 -> Sink
     */
    @Test
    public void testMultiplePathsReachability() {
        // Setup: Create a graph with multiple paths from source to sink
        String source = "userInput";
        String node1 = "validationLayer";
        String node2 = "businessLogic";
        String node3 = "directAccess";
        String sink = "database";

        // Add nodes to the graph
        graph.markAsSource(source);
        graph.addNode(node1);
        graph.addNode(node2);
        graph.addNode(node3);
        graph.markAsSink(sink);

        // Connect nodes to create two distinct paths
        // Path 1: through validation and business logic
        graph.addFlow(source, node1);
        graph.addFlow(node1, node2);
        graph.addFlow(node2, sink);

        // Path 2: direct access path
        graph.addFlow(source, node3);
        graph.addFlow(node3, sink);

        // Test multi-edge path reachability
        assertTrue(graph.pathExists(source, sink),
                "Sink should be reachable from source");

        // Find all paths from source to sink
        List<List<String>> paths = graph.findAllPaths(source, sink);

        // Assert there are exactly two paths
        assertEquals(2, paths.size(),
                "There should be exactly two paths from source to sink");

        // Assert both paths lead to the sink
        for (List<String> path : paths) {
            assertEquals(path.get(0), source, "Path should start at the source");
            assertEquals(path.get(path.size() - 1), sink, "Path should end at the sink");
        }

        // Assert path lengths
        // Find the longer path (through node1 and node2)
        List<String> longerPath = paths.stream()
                .filter(p -> p.size() == 4)
                .findFirst()
                .orElse(null);

        // Find the shorter path (through node3)
        List<String> shorterPath = paths.stream()
                .filter(p -> p.size() == 3)
                .findFirst()
                .orElse(null);

        assertNotNull(longerPath, "Longer path (through node1 and node2) should exist");
        assertNotNull(shorterPath, "Shorter path (through node3) should exist");

        // Verify the specific paths
        assertTrue(longerPath.contains(node1) && longerPath.contains(node2),
                "Longer path should go through node1 and node2");
        assertTrue(shorterPath.contains(node3),
                "Shorter path should go through node3");
    }

    /**
     * Test case: Complex graph with multiple interconnected nodes.
     */
    @Test
    public void testComplexGraphReachability() {
        // Made a more complex graph with multiple interconnected nodes
        String source = "userInput";
        String nodeA = "controller";
        String nodeB = "validator";
        String nodeC = "service";
        String nodeD = "repository";
        String nodeE = "logger";
        String sink = "database";

        // Add nodes
        graph.markAsSource(source);
        graph.addNode(nodeA);
        graph.addNode(nodeB);
        graph.addNode(nodeC);
        graph.addNode(nodeD);
        graph.addNode(nodeE);
        graph.markAsSink(sink);

        // Add flows - creating a more complex network
        graph.addFlow(source, nodeA);
        graph.addFlow(source, nodeB);
        graph.addFlow(nodeA, nodeC);
        graph.addFlow(nodeA, nodeE);
        graph.addFlow(nodeB, nodeC);
        graph.addFlow(nodeC, nodeD);
        graph.addFlow(nodeC, nodeE);
        graph.addFlow(nodeD, sink);
        graph.addFlow(nodeE, nodeD);

        // Test reachability from source to sink
        assertTrue(graph.pathExists(source, sink),
                "Sink should be reachable from source in the complex graph");

        // Find all paths
        List<List<String>> paths = graph.findAllPaths(source, sink);

        // There should be multiple paths in this complex graph
        assertTrue(paths.size() > 1,
                "There should be multiple paths from source to sink");

        // All paths should start at source and end at sink
        for (List<String> path : paths) {
            assertEquals(source, path.get(0),
                    "Path should start at source");
            assertEquals(sink, path.get(path.size() - 1),
                    "Path should end at sink");
        }

        // Verify specific paths
        // Path: source -> nodeA -> nodeC -> nodeD -> sink
        boolean foundPathACD = paths.stream().anyMatch(path ->
                path.size() == 5 &&
                        path.get(1).equals(nodeA) &&
                        path.get(2).equals(nodeC) &&
                        path.get(3).equals(nodeD));

        // Path: source -> nodeB -> nodeC -> nodeD -> sink
        boolean foundPathBCD = paths.stream().anyMatch(path ->
                path.size() == 5 &&
                        path.get(1).equals(nodeB) &&
                        path.get(2).equals(nodeC) &&
                        path.get(3).equals(nodeD));

        // Path: source -> nodeA -> nodeE -> nodeD -> sink
        boolean foundPathAED = paths.stream().anyMatch(path ->
                path.size() == 5 &&
                        path.get(1).equals(nodeA) &&
                        path.get(2).equals(nodeE) &&
                        path.get(3).equals(nodeD));

        assertTrue(foundPathACD,
                "Path through nodeA -> nodeC -> nodeD should exist");
        assertTrue(foundPathBCD,
                "Path through nodeB -> nodeC -> nodeD should exist");
        assertTrue(foundPathAED,
                "Path through nodeA -> nodeE -> nodeD should exist");
    }
}