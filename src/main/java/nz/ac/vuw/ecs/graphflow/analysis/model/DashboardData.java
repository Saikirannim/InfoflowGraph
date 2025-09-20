package nz.ac.vuw.ecs.graphflow.analysis.model;

import java.util.List;
import java.util.Map;

public class DashboardData { //class for holding data

    private int totalNodes;
    private int totalRelationships;
    private double averageDegree;
    private int sourceCount;
    private int sinkCount;
    private int sanitiserCount;
    private int unsafePaths;
    private int safePaths;

    // Path length distribution for accurate charting (Phase 1 data)
    private Map<Integer, Integer> pathLengthDistribution; // pathLength -> count

    // Vulnerability data
    private Map<String, Object> vulnerabilities;

    // Visualization data for the unsafe path explorer (Phase 2 data - loaded on demand)
    private List<PathVisualization> visualizationPaths;
    private int totalUnsafePathsFound; // Total count before limiting for visualization
    private int visualizationPathsReturned; // Actual count returned (limited for performance)

    @Override
    public String toString(){
        return "--- Analysis Results ---\n" +
                "Total Nodes: " + totalNodes + "\n" +
                "Total Relationships: " + totalRelationships + "\n" +
                "Average Degree: " + String.format("%.1f", averageDegree) + "\n" +
                "Source Nodes: " + sourceCount + "\n" +
                "Sink Nodes: " + sinkCount + "\n" +
                "Sanitiser Nodes: " + sanitiserCount + "\n" +
                "Unsafe Paths: " + unsafePaths + "\n" +
                "Safe Paths: " + safePaths;
    }

   // getters and setters
    public int getTotalNodes(){
        return totalNodes;
    }

    public void setTotalNodes(int nodeCount){
        this.totalNodes = nodeCount;
    }

    public int getTotalRelationships(){
        return totalRelationships;
    }

    public void setTotalRelationships(int totalRelationships){
        this.totalRelationships = totalRelationships;
    }

    public double getAverageDegree(){
        return averageDegree;
    }

    public void setAverageDegree(double averageDegree) {
        this.averageDegree = averageDegree;
    }

    public int getSourceCount() {
        return sourceCount;
    }

    public void setSourceCount(int sourceCount) {
        this.sourceCount = sourceCount;
    }

    public int getSinkCount() {
        return sinkCount;
    }

    public void setSinkCount(int sinkCount) {
        this.sinkCount = sinkCount;
    }

    public int getSanitiserCount() {
        return sanitiserCount;
    }

    public void setSanitiserCount(int sanitiserCount) {
        this.sanitiserCount = sanitiserCount;
    }
    public int getUnsafePaths() {
        return unsafePaths;
    }

    public void setUnsafePaths(int unsafePaths) {
        this.unsafePaths = unsafePaths;
    }

    public int getSafePaths() {
        return safePaths;
    }

    public void setSafePaths(int safePaths) {
        this.safePaths = safePaths;
    }


    // Getters and setters for visualization data
    public List<PathVisualization> getVisualizationPaths() {
        return visualizationPaths;
    }

    public void setVisualizationPaths(List<PathVisualization> visualizationPaths) {
        this.visualizationPaths = visualizationPaths;
        // Update the count when paths are set
        this.visualizationPathsReturned = visualizationPaths != null ? visualizationPaths.size() : 0;
    }

    public int getTotalUnsafePathsFound() {
        return totalUnsafePathsFound;
    }

    public void setTotalUnsafePathsFound(int totalUnsafePathsFound) {
        this.totalUnsafePathsFound = totalUnsafePathsFound;
    }

    public int getVisualizationPathsReturned() {
        return visualizationPathsReturned;
    }

    public void setVisualizationPathsReturned(int visualizationPathsReturned) {
        this.visualizationPathsReturned = visualizationPathsReturned;
    }

    // Getters and setters for path length distribution
    public Map<Integer, Integer> getPathLengthDistribution() {
        return pathLengthDistribution;
    }

    public void setPathLengthDistribution(Map<Integer, Integer> pathLengthDistribution) {
        this.pathLengthDistribution = pathLengthDistribution;
    }

    // Getters and setters for vulnerabilities
    public Map<String, Object> getVulnerabilities() {
        return vulnerabilities;
    }

    public void setVulnerabilities(Map<String, Object> vulnerabilities) {
        this.vulnerabilities = vulnerabilities;
    }

}
