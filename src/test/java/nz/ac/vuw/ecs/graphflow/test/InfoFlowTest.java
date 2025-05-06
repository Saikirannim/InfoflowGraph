package nz.ac.vuw.ecs.graphflow.test;
import nz.ac.vuw.ecs.graphflow.model.InfoFlowGraph;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * test case for information flow analysis with a single edge path.
 * This tests basic reachability between a source and sink connected by a direct edge.
 */
public class InfoFlowTest {

    private InfoFlowGraph graph;

    @BeforeEach
    public void setUp() {
        graph = new InfoFlowGraph();
    }

    /**
     * Test case: Simple reachability with a path consisting of one edge only.
     * Source -> Sink
     */
    @Test
    public void testDirectPathReachability() {
        // Setup: Create a graph with a source and sink connected directly
        String source = "userInput";
        String sink = "databaseWrite";

        graph.markAsSource(source);
        graph.markAsSink(sink);
        graph.addFlow(source, sink);

        // Assertions to verify the graph structure
        assertTrue(graph.getSources().contains(source),
                "Source node should be marked as a source");
        assertTrue(graph.getSinks().contains(sink),
                "Sink node should be marked as a sink");
        assertTrue(graph.getAllNodes().contains(source),
                "Source node should be in the graph");
        assertTrue(graph.getAllNodes().contains(sink),
                "Sink node should be in the graph");
        assertEquals(2, graph.getAllNodes().size(),
                "Graph should contain exactly 2 nodes");

        // Assert that the source has the sink as an adjacent node
        assertTrue(graph.getAdjacentNodes(source).contains(sink),
                "Sink should be adjacent to source");
        assertEquals(1, graph.getAdjacentNodes(source).size(),
                "Source should have exactly 1 adjacent node");

        // Test direct path reachability
        boolean directlyReachable = graph.directPathExists(source, sink);
        assertTrue(directlyReachable,
                "Sink should be directly reachable from source");

        // Verify no path exists in the reverse direction
        boolean reversePathExists = graph.directPathExists(sink, source);
        assertFalse(reversePathExists,
                "Source should not be directly reachable from sink");
    }

    /**
     * Test case: Non-existent path between unconnected nodes.
     */
    @Test
    public void testNonExistentPath() {
        // Setup: Create nodes that are not connected
        String source = "userInput";
        String unconnectedNode = "loggingSystem";

        graph.markAsSource(source);
        graph.addNode(unconnectedNode);

        // Test direct path reachability
        boolean directlyReachable = graph.directPathExists(source, unconnectedNode);
        assertFalse(directlyReachable,
                "Unconnected node should not be directly reachable from source");
    }

    /**
     * Test case: Multiple sources to same sink.
     */
    @Test
    public void testMultipleSourcesToSink() {
        // Setup: Create multiple sources connected to the same sink
        String source1 = "userInput";
        String source2 = "apiInput";
        String sink = "databaseWrite";

        graph.markAsSource(source1);
        graph.markAsSource(source2);
        graph.markAsSink(sink);

        graph.addFlow(source1, sink);
        graph.addFlow(source2, sink);

        // Verify both sources are marked correctly
        assertEquals(2, graph.getSources().size(),
                "Graph should have 2 sources");
        assertTrue(graph.getSources().contains(source1),
                "Source1 should be marked as a source");
        assertTrue(graph.getSources().contains(source2),
                "Source2 should be marked as a source");

        // Test direct path reachability from both sources
        assertTrue(graph.directPathExists(source1, sink),
                "Sink should be directly reachable from source1");
        assertTrue(graph.directPathExists(source2, sink),
                "Sink should be directly reachable from source2");
    }
}