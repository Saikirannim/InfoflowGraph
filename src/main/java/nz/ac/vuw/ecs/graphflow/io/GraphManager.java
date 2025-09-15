package nz.ac.vuw.ecs.graphflow.io;

import org.neo4j.driver.Driver;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import java.io.File;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;
import org.neo4j.driver.*;
import org.neo4j.driver.Record;
import org.neo4j.driver.types.Path;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;


public class GraphManager {

    private final Driver driver;

    public GraphManager(Driver driver){
        this.driver = driver;
    }

    public void setUpDatabase(String graphMLFilename){
        try (Session session = driver.session()){




            System.out.println("--- Preparing Database Setup ---");
            long relsBefore = session.run("MATCH ()-[r]->() RETURN count(r) AS count").single().get("count").asLong();
            System.out.println("Initial relationship count: " + relsBefore);


            System.out.println("Running cleanup command: MATCH (n) DETACH DELETE n...");
            session.run("MATCH (n) DETACH DELETE n");
            long relsAfterCleanup = session.run("MATCH ()-[r]->() RETURN count(r) AS count").single().get("count").asLong();
            System.out.println("Relationship count after cleanup: " + relsAfterCleanup); // This MUST be 0


            System.out.println("\nImporting GraphML file: " + graphMLFilename);
            importGraphML(session, graphMLFilename); // Your existing import method
            long relsAfterImport = session.run("MATCH ()-[r]->() RETURN count(r) AS count").single().get("count").asLong();
            System.out.println("Relationship count after import: " + relsAfterImport); // This SHOULD be 933


            System.out.println("\nAssigning node labels...");
            assignNodeLabels(session); // Your existing label assignment method
            System.out.println("--- Database Setup Complete ---");

            //session.run("MATCH (n) DETACH DELETE n"); // clearing database due to limitation of free neo4j

            //importGraphML(session, graphMLFilename); // importing the new graphml file

            //assignNodeLabels(session); // assigning labels to nodes based on the 'type' property from the GraphML.

        }catch (Exception e) {
            System.err.println("Error importing GraphML: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void importGraphML(Session session, String filename){
        try{
            URL resourceURL = getClass().getClassLoader().getResource(filename);
            if (resourceURL == null) {
                throw new RuntimeException("File not found in test resources: " + filename);
            }
            String fileUrl = "file://" + new File(resourceURL.toURI()).getAbsolutePath();

            session.run("CALL apoc.import.graphml($fileUrl, {storeNodeIds: true})", Map.of("fileUrl", fileUrl));


        } catch (Exception e) {
            throw new RuntimeException("Error importing GraphML: " + e.getMessage(), e);
        }

    }
    // Assigns labels to nodes based on the 'type' property from the GraphML.
    private static void assignNodeLabels(Session session) {

            // Assign :Source label
            session.run("MATCH (n {type: 'Source'}) SET n:Source");

            // Assign :Sink label
            session.run("MATCH (n {type: 'Sink'}) SET n:Sink");

            // Assign :Sanitiser label
            session.run("MATCH (n {type: 'Sanitiser'}) SET n:Sanitiser");

            System.out.println("Node labels have been assigned based on the 'type' property.");

    }


    public void exportUnsafePathsToJson(String outputFileName, int maxPathLength) {
        System.out.println("\n--- Starting JSON export of unsafe paths ---");


        String exportQuery =
                "MATCH (source:Source), (sink:Sink) " +
                        "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path " +
                        "WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) " +
                        "WITH { " +
                        "    nodes: [n IN nodes(path) | {id: elementId(n), color: coalesce(n.color, '#cccccc'), " + // Robust color
                        "        displayName: CASE " +                                                              // Your superior displayName logic
                        "                       WHEN n.type IN ['Source', 'Sink', 'Sanitiser'] " +
                        "                       THEN n.label + ' (' + n.type + ')' " +
                        "                       ELSE coalesce(n.label, 'Node') " +
                        "                     END " +
                        "    }], " +
                        "    links: [r IN relationships(path) | {source: elementId(startNode(r)), target: elementId(endNode(r))}] " +
                        "} AS pathGraph " +
                        "RETURN apoc.convert.toJson(collect(pathGraph)) AS jsonData";

        try (Session session = driver.session()) {
            // Using parameters for flexibility
            Result result = session.run(exportQuery, Map.of("maxPathLength", maxPathLength));

            if (result.hasNext()) {
                String jsonData = result.single().get("jsonData").asString();
                java.nio.file.Path filePath = Paths.get(outputFileName);
                Files.write(filePath, jsonData.getBytes());
                System.out.println("Successfully exported " + outputFileName + " to: " + filePath.toAbsolutePath());
            } else {
                System.out.println("No unsafe paths found to export. An empty JSON file was not created.");
            }
        } catch (IOException e) {
            System.err.println("Failed to write JSON file: " + e.getMessage());
            e.printStackTrace();
        }
    }



}

