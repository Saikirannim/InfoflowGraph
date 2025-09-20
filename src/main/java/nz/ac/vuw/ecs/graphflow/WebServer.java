package nz.ac.vuw.ecs.graphflow;


import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;


import nz.ac.vuw.ecs.graphflow.analysis.Neo4jCypherAnalysis;
import nz.ac.vuw.ecs.graphflow.analysis.model.DashboardData;
import nz.ac.vuw.ecs.graphflow.analysis.model.PathVisualization;
import nz.ac.vuw.ecs.graphflow.connection.Connect;
import nz.ac.vuw.ecs.graphflow.io.GraphManager;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.io.File;
import java.net.URL;
import java.net.URI;
import java.nio.charset.StandardCharsets;

// NEO4J DRIVER IMPORT
import org.neo4j.driver.Driver;

public class WebServer {

    // This is a simple helper class to map the incoming JSON from the frontend.
    public static class AnalyzeRequest {
        public String graphType;
        public String graphSize;
    }

    // Helper class for file upload requests
    public static class FileUploadRequest {
        public String filename;
        public String content;
    }

    public static void main(String[] args) {
        // We get the driver once when the server starts and reuse it.
        Driver driver = Connect.getDriver();
        System.out.println("Connection to Neo4j established for the server.");

        // This is the correct and final configuration for Javalin v6+
        Javalin app = Javalin.create(config -> {
            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(it -> {
                    it.anyHost(); // This allows requests from any origin (e.g., your live-server)
                });
            });
            // Serve static files from the project root (where prototype.html is located)
            config.staticFiles.add(staticFiles -> {
                staticFiles.hostedPath = "/";
                staticFiles.directory = ".";
                staticFiles.location = Location.EXTERNAL;
            });
        }).start(7070); // The server will run on port 7070

        System.out.println("Infograph server started on http://localhost:7070");
        System.out.println("Frontend available at: http://localhost:7070/frontend/index.html");

        // Serve the main application at the root path
        app.get("/", ctx -> {
            ctx.redirect("/frontend/index.html");
        });

        // This makes sure the database connection is closed gracefully when you stop the server.
        app.events(event -> {
            event.serverStopping(() -> {
                System.out.println("Server stopping, closing Neo4j connection.");
                driver.close();
            });
        });

        // Pagination endpoint for unsafe paths visualization
        app.get("/unsafe-paths", ctx -> {
            try {
                // Get pagination parameters
                String pageStr = ctx.queryParam("page");
                String sizeStr = ctx.queryParam("size");
                int page = Integer.parseInt(pageStr != null ? pageStr : "0");
                int size = Integer.parseInt(sizeStr != null ? sizeStr : "50");
                String pathLengthStr = ctx.queryParam("pathLength");
                String sourceId = ctx.queryParam("sourceId");
                String sinkId = ctx.queryParam("sinkId");
                String containsNodeId = ctx.queryParam("containsNodeId");

                // Parse optional path length filter
                Integer pathLength = null;
                if (pathLengthStr != null && !pathLengthStr.trim().isEmpty()) {
                    pathLength = Integer.parseInt(pathLengthStr);
                }

                System.out.println("Paginated unsafe paths request: page=" + page + ", size=" + size +
                                 ", pathLength=" + pathLength + ", sourceId=" + sourceId + ", sinkId=" + sinkId +
                                 ", containsNodeId=" + containsNodeId);

                GraphManager graphManager = new GraphManager(driver);
                List<PathVisualization> paths = graphManager.getUnsafePathsPaginated(
                    page * size, // offset
                    size,        // limit
                    7,           // maxPathLength
                    pathLength,  // pathLength filter
                    sourceId,    // sourceId filter
                    sinkId,      // sinkId filter
                    containsNodeId // containsNodeId filter
                );

                // Get total count for pagination
                long totalCount = graphManager.getUnsafePathsTotalCount(7, pathLength, sourceId, sinkId, containsNodeId);

                // Get source and sink IDs for dropdown population (only on first page)
                Map<String, Object> response = new HashMap<>();
                response.put("paths", paths);
                response.put("page", page);
                response.put("size", size);
                response.put("returned", paths.size());
                response.put("totalCount", totalCount);

                if (page == 0) {
                    // Include metadata for filter dropdowns on first page
                    List<String> sourceIds = graphManager.getAllSourceIds();
                    List<String> sinkIds = graphManager.getAllSinkIds();
                    response.put("sourceIds", sourceIds);
                    response.put("sinkIds", sinkIds);
                }

                ctx.json(response);

                System.out.println("Returned " + paths.size() + " paths for page " + page);

            } catch (Exception e) {
                System.err.println("Error getting paginated unsafe paths:");
                e.printStackTrace();
                ctx.status(500).result("Error retrieving unsafe paths: " + e.getMessage());
            }
        });

        //Pagination endpoint for safe paths visualization
        app.get("/safe-paths", ctx -> {
            try {
                // Get pagination parameters
                String pageStr = ctx.queryParam("page");
                String sizeStr = ctx.queryParam("size");
                int page = Integer.parseInt(pageStr != null ? pageStr : "0");
                int size = Integer.parseInt(sizeStr != null ? sizeStr : "50");
                String pathLengthStr = ctx.queryParam("pathLength");
                String sourceId = ctx.queryParam("sourceId");
                String sinkId = ctx.queryParam("sinkId");
                String containsNodeId = ctx.queryParam("containsNodeId");

                // Parse optional path length filter
                Integer pathLength = null;
                if (pathLengthStr != null && !pathLengthStr.trim().isEmpty()) {
                    pathLength = Integer.parseInt(pathLengthStr);
                }

                System.out.println("Paginated safe paths request: page=" + page + ", size=" + size +
                                 ", pathLength=" + pathLength + ", sourceId=" + sourceId + ", sinkId=" + sinkId +
                                 ", containsNodeId=" + containsNodeId);

                GraphManager graphManager = new GraphManager(driver);
                List<PathVisualization> paths = graphManager.getSafePathsPaginated(
                    page * size, // offset
                    size,        // limit
                    7,           // maxPathLength
                    pathLength,  // pathLength filter
                    sourceId,    // sourceId filter
                    sinkId,      // sinkId filter
                    containsNodeId // containsNodeId filter
                );

                // Get total count for pagination
                long totalCount = graphManager.getSafePathsTotalCount(7, pathLength, sourceId, sinkId, containsNodeId);

                // Get source and sink IDs for dropdown population (only on first page)
                Map<String, Object> response = new HashMap<>();
                response.put("paths", paths);
                response.put("page", page);
                response.put("size", size);
                response.put("returned", paths.size());
                response.put("totalCount", totalCount);

                if (page == 0) {
                    // Include metadata for filter dropdowns on first page
                    List<String> sourceIds = graphManager.getAllSourceIds();
                    List<String> sinkIds = graphManager.getAllSinkIds();
                    response.put("sourceIds", sourceIds);
                    response.put("sinkIds", sinkIds);
                }

                ctx.json(response);

                System.out.println("Returned " + paths.size() + " safe paths for page " + page);

            } catch (Exception e) {
                System.err.println("Error getting paginated safe paths:");
                e.printStackTrace();
                ctx.status(500).result("Error retrieving safe paths: " + e.getMessage());
            }
        });

        // This is your API "endpoint". The frontend will send a request here.
        app.post("/analyze", ctx -> {
            try {
                // 1. Read the user's selection from the request.
                AnalyzeRequest request = ctx.bodyAsClass(AnalyzeRequest.class);
                System.out.println("Received request to analyze: " + request.graphType);

                // 2. Determine which graph file to load.
                String graphToLoad = getGraphFileName(request.graphType, request.graphSize);
                final int maxPathLength = 7;

                // 3. Run the analysis using the single driver connection.
                DashboardData analysisData = performAnalysis(driver, graphToLoad, maxPathLength);

                // 4. Get vulnerability data
                GraphManager graphManager = new GraphManager(driver);
                Map<String, Object> vulnerabilities = graphManager.getTopVulnerabilities(maxPathLength);
                analysisData.setVulnerabilities(vulnerabilities);

                // 5. Send the successful results back to the frontend as JSON.
                ctx.json(analysisData);
                System.out.println("Analysis complete. Sent results back.");

            } catch (Exception e) {
                // 5. If anything goes wrong, log it and send an error back to the frontend.
                System.err.println("An error occurred during analysis:");
                e.printStackTrace();
                ctx.status(500).result("Error on server: " + e.getMessage());
            }
        });

        // GET /available-files - List GraphML files in resources directory
        app.get("/available-files", ctx -> {
            try {
                List<String> graphmlFiles = getGraphMLFilesFromResources();
                ctx.json(graphmlFiles);
                System.out.println("Returned " + graphmlFiles.size() + " available GraphML files");
            } catch (Exception e) {
                System.err.println("Error listing GraphML files:");
                e.printStackTrace();
                ctx.status(500).result("Error listing files: " + e.getMessage());
            }
        });

        // POST /analyze-file - Analyze uploaded GraphML file
        app.post("/analyze-file", ctx -> {
            try {
                // Parse request body
                FileUploadRequest request = ctx.bodyAsClass(FileUploadRequest.class);
                System.out.println("Received file upload request: " + request.filename);

                // Validate file
                validateUploadedFile(request.filename, request.content);

                // Save temporary file and analyze
                String tempFilename = saveTemporaryFile(request.filename, request.content);
                final int maxPathLength = 7;

                // Run analysis using temporary file
                DashboardData analysisData = performAnalysisFromTempFile(driver, tempFilename, maxPathLength);

                // Get vulnerability data
                GraphManager graphManager = new GraphManager(driver);
                Map<String, Object> vulnerabilities = graphManager.getTopVulnerabilities(maxPathLength);
                analysisData.setVulnerabilities(vulnerabilities);

                // Send results back
                ctx.json(analysisData);
                System.out.println("File analysis complete. Sent results back.");

            } catch (Exception e) {
                System.err.println("An error occurred during file analysis:");
                e.printStackTrace();
                ctx.status(500).result("Error analyzing file: " + e.getMessage());
            }
        });

        // Serve raw GraphML files for full graph visualization
        app.get("/graphml/{filename}", ctx -> {
            try {
                String filename = ctx.pathParam("filename");
                System.out.println("GraphML file request: " + filename);

                // Validate filename and get file path
                String validatedFilename = validateAndReturnGraphMLFile(filename);

                // Read file content from resources
                String graphmlContent;
                try (InputStream inputStream = WebServer.class.getClassLoader().getResourceAsStream(validatedFilename)) {
                    if (inputStream == null) {
                        ctx.status(404).result("GraphML file not found: " + filename);
                        return;
                    }

                    graphmlContent = new String(inputStream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                }

                // Set appropriate content type and return raw GraphML
                ctx.contentType("application/xml");
                ctx.result(graphmlContent);
                System.out.println("Served GraphML file: " + filename);

            } catch (Exception e) {
                System.err.println("Error serving GraphML file:");
                e.printStackTrace();
                ctx.status(500).result("Error serving GraphML file: " + e.getMessage());
            }
        });
    }

    private static String getGraphFileName(String graphType, String graphSize) {
        // Handle custom file selection
        if (graphType.equals("custom")) {
            return validateAndReturnGraphMLFile(graphSize);
        }

        // Handle special graph types first
        switch (graphType) {
            case "flamingo":
                return "flamingo.graphml";
            case "colt":
                return "colt.graphml";
            case "allsafe":
                return "g.10.5.graphml";
            case "unsafe":
                return "g.10.0.graphml";
            case "gnp":
                return getGnpGraphFileName(graphSize);
            case "scale_free":
                return getScaleFreeGraphFileName(graphSize);
            default:
                return "medium_gnp.graphml";
        }
    }

    private static String getGnpGraphFileName(String size) {
        switch (size) {
            case "small":
                return "small_gnp.graphml";
            case "medium":
                return "medium_gnp.graphml";
            case "large":
                // Add large_gnp.graphml if it exists
                return "medium_gnp.graphml"; // fallback for now
            default:
                return "medium_gnp.graphml";
        }
    }

    private static String getScaleFreeGraphFileName(String size) {
        switch (size) {
            case "small":
                return "small_scale_free.graphml"; // if it exists
            case "medium":
                return "medium_scale_free.graphml";
            case "large":
                return "medium_scale_free.graphml"; // fallback for now
            default:
                return "medium_scale_free.graphml";
        }
    }

    private static DashboardData performAnalysis(Driver driver, String graphFile, int maxPathLength) throws Exception {
        GraphManager graphManager = new GraphManager(driver);
        System.out.println("   Setting up database with: " + graphFile);
        graphManager.setUpDatabase(graphFile);

        System.out.println("   Starting vulnerability scan...");
        Neo4jCypherAnalysis analysis = new Neo4jCypherAnalysis(driver, maxPathLength);
        DashboardData analysisData = analysis.runFullAnalysis();

        //Dashboard analysis with accurate path length distribution
        //Visualization paths will be loaded on-demand via /unsafe-paths endpoint
        System.out.println("   Analysis complete. Dashboard metrics + accurate path length distribution prepared.");
        System.out.println("   Visualization paths will be loaded on-demand for scalability.");

        return analysisData;
    }

    /**
     * Validate uploaded file content and filename
     */
    private static void validateUploadedFile(String filename, String content) {
        // Validate filename
        if (filename == null || filename.trim().isEmpty()) {
            throw new IllegalArgumentException("Filename cannot be empty");
        }

        // Ensure .graphml extension
        if (!filename.toLowerCase().endsWith(".graphml")) {
            throw new IllegalArgumentException("File must have .graphml extension");
        }

        // Validate content
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("File content cannot be empty");
        }

        // Basic GraphML validation - check for GraphML header
        if (!content.contains("<?xml") || !content.contains("<graphml")) {
            throw new IllegalArgumentException("Invalid GraphML file format");
        }

        // Security: Check that file path doesn't contain directory traversal
        if (filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new IllegalArgumentException("Invalid filename - path traversal not allowed");
        }

        System.out.println("File validation passed for: " + filename);
    }

    /**
     * Save uploaded content as temporary file in resources directory
     */
    private static String saveTemporaryFile(String filename, String content) throws Exception {
        try {
            // Create temporary filename with prefix
            String tempFilename = "temp_" + System.currentTimeMillis() + "_" + filename;

            // Get resources directory path
            URL resourceURL = WebServer.class.getClassLoader().getResource("");
            if (resourceURL == null) {
                throw new RuntimeException("Cannot access resources directory");
            }

            File resourceDir = new File(resourceURL.toURI());
            File tempFile = new File(resourceDir, tempFilename);

            // Write content to temporary file
            java.nio.file.Files.write(tempFile.toPath(), content.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            System.out.println("Saved temporary file: " + tempFilename);
            return tempFilename;

        } catch (Exception e) {
            throw new Exception("Failed to save temporary file: " + e.getMessage(), e);
        }
    }

    /**
     * Perform analysis using temporary file
     */
    private static DashboardData performAnalysisFromTempFile(Driver driver, String tempFilename, int maxPathLength) throws Exception {
        try {
            GraphManager graphManager = new GraphManager(driver);
            System.out.println("   Setting up database with temporary file: " + tempFilename);
            graphManager.setUpDatabase(tempFilename);

            System.out.println("   Starting vulnerability scan...");
            Neo4jCypherAnalysis analysis = new Neo4jCypherAnalysis(driver, maxPathLength);
            DashboardData analysisData = analysis.runFullAnalysis();

            System.out.println("   Analysis complete for uploaded file.");
            return analysisData;

        } finally {
            // Clean up temporary file
            cleanupTemporaryFile(tempFilename);
        }
    }

    /**
     * Clean up temporary file after analysis
     */
    private static void cleanupTemporaryFile(String tempFilename) {
        try {
            URL resourceURL = WebServer.class.getClassLoader().getResource(tempFilename);
            if (resourceURL != null) {
                File tempFile = new File(resourceURL.toURI());
                if (tempFile.exists() && tempFile.delete()) {
                    System.out.println("🗑️ Cleaned up temporary file: " + tempFilename);
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to cleanup temporary file: " + tempFilename + " - " + e.getMessage());
        }
    }

    /**
     * Get list of available GraphML files from resources directory
     */
    private static List<String> getGraphMLFilesFromResources() {
        List<String> graphmlFiles = new ArrayList<>();

        try {
            // Get the resources directory
            URL resourceURL = WebServer.class.getClassLoader().getResource("");
            if (resourceURL != null) {
                File resourceDir = new File(resourceURL.toURI());

                // List all files in the resources directory
                File[] files = resourceDir.listFiles();
                if (files != null) {
                    for (File file : files) {
                        if (file.isFile() && file.getName().toLowerCase().endsWith(".graphml")) {
                            graphmlFiles.add(file.getName());
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error scanning resources directory: " + e.getMessage());
            e.printStackTrace();
        }

        // Sort alphabetically for better UI
        graphmlFiles.sort(String::compareTo);

        System.out.println("Found " + graphmlFiles.size() + " GraphML files in resources");
        return graphmlFiles;
    }

    /**
     * Validate and return GraphML filename for custom selection
     */
    private static String validateAndReturnGraphMLFile(String filename) {
        // Basic validation
        if (filename == null || filename.trim().isEmpty()) {
            throw new IllegalArgumentException("Filename cannot be empty");
        }

        // Ensure .graphml extension
        if (!filename.toLowerCase().endsWith(".graphml")) {
            throw new IllegalArgumentException("File must have .graphml extension");
        }

        // Verify file exists in resources
        try {
            URL resourceURL = WebServer.class.getClassLoader().getResource(filename);
            if (resourceURL == null) {
                throw new IllegalArgumentException("File not found in resources: " + filename);
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid file: " + filename);
        }

        System.out.println("Validated custom GraphML file: " + filename);
        return filename;
    }
}