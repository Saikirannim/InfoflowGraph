/* Navigation Module - Tab Switching & Menu Management */

const Navigation = {
    allTabs: [],
    allViews: [],
    currentGraphFile: null,

    init() {
        console.log('Initializing Navigation...');
        // Set up tab arrays after DOM is ready
        this.allTabs = [DOM.tabDashboard, DOM.tabFullGraph, DOM.tabUnsafePath];
        this.allViews = [DOM.viewDashboard, DOM.viewFullGraph, DOM.viewUnsafePath];

        this.setupTabListeners();
        this.setupMenuListeners();
        this.setupFileListeners();
        console.log('Navigation initialized');
    },

    setupTabListeners() {
        DOM.tabDashboard.addEventListener('click', () => this.handleTabClick(DOM.tabDashboard, DOM.viewDashboard));
        DOM.tabFullGraph.addEventListener('click', () => this.handleTabClick(DOM.tabFullGraph, DOM.viewFullGraph));
        DOM.tabUnsafePath.addEventListener('click', () => this.handleTabClick(DOM.tabUnsafePath, DOM.viewUnsafePath));
    },

    setupMenuListeners() {
        // Menu is now static - no toggle functionality needed
    },

    setupFileListeners() {
        // Simple file selector
        DOM.loadFileBtn.addEventListener('click', async () => {
            console.log('Load file button clicked'); // Debug
            DOM.fileSelector.classList.remove('hidden');
            await this.loadFileDropdown();
        });

        DOM.loadSelectedFileBtn.addEventListener('click', async () => {
            const selectedFile = DOM.fileDropdown.value;
            if (!selectedFile) {
                alert('Please select a file');
                return;
            }

            DOM.fileSelector.classList.add('hidden');
            await this.loadSelectedGraph(selectedFile);
        });

        DOM.cancelFileSelectionBtn.addEventListener('click', () => {
            DOM.fileSelector.classList.add('hidden');
        });

        // Node info popup close button
        DOM.closeNodePopupBtn.addEventListener('click', () => {
            DOM.nodeInfoPopup.classList.add('hidden');
        });

        // Close popup when clicking outside
        DOM.nodeInfoPopup.addEventListener('click', (event) => {
            if (event.target === DOM.nodeInfoPopup) {
                DOM.nodeInfoPopup.classList.add('hidden');
            }
        });
    },

    async loadFileDropdown() {
        try {
            console.log('Loading file dropdown...'); // Debug
            const files = await API.getAvailableFiles();
            console.log('Files received:', files); // Debug
            DOM.fileDropdown.innerHTML = '<option value="">Choose GraphML file...</option>';

            files.forEach(filename => {
                const option = document.createElement('option');
                option.value = filename;
                option.textContent = filename;
                DOM.fileDropdown.appendChild(option);
            });
            console.log('File dropdown populated successfully'); // Debug
        } catch (error) {
            console.error('Error loading file dropdown:', error); // Debug
            DOM.fileDropdown.innerHTML = '<option value="">Error loading files</option>';
        }
    },

    async loadSelectedGraph(filename) {
        DOM.loadingOverlay.classList.remove('hidden');

        // Set flag to prevent filter clearing during graph loading
        this.isLoadingGraph = true;

        try {
            const result = await API.analyzeGraph('custom', filename);

            // Update dashboard
            Dashboard.updateDashboard(result);

            // Store unsafe paths count globally for visualization
            AppState.totalUnsafePaths = result.unsafePaths || 0;

            // Reset visualization state for new graph
            Navigation.resetVisualizationState();

            // Store current graph file for full graph view
            this.currentGraphFile = filename;

            // Switch to dashboard tab after successful load
            this.handleTabClick(DOM.tabDashboard, DOM.viewDashboard);

            // Clear filters after successful graph load (when data is valid)
            if (typeof Pagination !== 'undefined') {
                console.log('Clearing filters after graph load');
                // Reset filter form only (don't reload paths since we have new graph)
                if (DOM.pathLengthSelect) DOM.pathLengthSelect.value = '';
                if (DOM.sourceNodeSelect) DOM.sourceNodeSelect.value = '';
                if (DOM.sinkNodeSelect) DOM.sinkNodeSelect.value = '';
                if (DOM.containNodeInput) DOM.containNodeInput.value = '';

                // Reset pagination state
                AppState.currentPage = 0;
                AppState.currentPathIndex = 0;
                AppState.pathCache.clear();

                // Hide any lingering "no results found" popup
                if (Pagination.hideNoResultsMessage) {
                    Pagination.hideNoResultsMessage();
                }

                // Hide any lingering "no unsafe paths" popup
                if (Pagination.hideNoUnsafePathsMessage) {
                    Pagination.hideNoUnsafePathsMessage();
                }
            }

        } catch (error) {
            console.error('Analysis failed:', error);
            alert('Failed to load graph: ' + error.message);
        } finally {
            DOM.loadingOverlay.classList.add('hidden');
            this.isLoadingGraph = false;
        }
    },

    handleTabClick(activeTab, activeView) {
        // Close any open popups before switching tabs
        this.closeAllPopups();

        // Clear filters when switching away from Unsafe Path Explorer
        // But not during graph loading to avoid null reference errors
        const currentActiveView = document.querySelector('.view.active');
        if (currentActiveView && currentActiveView.id === 'unsafe-path-view' && activeView.id !== 'unsafe-path-view' && !this.isLoadingGraph) {
            // Clear all filters when leaving Unsafe Path Explorer
            if (typeof Pagination !== 'undefined' && Pagination.clearFilters) {
                Pagination.clearFilters();
            }
        }

        // Remove active class from all tabs and views
        this.allTabs.forEach(tab => tab.classList.remove('active'));
        this.allViews.forEach(view => view.classList.remove('active'));

        // Add active class to selected tab and view
        activeTab.classList.add('active');
        activeView.classList.add('active');

        // Special handling for full graph view
        if (activeView === DOM.viewFullGraph) {
            setTimeout(() => {
                // Always ensure full graph visualization is properly initialized
                if (!FullGraphVisualization.canvas) {
                    FullGraphVisualization.init();
                }

                // Resize canvas for current viewport
                FullGraphVisualization.resizeCanvas();

                // Always redraw the graph if we have data (fix for disappearing graph)
                if (this.currentGraphFile) {
                    if (FullGraphVisualization.currentGraphFile === this.currentGraphFile && FullGraphVisualization.nodes.length > 0) {
                        // Graph is already loaded, just redraw it
                        console.log('Redrawing existing full graph');
                        FullGraphVisualization.redraw();
                    } else if (!FullGraphVisualization.currentGraphFile) {
                        // Load graph for the first time
                        console.log('Loading full graph for first time');
                        FullGraphVisualization.loadGraphFromFile(this.currentGraphFile);
                    }
                }
            }, 50);
        }

        // Special handling for unsafe path view
        if (activeView === DOM.viewUnsafePath) {
            // Show loading overlay if we have paths to load but haven't loaded them yet
            if (AppState.totalUnsafePaths > 0 && AppState.allPaths.length === 0) {
                this.showPathLoadingState();
            }

            setTimeout(() => {
                // Force a layout recalculation
                const container = document.getElementById('canvas-container');

                if (container) {
                    container.style.display = 'none';
                    const beforeReflow = container.offsetHeight;
                    container.style.display = '';
                    const afterReflow = container.offsetHeight;
                }

                Visualization.resizeCanvas();

                // Initialize visualization with lazy loading if not already done
                if (AppState.allPaths.length === 0 && AppState.totalUnsafePaths > 0) {
                    // Initialize and hide loading when done
                    Pagination.initializeVisualizationWithLazyLoading()
                        .then(() => {
                            this.hidePathLoadingState();
                        })
                        .catch((error) => {
                            console.error('Visualization failed, hiding loading overlay:', error);
                            this.hidePathLoadingState();
                        });
                } else if (AppState.totalUnsafePaths === 0) {
                    // Show styled message for no unsafe paths
                    this.hidePathLoadingState();
                    if (typeof Pagination !== 'undefined' && Pagination.showNoUnsafePathsMessage) {
                        Pagination.showNoUnsafePathsMessage();
                    }
                } else {
                    // Paths are already loaded, just ensure proper display
                    this.hidePathLoadingState();
                }
            }, 50);
        }
    },


    resetVisualizationState() {
        // Reset all path-related state
        AppState.allPaths = [];
        AppState.currentPathIndex = 0;
        AppState.totalPaths = 0;
        AppState.currentPage = 0;
        AppState.isLoadingPaths = false;
        AppState.pathCache.clear();

        // Reset visualization flags
        AppState.isVisualizationInitialized = false;

        // Stop any running simulation
        if (AppState.simulation) {
            AppState.simulation.stop();
            AppState.simulation = null;
        }

        // Clear canvas if it exists
        if (AppState.context) {
            AppState.context.clearRect(0, 0, AppState.width, AppState.height);
        }

        // Navigation buttons will be updated when paths are loaded

        // Reset full graph visualization state only when loading a new graph file
        if (FullGraphVisualization && FullGraphVisualization.simulation) {
            FullGraphVisualization.simulation.stop();
            FullGraphVisualization.simulation = null;
            FullGraphVisualization.nodes = [];
            FullGraphVisualization.links = [];
            FullGraphVisualization.currentGraphFile = null;

            if (FullGraphVisualization.context) {
                FullGraphVisualization.context.clearRect(0, 0, FullGraphVisualization.width, FullGraphVisualization.height);
            }
        }
    },


    /**
     * Show synchronized loading state for path visualization
     */
    showPathLoadingState() {
        // Show loading overlay
        DOM.pathLoadingOverlay.classList.remove('hidden');

        // Hide canvas and show placeholder
        const canvas = document.getElementById('path-visualization-canvas');
        const placeholder = document.getElementById('canvas-placeholder');

        if (canvas) canvas.style.display = 'none';
        if (placeholder) {
            placeholder.style.display = 'flex';
            placeholder.textContent = 'Loading unsafe paths visualization...';
        }

        console.log('Path loading state shown');
    },

    /**
     * Hide synchronized loading state for path visualization
     */
    hidePathLoadingState() {
        // Hide loading overlay
        DOM.pathLoadingOverlay.classList.add('hidden');

        // Show canvas and update placeholder
        const canvas = document.getElementById('path-visualization-canvas');
        const placeholder = document.getElementById('canvas-placeholder');

        if (canvas) canvas.style.display = 'block';
        if (placeholder) {
            if (AppState.allPaths.length > 0) {
                placeholder.style.display = 'none';
            } else {
                placeholder.style.display = 'flex';
                placeholder.textContent = AppState.totalUnsafePaths === 0
                    ? 'No unsafe paths found in this graph'
                    : 'Load a graph and switch to this view to explore unsafe paths';
            }
        }

        console.log('Path loading state hidden');
    },


    /**
     * Close all open popups when switching tabs
     */
    closeAllPopups() {
        // Close node info popup specifically
        if (DOM.nodeInfoPopup) {
            DOM.nodeInfoPopup.classList.add('hidden');
            // Reset any inline styles that might have been applied
            DOM.nodeInfoPopup.style.display = '';
            DOM.nodeInfoPopup.style.visibility = '';
        }

        // Close file selector popup
        if (DOM.fileSelector) {
            DOM.fileSelector.classList.add('hidden');
        }

        // Only target specific known popups to avoid breaking styling
        const specificPopups = document.querySelectorAll('#node-info-popup, #file-selector');
        specificPopups.forEach(popup => {
            if (!popup.classList.contains('hidden')) {
                popup.classList.add('hidden');
                // Reset inline styles
                popup.style.display = '';
                popup.style.visibility = '';
            }
        });

        console.log('Specific popups closed');
    },

};