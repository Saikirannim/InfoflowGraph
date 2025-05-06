package nz.ac.vuw.ecs.graphflow.model;

import org.neo4j.driver.*;
import org.neo4j.driver.exceptions.Neo4jException;

public class Main {
    public static void main(String[] args) {
        final String dbUri = "bolt://localhost:7687";
        final String dbUser = "neo4j";
        final String dbPassword = "northwind1";

        try (Driver driver = GraphDatabase.driver(dbUri, AuthTokens.basic(dbUser, dbPassword))) {
            // Verifys connection to the database
            driver.verifyConnectivity();
            System.out.println("Connection to Neo4j established successfully!");

            // Checks if database has any content
            try (Session session = driver.session()) {
                // Checks for nodes
                Result nodeResult = session.run("MATCH (n) RETURN count(n) as nodeCount");
                int nodeCount = nodeResult.single().get("nodeCount").asInt();

                // Checks for relationships
                Result relResult = session.run("MATCH ()-[r]->() RETURN count(r) as relCount");
                int relCount = relResult.single().get("relCount").asInt();

                if (nodeCount == 0) {
                    System.out.println("Database is empty - no nodes found.");
                } else {
                    System.out.println("Database contains: " + nodeCount + " nodes and " +
                            relCount + " relationships.");

                    // Check for any Component nodes (our data model)
                    Result compResult = session.run("MATCH (n:Component) RETURN count(n) as compCount");
                    int compCount = compResult.single().get("compCount").asInt();

                    if (compCount > 0) {
                        System.out.println("Found " + compCount + " Component nodes.");

                        // Sample of node names (limit to 5)
                        Result nameResult = session.run(
                                "MATCH (n:Component) RETURN n.name AS name LIMIT 5");
                        System.out.println("Sample nodes: ");
                        while (nameResult.hasNext()) {
                            String name = nameResult.next().get("name").asString();
                            System.out.println("- " + name);
                        }
                    } else {
                        System.out.println("No Component nodes found.");
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}