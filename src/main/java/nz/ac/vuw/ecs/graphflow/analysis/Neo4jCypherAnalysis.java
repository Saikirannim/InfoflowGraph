package nz.ac.vuw.ecs.graphflow.analysis;

import nz.ac.vuw.ecs.graphflow.analysis.model.DashboardData;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class Neo4jCypherAnalysis {

    private final Driver driver;
    private final int maxPathLength;

    public Neo4jCypherAnalysis(Driver driver, int maxPathLength){ // constructor
        this.driver = driver;
        this.maxPathLength = maxPathLength;
    }


    public DashboardData runFullAnalysis() {
        DashboardData data = new DashboardData();

        AtomicInteger totalUnsafe = new AtomicInteger(0); // thread-safe counters for parallel processing
        AtomicInteger totalSafe = new AtomicInteger(0);

        try (Session session = driver.session()) {
            List<String> sourceIds = session.run("MATCH (s:Source) RETURN elementId(s) AS id").list(r -> r.get("id").asString());

            // Process each source in parallel to avoid timeouts and memory errors
            sourceIds.parallelStream().forEach(sourceId -> {
                try (Session parallelSession = driver.session()) {
                    String query = "MATCH (source) WHERE elementId(source) = $sourceId " +
                            "MATCH (sink:Sink) " +
                            "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path " +
                            "WITH " +
                            "  count(CASE WHEN NONE(n IN nodes(path) WHERE n:Sanitiser) THEN 1 END) AS unsafe, " +
                            "  count(CASE WHEN ANY(n IN nodes(path) WHERE n:Sanitiser) THEN 1 END) AS safe " +
                            "RETURN unsafe, safe";

                    Record result = parallelSession.run(query, Map.of("sourceId", sourceId, "maxPathLength", maxPathLength)).single();
                    totalUnsafe.addAndGet(result.get("unsafe").asInt());
                    totalSafe.addAndGet(result.get("safe").asInt());
                }
            });

            data.setUnsafePaths(totalUnsafe.get());
            data.setSafePaths(totalSafe.get());

            //fast queries to get data for dashboard
            int nodeCount = session.run("MATCH (n) RETURN count(n) AS c").single().get("c").asInt();
            int relationshipCount = session.run("MATCH ()-[r]->() RETURN count(r) AS c").single().get("c").asInt();
            int sourceCount = session.run("MATCH (n:Source) RETURN count(n) AS c").single().get("c").asInt();
            int sinkCount = session.run("MATCH (n:Sink) RETURN count(n) AS c").single().get("c").asInt();
            int sanitiserCount = session.run("MATCH (n:Sanitiser) RETURN count(n) AS c").single().get("c").asInt();

            data.setTotalNodes(nodeCount);
            data.setTotalRelationships(relationshipCount);
            data.setSourceCount(sourceCount);
            data.setSinkCount(sinkCount);
            data.setSanitiserCount(sanitiserCount);

            if (nodeCount > 0) {
                data.setAverageDegree((2.0 * relationshipCount) / nodeCount);
            }
        }
        return data;

    }
}




