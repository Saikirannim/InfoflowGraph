package nz.ac.vuw.ecs.graphflow.analysis.model;

/**
 * Represents a link/edge in the visualization.
 * This matches the structure expected by D3.js: {source, target}
 */
public class LinkVisualization {
    private String source;
    private String target;

    public LinkVisualization() {}

    public LinkVisualization(String source, String target) {
        this.source = source;
        this.target = target;
    }

    // Getters and setters
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target; }
}