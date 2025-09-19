package nz.ac.vuw.ecs.graphflow.analysis;

import nz.ac.vuw.ecs.graphflow.analysis.model.DashboardData;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicInteger;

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

        try (Session session = driver.session()) {
            System.out.println("Getting source nodes...");
            List<String> sourceIds = session.run("MATCH (s:Source) RETURN coalesce(s.id, toString(id(s))) AS id").list(r -> r.get("id").asString());
            System.out.println(" Found " + sourceIds.size() + " source nodes: " + sourceIds);

            // Process each source in parallel to avoid timeouts and memory errors
            System.out.println(" Processing each source for unsafe paths...");
            sourceIds.parallelStream().forEach(sourceId -> {
                try (Session parallelSession = driver.session()) {
                    System.out.println("Processing source: " + sourceId);
                    String query = "MATCH (source) WHERE coalesce(source.id, toString(id(source))) = $sourceId " +
                            "MATCH (sink:Sink) " +
                            "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path " +
                            "WHERE NONE(n IN nodes(path) WHERE n:Sanitiser) " +
                            "RETURN count(path) AS unsafe";

                    System.out.println(" Running path query for source: " + sourceId);
                    Record result = parallelSession.run(query, Map.of("sourceId", sourceId, "maxPathLength", maxPathLength)).single();
                    int unsafeCount = result.get("unsafe").asInt();
                    totalUnsafe.addAndGet(unsafeCount);
                    System.out.println(" Source " + sourceId + " complete: " + unsafeCount + " unsafe paths");
                } catch (Exception e) {
                    System.err.println("Error processing source " + sourceId + ": " + e.getMessage());
                }
            });

            System.out.println("Total unsafe paths found: " + totalUnsafe.get());
            data.setUnsafePaths(totalUnsafe.get());

            // Calculate accurate path length distribution for all unsafe paths (Phase 1)
            System.out.println("Calculating path length distribution for all unsafe paths...");
            Map<Integer, Integer> pathLengthDistribution = calculatePathLengthDistribution(session);
            System.out.println("Path length distribution complete");
            data.setPathLengthDistribution(pathLengthDistribution);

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

    /**
     * Calculate path length distribution for ALL unsafe paths (not limited to sample).
     * This provides accurate data for the path length distribution chart.
     */
    private Map<Integer, Integer> calculatePathLengthDistribution(Session session) {
        System.out.println("Starting path length distribution calculation...");
        String query = "MATCH (source:Source), (sink:Sink) " +
                      "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path " +
                      "WHERE NONE(n IN nodes(path) WHERE n:Sanitiser) " +
                      "WITH length(path) AS pathLength " +
                      "RETURN pathLength, count(*) AS count " +
                      "ORDER BY pathLength";

        Map<Integer, Integer> distribution = new HashMap<>();

        try {
            System.out.println("Executing path length distribution query...");
            List<Record> results = session.run(query, Map.of("maxPathLength", maxPathLength)).list();
            System.out.println("Query execution complete, processing " + results.size() + " result groups");

            for (Record record : results) {
                int pathLength = record.get("pathLength").asInt();
                int count = record.get("count").asInt();
                distribution.put(pathLength, count);
                System.out.println("     Path length " + pathLength + ": " + count + " unsafe paths");
            }

        } catch (Exception e) {
            System.err.println("   Warning: Could not calculate path length distribution: " + e.getMessage());
            // Return empty map on error - frontend will handle gracefully
        }

        return distribution;
    }
}




