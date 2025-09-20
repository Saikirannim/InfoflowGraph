package nz.ac.vuw.ecs.graphflow.test;

import nz.ac.vuw.ecs.graphflow.connection.Connect;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Session;

import static org.junit.jupiter.api.Assertions.*;

/**
 * tests for Connect class
 */
public class ConnectTest {

    @Test
    @DisplayName("Test getDriver returns working driver")
    public void testGetDriver() {
        Driver driver = Connect.getDriver();
        assertNotNull(driver);

        try (Session session = driver.session()) {
            int result = session.run("RETURN 1 AS test").single().get("test").asInt();
            assertEquals(1, result);
        }
    }

    @Test
    @DisplayName("Test driver singleton behavior")
    public void testDriverSingleton() {
        Driver driver1 = Connect.getDriver();
        Driver driver2 = Connect.getDriver();
        assertSame(driver1, driver2);
    }

    @AfterAll
    public static void close() {
        Connect.closeDriver();
    }
}