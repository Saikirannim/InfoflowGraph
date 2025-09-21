package nz.ac.vuw.ecs.modelgraph;

import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.nio.Attribute;
import org.jgrapht.nio.AttributeType;
import org.jgrapht.nio.DefaultAttribute;
import org.jgrapht.nio.graphml.GraphMLImporter;
import org.jgrapht.nio.graphml.GraphMLExporter;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

/**
 * A class to import a GraphML file, randomly assign a specified number of node types
 * (Source, Sink, Sanitiser), add labels, and then export the modified graph.
 */
public class GraphProcessor {

    private final int numSources;
    private final int numSinks;
    private final int numSanitisers;
    private static final Random random = new Random();

    //Nested Classes for Graph Structure

    public enum NodeType {
        SOURCE("Source"), SINK("Sink"), SANITISER("Sanitiser"), INTERNAL("Internal");
        private final String stringValue;
        NodeType(String stringValue) { this.stringValue = stringValue; }
        @Override public String toString() { return this.stringValue; }
    }

    public static class SystemLevelNodes {
        public final String originalId; // Keep the original ID from the file
        public String label;
        public NodeType type = NodeType.INTERNAL;

        public SystemLevelNodes(String originalId) { this.originalId = originalId; this.label = "node-" + originalId; }
        public String getId() { return originalId; }
        public String getLabel() { return label; }
        public NodeType getType() { return type; }
        @Override public int hashCode() { return Objects.hash(originalId); }
        @Override public boolean equals(Object obj) { return obj instanceof SystemLevelNodes other && this.originalId.equals(other.originalId); }
    }

    //Label Pools for Node Naming

    private static final List<String> SOURCE_LABELS = List.of(
            "api-gateway", "user-input-form", "query-param-reader", "file-upload-handler", "message-queue-consumer", "graphql-resolver",
            "websocket-listener", "http-request-parser", "config-file-loader", "env-variable-reader", "public-api-endpoint",
            "user-login-form", "mobile-client-request", "partner-system-webhook", "cli-tool-input", "scheduled-job-trigger",
            "iot-device-stream", "oauth-callback-handler", "admin-dashboard-action", "internal-monitoring-alert"
    );
    private static final List<String> SINK_LABELS = List.of(
            "db-query-executor", "html-template-engine", "http-response-writer", "system-command-shell", "file-logger",
            "smtp-email-sender", "external-api-client", "user-session-manager", "reflection-api-service", "filesystem-writer",
            "user-data-store", "audit-log-writer", "billing-system-api", "metrics-dashboard-updater", "payment-gateway-executor",
            "push-notification-service", "elasticsearch-indexer", "data-warehouse-etl", "filesystem-archiver", "transaction-outbox"
    );
    private static final List<String> SANITISER_LABELS = List.of(
            "input-validator", "sql-param-binder", "html-escaper", "jwt-token-verifier", "regex-filter", "output-encoder",
            "data-masking-service", "permission-checker", "url-redirect-validator", "type-caster", "request-throttler",
            "csrf-token-validator", "json-schema-validator", "rbac-authorizer", "pii-scrubber", "sql-injection-filter",
            "xss-sanitiser", "oauth-scope-checker", "rate-limiter", "secrets-vault-validator"
    );
    private static final List<String> INTERNAL_LABELS = List.of(
            "user-controller", "auth-service", "product-repository", "order-processor", "cache-manager", "json-serializer",
            "business-logic-facade", "event-handler", "data-access-object", "data-transfer-object", "shared-logging-service",
            "authentication-service", "api-gateway-router", "service-registry", "event-broker", "user-profile-service",
            "inventory-management-service", "payment-processing-worker", "shipping-calculator-engine", "email-notification-dispatcher"
    );

    public GraphProcessor(int numSources, int numSinks, int numSanitisers) {
        this.numSources = numSources;
        this.numSinks = numSinks;
        this.numSanitisers = numSanitisers;
    }

    /**
     * Imports a GraphML file, processes it by assigning types and labels, and returns the new graph.
     * @param filePath The path to the input GraphML file.
     * @return The processed graph.
     */
    public Graph<SystemLevelNodes, DefaultEdge> importAndProcessGraph(String filePath) {
        try {
            //Import the graph structure with simple String vertices
            Graph<String, DefaultEdge> importedGraph = new DefaultDirectedGraph<>(DefaultEdge.class);
            GraphMLImporter<String, DefaultEdge> importer = new GraphMLImporter<>();
            importer.setVertexFactory(id -> id);
            importer.importGraph(importedGraph, new File(filePath));

            //Create the new graph that will hold our custom SystemLevelNodes objects.
            Graph<SystemLevelNodes, DefaultEdge> processedGraph = new DefaultDirectedGraph<>(DefaultEdge.class);
            Map<String, SystemLevelNodes> nodeMap = new HashMap<>();

            //Convert String nodes to SystemLevelNodes, populating the new graph.
            for (String nodeId : importedGraph.vertexSet()) {
                SystemLevelNodes newNode = new SystemLevelNodes(nodeId);
                nodeMap.put(nodeId, newNode);
                processedGraph.addVertex(newNode);
            }

            //Recreate the edges in the new graph with our custom node objects.
            for (DefaultEdge edge : importedGraph.edgeSet()) {
                String sourceId = importedGraph.getEdgeSource(edge);
                String targetId = importedGraph.getEdgeTarget(edge);
                processedGraph.addEdge(nodeMap.get(sourceId), nodeMap.get(targetId));
            }

            // --- Node Type Assignment (Purely Random) ---
            System.out.println("Assigning roles randomly...");
            List<SystemLevelNodes> allNodes = new ArrayList<>(processedGraph.vertexSet());
            Collections.shuffle(allNodes);

            if (numSources + numSinks + numSanitisers > allNodes.size()) {
                throw new IllegalArgumentException("The total number of specified roles exceeds the total number of nodes.");
            }

            int nodeCounter = 0;
            for (int i = 0; i < numSources; i++) allNodes.get(nodeCounter++).type = NodeType.SOURCE;
            for (int i = 0; i < numSinks; i++) allNodes.get(nodeCounter++).type = NodeType.SINK;
            for (int i = 0; i < numSanitisers; i++) allNodes.get(nodeCounter++).type = NodeType.SANITISER;
            System.out.println("Randomly assigned " + nodeCounter + " roles.");


            //Assign labels to all nodes based on their final, assigned type.
            for (SystemLevelNodes node : allNodes) {
                switch (node.type) {
                    case SOURCE -> node.label = getRandomLabel(SOURCE_LABELS) + "-" + node.originalId;
                    case SINK -> node.label = getRandomLabel(SINK_LABELS) + "-" + node.originalId;
                    case SANITISER -> node.label = getRandomLabel(SANITISER_LABELS) + "-" + node.originalId;
                    case INTERNAL -> node.label = getRandomLabel(INTERNAL_LABELS) + "-" + node.originalId;
                }
            }
            System.out.println("Assigned labels to all " + allNodes.size() + " nodes.");

            return processedGraph;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Exports the processed graph with its attributes to a GraphML file.
     * @param graph The graph to export.
     * @param filename The name of the file to save.
     * @throws IOException If an I/O error occurs.
     */
    public static void exportGraph(Graph<SystemLevelNodes, DefaultEdge> graph, String filename) throws IOException {
        GraphMLExporter<SystemLevelNodes, DefaultEdge> exporter = new GraphMLExporter<>();
        exporter.setVertexIdProvider(SystemLevelNodes::getId);
        exporter.registerAttribute("label", GraphMLExporter.AttributeCategory.NODE, AttributeType.STRING);
        exporter.registerAttribute("type", GraphMLExporter.AttributeCategory.NODE, AttributeType.STRING);
        exporter.setVertexAttributeProvider(v -> {
            Map<String, Attribute> map = new LinkedHashMap<>();
            map.put("label", DefaultAttribute.createAttribute(v.getLabel()));
            map.put("type", DefaultAttribute.createAttribute(v.getType().toString()));
            return map;
        });
        try (FileWriter writer = new FileWriter(filename)) {
            exporter.exportGraph(graph, writer);
            System.out.println("\nSuccessfully exported graph to " + filename);
        }
    }

    private static String getRandomLabel(List<String> labelPool) {
        return labelPool.get(random.nextInt(labelPool.size()));
    }

    /**
     * Main method to demonstrate the functionality.
     */
    public static void main(String[] args) {
        // --- Configuration ---
        String inputFile = "weka.graphml"; //input file
        String exportFile = "modeled_weka.graphml"; // The output file

        // Specify the total number of roles to assign randomly
        int sourcesCount = 76;
        int sinksCount = 89;
        int sanitisersCount = 99;

        System.out.printf("--- Processing Graph from: %s ---%n", inputFile);
        System.out.printf("Randomly assigning %d Source(s), %d Sink(s), and %d Sanitiser(s).%n%n",
                sourcesCount, sinksCount, sanitisersCount);


        try {
            GraphProcessor processor = new GraphProcessor(sourcesCount, sinksCount, sanitisersCount);
            Graph<SystemLevelNodes, DefaultEdge> processedGraph = processor.importAndProcessGraph(inputFile);

            if (processedGraph != null) {
                exportGraph(processedGraph, exportFile);

                System.out.println("\nGraph Details:");
                System.out.println("  - Number of nodes: " + processedGraph.vertexSet().size());
                System.out.println("  - Number of edges: " + processedGraph.edgeSet().size());
            } else {
                System.out.println("Graph processing failed.");
            }

        } catch (IOException e) {
            System.err.println("Error during file operation: " + e.getMessage());
            e.printStackTrace();
        } catch (IllegalArgumentException e) {
            System.err.println("Configuration error: " + e.getMessage());
        }
    }
}


