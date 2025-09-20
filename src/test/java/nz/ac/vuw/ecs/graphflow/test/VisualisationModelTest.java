package nz.ac.vuw.ecs.graphflow.test;

import nz.ac.vuw.ecs.graphflow.analysis.model.PathVisualization;
import nz.ac.vuw.ecs.graphflow.analysis.model.NodeVisualization;
import nz.ac.vuw.ecs.graphflow.analysis.model.LinkVisualization;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * tests for visualization model classes
 */
public class VisualisationModelTest {

    @Test
    @DisplayName("Test NodeVisualization constructors")
    public void testNodeVisualizationConstructors() {
        NodeVisualization node1 = new NodeVisualization();
        assertNull(node1.getId());
        assertNull(node1.getColor());
        assertNull(node1.getDisplayName());
        assertNull(node1.getNodeType());

        NodeVisualization node2 = new NodeVisualization("n0", "#ff0000", "Source");
        assertEquals("n0", node2.getId());
        assertEquals("#ff0000", node2.getColor());
        assertEquals("Source", node2.getDisplayName());
        assertNull(node2.getNodeType());

        NodeVisualization node3 = new NodeVisualization("n0", "#ff0000", "Source", "Source");
        assertEquals("Source", node3.getNodeType());

        NodeVisualization node4 = new NodeVisualization("n1", null, "Test");
        assertEquals("#cccccc", node4.getColor());
    }

    @Test
    @DisplayName("Test NodeVisualization getters and setters")
    public void testNodeVisualizationGettersSetters() {
        NodeVisualization node = new NodeVisualization();

        node.setId("n2");
        assertEquals("n2", node.getId());

        node.setColor("#00ff00");
        assertEquals("#00ff00", node.getColor());

        node.setDisplayName("Test Node");
        assertEquals("Test Node", node.getDisplayName());

        node.setNodeType("Sink");
        assertEquals("Sink", node.getNodeType());
    }

    @Test
    @DisplayName("Test LinkVisualization")
    public void testLinkVisualization() {
        LinkVisualization link1 = new LinkVisualization();
        assertNull(link1.getSource());
        assertNull(link1.getTarget());

        LinkVisualization link2 = new LinkVisualization("n0", "n1");
        assertEquals("n0", link2.getSource());
        assertEquals("n1", link2.getTarget());

        link1.setSource("n2");
        link1.setTarget("n3");
        assertEquals("n2", link1.getSource());
        assertEquals("n3", link1.getTarget());
    }

    @Test
    @DisplayName("Test PathVisualization default constructor")
    public void testPathVisualizationDefault() {
        PathVisualization path = new PathVisualization();

        assertNull(path.getNodes());
        assertNull(path.getLinks());
        assertEquals(0, path.getPathLength());
        assertNull(path.getSourceNodeId());
        assertNull(path.getSinkNodeId());
    }

    @Test
    @DisplayName("Test PathVisualization with nodes")
    public void testPathVisualizationWithNodes() {
        List<NodeVisualization> nodes = Arrays.asList(
                new NodeVisualization("n0", "#ff0000", "Source"),
                new NodeVisualization("n1", "#cccccc", "Intermediate"),
                new NodeVisualization("n3", "#00ff00", "Sink")
        );

        List<LinkVisualization> links = Arrays.asList(
                new LinkVisualization("n0", "n1"),
                new LinkVisualization("n1", "n3")
        );

        PathVisualization path = new PathVisualization(nodes, links);

        assertEquals(nodes, path.getNodes());
        assertEquals(links, path.getLinks());
        assertEquals(3, path.getPathLength());
        assertEquals("n0", path.getSourceNodeId());
        assertEquals("n3", path.getSinkNodeId());
    }

    @Test
    @DisplayName("Test PathVisualization edge cases")
    public void testPathVisualizationEdgeCases() {
        PathVisualization pathNull = new PathVisualization(null, new ArrayList<>());
        assertNull(pathNull.getNodes());
        assertEquals(0, pathNull.getPathLength());
        assertNull(pathNull.getSourceNodeId());
        assertNull(pathNull.getSinkNodeId());

        List<NodeVisualization> emptyNodes = new ArrayList<>();
        PathVisualization pathEmpty = new PathVisualization(emptyNodes, new ArrayList<>());
        assertEquals(0, pathEmpty.getPathLength());
        assertNull(pathEmpty.getSourceNodeId());
        assertNull(pathEmpty.getSinkNodeId());

        List<NodeVisualization> singleNode = Arrays.asList(new NodeVisualization("n0", "#ff0000", "Only"));
        PathVisualization pathSingle = new PathVisualization(singleNode, new ArrayList<>());
        assertEquals(1, pathSingle.getPathLength());
        assertEquals("n0", pathSingle.getSourceNodeId());
        assertEquals("n0", pathSingle.getSinkNodeId());
    }

    @Test
    @DisplayName("Test PathVisualization setters")
    public void testPathVisualizationSetters() {
        PathVisualization path = new PathVisualization();

        List<NodeVisualization> nodes = Arrays.asList(new NodeVisualization("n0", "#ff0000", "Test"));
        path.setNodes(nodes);
        assertEquals(nodes, path.getNodes());

        List<LinkVisualization> links = Arrays.asList(new LinkVisualization("n0", "n1"));
        path.setLinks(links);
        assertEquals(links, path.getLinks());

        path.setPathLength(5);
        assertEquals(5, path.getPathLength());

        path.setSourceNodeId("source1");
        assertEquals("source1", path.getSourceNodeId());

        path.setSinkNodeId("sink1");
        assertEquals("sink1", path.getSinkNodeId());
    }
}