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


        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}