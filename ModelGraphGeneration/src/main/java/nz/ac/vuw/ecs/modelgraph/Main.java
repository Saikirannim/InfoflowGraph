package nz.ac.vuw.ecs.modelgraph;


import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.nio.Attribute;
import org.jgrapht.nio.AttributeType;
import org.jgrapht.nio.DefaultAttribute;
import org.jgrapht.nio.gml.GmlExporter;
import org.jgrapht.nio.graphml.GraphMLExporter;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;


import java.io.IOException;

// Press Shift twice to open the Search Everywhere dialog and type `show whitespaces`,
// then press Enter. You can now see whitespace characters in your code.
public class Main {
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
        private final String name;
        private final String label;
        private final NodeType type;

        public SystemLevelNodes(String name, String label, NodeType type) {
            this.name = name;
            this.type = type;
            this.label = label;
        }

        public String getName() {
            return this.name;

        }
        public String getLabel(){
            return this.label;
        }

        public NodeType getType() {
            return this.type;
        }

        @Override
        public int hashCode() {
            return name.hashCode();
        }

        @Override
        public boolean equals(Object obj) {
            if (obj instanceof SystemLevelNodes obj1) {
                return this.name.equals(obj1.name);
            }
            return false;
        }
        @Override
        public String toString() {
            return name;
        }
    }

    public static void main(String[] args) throws IOException {
        System.out.println("Creating a graph and exporting in GraphML format");
        SystemLevelNodes webapp = new SystemLevelNodes("n0","ui-webapp", NodeType.SOURCE); // defining nodes and roles
        SystemLevelNodes api = new SystemLevelNodes("n1","api-gateway", NodeType.INTERNAL);
        SystemLevelNodes auth = new SystemLevelNodes("n2", "auth-service", NodeType.SANITISER);
        SystemLevelNodes db = new SystemLevelNodes("n3", "user-db", NodeType.SINK);
        SystemLevelNodes logging = new SystemLevelNodes("n4","logging-service", NodeType.INTERNAL);

        Graph<SystemLevelNodes, DefaultEdge> graph = new DefaultDirectedGraph<>(DefaultEdge.class);

        graph.addVertex(webapp); // adding the nodes to graph
        graph.addVertex(api);
        graph.addVertex(auth);
        graph.addVertex(db);
        graph.addVertex(logging);

        graph.addEdge(webapp, api);
        graph.addEdge(api, auth);
        graph.addEdge(auth, api);
        graph.addEdge(api, db);
        graph.addEdge(db, logging);

        exportToGraphML(graph, "simple_test.graphml");
        System.out.println("Completed.");
    }

    private static void exportToGraphML(Graph<SystemLevelNodes, DefaultEdge> graph, String filename) throws IOException {
        GraphMLExporter<SystemLevelNodes, DefaultEdge> graphML = new GraphMLExporter<>();

        graphML.setVertexIdProvider(SystemLevelNodes::getName);
        graphML.registerAttribute("label", GraphMLExporter.AttributeCategory.NODE, AttributeType.STRING);
        graphML.registerAttribute("type", GraphMLExporter.AttributeCategory.NODE, AttributeType.STRING);

        graphML.setVertexAttributeProvider(v -> {
            Map<String, Attribute> map = new LinkedHashMap<>();
            // Call the getter method to retrieve the role
            map.put("label", DefaultAttribute.createAttribute(v.getLabel()));
            map.put("type", DefaultAttribute.createAttribute(v.getType().toString()));
            return map;
        });

        try (FileWriter writer = new FileWriter(filename)) {
            graphML.exportGraph(graph, writer);
            System.out.println("Successfully exported graph to " + filename);
        }
    }



    }
