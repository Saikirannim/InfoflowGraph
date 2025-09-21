/* Main Application Initialization & Coordination */

// Global Application State
let chartsInitialized = false;
let currentPathIndex = 0;
let totalPaths = 0;
let totalUnsafePaths = 0; // Total from backend analysis
let currentPage = 0;
let pageSize = 50; // Number of paths per page
let isLoadingPaths = false;
let pathCache = new Map(); // Cache for loaded pages
let allPaths = []; // Will store current page of visualization paths from API

// Safe Path State
let totalSafePaths = 0; // Total safe paths from backend analysis
let currentSafePage = 0;
let currentSafePathIndex = 0;
let totalSafePathsOnPage = 0;
let isLoadingSafePaths = false;
let safePathCache = new Map(); // Cache for loaded safe path pages
let allSafePaths = []; // Will store current page of safe path visualization paths from API

// D3.js visualization variables
let canvas, context, width, height;
let simulation;
let isVisualizationInitialized = false;
let resizeTimeout;

// Safe Path D3.js visualization variables
let safeCanvas, safeContext, safeWidth, safeHeight;
let safeSimulation;
let isSafeVisualizationInitialized = false;
let safeResizeTimeout;

// DOM Elements
let tabDashboard, tabFullGraph, tabUnsafePath, tabSafePath;
let viewDashboard, viewFullGraph, viewUnsafePath, viewSafePath;
let sideMenu;
let loadFileBtn, fileSelector, fileDropdown, loadSelectedFileBtn, cancelFileSelectionBtn, loadingOverlay, pathLoadingOverlay;
let dashboardPlaceholder, dashboardContent;

// Filter controls
let applyFiltersBtn, clearFiltersBtn, pathLengthSelect, sourceNodeSelect, sinkNodeSelect, containNodeInput;
let backPathBtn, nextPathBtn, pathCounterSpan, unsafePathCanvasWrapper;

// Node info popup
let nodeInfoPopup, closeNodePopupBtn;

// Initialize Application
document.addEventListener('DOMContentLoaded', () => {
    // Initialize DOM references
    initializeDOMReferences();

    // Initialize modules
    Navigation.init();
    Dashboard.init();
    Visualization.init();
    SafeVisualization.init();
    Pagination.init();
    SafePagination.init();
    API.init();

    // Initial filter button states (disabled until graph is loaded)
    if (Navigation && typeof Navigation.updateFilterButtonStates === 'function') {
        Navigation.updateFilterButtonStates();
    }
});

function initializeDOMReferences() {
    // Tab elements
    tabDashboard = document.getElementById('tab-dashboard');
    tabFullGraph = document.getElementById('tab-full-graph');
    tabUnsafePath = document.getElementById('tab-unsafe-path');
    tabSafePath = document.getElementById('tab-safe-path');

    // View elements
    viewDashboard = document.getElementById('dashboard-view');
    viewFullGraph = document.getElementById('full-graph-view');
    viewUnsafePath = document.getElementById('unsafe-path-view');
    viewSafePath = document.getElementById('safe-path-view');

    // Navigation elements
    sideMenu = document.getElementById('side-menu');

    // File selection elements
    loadFileBtn = document.getElementById('load-file-btn');
    fileSelector = document.getElementById('file-selector');
    fileDropdown = document.getElementById('file-dropdown');
    loadSelectedFileBtn = document.getElementById('load-selected-file');
    cancelFileSelectionBtn = document.getElementById('cancel-file-selection');
    loadingOverlay = document.getElementById('loading-overlay');
    pathLoadingOverlay = document.getElementById('path-loading-overlay');

    // Dashboard elements
    dashboardPlaceholder = document.getElementById('dashboard-placeholder');
    dashboardContent = document.getElementById('dashboard-content');

    // Filter controls
    applyFiltersBtn = document.getElementById('apply-filters-btn');
    clearFiltersBtn = document.getElementById('clear-filters-btn');
    pathLengthSelect = document.getElementById('path-length-select');
    sourceNodeSelect = document.getElementById('source-node');
    sinkNodeSelect = document.getElementById('sink-node');
    containNodeInput = document.getElementById('contain-node');

    // Path navigation
    backPathBtn = document.getElementById('back-path-btn');
    nextPathBtn = document.getElementById('next-path-btn');
    pathCounterSpan = document.getElementById('path-counter-span');
    unsafePathCanvasWrapper = document.querySelector('#unsafe-path-view .canvas-wrapper');

    // Node info popup elements
    nodeInfoPopup = document.getElementById('node-info-popup');
    closeNodePopupBtn = document.getElementById('close-node-popup');

    // Safe path node info popup elements
    safeNodeInfoPopup = document.getElementById('safe-node-info-popup');
    closeSafeNodePopupBtn = document.getElementById('safe-close-node-popup');

    // Export DOM elements for module access after they're initialized
    window.DOM = {
        tabDashboard, tabFullGraph, tabUnsafePath, tabSafePath,
        viewDashboard, viewFullGraph, viewUnsafePath, viewSafePath,
        sideMenu,
        loadFileBtn, fileSelector, fileDropdown, loadSelectedFileBtn, cancelFileSelectionBtn, loadingOverlay, pathLoadingOverlay,
        dashboardPlaceholder, dashboardContent,
        applyFiltersBtn, clearFiltersBtn, pathLengthSelect, sourceNodeSelect, sinkNodeSelect, containNodeInput,
        backPathBtn, nextPathBtn, pathCounterSpan, unsafePathCanvasWrapper,
        nodeInfoPopup, closeNodePopupBtn,
        safeNodeInfoPopup, closeSafeNodePopupBtn
    };
}

// Export global state for module access
window.AppState = {
    get chartsInitialized() { return chartsInitialized; },
    set chartsInitialized(value) { chartsInitialized = value; },

    get currentPathIndex() { return currentPathIndex; },
    set currentPathIndex(value) { currentPathIndex = value; },

    get totalPaths() { return totalPaths; },
    set totalPaths(value) { totalPaths = value; },

    get totalUnsafePaths() { return totalUnsafePaths; },
    set totalUnsafePaths(value) { totalUnsafePaths = value; },

    get currentPage() { return currentPage; },
    set currentPage(value) { currentPage = value; },

    get pageSize() { return pageSize; },
    set pageSize(value) { pageSize = value; },

    get isLoadingPaths() { return isLoadingPaths; },
    set isLoadingPaths(value) { isLoadingPaths = value; },

    get pathCache() { return pathCache; },

    get allPaths() { return allPaths; },
    set allPaths(value) { allPaths = value; },

    // Visualization state
    get canvas() { return canvas; },
    set canvas(value) { canvas = value; },

    get context() { return context; },
    set context(value) { context = value; },

    get width() { return width; },
    set width(value) { width = value; },

    get height() { return height; },
    set height(value) { height = value; },

    get simulation() { return simulation; },
    set simulation(value) { simulation = value; },

    get isVisualizationInitialized() { return isVisualizationInitialized; },
    set isVisualizationInitialized(value) { isVisualizationInitialized = value; },

    get resizeTimeout() { return resizeTimeout; },
    set resizeTimeout(value) { resizeTimeout = value; },

    // Safe Path State
    get totalSafePaths() { return totalSafePaths; },
    set totalSafePaths(value) { totalSafePaths = value; },

    get currentSafePage() { return currentSafePage; },
    set currentSafePage(value) { currentSafePage = value; },

    get currentSafePathIndex() { return currentSafePathIndex; },
    set currentSafePathIndex(value) { currentSafePathIndex = value; },

    get totalSafePathsOnPage() { return totalSafePathsOnPage; },
    set totalSafePathsOnPage(value) { totalSafePathsOnPage = value; },

    get isLoadingSafePaths() { return isLoadingSafePaths; },
    set isLoadingSafePaths(value) { isLoadingSafePaths = value; },

    get safePathCache() { return safePathCache; },

    get allSafePaths() { return allSafePaths; },
    set allSafePaths(value) { allSafePaths = value; },

    // Safe Path Visualization state
    get safeCanvas() { return safeCanvas; },
    set safeCanvas(value) { safeCanvas = value; },

    get safeContext() { return safeContext; },
    set safeContext(value) { safeContext = value; },

    get safeWidth() { return safeWidth; },
    set safeWidth(value) { safeWidth = value; },

    get safeHeight() { return safeHeight; },
    set safeHeight(value) { safeHeight = value; },

    get safeSimulation() { return safeSimulation; },
    set safeSimulation(value) { safeSimulation = value; },

    get isSafeVisualizationInitialized() { return isSafeVisualizationInitialized; },
    set isSafeVisualizationInitialized(value) { isSafeVisualizationInitialized = value; },

    get safeResizeTimeout() { return safeResizeTimeout; },
    set safeResizeTimeout(value) { safeResizeTimeout = value; }
};

// DOM export will be done after initialization


// Query update functions
async function updateUnsafePathsQuery() {
    try {
        // Get current filter values
        const pathLength = DOM.pathLengthSelect?.value ? parseInt(DOM.pathLengthSelect.value) : null;
        const sourceId = DOM.sourceNodeSelect?.value || null;
        const sinkId = DOM.sinkNodeSelect?.value || null;
        const containsNodeId = DOM.containNodeInput?.value?.trim() || null;

        // Generate query using backend method (simulate what backend does)
        let query = "MATCH (source:Source), (sink:Sink) ";

        // Add source and sink filters
        if (sourceId) {
            query += `WHERE coalesce(source.id, toString(id(source))) = '${sourceId}' `;
            if (sinkId) {
                query += `AND coalesce(sink.id, toString(id(sink))) = '${sinkId}' `;
            }
        } else if (sinkId) {
            query += `WHERE coalesce(sink.id, toString(id(sink))) = '${sinkId}' `;
        }

        query += "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 6) YIELD path ";
        query += "WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) ";

        // Add path length filter
        if (pathLength) {
            query += `AND length(path) = ${pathLength} `;
        }

        // Add contains node filter
        if (containsNodeId) {
            query += `AND ANY(node IN nodes(path) WHERE coalesce(node.id, toString(id(node))) = '${containsNodeId}') `;
        }

        query += "RETURN path";

        const queryDisplay = document.getElementById('unsafe-query-display');
        if (queryDisplay) {
            queryDisplay.textContent = query;
        }
    } catch (error) {
        console.error('Error updating unsafe paths query:', error);
        const queryDisplay = document.getElementById('unsafe-query-display');
        if (queryDisplay) {
            queryDisplay.textContent = 'Error generating query';
        }
    }
}

async function updateSafePathsQuery() {
    try {
        // Get current filter values
        const safePathLengthSelect = document.getElementById('safe-path-length-select');
        const safeSourceNodeSelect = document.getElementById('safe-source-node');
        const safeSinkNodeSelect = document.getElementById('safe-sink-node');
        const safeContainNodeInput = document.getElementById('safe-contain-node');

        const pathLength = safePathLengthSelect?.value ? parseInt(safePathLengthSelect.value) : null;
        const sourceId = safeSourceNodeSelect?.value || null;
        const sinkId = safeSinkNodeSelect?.value || null;
        const containsNodeId = safeContainNodeInput?.value?.trim() || null;

        // Generate query using backend method (simulate what backend does)
        let query = "MATCH (source:Source), (sink:Sink) ";

        // Add source and sink filters
        if (sourceId) {
            query += `WHERE coalesce(source.id, toString(id(source))) = '${sourceId}' `;
            if (sinkId) {
                query += `AND coalesce(sink.id, toString(id(sink))) = '${sinkId}' `;
            }
        } else if (sinkId) {
            query += `WHERE coalesce(sink.id, toString(id(sink))) = '${sinkId}' `;
        }

        query += "CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 6) YIELD path ";
        query += "WHERE ANY(node IN nodes(path) WHERE node:Sanitiser) ";

        // Add path length filter
        if (pathLength) {
            query += `AND length(path) = ${pathLength} `;
        }

        // Add contains node filter
        if (containsNodeId) {
            query += `AND ANY(node IN nodes(path) WHERE coalesce(node.id, toString(id(node))) = '${containsNodeId}') `;
        }

        query += "RETURN path";

        const queryDisplay = document.getElementById('safe-query-display');
        if (queryDisplay) {
            queryDisplay.textContent = query;
        }
    } catch (error) {
        console.error('Error updating safe paths query:', error);
        const queryDisplay = document.getElementById('safe-query-display');
        if (queryDisplay) {
            queryDisplay.textContent = 'Error generating query';
        }
    }
}

// Initialize query displays when page loads and add event listeners
document.addEventListener('DOMContentLoaded', () => {
    setTimeout(() => {
        // Load default queries (with no filters)
        updateUnsafePathsQuery();
        updateSafePathsQuery();

        // Add event listeners to update queries when filters change
        // Unsafe path filters
        if (DOM.pathLengthSelect) {
            DOM.pathLengthSelect.addEventListener('change', updateUnsafePathsQuery);
        }
        if (DOM.sourceNodeSelect) {
            DOM.sourceNodeSelect.addEventListener('change', updateUnsafePathsQuery);
        }
        if (DOM.sinkNodeSelect) {
            DOM.sinkNodeSelect.addEventListener('change', updateUnsafePathsQuery);
        }
        if (DOM.containNodeInput) {
            DOM.containNodeInput.addEventListener('input', updateUnsafePathsQuery);
        }

        // Safe path filters
        const safePathLengthSelect = document.getElementById('safe-path-length-select');
        const safeSourceNodeSelect = document.getElementById('safe-source-node');
        const safeSinkNodeSelect = document.getElementById('safe-sink-node');
        const safeContainNodeInput = document.getElementById('safe-contain-node');

        if (safePathLengthSelect) {
            safePathLengthSelect.addEventListener('change', updateSafePathsQuery);
        }
        if (safeSourceNodeSelect) {
            safeSourceNodeSelect.addEventListener('change', updateSafePathsQuery);
        }
        if (safeSinkNodeSelect) {
            safeSinkNodeSelect.addEventListener('change', updateSafePathsQuery);
        }
        if (safeContainNodeInput) {
            safeContainNodeInput.addEventListener('input', updateSafePathsQuery);
        }
    }, 500);
});