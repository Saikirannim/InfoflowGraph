package nz.ac.vuw.ecs.graphflow.analysis.model;

public class DashboardData { //class for holding data

    private int totalNodes;
    private int totalRelationships;
    private double averageDegree;
    private int sourceCount;
    private int sinkCount;
    private int sanitiserCount;
    private int unsafePaths;
    private int safePaths;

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




}
