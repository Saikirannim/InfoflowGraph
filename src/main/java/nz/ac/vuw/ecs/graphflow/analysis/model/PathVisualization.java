package nz.ac.vuw.ecs.graphflow.analysis.model;

import java.util.List;

/**
 * Represents a single unsafe path for visualization purposes.
 * This matches the structure expected by the D3.js frontend: {nodes: [...], links: [...]}
 */
public class PathVisualization {
    private List<NodeVisualization> nodes;
    private List<LinkVisualization> links;
    private int pathLength;
    private String sourceNodeId;
    private String sinkNodeId;

    public PathVisualization() {}

    public PathVisualization(List<NodeVisualization> nodes, List<LinkVisualization> links) {
        this.nodes = nodes;
        this.links = links;
        this.pathLength = nodes != null ? nodes.size() : 0;
        // Set source and sink IDs from first and last nodes
        if (nodes != null && !nodes.isEmpty()) {
            this.sourceNodeId = nodes.get(0).getId();
            this.sinkNodeId = nodes.get(nodes.size() - 1).getId();
        }
    }

    // Getters and setters
    public List<NodeVisualization> getNodes() { return nodes; }
    public void setNodes(List<NodeVisualization> nodes) { this.nodes = nodes; }

    public List<LinkVisualization> getLinks() { return links; }
    public void setLinks(List<LinkVisualization> links) { this.links = links; }

    public int getPathLength() { return pathLength; }
    public void setPathLength(int pathLength) { this.pathLength = pathLength; }

    public String getSourceNodeId() { return sourceNodeId; }
    public void setSourceNodeId(String sourceNodeId) { this.sourceNodeId = sourceNodeId; }

    public String getSinkNodeId() { return sinkNodeId; }
    public void setSinkNodeId(String sinkNodeId) { this.sinkNodeId = sinkNodeId; }
}