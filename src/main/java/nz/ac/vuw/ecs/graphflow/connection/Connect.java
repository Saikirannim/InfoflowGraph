package nz.ac.vuw.ecs.graphflow.connection;

import org.neo4j.driver.*;

public class Connect {
    private static final String URI = "bolt://localhost:7687";
    private static final String USERNAME = "neo4j";
    private static final String PASSWORD = "northwind1";

    private static Driver driver = null;

    public static Driver getDriver(){
        if(driver == null){
            driver = GraphDatabase.driver(URI, AuthTokens.basic(USERNAME, PASSWORD));
        }
        return driver;
    }

    public static void closeDriver(){
        driver.close();
    }

}
