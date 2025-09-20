package nz.ac.vuw.ecs.graphflow.io;

import nz.ac.vuw.ecs.graphflow.analysis.model.PathVisualization;
import nz.ac.vuw.ecs.graphflow.analysis.model.NodeVisualization;
import nz.ac.vuw.ecs.graphflow.analysis.model.LinkVisualization;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import java.io.File;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.neo4j.driver.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class GraphManager {

    private final Driver driver;

    public GraphManager(Driver driver){
        this.driver = driver;
    }

    public void setUpDatabase(String graphMLFilename){
        try (Session session = driver.session()){
            System.out.println("Setting up database with: " + graphMLFilename);

            session.run("MATCH (n) DETACH DELETE n");
            importGraphML(session, graphMLFilename);
            assignNodeLabels(session);

            System.out.println("Database setup complete");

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
        session.run("MATCH (n {type: 'Source'}) SET n:Source");
        session.run("MATCH (n {type: 'Sink'}) SET n:Sink");
        session.run("MATCH (n {type: 'Sanitiser'}) SET n:Sanitiser");
        System.out.println("Node labels assigned");
    }


    /**
     * Converts structured data from Cypher query into our PathVisualization format.
     * The data comes pre-formatted with coalesce defaults from the Cypher query,
     * matching the same approach as exportUnsafePathsToJson.
     */
    private PathVisualization convertStructuredDataToVisualization(Value pathGraphValue) {
        List<NodeVisualization> nodes = new ArrayList<>();
        List<LinkVisualization> links = new ArrayList<>();

        // Extract nodes from the structured data
        List<Object> nodesList = pathGraphValue.get("nodes").asList();
        for (Object nodeObj : nodesList) {
            Map<String, Object> nodeMap = (Map<String, Object>) nodeObj;

            String id = String.valueOf(nodeMap.get("id"));
            String color = (String) nodeMap.get("color");
            String displayName = (String) nodeMap.get("displayName");
            String nodeType = (String) nodeMap.get("nodeType");

            NodeVisualization nodeViz = new NodeVisualization(id, color, displayName, nodeType);
            nodes.add(nodeViz);
        }

        // Extract links from the structured data
        List<Object> linksList = pathGraphValue.get("links").asList();
        for (Object linkObj : linksList) {
            Map<String, Object> linkMap = (Map<String, Object>) linkObj;

            String sourceId = String.valueOf(linkMap.get("source"));
            String targetId = String.valueOf(linkMap.get("target"));

            LinkVisualization linkViz = new LinkVisualization(sourceId, targetId);
            links.add(linkViz);
        }

        return new PathVisualization(nodes, links);
    }

    /**
     * Get unsafe paths with pagination for scalable visualization.
     * This method efficiently retrieves specific pages of unsafe paths on-demand.
     */
    public List<PathVisualization> getUnsafePathsPaginated(
            int offset, int limit, int maxPathLength, Integer pathLength, String sourceId, String sinkId, String containsNodeId) {

        System.out.println("--- Retrieving paginated unsafe paths ---");
        System.out.println("Pagination: offset=" + offset + ", limit=" + limit);
        System.out.println("Filters: maxPathLength=" + maxPathLength +
                          ", pathLength=" + pathLength +
                          ", sourceId=" + sourceId +
                          ", sinkId=" + sinkId +
                          ", containsNodeId=" + containsNodeId);

        // Build efficient paginated query
        StringBuilder queryBuilder = new StringBuilder();
        queryBuilder.append("MATCH (source:Source), (sink:Sink) ");

        // Add optional filters for source and sink
        if (sourceId != null && !sourceId.trim().isEmpty()) {
            queryBuilder.append("WHERE coalesce(source.id, toString(id(source))) = $sourceId ");
            if (sinkId != null && !sinkId.trim().isEmpty()) {
                queryBuilder.append("AND coalesce(sink.id, toString(id(sink))) = $sinkId ");
            }
        } else if (sinkId != null && !sinkId.trim().isEmpty()) {
            queryBuilder.append("WHERE coalesce(sink.id, toString(id(sink))) = $sinkId ");
        }

        queryBuilder.append("CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path ");
        queryBuilder.append("WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) ");

        // Add path length filter if specified
        if (pathLength != null && pathLength > 0) {
            queryBuilder.append("AND length(path) = $pathLength ");
        }

        // Add containsNodeId filter if specified
        if (containsNodeId != null && !containsNodeId.trim().isEmpty()) {
            queryBuilder.append("AND ANY(node IN nodes(path) WHERE coalesce(node.id, toString(id(node))) = $containsNodeId) ");
        }

        // Use same structured data approach as existing method
        queryBuilder.append("WITH { ");
        queryBuilder.append("    nodes: [n IN nodes(path) | {");
        queryBuilder.append("        id: coalesce(n.id, toString(coalesce(n.id, toString(id(n))))), ");
        queryBuilder.append("        color: coalesce(n.color, '#cccccc'), ");
        queryBuilder.append("        displayName: CASE ");
        queryBuilder.append("                       WHEN n.type IN ['Source', 'Sink', 'Sanitiser'] ");
        queryBuilder.append("                       THEN n.label + ' (' + n.type + ')' ");
        queryBuilder.append("                       ELSE coalesce(n.label, 'Node') ");
        queryBuilder.append("                     END, ");
        queryBuilder.append("        nodeType: coalesce(n.type, '') ");
        queryBuilder.append("    }], ");
        queryBuilder.append("    links: [r IN relationships(path) | {");
        queryBuilder.append("        source: coalesce(startNode(r).id, toString(id(startNode(r)))), ");
        queryBuilder.append("        target: coalesce(endNode(r).id, toString(id(endNode(r))))");
        queryBuilder.append("    }] ");
        queryBuilder.append("} AS pathGraph ");
        queryBuilder.append("RETURN pathGraph ");
        queryBuilder.append("SKIP $offset LIMIT $limit");

        String query = queryBuilder.toString();

        // Prepare parameters
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("maxPathLength", maxPathLength);
        parameters.put("offset", offset);
        parameters.put("limit", limit);
        if (sourceId != null && !sourceId.trim().isEmpty()) {
            parameters.put("sourceId", sourceId);
        }
        if (sinkId != null && !sinkId.trim().isEmpty()) {
            parameters.put("sinkId", sinkId);
        }
        if (pathLength != null && pathLength > 0) {
            parameters.put("pathLength", pathLength);
        }
        if (containsNodeId != null && !containsNodeId.trim().isEmpty()) {
            parameters.put("containsNodeId", containsNodeId);
        }

        List<PathVisualization> pathVisualizations = new ArrayList<>();

        try (Session session = driver.session()) {
            Result result = session.run(query, parameters);

            while (result.hasNext()) {
                Record record = result.next();
                Value pathGraphValue = record.get("pathGraph");

                // Reuse existing conversion method
                PathVisualization pathViz = convertStructuredDataToVisualization(pathGraphValue);
                pathVisualizations.add(pathViz);
            }

            System.out.println("Retrieved " + pathVisualizations.size() + " unsafe paths (page " + (offset/limit) + ")");
            return pathVisualizations;

        } catch (Exception e) {
            System.err.println("Error retrieving paginated unsafe paths: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>(); // Return empty list on error
        }
    }

    /**
     * Get total count of unsafe paths matching the given filters
     */
    public long getUnsafePathsTotalCount(int maxPathLength, Integer pathLength, String sourceId, String sinkId, String containsNodeId) {
        System.out.println("--- Getting total count of unsafe paths ---");

        // Build the same query as pagination but just count results
        StringBuilder queryBuilder = new StringBuilder();
        queryBuilder.append("MATCH (source:Source), (sink:Sink) ");

        // Add optional filters for source and sink
        if (sourceId != null && !sourceId.trim().isEmpty()) {
            queryBuilder.append("WHERE coalesce(source.id, toString(id(source))) = $sourceId ");
            if (sinkId != null && !sinkId.trim().isEmpty()) {
                queryBuilder.append("AND coalesce(sink.id, toString(id(sink))) = $sinkId ");
            }
        } else if (sinkId != null && !sinkId.trim().isEmpty()) {
            queryBuilder.append("WHERE coalesce(sink.id, toString(id(sink))) = $sinkId ");
        }

        queryBuilder.append("CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path ");
        queryBuilder.append("WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) ");

        // Add path length filter if specified
        if (pathLength != null && pathLength > 0) {
            queryBuilder.append("AND length(path) = $pathLength ");
        }

        // Add containsNodeId filter if specified
        if (containsNodeId != null && !containsNodeId.trim().isEmpty()) {
            queryBuilder.append("AND ANY(node IN nodes(path) WHERE coalesce(node.id, toString(id(node))) = $containsNodeId) ");
        }

        queryBuilder.append("RETURN count(path) AS totalCount");

        String query = queryBuilder.toString();

        // Prepare parameters
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("maxPathLength", maxPathLength);
        if (sourceId != null && !sourceId.trim().isEmpty()) {
            parameters.put("sourceId", sourceId);
        }
        if (sinkId != null && !sinkId.trim().isEmpty()) {
            parameters.put("sinkId", sinkId);
        }
        if (pathLength != null && pathLength > 0) {
            parameters.put("pathLength", pathLength);
        }
        if (containsNodeId != null && !containsNodeId.trim().isEmpty()) {
            parameters.put("containsNodeId", containsNodeId);
        }

        try (Session session = driver.session()) {
            Result result = session.run(query, parameters);
            long totalCount = result.single().get("totalCount").asLong();
            System.out.println("Total unsafe paths count: " + totalCount);
            return totalCount;
        } catch (Exception e) {
            System.err.println("Error getting total count: " + e.getMessage());
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * Get all source node IDs for filter dropdown
     */
    public List<String> getAllSourceIds() {
        String query = "MATCH (n:Source) RETURN coalesce(n.id, toString(id(n))) AS id ORDER BY id";
        List<String> sourceIds = new ArrayList<>();

        try (Session session = driver.session()) {
            Result result = session.run(query);
            while (result.hasNext()) {
                Record record = result.next();
                sourceIds.add(record.get("id").asString());
            }
            System.out.println("Found " + sourceIds.size() + " source nodes");
            return sourceIds;
        } catch (Exception e) {
            System.err.println("Error getting source IDs: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /**
     * Get all sink node IDs for filter dropdown
     */
    public List<String> getAllSinkIds() {
        String query = "MATCH (n:Sink) RETURN coalesce(n.id, toString(id(n))) AS id ORDER BY id";
        List<String> sinkIds = new ArrayList<>();

        try (Session session = driver.session()) {
            Result result = session.run(query);
            while (result.hasNext()) {
                Record record = result.next();
                sinkIds.add(record.get("id").asString());
            }
            System.out.println("Found " + sinkIds.size() + " sink nodes");
            return sinkIds;
        } catch (Exception e) {
            System.err.println("Error getting sink IDs: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /**
     * Get top vulnerability nodes for dashboard
     */
    public Map<String, Object> getTopVulnerabilities(int maxPathLength) {
        System.out.println("--- Getting top vulnerability nodes ---");

        Map<String, Object> vulnerabilities = new HashMap<>();

        try (Session session = driver.session()) {
            // Get riskiest source (initiates most unsafe paths)
            String riskiestSourceQuery =
                "MATCH (source:Source), (sink:Sink) " +
                "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path " +
                "WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) " +
                "WITH source, count(path) AS pathCount " +
                "RETURN coalesce(source.id, toString(id(source))) AS id, source.label AS label, pathCount " +
                "ORDER BY pathCount DESC LIMIT 1";

            Result riskiestResult = session.run(riskiestSourceQuery, Map.of("maxPathLength", maxPathLength));
            if (riskiestResult.hasNext()) {
                Record record = riskiestResult.next();
                Map<String, Object> riskiestSource = new HashMap<>();
                riskiestSource.put("id", record.get("id").asString());
                riskiestSource.put("label", record.get("label").asString());
                riskiestSource.put("pathCount", record.get("pathCount").asInt());
                vulnerabilities.put("riskiestSource", riskiestSource);
            }

            // Get most vulnerable sink (terminates most unsafe paths)
            String vulnSinkQuery =
                "MATCH (source:Source), (sink:Sink) " +
                "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path " +
                "WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) " +
                "WITH sink, count(path) AS pathCount " +
                "RETURN coalesce(sink.id, toString(id(sink))) AS id, sink.label AS label, pathCount " +
                "ORDER BY pathCount DESC LIMIT 1";

            Result vulnSinkResult = session.run(vulnSinkQuery, Map.of("maxPathLength", maxPathLength));
            if (vulnSinkResult.hasNext()) {
                Record record = vulnSinkResult.next();
                Map<String, Object> vulnSink = new HashMap<>();
                vulnSink.put("id", record.get("id").asString());
                vulnSink.put("label", record.get("label").asString());
                vulnSink.put("pathCount", record.get("pathCount").asInt());
                vulnerabilities.put("mostVulnerableSink", vulnSink);
            }

            // Get top choke point (appears in most unsafe paths)
            String chokePointQuery =
                "MATCH (source:Source), (sink:Sink) " +
                "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path " +
                "WHERE NONE(sanitiser IN nodes(path) WHERE sanitiser:Sanitiser) " +
                "UNWIND nodes(path) AS node " +
                "WITH node " +
                "WHERE NOT node:Source AND NOT node:Sink AND NOT node:Sanitiser " +
                "WITH node, count(*) AS pathCount " +
                "RETURN coalesce(node.id, toString(id(node))) AS id, node.label AS label, pathCount " +
                "ORDER BY pathCount DESC LIMIT 1";

            Result chokePointResult = session.run(chokePointQuery, Map.of("maxPathLength", maxPathLength));
            if (chokePointResult.hasNext()) {
                Record record = chokePointResult.next();
                Map<String, Object> chokePoint = new HashMap<>();
                chokePoint.put("id", record.get("id").asString());
                chokePoint.put("label", record.get("label").asString());
                chokePoint.put("pathCount", record.get("pathCount").asInt());
                vulnerabilities.put("topChokePoint", chokePoint);
            }

            System.out.println("Top vulnerabilities calculated successfully");
            return vulnerabilities;

        } catch (Exception e) {
            System.err.println("Error getting top vulnerabilities: " + e.getMessage());
            e.printStackTrace();
            return new HashMap<>();
        }
    }

    /**
     * Get paginated safe paths for visualization
     * This method efficiently retrieves specific pages of safe paths on-demand.
     */
    public List<PathVisualization> getSafePathsPaginated(
            int offset, int limit, int maxPathLength, Integer pathLength, String sourceId, String sinkId, String containsNodeId) {

        System.out.println("--- Retrieving paginated safe paths ---");
        System.out.println("Pagination: offset=" + offset + ", limit=" + limit);
        System.out.println("Filters: maxPathLength=" + maxPathLength +
                          ", pathLength=" + pathLength +
                          ", sourceId=" + sourceId +
                          ", sinkId=" + sinkId +
                          ", containsNodeId=" + containsNodeId);

        // Build efficient paginated query
        StringBuilder queryBuilder = new StringBuilder();
        queryBuilder.append("MATCH (source:Source), (sink:Sink) ");

        // Add optional filters for source and sink
        if (sourceId != null && !sourceId.trim().isEmpty()) {
            queryBuilder.append("WHERE coalesce(source.id, toString(id(source))) = $sourceId ");
            if (sinkId != null && !sinkId.trim().isEmpty()) {
                queryBuilder.append("AND coalesce(sink.id, toString(id(sink))) = $sinkId ");
            }
        } else if (sinkId != null && !sinkId.trim().isEmpty()) {
            queryBuilder.append("WHERE coalesce(sink.id, toString(id(sink))) = $sinkId ");
        }

        queryBuilder.append("CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path ");
        queryBuilder.append("WHERE ANY(node IN nodes(path) WHERE node:Sanitiser) ");

        // Add path length filter if specified
        if (pathLength != null && pathLength > 0) {
            queryBuilder.append("AND length(path) = $pathLength ");
        }

        // Add containsNodeId filter if specified
        if (containsNodeId != null && !containsNodeId.trim().isEmpty()) {
            queryBuilder.append("AND ANY(node IN nodes(path) WHERE coalesce(node.id, toString(id(node))) = $containsNodeId) ");
        }

        // Use same structured data approach as existing method
        queryBuilder.append("WITH { ");
        queryBuilder.append("    nodes: [n IN nodes(path) | {");
        queryBuilder.append("        id: coalesce(n.id, toString(coalesce(n.id, toString(id(n))))), ");
        queryBuilder.append("        color: coalesce(n.color, '#cccccc'), ");
        queryBuilder.append("        displayName: CASE ");
        queryBuilder.append("                       WHEN n.type IN ['Source', 'Sink', 'Sanitiser'] ");
        queryBuilder.append("                       THEN n.label + ' (' + n.type + ')' ");
        queryBuilder.append("                       ELSE coalesce(n.label, 'Node') ");
        queryBuilder.append("                     END, ");
        queryBuilder.append("        nodeType: coalesce(n.type, '') ");
        queryBuilder.append("    }], ");
        queryBuilder.append("    links: [r IN relationships(path) | {");
        queryBuilder.append("        source: coalesce(startNode(r).id, toString(id(startNode(r)))), ");
        queryBuilder.append("        target: coalesce(endNode(r).id, toString(id(endNode(r))))");
        queryBuilder.append("    }] ");
        queryBuilder.append("} AS pathGraph ");
        queryBuilder.append("RETURN pathGraph ");
        queryBuilder.append("SKIP $offset LIMIT $limit");

        String query = queryBuilder.toString();

        // Prepare parameters
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("maxPathLength", maxPathLength);
        parameters.put("offset", offset);
        parameters.put("limit", limit);
        if (sourceId != null && !sourceId.trim().isEmpty()) {
            parameters.put("sourceId", sourceId);
        }
        if (sinkId != null && !sinkId.trim().isEmpty()) {
            parameters.put("sinkId", sinkId);
        }
        if (pathLength != null && pathLength > 0) {
            parameters.put("pathLength", pathLength);
        }
        if (containsNodeId != null && !containsNodeId.trim().isEmpty()) {
            parameters.put("containsNodeId", containsNodeId);
        }

        List<PathVisualization> pathVisualizations = new ArrayList<>();

        try (Session session = driver.session()) {
            Result result = session.run(query, parameters);

            while (result.hasNext()) {
                Record record = result.next();
                Value pathGraphValue = record.get("pathGraph");

                // Reuse existing conversion method
                PathVisualization pathViz = convertStructuredDataToVisualization(pathGraphValue);
                pathVisualizations.add(pathViz);
            }

            System.out.println("Retrieved " + pathVisualizations.size() + " safe paths (page " + (offset/limit) + ")");
            return pathVisualizations;

        } catch (Exception e) {
            System.err.println("Error retrieving paginated safe paths: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>(); // Return empty list on error
        }
    }

    /**
     * Get total count of safe paths matching the given filters
     */
    public long getSafePathsTotalCount(int maxPathLength, Integer pathLength, String sourceId, String sinkId, String containsNodeId) {
        System.out.println("--- Getting total count of safe paths ---");

        // Build the same query as pagination but just count results
        StringBuilder queryBuilder = new StringBuilder();
        queryBuilder.append("MATCH (source:Source), (sink:Sink) ");

        // Add optional filters for source and sink
        if (sourceId != null && !sourceId.trim().isEmpty()) {
            queryBuilder.append("WHERE coalesce(source.id, toString(id(source))) = $sourceId ");
            if (sinkId != null && !sinkId.trim().isEmpty()) {
                queryBuilder.append("AND coalesce(sink.id, toString(id(sink))) = $sinkId ");
            }
        } else if (sinkId != null && !sinkId.trim().isEmpty()) {
            queryBuilder.append("WHERE coalesce(sink.id, toString(id(sink))) = $sinkId ");
        }

        queryBuilder.append("CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path ");
        queryBuilder.append("WHERE ANY(node IN nodes(path) WHERE node:Sanitiser) ");

        // Add path length filter if specified
        if (pathLength != null && pathLength > 0) {
            queryBuilder.append("AND length(path) = $pathLength ");
        }

        // Add containsNodeId filter if specified
        if (containsNodeId != null && !containsNodeId.trim().isEmpty()) {
            queryBuilder.append("AND ANY(node IN nodes(path) WHERE coalesce(node.id, toString(id(node))) = $containsNodeId) ");
        }

        queryBuilder.append("RETURN count(path) AS totalCount");

        String query = queryBuilder.toString();

        // Prepare parameters
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("maxPathLength", maxPathLength);
        if (sourceId != null && !sourceId.trim().isEmpty()) {
            parameters.put("sourceId", sourceId);
        }
        if (sinkId != null && !sinkId.trim().isEmpty()) {
            parameters.put("sinkId", sinkId);
        }
        if (pathLength != null && pathLength > 0) {
            parameters.put("pathLength", pathLength);
        }
        if (containsNodeId != null && !containsNodeId.trim().isEmpty()) {
            parameters.put("containsNodeId", containsNodeId);
        }

        try (Session session = driver.session()) {
            Result result = session.run(query, parameters);
            long totalCount = result.single().get("totalCount").asLong();
            System.out.println("Total safe paths count: " + totalCount);
            return totalCount;
        } catch (Exception e) {
            System.err.println("Error getting safe paths total count: " + e.getMessage());
            e.printStackTrace();
            return 0;
        }
    }

}

