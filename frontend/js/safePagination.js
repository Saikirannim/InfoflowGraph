/* Safe Path Pagination Module - Path Loading & Navigation for Safe Paths */

const SafePagination = {

    init() {
        this.setupNavigationListeners();
        this.setupFilterListeners();
    },

    setupNavigationListeners() {
        // Safe path navigation buttons
        const safeBackPathBtn = document.getElementById('safe-back-path-btn');
        const safeNextPathBtn = document.getElementById('safe-next-path-btn');
        const safePathCounterSpan = document.getElementById('safe-path-counter-span');

        if (safeBackPathBtn) {
            safeBackPathBtn.addEventListener('click', (e) => {
                if (!safeBackPathBtn.disabled && !safeBackPathBtn.classList.contains('disabled')) {
                    this.navigatePaths(-1);
                }
            });
        }

        if (safeNextPathBtn) {
            safeNextPathBtn.addEventListener('click', (e) => {
                if (!safeNextPathBtn.disabled && !safeNextPathBtn.classList.contains('disabled')) {
                    this.navigatePaths(1);
                }
            });
        }

        // Make safe path counter clickable for jump-to functionality
        if (safePathCounterSpan) {
            safePathCounterSpan.addEventListener('click', (e) => {
                // Only make editable if clicking on the path number span
                if (e.target.classList.contains('editable-path-number')) {
                    this.makePathNumberEditable(e.target);
                }
            });
        }
    },

    setupFilterListeners() {
        // Safe path filter buttons
        const safeApplyFiltersBtn = document.getElementById('safe-apply-filters-btn');
        const safeClearFiltersBtn = document.getElementById('safe-clear-filters-btn');

        if (safeApplyFiltersBtn) {
            safeApplyFiltersBtn.addEventListener('click', () => {
                this.applyFilters();
            });
        }

        if (safeClearFiltersBtn) {
            safeClearFiltersBtn.addEventListener('click', () => {
                this.clearFilters();
            });
        }
    },

    async loadSafePathsPage(page, filters = {}) {
        try {
            AppState.isLoadingSafePaths = true;

            // Check cache first
            const cacheKey = `safe-${page}-${JSON.stringify(filters)}`;
            if (AppState.safePathCache.has(cacheKey)) {
                return AppState.safePathCache.get(cacheKey);
            }

            const pageData = await API.loadSafePathsPage(page, filters);

            // Cache the result
            AppState.safePathCache.set(cacheKey, pageData);

            return pageData;
        } catch (error) {
            console.error(`Error loading safe paths page ${page}:`, error);
            throw error;
        } finally {
            AppState.isLoadingSafePaths = false;
        }
    },

    /**
     * Initialize safe path visualization with lazy loading
     */
    async initializeVisualizationWithLazyLoading() {
        if (AppState.totalSafePaths === 0) {
            return;
        }

        // Load first page of safe paths
        const firstPage = await this.loadSafePathsPage(0);

        if (!firstPage || firstPage.paths.length === 0) {
            return;
        }
        AppState.allSafePaths = firstPage.paths;
        AppState.currentSafePage = 0;
        AppState.currentSafePathIndex = 0;
        AppState.totalSafePathsOnPage = AppState.allSafePaths.length;


        // Initialize D3 safe path visualization
        SafeVisualization.initializeVisualization();

        this.updatePathCounter();
        this.updateNavigationButtons();

        this.populateFilterDropdowns(firstPage);

        // Update query display now that we have the data
        if (typeof updateSafePathsQuery === 'function') {
            updateSafePathsQuery();
        }

        if (AppState.totalSafePaths > AppState.pageSize) {
            this.loadSafePathsPage(1); // Preload next page
        }
    },

    /**
     * Navigate between safe paths
     */
    async navigatePaths(direction) {
        if (!AppState.allSafePaths || AppState.allSafePaths.length === 0) {
            return;
        }

        const newIndex = AppState.currentSafePathIndex + direction;

        // Check if we need to load a new page
        if (newIndex < 0) {
            // Going backwards - need previous page
            if (AppState.currentSafePage > 0) {
                await this.loadPage(AppState.currentSafePage - 1);
                AppState.currentSafePathIndex = AppState.allSafePaths.length - 1; // Go to last path of previous page
            } else {
                return; // Already at first page, first path
            }
        } else if (newIndex >= AppState.allSafePaths.length) {
            // Going forwards - need next page
            const totalPages = Math.ceil(AppState.totalSafePaths / AppState.pageSize);
            if (AppState.currentSafePage < totalPages - 1) {
                await this.loadPage(AppState.currentSafePage + 1);
                AppState.currentSafePathIndex = 0; // Go to first path of next page
            } else {
                return; // Already at last page, last path
            }
        } else {
            // Stay on current page
            AppState.currentSafePathIndex = newIndex;
        }

        // Render the new safe path
        SafeVisualization.renderPath(AppState.currentSafePathIndex);
        this.updatePathCounter();
        this.updateNavigationButtons();
    },

    /**
     * Load a specific page of safe paths
     */
    async loadPage(pageNumber) {
        try {
            const filters = this.getCurrentFilters();
            const pageData = await this.loadSafePathsPage(pageNumber, filters);

            if (pageData && pageData.paths.length > 0) {
                AppState.allSafePaths = pageData.paths;
                AppState.currentSafePage = pageNumber;
                AppState.totalSafePathsOnPage = AppState.allSafePaths.length;
            }
        } catch (error) {
            console.error(`Failed to load safe page ${pageNumber}:`, error);
        }
    },

    /**
     * Update safe path counter display
     */
    updatePathCounter() {
        const safePathCounterSpan = document.getElementById('safe-path-counter-span');
        if (!safePathCounterSpan) return;

        if (AppState.totalSafePaths === 0 || !AppState.allSafePaths || AppState.allSafePaths.length === 0) {
            safePathCounterSpan.textContent = "No paths loaded";
            return;
        }

        // Calculate global path number across all pages
        const currentGlobalIndex = (AppState.currentSafePage * AppState.pageSize) + AppState.currentSafePathIndex + 1;
        const totalPaths = AppState.totalSafePaths;

        // Make only the path number clickable
        safePathCounterSpan.innerHTML = `Path <span class="editable-path-number" data-path-number="${currentGlobalIndex}">${currentGlobalIndex}</span> of ${totalPaths.toLocaleString()}`;
    },

    /**
     * Update safe path counter display (alias for updatePathCounter)
     */
    updateSafePathCounter() {
        this.updatePathCounter();
    },

    /**
     * Update safe navigation button states (alias for updateNavigationButtons)
     */
    updateSafeNavigationButtons() {
        this.updateNavigationButtons();
    },
    updateNavigationButtons() {
        const safeBackPathBtn = document.getElementById('safe-back-path-btn');
        const safeNextPathBtn = document.getElementById('safe-next-path-btn');

        if (!safeBackPathBtn || !safeNextPathBtn) return;

        // If no paths are loaded, disable both buttons
        if (AppState.totalSafePaths === 0 || !AppState.allSafePaths || AppState.allSafePaths.length === 0) {
            safeBackPathBtn.disabled = true;
            safeBackPathBtn.classList.add('disabled');
            safeNextPathBtn.disabled = true;
            safeNextPathBtn.classList.add('disabled');
            return;
        }

        const currentGlobalIndex = (AppState.currentSafePage * AppState.pageSize) + AppState.currentSafePathIndex;
        const totalPaths = AppState.totalSafePaths;

        const canGoBack = currentGlobalIndex > 0;
        const canGoForward = currentGlobalIndex < totalPaths - 1;

        // Update back button
        safeBackPathBtn.disabled = !canGoBack;
        safeBackPathBtn.classList.toggle('disabled', !canGoBack);

        // Update forward button
        safeNextPathBtn.disabled = !canGoForward;
        safeNextPathBtn.classList.toggle('disabled', !canGoForward);
    },

    /**
     * Get current filter values
     */
    getCurrentFilters() {
        const safePathLengthSelect = document.getElementById('safe-path-length-select');
        const safeSourceNodeSelect = document.getElementById('safe-source-node');
        const safeSinkNodeSelect = document.getElementById('safe-sink-node');
        const safeContainNodeInput = document.getElementById('safe-contain-node');

        return {
            pathLength: safePathLengthSelect?.value || '',
            sourceId: safeSourceNodeSelect?.value || '',
            sinkId: safeSinkNodeSelect?.value || '',
            containsNodeId: safeContainNodeInput?.value || ''
        };
    },

    /**
     * Apply current filters
     */
    async applyFilters() {
        try {
            // Only attempt to apply filters if we have safe paths available
            if (AppState.totalSafePaths === 0) {
                console.log('No safe paths available to filter');
                return;
            }

            const filters = this.getCurrentFilters();

            // Clear cache when applying new filters
            AppState.safePathCache.clear();

            // Reset to first page
            AppState.currentSafePage = 0;
            AppState.currentSafePathIndex = 0;

            // Load first page with filters
            const firstPage = await this.loadSafePathsPage(0, filters);

            if (firstPage && firstPage.paths.length > 0) {
                // Hide any existing no results message
                this.hideNoResultsMessage();

                AppState.allSafePaths = firstPage.paths;
                AppState.totalSafePaths = firstPage.totalCount;
                AppState.totalSafePathsOnPage = AppState.allSafePaths.length;

                // Re-initialize visualization with filtered data
                SafeVisualization.renderPath(0);
                this.updatePathCounter();
                this.updateNavigationButtons();

                // Update query display now that we have the data
                if (typeof updateSafePathsQuery === 'function') {
                    updateSafePathsQuery();
                }
            } else {
                this.showNoResultsMessage();
            }
        } catch (error) {
            console.error('Error applying safe path filters:', error);
            // Don't show error to user for no graph loaded case
        }
    },

    /**
     * Clear all filters
     */
    async clearFilters() {
        try {
            // Reset filter form
            const safePathLengthSelect = document.getElementById('safe-path-length-select');
            const safeSourceNodeSelect = document.getElementById('safe-source-node');
            const safeSinkNodeSelect = document.getElementById('safe-sink-node');
            const safeContainNodeInput = document.getElementById('safe-contain-node');

            if (safePathLengthSelect) safePathLengthSelect.value = '';
            if (safeSourceNodeSelect) safeSourceNodeSelect.value = '';
            if (safeSinkNodeSelect) safeSinkNodeSelect.value = '';
            if (safeContainNodeInput) safeContainNodeInput.value = '';

            // Reset pagination state
            AppState.currentSafePage = 0;
            AppState.currentSafePathIndex = 0;
            AppState.safePathCache.clear(); // Clear cache to force fresh data

            // Only attempt to reload data if we have safe paths available
            if (AppState.totalSafePaths > 0) {
                // Reload first page without filters
                const unfiltered = await this.loadSafePathsPage(0, {});

                if (unfiltered && unfiltered.paths && unfiltered.paths.length > 0) {
                    // Hide any existing no results message
                    this.hideNoResultsMessage();

                    AppState.allSafePaths = unfiltered.paths;
                    AppState.totalSafePaths = unfiltered.totalCount || unfiltered.paths.length;
                    AppState.totalSafePathsOnPage = AppState.allSafePaths.length;

                    // Re-initialize visualization
                    SafeVisualization.renderPath(0);
                    this.updatePathCounter();
                    this.updateNavigationButtons();

                    // Update query display now that we have the data
                    if (typeof updateSafePathsQuery === 'function') {
                        updateSafePathsQuery();
                    }
                }
            } else {
                // No safe paths available - just clear the filters without trying to load data
                AppState.allSafePaths = [];
                AppState.totalSafePathsOnPage = 0;
                this.updatePathCounter();
                this.updateNavigationButtons();
            }

        } catch (error) {
            console.error('Error clearing safe path filters:', error);
            // Don't show error to user for no graph loaded case
        }
    },

    /**
     * Populate filter dropdowns with safe path data
     */
    populateFilterDropdowns(pageData) {
        if (!pageData.sourceIds || !pageData.sinkIds) return;

        const safeSourceSelect = document.getElementById('safe-source-node');
        const safeSinkSelect = document.getElementById('safe-sink-node');

        // Populate source dropdown
        if (safeSourceSelect) {
            safeSourceSelect.innerHTML = '<option value="">Any Source</option>';
            pageData.sourceIds.forEach(sourceId => {
                const option = document.createElement('option');
                option.value = sourceId;
                option.textContent = sourceId;
                safeSourceSelect.appendChild(option);
            });
        }

        // Populate sink dropdown
        if (safeSinkSelect) {
            safeSinkSelect.innerHTML = '<option value="">Any Sink</option>';
            pageData.sinkIds.forEach(sinkId => {
                const option = document.createElement('option');
                option.value = sinkId;
                option.textContent = sinkId;
                safeSinkSelect.appendChild(option);
            });
        }
    },

    /**
     * Make path number editable for jump-to functionality
     */
    makePathNumberEditable(element) {
        const currentValue = element.dataset.pathNumber || element.textContent;
        const currentNumber = parseInt(currentValue);
        const input = document.createElement('input');
        input.type = 'number';
        input.value = currentNumber;
        input.min = 1;
        input.max = AppState.totalSafePaths;
        input.style.cssText = `
            width: ${Math.max(60, currentValue.length * 12)}px;
            padding: 2px 4px;
            text-align: center;
            border: 1px solid #ccc;
            border-radius: 3px;
            font-size: inherit;
        `;

        const finishEdit = async () => {
            const newNumber = parseInt(input.value);
            if (newNumber >= 1 && newNumber <= AppState.totalSafePaths) {
                await this.jumpToGlobalPath(newNumber);
            }
            // Restore original display
            this.updatePathCounter();
        };

        input.addEventListener('blur', finishEdit);
        input.addEventListener('keydown', (e) => {
            if (e.key === 'Enter') {
                e.preventDefault();
                finishEdit();
            }
        });

        element.parentNode.replaceChild(input, element);
        input.focus();
        input.select();
    },

    /**
     * Jump to a specific global safe path number
     */
    async jumpToGlobalPath(globalPathNumber) {
        const pathIndex = globalPathNumber - 1; // Convert to 0-based index
        const targetPage = Math.floor(pathIndex / AppState.pageSize);
        const targetIndexOnPage = pathIndex % AppState.pageSize;

        if (targetPage !== AppState.currentSafePage) {
            await this.loadPage(targetPage);
        }

        AppState.currentSafePathIndex = targetIndexOnPage;
        SafeVisualization.renderPath(AppState.currentSafePathIndex);
        this.updatePathCounter();
        this.updateNavigationButtons();
    },

    /**
     * Show message when no safe paths are found
     */
    showNoSafePathsMessage() {
        const container = document.getElementById('safe-canvas-container');
        const canvas = document.getElementById('safe-path-visualization-canvas');
        const pathInfo = document.getElementById('safe-path-info');
        let noPathsDiv = document.getElementById('no-safe-paths-message');

        // Hide the canvas and path info panel
        if (canvas) {
            canvas.style.display = 'none';
        }

        if (pathInfo) {
            pathInfo.style.display = 'none';
        }

        // Clear current visualization
        if (AppState.safeContext) {
            AppState.safeContext.clearRect(0, 0, AppState.safeWidth, AppState.safeHeight);
        }

        // Stop any running simulation
        if (AppState.safeSimulation) {
            AppState.safeSimulation.stop();
        }

        if (!noPathsDiv) {
            noPathsDiv = document.createElement('div');
            noPathsDiv.id = 'no-safe-paths-message';
            noPathsDiv.className = 'placeholder-text';
            noPathsDiv.style.cssText = `
                position: absolute;
                top: 50%;
                left: 50%;
                transform: translate(-50%, -50%);
                text-align: center;
                color: #6b7280;
                z-index: 1000;
                background: white;
                padding: 20px;
                border-radius: 8px;
                box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
            `;
            container.appendChild(noPathsDiv);
        }

        noPathsDiv.innerHTML = `
            <h3 style="margin: 0 0 10px 0; color: #374151;">No Safe Paths Found</h3>
            <p style="margin: 5px 0;">This graph contains no safe paths</p>
            <p style="font-size: 0.9em; margin-top: 10px; color: #6b7280;">The graph has been successfully analyzed</p>
        `;

        noPathsDiv.style.display = 'block';

        // Update navigation to reflect no paths
        this.updateSafePathCounter();
        this.updateSafeNavigationButtons();

    },

    /**
     * Hide no safe paths message and restore canvas visibility
     */
    hideNoSafePathsMessage() {
        const noPathsDiv = document.getElementById('no-safe-paths-message');
        const canvas = document.getElementById('safe-path-visualization-canvas');
        const pathInfo = document.getElementById('safe-path-info');

        if (noPathsDiv) {
            noPathsDiv.style.display = 'none';
        }

        if (canvas) {
            canvas.style.display = 'block';
        }

        if (pathInfo) {
            pathInfo.style.display = 'block';
        }

    },

    /**
     * Show message when no results found after filtering
     */
    showNoResultsMessage() {
        const container = document.getElementById('safe-canvas-container');
        const canvas = document.getElementById('safe-path-visualization-canvas');
        const pathInfo = document.getElementById('safe-path-info');
        let noResultsDiv = document.getElementById('safe-no-results-message');

        // Hide the canvas and path info panel to make sure the message is visible
        if (canvas) {
            canvas.style.display = 'none';
        }

        if (pathInfo) {
            pathInfo.style.display = 'none';
        }

        // Clear current visualization
        if (AppState.safeContext) {
            AppState.safeContext.clearRect(0, 0, AppState.safeWidth, AppState.safeHeight);
        }

        // Stop any running simulation
        if (AppState.safeSimulation) {
            AppState.safeSimulation.stop();
        }

        // Clear paths and reset state
        AppState.allSafePaths = [];
        AppState.currentSafePathIndex = 0;
        AppState.totalSafePathsOnPage = 0;

        if (!noResultsDiv) {
            noResultsDiv = document.createElement('div');
            noResultsDiv.id = 'safe-no-results-message';
            noResultsDiv.className = 'placeholder-text';
            noResultsDiv.style.cssText = `
                position: absolute;
                top: 50%;
                left: 50%;
                transform: translate(-50%, -50%);
                text-align: center;
                color: #6b7280;
                z-index: 1000;
                background: white;
                padding: 20px;
                border-radius: 8px;
                box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
            `;
            container.appendChild(noResultsDiv);
        }

        noResultsDiv.innerHTML = `
            <h3 style="margin: 0 0 10px 0; color: #374151;">No Results Found</h3>
            <p style="margin: 5px 0;">No safe paths found matching your filters</p>
            <p style="font-size: 0.9em; margin-top: 10px; color: #6b7280;">Try adjusting your search criteria</p>
        `;

        noResultsDiv.style.display = 'block';

        // Update navigation to reflect no paths
        this.updateSafePathCounter();
        this.updateSafeNavigationButtons();

    },

    /**
     * Hide no results message and restore canvas visibility
     */
    hideNoResultsMessage() {
        const noResultsDiv = document.getElementById('safe-no-results-message');
        const canvas = document.getElementById('safe-path-visualization-canvas');
        const pathInfo = document.getElementById('safe-path-info');

        if (noResultsDiv) {
            noResultsDiv.style.display = 'none';
        }

        if (canvas) {
            canvas.style.display = 'block';
        }

        if (pathInfo) {
            pathInfo.style.display = 'block';
        }

    }
};