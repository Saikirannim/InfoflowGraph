/* Pagination Module - Path Loading & Navigation */

const Pagination = {
    unfilteredPaths: [], // Store original paths for filtering

    init() {
        console.log('Initializing Pagination...');
        this.setupNavigationListeners();
        this.setupFilterListeners();
        console.log('Pagination initialized');
    },

    setupNavigationListeners() {
        // Path navigation buttons
        DOM.backPathBtn.addEventListener('click', (e) => {
            if (!DOM.backPathBtn.disabled && !DOM.backPathBtn.classList.contains('disabled')) {
                this.navigatePaths(-1);
            }
        });

        DOM.nextPathBtn.addEventListener('click', (e) => {
            if (!DOM.nextPathBtn.disabled && !DOM.nextPathBtn.classList.contains('disabled')) {
                this.navigatePaths(1);
            }
        });

        // Make path counter clickable for jump-to functionality
        if (DOM.pathCounterSpan) {
            DOM.pathCounterSpan.addEventListener('click', (e) => {
                // Only make editable if clicking on the path number span
                if (e.target.classList.contains('editable-path-number')) {
                    this.makePathNumberEditable(e.target);
                }
            });
        }
    },

    setupFilterListeners() {
        // Filter buttons
        DOM.applyFiltersBtn?.addEventListener('click', () => {
            this.applyFilters();
        });

        DOM.clearFiltersBtn?.addEventListener('click', () => {
            this.clearFilters();
        });
    },

    async loadPathsPage(page, filters = {}) {
        try {
            AppState.isLoadingPaths = true;

            // Check cache first
            const cacheKey = `${page}-${JSON.stringify(filters)}`;
            if (AppState.pathCache.has(cacheKey)) {
                console.log(`Loading page ${page} from cache`);
                return AppState.pathCache.get(cacheKey);
            }

            console.log(`Loading page ${page} from API...`);
            const pageData = await API.loadUnsafePathsPage(page, filters);

            // Cache the result
            AppState.pathCache.set(cacheKey, pageData);

            return pageData;
        } catch (error) {
            console.error(`Error loading page ${page}:`, error);
            throw error;
        } finally {
            AppState.isLoadingPaths = false;
        }
    },

    /**
     * Initialize visualization with lazy loading (Two-Phase Analysis)
     */
    async initializeVisualizationWithLazyLoading() {
        if (AppState.totalUnsafePaths === 0) {
            console.log('NO UNSAFE PATHS TO VISUALIZE');
            return;
        }

        console.log('LOADING FIRST PAGE OF PATHS...');

        // Load first page of paths
        const firstPage = await this.loadPathsPage(0);

        console.log('FIRST PAGE LOADED:', {
            success: !!firstPage,
            pathsCount: firstPage?.paths?.length || 0,
            totalCount: firstPage?.totalCount || 0,
            pageSize: firstPage?.pageSize || 0,
            samplePath: firstPage?.paths?.[0] ? {
                nodes: firstPage.paths[0].nodes?.length,
                links: firstPage.paths[0].links?.length
            } : null
        });

        if (!firstPage || firstPage.paths.length === 0) {
            console.error('FAILED TO LOAD FIRST PAGE OF PATHS');
            return;
        }

        // Set up paths for current page
        console.log('SETTING UP PATHS FOR CURRENT PAGE');
        AppState.allPaths = firstPage.paths;
        AppState.currentPage = 0;
        AppState.currentPathIndex = 0;
        AppState.totalPaths = AppState.allPaths.length;

        console.log('PATH SETUP COMPLETED:', {
            allPathsLength: AppState.allPaths.length,
            currentPage: AppState.currentPage,
            currentPathIndex: AppState.currentPathIndex,
            totalPaths: AppState.totalPaths,
            totalUnsafePaths: AppState.totalUnsafePaths
        });

        // Initialize D3 visualization
        console.log('CALLING VISUALIZATION INITIALIZATION');
        Visualization.initializeVisualization();

        console.log('UPDATING PATH COUNTER');
        this.updatePathCounter();

        console.log('UPDATING NAVIGATION BUTTONS');
        this.updateNavigationButtons();

        console.log('POPULATING FILTER DROPDOWNS');
        this.populateFilterDropdowns(firstPage);

        console.log('CHECKING IF NEXT PAGE PRELOAD NEEDED');
        if (AppState.totalUnsafePaths > AppState.pageSize) {
            console.log(' PRELOADING PAGE 1');
            this.loadPathsPage(1); // Preload next page
        } else {
            console.log(' NO ADDITIONAL PAGES TO PRELOAD');
        }

        console.log(' LAZY LOADING INITIALIZATION COMPLETED');
    },

    /**
     * Navigate to previous/next path with page loading
     * @param {number} direction - -1 for previous, 1 for next
     */
    async navigatePaths(direction) {
        const newIndex = AppState.currentPathIndex + direction;
        const newGlobalIndex = (AppState.currentPage * AppState.pageSize) + newIndex;

        // Check if we need to load a different page
        if (newIndex < 0) {
            // Need previous page
            if (AppState.currentPage > 0) {
                console.log(`Loading previous page: ${AppState.currentPage - 1}`);
                await this.loadAndSetPage(AppState.currentPage - 1);
                AppState.currentPathIndex = AppState.pageSize - 1; // Last item of previous page
                Visualization.renderPath(AppState.currentPathIndex);
            }
        } else if (newIndex >= AppState.allPaths.length) {
            // Need next page
            const maxPage = Math.ceil(AppState.totalUnsafePaths / AppState.pageSize) - 1;
            if (AppState.currentPage < maxPage) {
                console.log(`Loading next page: ${AppState.currentPage + 1}`);
                await this.loadAndSetPage(AppState.currentPage + 1);
                AppState.currentPathIndex = 0; // First item of next page
                Visualization.renderPath(AppState.currentPathIndex);
            }
        } else {
            // Same page navigation
            AppState.currentPathIndex = newIndex;
            Visualization.renderPath(AppState.currentPathIndex);
        }

        this.updatePathCounter();
        this.updateNavigationButtons();
    },

    /**
     * Load and set a specific page
     * @param {number} pageNum - Page number to load
     */
    async loadAndSetPage(pageNum) {
        const pageData = await this.loadPathsPage(pageNum);
        AppState.allPaths = pageData.paths;
        AppState.currentPage = pageNum;
        AppState.totalPaths = AppState.allPaths.length;
    },

    /**
     * Jump to a specific path number
     * @param {number} pathNumber - Global path number (1-based)
     */
    async jumpToPath(pathNumber) {
        if (pathNumber < 1 || pathNumber > AppState.totalUnsafePaths) return;

        console.log(`Jumping to path ${pathNumber}`);

        const targetPage = Math.floor((pathNumber - 1) / AppState.pageSize);
        const targetIndexInPage = (pathNumber - 1) % AppState.pageSize;

        // Load target page if different from current
        if (targetPage !== AppState.currentPage) {
            console.log(`Loading page ${targetPage} for path ${pathNumber}`);
            await this.loadAndSetPage(targetPage);
        }

        AppState.currentPathIndex = targetIndexInPage;
        Visualization.renderPath(AppState.currentPathIndex);
        this.updatePathCounter();
        this.updateNavigationButtons();

        console.log(`Successfully jumped to path ${pathNumber}`);
    },

    /**
     * Make path number editable for jump functionality
     * @param {Element} element - The element to make editable
     */
    makePathNumberEditable(element) {
        const currentValue = element.dataset.pathNumber || element.textContent;
        const input = document.createElement('input');
        input.type = 'number';
        input.value = currentValue;
        input.min = 1;
        input.max = AppState.totalUnsafePaths;
        input.style.cssText = `
            width: ${Math.max(60, currentValue.length * 12)}px;
            padding: 2px 4px;
            border: 1px solid var(--accent-color);
            border-radius: 3px;
            font-size: inherit;
            font-family: inherit;
            text-align: center;
            background: white;
        `;

        // Replace element with input
        element.parentNode.replaceChild(input, element);
        input.focus();
        input.select();

        // Handle input completion
        const finishEdit = async () => {
            const pathNumber = parseInt(input.value);
            if (pathNumber && pathNumber >= 1 && pathNumber <= AppState.totalUnsafePaths) {
                await this.jumpToPath(pathNumber);
                // jumpToPath already calls updatePathCounter() and updateNavigationButtons()
            } else {
                // Restore the counter display if invalid input
                this.updatePathCounter();
            }
        };

        input.addEventListener('blur', finishEdit);
        input.addEventListener('keydown', (e) => {
            if (e.key === 'Enter') {
                finishEdit();
            } else if (e.key === 'Escape') {
                // Cancel editing and restore the counter display
                this.updatePathCounter();
            }
        });
    },

    /**
     * Update path counter display
     */
    updatePathCounter() {
        if (!DOM.pathCounterSpan) return;

        if (AppState.totalUnsafePaths === 0 || !AppState.allPaths || AppState.allPaths.length === 0) {
            DOM.pathCounterSpan.textContent = "No paths loaded";
            return;
        }

        const currentGlobalIndex = (AppState.currentPage * AppState.pageSize) + AppState.currentPathIndex + 1;
        const totalPaths = AppState.totalUnsafePaths;

        // Make only the path number clickable
        DOM.pathCounterSpan.innerHTML = `Path <span class="editable-path-number" data-path-number="${currentGlobalIndex}">${currentGlobalIndex}</span> of ${totalPaths.toLocaleString()}`;
    },

    /**
     * Update navigation button states
     */
    updateNavigationButtons() {
        // If no paths are loaded, disable both buttons
        if (AppState.totalUnsafePaths === 0 || !AppState.allPaths || AppState.allPaths.length === 0) {
            DOM.backPathBtn.disabled = true;
            DOM.backPathBtn.classList.add('disabled');
            DOM.nextPathBtn.disabled = true;
            DOM.nextPathBtn.classList.add('disabled');
            return;
        }

        const currentGlobalIndex = (AppState.currentPage * AppState.pageSize) + AppState.currentPathIndex;
        const totalPaths = AppState.totalUnsafePaths;

        const canGoBack = currentGlobalIndex > 0;
        const canGoForward = currentGlobalIndex < totalPaths - 1;

        // Update back button
        DOM.backPathBtn.disabled = !canGoBack;
        DOM.backPathBtn.classList.toggle('disabled', !canGoBack);

        // Update forward button
        DOM.nextPathBtn.disabled = !canGoForward;
        DOM.nextPathBtn.classList.toggle('disabled', !canGoForward);

        // Update tooltips
        if (!canGoBack) {
            DOM.backPathBtn.title = 'No previous paths';
        } else {
            DOM.backPathBtn.title = 'Previous path';
        }

        if (!canGoForward) {
            DOM.nextPathBtn.title = 'No more paths';
        } else {
            DOM.nextPathBtn.title = 'Next path';
        }

        console.log('Navigation buttons updated:', {
            currentGlobalIndex,
            totalPaths,
            canGoBack,
            canGoForward
        });
    },

    /**
     * Apply path filters based on form inputs
     */
    async applyFilters() {
        console.log('Applying path filters...');

        try {
            const filters = this.getFilterValues();

            // Validate filters
            console.log('Filter values:', filters);

            if (filters.pathLength && (filters.pathLength < 2 || filters.pathLength > 10)) {
                console.log('Invalid filter values');
                this.showErrorMessage('Path length must be between 2 and 10');
                return;
            }

            // Reset to first page when applying filters
            AppState.currentPage = 0;
            AppState.currentPathIndex = 0;

            // Load filtered data
            const filteredData = await this.loadPathsPage(0, filters);

            if (filteredData && filteredData.paths && filteredData.paths.length > 0) {
                // Hide any existing no results message
                this.hideNoResultsMessage();

                AppState.allPaths = filteredData.paths;
                AppState.totalUnsafePaths = filteredData.totalCount || filteredData.paths.length;
                AppState.totalPaths = AppState.allPaths.length;

                // Re-initialize visualization with filtered data
                Visualization.renderPath(0);
                this.updatePathCounter();
                this.updateNavigationButtons();

                console.log(`Filters applied: Found ${filteredData.totalCount || filteredData.paths.length} matching paths`);
            } else {
                console.log('No paths found matching the applied filters');
                this.showNoResultsMessage();
            }

        } catch (error) {
            console.error('Error applying filters:', error);
            this.showErrorMessage('Error applying filters: ' + error.message);
        }
    },

    /**
     * Show no results message
     */
    showNoResultsMessage() {
        const container = document.getElementById('canvas-container');
        const canvas = document.getElementById('path-visualization-canvas');
        const pathInfo = document.getElementById('path-info');
        let noResultsDiv = document.getElementById('no-results-message');

        // Hide the canvas and path info panel to make sure the message is visible
        if (canvas) {
            canvas.style.display = 'none';
        }

        if (pathInfo) {
            pathInfo.style.display = 'none';
        }

        // Clear current visualization
        if (AppState.context) {
            AppState.context.clearRect(0, 0, AppState.width, AppState.height);
        }

        // Stop any running simulation
        if (AppState.simulation) {
            AppState.simulation.stop();
        }

        // Clear paths and reset state
        AppState.allPaths = [];
        AppState.currentPathIndex = 0;
        AppState.totalPaths = 0;

        if (!noResultsDiv) {
            noResultsDiv = document.createElement('div');
            noResultsDiv.id = 'no-results-message';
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
            <p style="margin: 5px 0;">No unsafe paths found matching your filters</p>
            <p style="font-size: 0.9em; margin-top: 10px; color: #6b7280;">Try adjusting your search criteria</p>
        `;

        noResultsDiv.style.display = 'block';

        // Update navigation to reflect no paths
        this.updatePathCounter();
        this.updateNavigationButtons();

        console.log('📋 No results message displayed');
    },

    /**
     * Hide no results message and restore canvas visibility
     */
    hideNoResultsMessage() {
        const noResultsDiv = document.getElementById('no-results-message');
        const canvas = document.getElementById('path-visualization-canvas');
        const pathInfo = document.getElementById('path-info');

        if (noResultsDiv) {
            noResultsDiv.style.display = 'none';
        }

        if (canvas) {
            canvas.style.display = 'block';
        }

        if (pathInfo) {
            pathInfo.style.display = 'block';
        }

        console.log('No results message hidden');
    },

    /**
     * Show message when graph has no unsafe paths
     */
    showNoUnsafePathsMessage() {
        const container = document.getElementById('canvas-container');
        const canvas = document.getElementById('path-visualization-canvas');
        const pathInfo = document.getElementById('path-info');
        let noPathsDiv = document.getElementById('no-unsafe-paths-message');

        // Hide the canvas and path info panel
        if (canvas) {
            canvas.style.display = 'none';
        }

        if (pathInfo) {
            pathInfo.style.display = 'none';
        }

        // Clear current visualization
        if (AppState.context) {
            AppState.context.clearRect(0, 0, AppState.width, AppState.height);
        }

        // Stop any running simulation
        if (AppState.simulation) {
            AppState.simulation.stop();
        }

        if (!noPathsDiv) {
            noPathsDiv = document.createElement('div');
            noPathsDiv.id = 'no-unsafe-paths-message';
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
            <h3 style="margin: 0 0 10px 0; color: #374151;">No Unsafe Paths Found</h3>
            <p style="margin: 5px 0;">This graph contains no unsafe paths</p>
            <p style="font-size: 0.9em; margin-top: 10px; color: #6b7280;">The graph has been successfully analyzed</p>
        `;

        noPathsDiv.style.display = 'block';

        // Update navigation to reflect no paths
        this.updatePathCounter();
        this.updateNavigationButtons();

        console.log('No unsafe paths message displayed');
    },

    /**
     * Hide no unsafe paths message
     */
    hideNoUnsafePathsMessage() {
        const noPathsDiv = document.getElementById('no-unsafe-paths-message');
        const canvas = document.getElementById('path-visualization-canvas');
        const pathInfo = document.getElementById('path-info');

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
     * Show error message
     */
    showErrorMessage(message) {
        // Create a simple toast notification
        const toast = document.createElement('div');
        toast.style.cssText = `
            position: fixed;
            top: 100px;
            right: 20px;
            background: #ef4444;
            color: white;
            padding: 12px 20px;
            border-radius: 6px;
            box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
            z-index: 10001;
            font-size: 0.9em;
            max-width: 300px;
        `;
        toast.textContent = message;
        document.body.appendChild(toast);

        // Auto remove after 5 seconds
        setTimeout(() => {
            if (toast.parentNode) {
                toast.parentNode.removeChild(toast);
            }
        }, 5000);
    },

    /**
     * Get current filter values from form inputs
     * @returns {Object} Filter object
     */
    getFilterValues() {
        return {
            pathLength: DOM.pathLengthSelect.value || null,
            sourceId: DOM.sourceNodeSelect.value || null,
            sinkId: DOM.sinkNodeSelect.value || null,
            containsNodeId: DOM.containNodeInput.value.trim() || null
        };
    },

    /**
     * Populate source and sink dropdowns with available node IDs
     * @param {Object} graphData - Graph analysis data containing node information
     */
    populateFilterDropdowns(graphData) {
        console.log('Populating filter dropdowns...', graphData);

        // Extract unique source and sink IDs from the loaded paths
        const sourceIds = new Set();
        const sinkIds = new Set();

        console.log('Found nodes:', { sourceIds: sourceIds.length, sinkIds: sinkIds.length });

        // Populate from current paths if available
        if (AppState.allPaths && AppState.allPaths.length > 0) {
            AppState.allPaths.forEach(path => {
                if (path.nodes) {
                    path.nodes.forEach(node => {
                        const nodeType = node.nodeType || this.getNodeTypeFromDisplayName(node.displayName || node.id);
                        const nodeId = node.id;

                        if (nodeType === 'Source') {
                            sourceIds.add(nodeId);
                        } else if (nodeType === 'Sink') {
                            sinkIds.add(nodeId);
                        }
                    });
                }
            });
        }

        // Also populate from global source/sink IDs if available in page data
        if (graphData && graphData.sourceIds) {
            graphData.sourceIds.forEach(id => sourceIds.add(id));
        }
        if (graphData && graphData.sinkIds) {
            graphData.sinkIds.forEach(id => sinkIds.add(id));
        }

        // Populate dropdowns
        this.populateSelectElement(DOM.sourceNodeSelect, Array.from(sourceIds), 'Select source...');
        this.populateSelectElement(DOM.sinkNodeSelect, Array.from(sinkIds), 'Select sink...');
    },

    /**
     * Get node type from display name
     * @param {string} displayName - Node display name
     * @returns {string} Node type
     */
    getNodeTypeFromDisplayName(displayName) {
        if (!displayName) return 'Unknown';

        const name = displayName.toLowerCase();
        if (name.includes('source')) return 'Source';
        if (name.includes('sink')) return 'Sink';
        if (name.includes('sanitiser') || name.includes('sanitizer')) return 'Sanitiser';

        return 'Unknown';
    },

    /**
     * Populate a select element with options
     * @param {Element} selectElement - Select element to populate
     * @param {Array} options - Array of option values
     * @param {string} placeholder - Placeholder text
     */
    populateSelectElement(selectElement, options, placeholder) {
        if (!selectElement) return;

        selectElement.innerHTML = `<option value="">${placeholder}</option>`;

        options.sort().forEach(option => {
            const optionElement = document.createElement('option');
            optionElement.value = option;
            optionElement.textContent = option;
            selectElement.appendChild(optionElement);
        });

        console.log(`Populated ${selectElement.id} with ${options.length} options`);
    },

    /**
     * Clear all filters and reload original data
     */
    async clearFilters() {
        console.log('🧹 Clearing filters...');

        try {
            // Reset filter form
            if (DOM.pathLengthSelect) DOM.pathLengthSelect.value = '';
            if (DOM.sourceNodeSelect) DOM.sourceNodeSelect.value = '';
            if (DOM.sinkNodeSelect) DOM.sinkNodeSelect.value = '';
            if (DOM.containNodeInput) DOM.containNodeInput.value = '';

            // Reset pagination state
            AppState.currentPage = 0;
            AppState.currentPathIndex = 0;
            AppState.pathCache.clear(); // Clear cache to force fresh data

            // Reload first page without filters
            const unfiltered = await this.loadPathsPage(0, {});

            if (unfiltered && unfiltered.paths && unfiltered.paths.length > 0) {
                // Hide any existing no results message
                this.hideNoResultsMessage();

                AppState.allPaths = unfiltered.paths;
                AppState.totalUnsafePaths = unfiltered.totalCount || unfiltered.paths.length;
                AppState.totalPaths = AppState.allPaths.length;

                // Re-initialize visualization
                Visualization.renderPath(0);
                this.updatePathCounter();
                this.updateNavigationButtons();

                console.log('Filters cleared and data reloaded');
            }

        } catch (error) {
            console.error(' Error clearing filters:', error);
            this.showErrorMessage('Error clearing filters: ' + error.message);
        }
    }
};