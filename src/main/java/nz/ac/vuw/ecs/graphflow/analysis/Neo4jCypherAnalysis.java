package nz.ac.vuw.ecs.graphflow.analysis;

import nz.ac.vuw.ecs.graphflow.analysis.model.DashboardData;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ConcurrentHashMap;

public class Neo4jCypherAnalysis {

    private final Driver driver;
    private final int maxPathLength;

    public Neo4jCypherAnalysis(Driver driver, int maxPathLength){ // constructor
        this.driver = driver;
        this.maxPathLength = maxPathLength;
    }


    public DashboardData runFullAnalysis() {
        System.out.println("Starting full analysis...");
        DashboardData data = new DashboardData();

        AtomicInteger totalUnsafe = new AtomicInteger(0); // thread-safe counter for parallel processing
        AtomicInteger totalSafe = new AtomicInteger(0); // thread-safe counter for safe paths
        ConcurrentHashMap<Integer, AtomicInteger> pathLengthDistribution = new ConcurrentHashMap<>(); // thread-safe map for path length distribution

        try (Session session = driver.session()) {
            System.out.println("Getting source nodes...");
            List<String> sourceIds = session.run("MATCH (s:Source) RETURN coalesce(s.id, toString(id(s))) AS id").list(r -> r.get("id").asString());
            System.out.println(" Found " + sourceIds.size() + " source nodes: " + sourceIds);

            // Process each source in parallel to avoid timeouts and memory errors
            System.out.println(" Processing each source for unsafe and safe paths...");
            sourceIds.parallelStream().forEach(sourceId -> {
                try (Session parallelSession = driver.session()) {
                    System.out.println("Processing source: " + sourceId);
                    String query = "MATCH (source) WHERE coalesce(source.id, toString(id(source))) = $sourceId " +
                            "MATCH (sink:Sink) " +
                            "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path " +
                            "WITH path, " +
                            "CASE WHEN NONE(n IN nodes(path) WHERE n:Sanitiser) THEN 'unsafe' ELSE 'safe' END AS pathType, " +
                            "length(path) AS pathLength " +
                            "RETURN " +
                            "count(CASE WHEN pathType = 'unsafe' THEN 1 END) AS unsafe, " +
                            "count(CASE WHEN pathType = 'safe' THEN 1 END) AS safe, " +
                            "collect(CASE WHEN pathType = 'unsafe' THEN pathLength END) AS unsafePathLengths";

                    System.out.println(" Running path query for source: " + sourceId);
                    Record result = parallelSession.run(query, Map.of("sourceId", sourceId, "maxPathLength", maxPathLength)).single();
                    int unsafeCount = result.get("unsafe").asInt();
                    int safeCount = result.get("safe").asInt();
                    List<Object> unsafePathLengths = result.get("unsafePathLengths").asList();

                    totalUnsafe.addAndGet(unsafeCount);
                    totalSafe.addAndGet(safeCount);

                    // Update path length distribution
                    for (Object lengthObj : unsafePathLengths) {
                        if (lengthObj != null) {
                            int length = ((Number) lengthObj).intValue();
                            pathLengthDistribution.computeIfAbsent(length, k -> new AtomicInteger(0)).incrementAndGet();
                        }
                    }

                    System.out.println(" Source " + sourceId + " complete: " + unsafeCount + " unsafe paths, " + safeCount + " safe paths");
                } catch (Exception e) {
                    System.err.println("Error processing source " + sourceId + ": " + e.getMessage());
                }
            });

            System.out.println("Total unsafe paths found: " + totalUnsafe.get());
            System.out.println("Total safe paths found: " + totalSafe.get());
            data.setUnsafePaths(totalUnsafe.get());
            data.setSafePaths(totalSafe.get());

            // Convert path length distribution to regular map
            Map<Integer, Integer> finalPathLengthDistribution = new HashMap<>();
            pathLengthDistribution.forEach((length, count) -> finalPathLengthDistribution.put(length, count.get()));
            System.out.println("Path length distribution complete");
            data.setPathLengthDistribution(finalPathLengthDistribution);

            //fast queries to get data for dashboard
            System.out.println(" Getting basic graph metrics...");
            int nodeCount = session.run("MATCH (n) RETURN count(n) AS c").single().get("c").asInt();
            int relationshipCount = session.run("MATCH ()-[r]->() RETURN count(r) AS c").single().get("c").asInt();
            int sourceCount = session.run("MATCH (n:Source) RETURN count(n) AS c").single().get("c").asInt();
            int sinkCount = session.run("MATCH (n:Sink) RETURN count(n) AS c").single().get("c").asInt();
            int sanitiserCount = session.run("MATCH (n:Sanitiser) RETURN count(n) AS c").single().get("c").asInt();
            System.out.println("Basic metrics complete");

            data.setTotalNodes(nodeCount);
            data.setTotalRelationships(relationshipCount);
            data.setSourceCount(sourceCount);
            data.setSinkCount(sinkCount);
            data.setSanitiserCount(sanitiserCount);

            if (nodeCount > 0) {
                data.setAverageDegree((2.0 * relationshipCount) / nodeCount);
            }
            System.out.println("Full analysis complete!");
        } catch (Exception e) {
            System.err.println("Error during analysis: " + e.getMessage());
            e.printStackTrace();
        }
        return data;

    }

}




