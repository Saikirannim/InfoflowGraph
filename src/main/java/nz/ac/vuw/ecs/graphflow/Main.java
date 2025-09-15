package nz.ac.vuw.ecs.graphflow;

import nz.ac.vuw.ecs.graphflow.analysis.Neo4jCypherAnalysis;
import nz.ac.vuw.ecs.graphflow.analysis.model.DashboardData;
import nz.ac.vuw.ecs.graphflow.connection.Connect;
import nz.ac.vuw.ecs.graphflow.io.GraphManager;
import org.neo4j.driver.Driver;

public class Main {
    public static void main(String[] args) {

        final String graphToLoad = "medium_gnp.graphml";
        final int maxPathLength = 7;
        final String outputFile = "visualization.json";

        Driver driver = null;

        try{
            driver = Connect.getDriver(); // connect to the database
            System.out.println("Connection to Neo4j established.");

            GraphManager graphManager = new GraphManager(driver); // load the graph
            graphManager.setUpDatabase(graphToLoad);

            System.out.println("\nStarting vulnerability scan (max path depth: " + maxPathLength + ")...");
            Neo4jCypherAnalysis analysis = new Neo4jCypherAnalysis(driver, maxPathLength);
            DashboardData data = analysis.runFullAnalysis();
            System.out.println("Analysis complete.");

            System.out.println("\n" + data.toString());

            graphManager.exportUnsafePathsToJson(outputFile, maxPathLength);
        } catch (Exception e){
            System.err.println("\nAn error occurred during the process: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // 5. Always close the database connection
            if (driver != null) {
                System.out.println("\nClosing connection.");
                Connect.closeDriver();
            }

        }
    }
}