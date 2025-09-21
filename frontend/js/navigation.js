/* Navigation Module - Tab Switching & Menu Management */

const Navigation = {
    allTabs: [],
    allViews: [],
    currentGraphFile: null,

    init() {
        // Set up tab arrays after DOM is ready
        this.allTabs = [DOM.tabDashboard, DOM.tabFullGraph, DOM.tabUnsafePath, DOM.tabSafePath];
        this.allViews = [DOM.viewDashboard, DOM.viewFullGraph, DOM.viewUnsafePath, DOM.viewSafePath];

        this.setupTabListeners();
        this.setupMenuListeners();
        this.setupFileListeners();

        // Initially disable tabs that require a graph
        this.updateTabStates();
    },

    setupTabListeners() {
        DOM.tabDashboard.addEventListener('click', () => this.handleTabClick(DOM.tabDashboard, DOM.viewDashboard));
        DOM.tabFullGraph.addEventListener('click', () => this.handleTabClick(DOM.tabFullGraph, DOM.viewFullGraph));
        DOM.tabUnsafePath.addEventListener('click', () => this.handleTabClick(DOM.tabUnsafePath, DOM.viewUnsafePath));
        DOM.tabSafePath.addEventListener('click', () => this.handleTabClick(DOM.tabSafePath, DOM.viewSafePath));
    },

    setupMenuListeners() {
        // Menu is now static - no toggle functionality needed
    },

    setupFileListeners() {
        // Simple file selector
        DOM.loadFileBtn.addEventListener('click', async () => {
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

        // Safe path node info popup close button
        DOM.closeSafeNodePopupBtn.addEventListener('click', () => {
            DOM.safeNodeInfoPopup.classList.add('hidden');
        });

        // Close safe path popup when clicking outside
        DOM.safeNodeInfoPopup.addEventListener('click', (event) => {
            if (event.target === DOM.safeNodeInfoPopup) {
                DOM.safeNodeInfoPopup.classList.add('hidden');
            }
        });
    },

    async loadFileDropdown() {
        try {
            const files = await API.getAvailableFiles();
            DOM.fileDropdown.innerHTML = '<option value="">Choose GraphML file...</option>';

            files.forEach(filename => {
                const option = document.createElement('option');
                option.value = filename;
                option.textContent = filename;
                DOM.fileDropdown.appendChild(option);
            });
        } catch (error) {
            console.error('Error loading file dropdown:', error);
            DOM.fileDropdown.innerHTML = '<option value="">Error loading files</option>';
        }
    },

    async loadSelectedGraph(filename) {
        DOM.loadingOverlay.classList.remove('hidden');

        // Set flag to prevent filter clearing during graph loading
        this.isLoadingGraph = true;

        try {
            const result = await API.analyzeGraph(filename);

            // Update dashboard
            Dashboard.updateDashboard(result);

            // Store unsafe paths count globally for visualization
            AppState.totalUnsafePaths = result.unsafePaths || 0;

            // Store safe paths count globally for visualization
            AppState.totalSafePaths = result.safePaths || 0;

            // Update filter button states based on path counts
            this.updateFilterButtonStates();

            // Reset visualization state for new graph
            Navigation.resetVisualizationState();

            // Store current graph file for full graph view
            this.currentGraphFile = filename;

            // Enable tabs now that graph is loaded
            this.updateTabStates();

            // Switch to dashboard tab after successful load
            this.handleTabClick(DOM.tabDashboard, DOM.viewDashboard);

            // Clear filters after successful graph load (when data is valid)
            if (typeof Pagination !== 'undefined') {
                // Reset unsafe path filter form only (don't reload paths since we have new graph)
                if (DOM.pathLengthSelect) DOM.pathLengthSelect.value = '';
                if (DOM.sourceNodeSelect) DOM.sourceNodeSelect.value = '';
                if (DOM.sinkNodeSelect) DOM.sinkNodeSelect.value = '';
                if (DOM.containNodeInput) DOM.containNodeInput.value = '';

                // Reset unsafe path pagination state
                AppState.currentPage = 0;
                AppState.currentPathIndex = 0;
                AppState.pathCache.clear();

                // Reset safe path filter form
                const safePathLengthSelect = document.getElementById('safe-path-length-select');
                const safeSourceNodeSelect = document.getElementById('safe-source-node');
                const safeSinkNodeSelect = document.getElementById('safe-sink-node');
                const safeContainNodeInput = document.getElementById('safe-contain-node');

                if (safePathLengthSelect) safePathLengthSelect.value = '';
                if (safeSourceNodeSelect) safeSourceNodeSelect.value = '';
                if (safeSinkNodeSelect) safeSinkNodeSelect.value = '';
                if (safeContainNodeInput) safeContainNodeInput.value = '';

                // Hide any lingering "no results found" popup
                if (Pagination.hideNoResultsMessage) {
                    Pagination.hideNoResultsMessage();
                }

                // Also clear safe path state and hide any safe path messages
                AppState.currentSafePage = 0;
                AppState.currentSafePathIndex = 0;
                AppState.safePathCache.clear();

                // Hide any lingering "no safe results found" popup
                if (SafePagination.hideNoResultsMessage) {
                    SafePagination.hideNoResultsMessage();
                }

                // Hide any lingering "no safe paths" popup
                if (SafePagination.hideNoSafePathsMessage) {
                    SafePagination.hideNoSafePathsMessage();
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
            // Only clear filters if there are actually unsafe paths to clear
            if (typeof Pagination !== 'undefined' && Pagination.clearFilters && AppState.totalUnsafePaths > 0) {
                Pagination.clearFilters();
            }
        }

        // Clear filters when switching away from Safe Path Explorer
        // But not during graph loading to avoid null reference errors
        if (currentActiveView && currentActiveView.id === 'safe-path-view' && activeView.id !== 'safe-path-view' && !this.isLoadingGraph) {
            // Clear all filters when leaving Safe Path Explorer
            // Only clear filters if there are actually safe paths to clear
            if (typeof SafePagination !== 'undefined' && SafePagination.clearFilters && AppState.totalSafePaths > 0) {
                SafePagination.clearFilters();
            }
        }

        // Remove active class from all tabs and views
        this.allTabs.forEach(tab => tab.classList.remove('active'));
        this.allViews.forEach(view => view.classList.remove('active'));

        // Add active class to selected tab and view
        activeTab.classList.add('active');
        activeView.classList.add('active');


        // Update query displays when switching to path explorer views
        if (activeView.id === 'unsafe-path-view' && typeof updateUnsafePathsQuery === 'function') {
            setTimeout(() => updateUnsafePathsQuery(), 100);
        }
        if (activeView.id === 'safe-path-view' && typeof updateSafePathsQuery === 'function') {
            setTimeout(() => updateSafePathsQuery(), 100);
        }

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
                        FullGraphVisualization.redraw();
                    } else if (!FullGraphVisualization.currentGraphFile) {
                        // Load graph for the first time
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
                    container.offsetHeight; // Force reflow
                    container.style.display = '';
                    container.offsetHeight; // Force reflow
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

        // Special handling for safe path view
        if (activeView === DOM.viewSafePath) {
            // Show loading overlay if we have safe paths to load but haven't loaded them yet
            if (AppState.totalSafePaths > 0 && AppState.allSafePaths.length === 0) {
                this.showSafePathLoadingState();
            }

            setTimeout(() => {
                // Force a layout recalculation
                const container = document.getElementById('safe-canvas-container');

                if (container) {
                    container.style.display = 'none';
                    container.offsetHeight; // Force reflow
                    container.style.display = '';
                    container.offsetHeight; // Force reflow
                }

                SafeVisualization.resizeCanvas();

                // Initialize visualization with lazy loading if not already done
                if (AppState.allSafePaths.length === 0 && AppState.totalSafePaths > 0) {
                    // Initialize and hide loading when done
                    SafePagination.initializeVisualizationWithLazyLoading()
                        .then(() => {
                            this.hideSafePathLoadingState();
                        })
                        .catch((error) => {
                            console.error('Safe visualization failed, hiding loading overlay:', error);
                            this.hideSafePathLoadingState();
                        });
                } else if (AppState.totalSafePaths === 0) {
                    // Show styled message for no safe paths
                    this.hideSafePathLoadingState();
                    if (typeof SafePagination !== 'undefined' && SafePagination.showNoSafePathsMessage) {
                        SafePagination.showNoSafePathsMessage();
                    }
                } else {
                    // Paths are already loaded, just ensure proper display
                    this.hideSafePathLoadingState();
                }
            }, 50);
        }
    },


    resetVisualizationState() {
        // Reset all unsafe path-related state
        AppState.allPaths = [];
        AppState.currentPathIndex = 0;
        AppState.totalPaths = 0;
        AppState.currentPage = 0;
        AppState.isLoadingPaths = false;
        AppState.pathCache.clear();

        // Reset all safe path-related state
        AppState.allSafePaths = [];
        AppState.currentSafePathIndex = 0;
        AppState.currentSafePage = 0;
        AppState.totalSafePathsOnPage = 0;
        AppState.safePathCache.clear();

        // Reset visualization flags
        AppState.isVisualizationInitialized = false;
        AppState.isSafeVisualizationInitialized = false;

        // Stop any running simulations
        if (AppState.simulation) {
            AppState.simulation.stop();
            AppState.simulation = null;
        }
        if (AppState.safeSimulation) {
            AppState.safeSimulation.stop();
            AppState.safeSimulation = null;
        }

        // Clear canvases if they exist
        if (AppState.context) {
            AppState.context.clearRect(0, 0, AppState.width, AppState.height);
        }
        if (AppState.safeContext) {
            AppState.safeContext.clearRect(0, 0, AppState.safeWidth, AppState.safeHeight);
        }

        // Clear path counter displays
        if (DOM.pathCounterSpan) {
            DOM.pathCounterSpan.textContent = '';
        }
        const safePathCounterSpan = document.getElementById('safe-path-counter-span');
        if (safePathCounterSpan) {
            safePathCounterSpan.textContent = '';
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

        // Hide canvas and placeholder to avoid overlap
        const canvas = document.getElementById('path-visualization-canvas');
        const placeholder = document.getElementById('canvas-placeholder');

        if (canvas) canvas.style.display = 'none';
        if (placeholder) placeholder.style.display = 'none';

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
            placeholder.style.display = 'none';
        }

    },

    /**
     * Show synchronized loading state for safe path visualization
     */
    showSafePathLoadingState() {
        // Show loading overlay
        const safePathLoadingOverlay = document.getElementById('safe-path-loading-overlay');
        if (safePathLoadingOverlay) {
            safePathLoadingOverlay.classList.remove('hidden');
        }

        // Hide canvas and placeholder to avoid overlap
        const canvas = document.getElementById('safe-path-visualization-canvas');
        const placeholder = document.getElementById('safe-canvas-placeholder');

        if (canvas) canvas.style.display = 'none';
        if (placeholder) placeholder.style.display = 'none';

    },

    /**
     * Hide synchronized loading state for safe path visualization
     */
    hideSafePathLoadingState() {
        // Hide loading overlay
        const safePathLoadingOverlay = document.getElementById('safe-path-loading-overlay');
        if (safePathLoadingOverlay) {
            safePathLoadingOverlay.classList.add('hidden');
        }

        // Show canvas and update placeholder
        const canvas = document.getElementById('safe-path-visualization-canvas');
        const placeholder = document.getElementById('safe-canvas-placeholder');

        if (canvas) canvas.style.display = 'block';
        if (placeholder) {
            placeholder.style.display = 'none';
        }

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

        // Close safe path node info popup specifically
        if (DOM.safeNodeInfoPopup) {
            DOM.safeNodeInfoPopup.classList.add('hidden');
            // Reset any inline styles that might have been applied
            DOM.safeNodeInfoPopup.style.display = '';
            DOM.safeNodeInfoPopup.style.visibility = '';
        }

        // Close file selector popup
        if (DOM.fileSelector) {
            DOM.fileSelector.classList.add('hidden');
        }

        // Only target specific known popups to avoid breaking styling
        const specificPopups = document.querySelectorAll('#node-info-popup, #safe-node-info-popup, #file-selector');
        specificPopups.forEach(popup => {
            if (!popup.classList.contains('hidden')) {
                popup.classList.add('hidden');
                // Reset inline styles
                popup.style.display = '';
                popup.style.visibility = '';
            }
        });

    },

    /**
     * Update filter button states based on path counts
     */
    updateFilterButtonStates() {
        // Update unsafe path filters
        const unsafeApplyBtn = DOM.applyFiltersBtn;
        const unsafeClearBtn = DOM.clearFiltersBtn;

        if (unsafeApplyBtn) {
            if (AppState.totalUnsafePaths === 0) {
                unsafeApplyBtn.disabled = true;
                unsafeApplyBtn.classList.add('disabled');
                unsafeApplyBtn.title = 'No unsafe paths available to filter';
            } else {
                unsafeApplyBtn.disabled = false;
                unsafeApplyBtn.classList.remove('disabled');
                unsafeApplyBtn.title = 'Apply current filter settings';
            }
        }

        if (unsafeClearBtn) {
            if (AppState.totalUnsafePaths === 0) {
                unsafeClearBtn.disabled = true;
                unsafeClearBtn.classList.add('disabled');
                unsafeClearBtn.title = 'No unsafe paths available';
            } else {
                unsafeClearBtn.disabled = false;
                unsafeClearBtn.classList.remove('disabled');
                unsafeClearBtn.title = 'Clear all filters';
            }
        }

        // Update safe path filters
        const safeApplyBtn = document.getElementById('safe-apply-filters-btn');
        const safeClearBtn = document.getElementById('safe-clear-filters-btn');

        if (safeApplyBtn) {
            if (AppState.totalSafePaths === 0) {
                safeApplyBtn.disabled = true;
                safeApplyBtn.classList.add('disabled');
                safeApplyBtn.title = 'No safe paths available to filter';
            } else {
                safeApplyBtn.disabled = false;
                safeApplyBtn.classList.remove('disabled');
                safeApplyBtn.title = 'Apply current filter settings';
            }
        }

        if (safeClearBtn) {
            if (AppState.totalSafePaths === 0) {
                safeClearBtn.disabled = true;
                safeClearBtn.classList.add('disabled');
                safeClearBtn.title = 'No safe paths available';
            } else {
                safeClearBtn.disabled = false;
                safeClearBtn.classList.remove('disabled');
                safeClearBtn.title = 'Clear all filters';
            }
        }
    },

    /**
     * Update tab states based on whether a graph is loaded
     */
    updateTabStates() {
        const graphRequiredTabs = [DOM.tabFullGraph, DOM.tabUnsafePath, DOM.tabSafePath];

        if (this.currentGraphFile) {
            // Graph loaded - enable all tabs
            graphRequiredTabs.forEach(tab => {
                tab.classList.remove('disabled');
                tab.style.pointerEvents = 'auto';
                tab.style.opacity = '1';
                tab.title = '';
            });
        } else {
            // No graph loaded - disable tabs that require a graph
            graphRequiredTabs.forEach(tab => {
                tab.classList.add('disabled');
                tab.style.pointerEvents = 'none';
                tab.style.opacity = '0.5';
                tab.title = 'Load a graph first';
            });
        }
    }

};