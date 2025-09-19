package nz.ac.vuw.ecs.graphflow.analysis.model;

/**
 * Represents a node in the visualization.
 * This matches the structure expected by D3.js: {id, color, displayName}
 */
public class NodeVisualization {
    private String id;
    private String color;
    private String displayName;
    private String nodeType; // SOURCE, SINK, or null for intermediate nodes

    public NodeVisualization() {}

    public NodeVisualization(String id, String color, String displayName) {
        this.id = id;
        this.color = color != null ? color : "#cccccc"; // Default gray color
        this.displayName = displayName;
    }

    public NodeVisualization(String id, String color, String displayName, String nodeType) {
        this(id, color, displayName);
        this.nodeType = nodeType;
    }

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getNodeType() { return nodeType; }
    public void setNodeType(String nodeType) { this.nodeType = nodeType; }
}