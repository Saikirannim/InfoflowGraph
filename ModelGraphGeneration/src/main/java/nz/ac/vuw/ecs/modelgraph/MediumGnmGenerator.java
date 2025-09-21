package nz.ac.vuw.ecs.modelgraph;

import org.jgrapht.Graph;
import org.jgrapht.generate.GnmRandomGraphGenerator;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.nio.Attribute;
import org.jgrapht.nio.AttributeType;
import org.jgrapht.nio.DefaultAttribute;
import org.jgrapht.nio.graphml.GraphMLExporter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public class MediumGnmGenerator {

    public enum NodeType {
        SOURCE("Source"),
        SINK("Sink"),
        SANITISER("Sanitiser"),
        INTERNAL("Internal");

        private final String stringValue;

        // Constructor for the enum
        NodeType(String stringValue) {
            this.stringValue = stringValue;
        }

        // Override toString() to return the custom string value
        @Override
        public String toString() {
            return this.stringValue;
        }
    }
    public static class SystemLevelNodes {
        public final int id; public String label; public NodeType type = NodeType.INTERNAL;
        public SystemLevelNodes(int id) { this.id = id; this.label = "node-" + id; }
        public String getId() { return "n" + id; } public String getLabel() { return label; }
        public NodeType getType() { return type; }
        @Override public int hashCode() { return Objects.hash(id); }
        @Override public boolean equals(Object obj) { return obj instanceof SystemLevelNodes other && this.id == other.id; }
    }

    private static final List<String> SOURCE_LABELS = List.of(
            "api-gateway",
            "user-input-form",
            "query-param-reader",
            "file-upload-handler",
            "message-queue-consumer",
            "graphql-resolver",
            "websocket-listener",
            "http-request-parser",
            "config-file-loader",
            "env-variable-reader",
            "public-api-endpoint",
            "user-login-form",
            "mobile-client-request",
            "partner-system-webhook",
            "cli-tool-input",
            "scheduled-job-trigger",
            "iot-device-stream",
            "oauth-callback-handler",
            "admin-dashboard-action",
            "internal-monitoring-alert"
    );

    private static final List<String> SINK_LABELS = List.of(
            "db-query-executor",
            "html-template-engine",
            "http-response-writer",
            "system-command-shell",
            "file-logger",
            "smtp-email-sender",
            "external-api-client",
            "user-session-manager",
            "reflection-api-service",
            "filesystem-writer",
            "user-data-store",
            "audit-log-writer",
            "billing-system-api",
            "metrics-dashboard-updater",
            "payment-gateway-executor",
            "push-notification-service",
            "elasticsearch-indexer",
            "data-warehouse-etl",
            "filesystem-archiver",
            "transaction-outbox"
    );

    private static final List<String> SANITISER_LABELS = List.of(
            "input-validator",
            "sql-param-binder",
            "html-escaper",
            "jwt-token-verifier",
            "regex-filter",
            "output-encoder",
            "data-masking-service",
            "permission-checker",
            "url-redirect-validator",
            "type-caster",
            "request-throttler",
            "csrf-token-validator",
            "json-schema-validator",
            "rbac-authorizer",
            "pii-scrubber",
            "sql-injection-filter",
            "xss-sanitiser",
            "oauth-scope-checker",
            "rate-limiter",
            "secrets-vault-validator"
    );

    private static final List<String> INTERNAL_LABELS = List.of(
            "user-controller",
            "auth-service",
            "product-repository",
            "order-processor",
            "cache-manager",
            "json-serializer",
            "business-logic-facade",
            "event-handler",
            "data-access-object",
            "data-transfer-object",
            "shared-logging-service",
            "authentication-service",
            "api-gateway-router",
            "service-registry",
            "event-broker",
            "user-profile-service",
            "inventory-management-service",
            "payment-processing-worker",
            "shipping-calculator-engine",
            "email-notification-dispatcher"

    );
    private static final Random random = new Random();

    public static void main(String[] args) throws IOException {
        int numNodes = 30;
        // For a sparse graph, the number of edges is often a small multiple of the number of nodes.
        // Let's aim for an average degree of ~3
        int numEdges = 31;
        System.out.println("--- Generating Medium G(n,m) Graph (" + numNodes + " Nodes, " + numEdges + " Edges) ---");


        AtomicInteger idCounter = new AtomicInteger();
        Supplier<SystemLevelNodes> vertexSupplier = () -> new SystemLevelNodes(idCounter.getAndIncrement());
        Graph<SystemLevelNodes, DefaultEdge> graph = new DefaultDirectedGraph<>(vertexSupplier, DefaultEdge::new, false);

        // Use GnmRandomGraphGenerator to create a graph with a specific number of edges.
        // This gives you direct control over the sparsity.
        GnmRandomGraphGenerator<SystemLevelNodes, DefaultEdge> generator = new GnmRandomGraphGenerator<>(numNodes, numEdges);
        generator.generateGraph(graph);

        List<SystemLevelNodes> nodes = new ArrayList<>(graph.vertexSet());
        Collections.shuffle(nodes);


        nodes.get(0).type = NodeType.SOURCE;
        nodes.get(1).type = NodeType.SOURCE;
        nodes.get(2).type = NodeType.SOURCE;
        // Make sink assignment robust by selecting from the end of the list
        nodes.get(numNodes - 1).type = NodeType.SINK;
        nodes.get(numNodes - 2).type = NodeType.SINK;
        nodes.get(26).type = NodeType.SANITISER;
        nodes.get(29).type = NodeType.SANITISER;
        System.out.println("Manually assigned roles.");

        for (SystemLevelNodes node : nodes) {
            switch (node.type) {
                case SOURCE -> node.label = getRandomLabel(SOURCE_LABELS) + "-" + node.id;
                case SINK -> node.label = getRandomLabel(SINK_LABELS) + "-" + node.id;
                case SANITISER -> node.label = getRandomLabel(SANITISER_LABELS) + "-" + node.id;
                case INTERNAL -> node.label = getRandomLabel(INTERNAL_LABELS) + "-" + node.id;
            }
        }
        System.out.println("Assigned labels to all nodes.");

        exportGraph(graph, "gnm_small.graphml");
    }

    private static String getRandomLabel(List<String> labelPool) { return labelPool.get(random.nextInt(labelPool.size())); }
    private static void exportGraph(Graph<SystemLevelNodes, DefaultEdge> graph, String filename) throws IOException {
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
        try (FileWriter writer = new FileWriter(filename)) { exporter.exportGraph(graph, writer);
            System.out.println("Successfully exported graph to " + filename);
        }
    }
}