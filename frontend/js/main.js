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

// D3.js visualization variables
let canvas, context, width, height;
let simulation;
let isVisualizationInitialized = false;
let resizeTimeout;

// DOM Elements
let tabDashboard, tabFullGraph, tabUnsafePath;
let viewDashboard, viewFullGraph, viewUnsafePath;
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
    console.log('🚀 InfoFlow Graph Application Starting...');
    // Initialize DOM references
    initializeDOMReferences();

    // Initialize modules
    Navigation.init();
    Dashboard.init();
    Visualization.init();
    Pagination.init();
    API.init();
    console.log('Application initialized successfully');
});

function initializeDOMReferences() {
    // Tab elements
    tabDashboard = document.getElementById('tab-dashboard');
    tabFullGraph = document.getElementById('tab-full-graph');
    tabUnsafePath = document.getElementById('tab-unsafe-path');

    // View elements
    viewDashboard = document.getElementById('dashboard-view');
    viewFullGraph = document.getElementById('full-graph-view');
    viewUnsafePath = document.getElementById('unsafe-path-view');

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

    // Export DOM elements for module access after they're initialized
    window.DOM = {
        tabDashboard, tabFullGraph, tabUnsafePath,
        viewDashboard, viewFullGraph, viewUnsafePath,
        sideMenu,
        loadFileBtn, fileSelector, fileDropdown, loadSelectedFileBtn, cancelFileSelectionBtn, loadingOverlay, pathLoadingOverlay,
        dashboardPlaceholder, dashboardContent,
        applyFiltersBtn, clearFiltersBtn, pathLengthSelect, sourceNodeSelect, sinkNodeSelect, containNodeInput,
        backPathBtn, nextPathBtn, pathCounterSpan, unsafePathCanvasWrapper,
        nodeInfoPopup, closeNodePopupBtn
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
    set resizeTimeout(value) { resizeTimeout = value; }
};

// DOM export will be done after initialization