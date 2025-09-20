/* API Module - Data Fetching & Server Communication */

const API = {
    baseURL: 'http://localhost:7070',

    init() {
        console.log('Initializing API...');
        console.log('API initialized');
    },

    /**
     * Analyze a graph by calling the backend /analyze endpoint
     * @param {string} graphType - Type of graph (gnp, scale_free, etc.)
     * @param {string} graphSize - Size of graph (small, medium, large)
     * @returns {Promise<Object>} Analysis results
     */
    async analyzeGraph(graphType, graphSize) {
        try {
            const response = await fetch(`/analyze`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify({
                    graphType: graphType,
                    graphSize: graphSize
                })
            });

            if (!response.ok) {
                throw new Error(`HTTP ${response.status}: ${response.statusText}`);
            }

            const data = await response.json();
            return data;

        } catch (error) {
            console.error(`Error analyzing graph ${graphType}:`, error);
            throw error;
        }
    },

    /**
     * Load a specific page of unsafe paths
     * @param {number} page - Page number (0-based)
     * @param {Object} filters - Filter options
     * @returns {Promise<Object>} Page data with paths
     */
    async loadUnsafePathsPage(page, filters = {}) {
        try {
            const params = new URLSearchParams({
                page: page.toString(),
                size: AppState.pageSize.toString()
            });

            if (filters.pathLength) params.append('pathLength', filters.pathLength.toString());
            if (filters.sourceId) params.append('sourceId', filters.sourceId);
            if (filters.sinkId) params.append('sinkId', filters.sinkId);
            if (filters.containsNodeId) params.append('containsNodeId', filters.containsNodeId);

            const response = await fetch(`/unsafe-paths?${params}`);
            if (!response.ok) {
                throw new Error(`HTTP ${response.status}: ${response.statusText}`);
            }

            const result = await response.json();
            return result;

        } catch (error) {
            console.error(`Error loading page ${page}:`, error);
            throw error;
        }
    },

    /**
     * Get list of available GraphML files from server resources
     * @returns {Promise<Array>} List of available GraphML filenames
     */
    async getAvailableFiles() {
        try {
            const response = await fetch('/available-files');

            if (!response.ok) {
                throw new Error(`HTTP ${response.status}: ${response.statusText}`);
            }

            const files = await response.json();
            return files;

        } catch (error) {
            console.error('Error loading available files:', error);
            throw error;
        }
    },

    /**
     * Get raw GraphML file content for visualization
     * @param {string} filename - GraphML filename
     * @returns {Promise<string>} Raw GraphML XML content
     */
    async getGraphMLFile(filename) {
        try {
            const response = await fetch(`/graphml/${encodeURIComponent(filename)}`);

            if (!response.ok) {
                throw new Error(`HTTP ${response.status}: ${response.statusText}`);
            }

            const xmlContent = await response.text();
            return xmlContent;

        } catch (error) {
            console.error(`Error fetching GraphML file ${filename}:`, error);
            throw error;
        }
    },

    /**
     * Load a specific page of safe paths
     * @param {number} page - Page number (0-based)
     * @param {Object} filters - Filter options
     * @returns {Promise<Object>} Page data with safe paths
     */
    async loadSafePathsPage(page, filters = {}) {
        try {
            const params = new URLSearchParams({
                page: page.toString(),
                size: AppState.pageSize.toString()
            });

            // Add filters to query params
            if (filters.pathLength) {
                params.append('pathLength', filters.pathLength);
            }
            if (filters.sourceId) {
                params.append('sourceId', filters.sourceId);
            }
            if (filters.sinkId) {
                params.append('sinkId', filters.sinkId);
            }
            if (filters.containsNodeId) {
                params.append('containsNodeId', filters.containsNodeId);
            }

            const response = await fetch(`/safe-paths?${params.toString()}`);

            if (!response.ok) {
                throw new Error(`HTTP ${response.status}: ${response.statusText}`);
            }

            const data = await response.json();
            return data;

        } catch (error) {
            console.error(`Error loading safe paths page ${page}:`, error);
            throw error;
        }
    }
};