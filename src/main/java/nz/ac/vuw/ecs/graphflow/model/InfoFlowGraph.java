package nz.ac.vuw.ecs.graphflow.model;

import java.util.*;

/**
 * Simple graph-based representation of information flows in a system.
 * Represents components as nodes and information flows as directed edges.
 */
public class InfoFlowGraph {

    // Graph structure: node -> list of adjacent nodes
    private Map<String, List<String>> adjacencyList;

    // Sets to track special nodes
    private Set<String> sources;
    private Set<String> sinks;

    /**
     * Constructor
     */
    public InfoFlowGraph() {
        adjacencyList = new HashMap<>();
        sources = new HashSet<>();
        sinks = new HashSet<>();
    }

    /**
     * Add a node to the graph.
     */
    public void addNode(String node) {
        adjacencyList.putIfAbsent(node, new ArrayList<>());
    }

    /**
     * Add an information flow edge from source to target.
     */
    public void addFlow(String from, String to) {
        addNode(from);
        addNode(to);
        adjacencyList.get(from).add(to);
    }

    /**
     * Mark a node as an information source (e.g., user input).
     */
    public void markAsSource(String node) {
        addNode(node);
        sources.add(node);
    }

    /**
     * Mark a node as an information sink (e.g., database, external API).
     */
    public void markAsSink(String node) {
        addNode(node);
        sinks.add(node);
    }

    /**
     * Check if a direct path exists from source to sink.
     * This simple implementation only checks for direct edges.
     */
    public boolean directPathExists(String source, String sink) {
        if (!adjacencyList.containsKey(source)) {
            return false;
        }

        return adjacencyList.get(source).contains(sink);
    }

    /**
     * Check if any path exists from source to sink (direct or indirect).
     * Uses depth-first search to find a path through multiple edges.
     */
    public boolean pathExists(String source, String sink) {
        if (!adjacencyList.containsKey(source) || !adjacencyList.containsKey(sink)) {
            return false;
        }

        Set<String> visited = new HashSet<>();
        return dfs(source, sink, visited);
    }

    /**
     * Find all paths from source to sink.
     * Returns a list of paths, where each path is a list of node names.
     */
    public List<List<String>> findAllPaths(String source, String sink) {
        List<List<String>> paths = new ArrayList<>();
        if (!adjacencyList.containsKey(source) || !adjacencyList.containsKey(sink)) {
            return paths;
        }

        List<String> currentPath = new ArrayList<>();
        currentPath.add(source);
        Set<String> visited = new HashSet<>();

        findAllPathsDFS(source, sink, visited, currentPath, paths);

        return paths;
    }

    /**
     * Get all sources in the graph.
     */
    public Set<String> getSources() {
        return new HashSet<>(sources);
    }

    /**
     * Get all sinks in the graph.
     */
    public Set<String> getSinks() {
        return new HashSet<>(sinks);
    }

    /**
     * Get all nodes in the graph.
     */
    public Set<String> getAllNodes() {
        return new HashSet<>(adjacencyList.keySet());
    }

    /**
     * Get adjacent nodes for a given node.
     */
    public List<String> getAdjacentNodes(String node) {
        return adjacencyList.getOrDefault(node, Collections.emptyList());
    }

    /**
     * Helper method for depth-first search to find if a path exists.
     */
    private boolean dfs(String current, String target, Set<String> visited) {
        if (current.equals(target)) {
            return true;
        }

        visited.add(current);

        for (String neighbor : adjacencyList.get(current)) {
            if (!visited.contains(neighbor)) {
                if (dfs(neighbor, target, visited)) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Helper method for depth-first search to find all possible paths.
     */
    private void findAllPathsDFS(String current, String target, Set<String> visited,
                                 List<String> currentPath, List<List<String>> allPaths) {
        if (current.equals(target)) {
            // Found a path to the target, add a copy of the current path to all paths
            allPaths.add(new ArrayList<>(currentPath));
            return;
        }

        // Mark current node as visited to avoid cycles
        visited.add(current);

        // Explore all adjacent nodes
        for (String neighbor : adjacencyList.get(current)) {
            if (!visited.contains(neighbor)) {
                // Add neighbor to the current path
                currentPath.add(neighbor);

                // Continue DFS with neighbor
                findAllPathsDFS(neighbor, target, visited, currentPath, allPaths);

                // Backtrack: remove neighbor from current path
                currentPath.remove(currentPath.size() - 1);
            }
        }

        // Backtrack: mark current node as unvisited to allow using it in other paths
        visited.remove(current);
    }
}