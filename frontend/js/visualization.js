/* Visualization Module - D3.js Graph Rendering */

const Visualization = {
    init() {
        console.log('Initializing Visualization...');
        this.setupCanvas();
        console.log('Visualization initialized');
    },

    setupCanvas() {
        // Canvas setup will be done when first needed
        AppState.canvas = document.getElementById('path-visualization-canvas');
        if (AppState.canvas) {
            AppState.context = AppState.canvas.getContext('2d');
            this.setupCanvasEvents();
        }
    },

    setupCanvasEvents() {
        if (!AppState.canvas) return;

        let hoveredNode = null;

        // Mouse move event for hover effects
        AppState.canvas.addEventListener('mousemove', (event) => {
            if (!AppState.allPaths[AppState.currentPathIndex]) return;

            const rect = AppState.canvas.getBoundingClientRect();
            const mouseX = event.clientX - rect.left;
            const mouseY = event.clientY - rect.top;

            // Scale mouse coordinates to canvas coordinates
            const scaleX = AppState.canvas.width / rect.width;
            const scaleY = AppState.canvas.height / rect.height;
            const canvasX = mouseX * scaleX;
            const canvasY = mouseY * scaleY;

            const graph = AppState.allPaths[AppState.currentPathIndex];
            let nodeFound = null;

            // Find node under mouse
            for (const node of graph.nodes) {
                if (node.x === undefined || node.y === undefined) continue;

                const distance = Math.sqrt(
                    Math.pow(canvasX - node.x, 2) + Math.pow(canvasY - node.y, 2)
                );

                if (distance <= 12) { // Node radius + small buffer
                    nodeFound = node;
                    break;
                }
            }

            // Update hover state
            if (nodeFound !== hoveredNode) {
                hoveredNode = nodeFound;
                AppState.canvas.style.cursor = hoveredNode ? 'pointer' : 'default';

                // Store hovered node for rendering
                graph.hoveredNode = hoveredNode;

                // Trigger a redraw to remove hover effect
                if (AppState.simulation) {
                    AppState.simulation.restart();
                }
            }
        });

        // Click will be handled in the drag system to avoid conflicts

        console.log('Canvas click and hover events set up');
    },

    showNodeDetails(node, event) {
        if (!node || !DOM.nodeInfoPopup) return;

        // Get node type from color mapping
        const nodeType = this.getNodeTypeFromNode(node);

        // Populate popup content - use correct IDs from HTML
        document.getElementById('node-id-value').textContent = node.id || 'Unknown';
        document.getElementById('node-type-value').textContent = nodeType;
        document.getElementById('node-display-value').textContent = node.displayName || node.id || 'Unknown';

        // Add position in path information
        const positionElement = document.getElementById('node-position-value');
        if (positionElement && AppState.allPaths[AppState.currentPathIndex]) {
            const pathNodes = AppState.allPaths[AppState.currentPathIndex].nodes;
            const position = pathNodes.findIndex(n => n.id === node.id) + 1;
            positionElement.textContent = position > 0 ? `${position} of ${pathNodes.length}` : 'Unknown';
        }

        // Add connected nodes information
        const connectionsElement = document.getElementById('node-connections-value');
        if (connectionsElement && AppState.allPaths[AppState.currentPathIndex]) {
            const currentPath = AppState.allPaths[AppState.currentPathIndex];
            const connectedNodes = this.getConnectedNodes(node, currentPath);
            connectionsElement.textContent = connectedNodes.length > 0 ? connectedNodes.join(', ') : 'None';
        }

        // Position popup near click location but ensure it stays in viewport
        if (event) {
            // Show popup first to get accurate dimensions
            DOM.nodeInfoPopup.style.display = 'block';
            DOM.nodeInfoPopup.style.visibility = 'hidden';
            DOM.nodeInfoPopup.classList.remove('hidden');

            // Calculate position
            const popupRect = DOM.nodeInfoPopup.getBoundingClientRect();
            let left = event.clientX + 10;
            let top = event.clientY - 10;

            // Adjust if popup would go off screen
            if (left + popupRect.width > window.innerWidth) {
                left = event.clientX - popupRect.width - 10;
            }
            if (top + popupRect.height > window.innerHeight) {
                top = event.clientY - popupRect.height - 10;
            }

            // Ensure popup doesn't go off the left/top edges
            left = Math.max(10, left);
            top = Math.max(10, top);

            // Apply position and make visible
            DOM.nodeInfoPopup.style.left = left + 'px';
            DOM.nodeInfoPopup.style.top = top + 'px';
            DOM.nodeInfoPopup.style.visibility = 'visible';
        }

        DOM.nodeInfoPopup.classList.remove('hidden');
        console.log('Node info popup shown for node:', node.id);
    },

    /**
     * Find node from event (for click handlers)
     */
    findNodeFromEvent(event) {
        if (!AppState.allPaths[AppState.currentPathIndex]) return null;

        const graph = AppState.allPaths[AppState.currentPathIndex];
        const rect = AppState.canvas.getBoundingClientRect();
        const mouseX = event.clientX - rect.left;
        const mouseY = event.clientY - rect.top;

        // Scale mouse coordinates to canvas coordinates
        const scaleX = AppState.canvas.width / rect.width;
        const scaleY = AppState.canvas.height / rect.height;
        const canvasX = mouseX * scaleX;
        const canvasY = mouseY * scaleY;

        return graph.nodes.find(node => {
            if (node.x === undefined || node.y === undefined) return false;
            const distance = Math.sqrt(Math.pow(canvasX - node.x, 2) + Math.pow(canvasY - node.y, 2));
            return distance <= 15; // Slightly larger hit area for clicks
        });
    },

    getNodeTypeFromNode(node) {
        if (!node) return 'Unknown';

        // Try to determine type from display name or ID
        const name = (node.displayName || node.id || '').toLowerCase();
        if (name.includes('source') || node.nodeType === 'Source') return 'Source';
        if (name.includes('sink') || node.nodeType === 'Sink') return 'Sink';
        if (name.includes('sanitiser') || name.includes('sanitizer') || node.nodeType === 'Sanitiser') return 'Sanitiser';

        // Try to determine from color
        if (node.color) {
            const color = node.color.toLowerCase();
            if (color.includes('blue') || color === '#3b82f6') return 'Source';
            if (color.includes('red') || color === '#ef4444') return 'Sink';
            if (color.includes('green') || color === '#10b981') return 'Sanitiser';
        }

        return 'Node';
    },

    /**
     * Initialize D3.js visualization
     */
    initializeVisualization() {
        if (AppState.isVisualizationInitialized || !AppState.allPaths || AppState.allPaths.length === 0) {
            return;
        }

        console.log('STARTING VISUALIZATION INITIALIZATION...');

        AppState.canvas = document.getElementById('path-visualization-canvas');
        AppState.context = AppState.canvas.getContext('2d');

        // Set fullscreen canvas size immediately
        this.resizeCanvas();

        // Wait for resize to complete then continue
        setTimeout(() => {
            AppState.width = AppState.canvas.width;
            AppState.height = AppState.canvas.height;

            AppState.simulation = d3.forceSimulation()
                .force("link", d3.forceLink().id(d => d.id).distance(100))
                .force("charge", d3.forceManyBody().strength(-300))
                .force("center", d3.forceCenter(AppState.width / 2, AppState.height / 2))
                .alphaDecay(0.02) // Slower cooling for smoother transitions
                .on("tick", () => this.ticked());

            // Set up D3.js drag functionality for canvas
            this.setupD3Drag();

            // Show canvas and hide placeholder using centralized loading state
            Navigation.hidePathLoadingState();

            AppState.isVisualizationInitialized = true;
            console.log('VISUALIZATION INITIALIZED SUCCESSFULLY');

            // Render first path if available
            if (AppState.allPaths.length > 0) {
                console.log('RENDERING FIRST PATH (index 0)');
                this.renderPath(0);
            } else {
                console.log('NO PATHS TO RENDER');
            }

        }, 200); // Wait for resize to complete
    },

    /**
     * Render a specific path
     * @param {number} pathIndex - Index of path to render
     */
    renderPath(pathIndex) {
        if (pathIndex < 0 || pathIndex >= AppState.allPaths.length) {
            console.log('INVALID PATH INDEX:', { pathIndex, allPathsLength: AppState.allPaths.length });
            return;
        }

        AppState.currentPathIndex = pathIndex;
        const graph = AppState.allPaths[AppState.currentPathIndex];

        // Initialize nodes with random positions near center to reduce initial scaling effect
        let nodesInitialized = 0;
        graph.nodes.forEach((node, i) => {
            if (node.x === undefined || node.y === undefined) {
                const angle = (i / graph.nodes.length) * 2 * Math.PI;
                const radius = Math.min(AppState.width, AppState.height) * 0.1; // Small initial spread
                node.x = AppState.width / 2 + Math.cos(angle) * radius;
                node.y = AppState.height / 2 + Math.sin(angle) * radius;
                nodesInitialized++;
            }
        });

        // Update the simulation with new data
        AppState.simulation.nodes(graph.nodes);
        AppState.simulation.force("link").links(graph.links);
        AppState.simulation.alpha(0.3).restart(); // Lower alpha for smoother start

        // Update path info panel
        this.updatePathInfo(graph);
    },

    /**
     * Update path info display
     * @param {Object} graph - Current graph data
     */
    updatePathInfo(graph) {
        const pathInfo = document.getElementById('path-info');
        if (!pathInfo) return;

        // Path length = number of hops = number of links/edges
        const pathLength = graph.links ? graph.links.length : 0;

        // Get source and sink node labels (simplified)
        const sourceNodeData = graph.nodes && graph.nodes[0] ? graph.nodes[0] : null;
        const sourceId = graph.sourceNodeId || (sourceNodeData ? sourceNodeData.id : 'Unknown');
        const sourceLabel = sourceNodeData ? (sourceNodeData.displayName || sourceNodeData.id) : sourceId;

        const sinkNodeData = graph.nodes && graph.nodes[graph.nodes.length - 1] ? graph.nodes[graph.nodes.length - 1] : null;
        const sinkId = graph.sinkNodeId || (sinkNodeData ? sinkNodeData.id : 'Unknown');
        const sinkLabel = sinkNodeData ? (sinkNodeData.displayName || sinkNodeData.id) : sinkId;

        pathInfo.innerHTML = `
            <p><strong>Path Length:</strong> ${pathLength} hops</p>
            <p><strong>Source:</strong> ${sourceLabel}</p>
            <p><strong>Sink:</strong> ${sinkLabel}</p>
        `;
    },


    /**
     * Resize canvas to fill viewport
     */
    resizeCanvas() {
        if (!AppState.canvas) {
            return;
        }

        clearTimeout(AppState.resizeTimeout);

        AppState.resizeTimeout = setTimeout(() => {
            // Use canvas container dimensions instead of full window
            const container = document.getElementById('canvas-container');

            if (!container) {
                return;
            }

            const rawWidth = container.clientWidth;
            const rawHeight = container.clientHeight;
            const newWidth = Math.max(rawWidth, 400); // Minimum width
            const newHeight = Math.max(rawHeight, 300); // Minimum height

            // Only resize if dimensions are reasonable
            if (newWidth < 50 || newHeight < 50) {
                return;
            }

            // Update canvas size to match container
            AppState.canvas.width = newWidth;
            AppState.canvas.height = newHeight;

            // Update global width/height variables
            AppState.width = newWidth;
            AppState.height = newHeight;

            // Update D3 force center if simulation exists
            if (AppState.simulation) {
                const centerX = AppState.width / 2;
                const centerY = AppState.height / 2;
                AppState.simulation.force("center", d3.forceCenter(centerX, centerY));
                AppState.simulation.alpha(0.2).restart(); // Gentle restart
            }

        }, 150); // Debounce resize events
    },

    /**
     * D3.js tick function for animation
     */
    ticked() {
        // Throttle tick logging to avoid spam (only log every 30 ticks)
        this.tickCount = (this.tickCount || 0) + 1;
        const shouldLog = this.tickCount === 1 || this.tickCount % 30 === 0;

        if (!AppState.allPaths[AppState.currentPathIndex]) {
            if (shouldLog) console.log('NO PATH DATA FOR CURRENT INDEX');
            return;
        }

        const graph = AppState.allPaths[AppState.currentPathIndex];
        const ctx = AppState.context;

        if (!ctx) {
            if (shouldLog) console.log('NO CANVAS CONTEXT');
            return;
        }

        ctx.save();
        ctx.clearRect(0, 0, AppState.width, AppState.height);

        // Sample node positions for debugging (only on first few ticks)
        if (this.tickCount <= 5) {
            const sampleNodes = graph.nodes.slice(0, 3).map(node => ({
                id: node.id,
                x: node.x,
                y: node.y,
                displayName: node.displayName
            }));
        }

        // Check for extreme positions (potential bug indicator)
        let extremeNodes = 0;
        graph.nodes.forEach(node => {
            if (Math.abs(node.x) > 10000 || Math.abs(node.y) > 10000) {
                extremeNodes++;
            }
        });

        if (extremeNodes > 0 && shouldLog) {
            console.log('EXTREME NODE POSITIONS DETECTED:', {
                extremeNodes,
                totalNodes: graph.nodes.length,
                canvasSize: { width: AppState.width, height: AppState.height }
            });
        }

        // Draw links with arrows - enhanced styling
        ctx.strokeStyle = "#666";
        ctx.lineWidth = 2.5;
        ctx.lineCap = "round";
        let validLinks = 0;

        graph.links.forEach(d => {
            if (d.source && d.target && d.source.x !== undefined && d.target.x !== undefined) {
                this.drawLinkWithArrow(ctx, d.source, d.target);
                validLinks++;
            }
        });

        if (shouldLog) {
            console.log('LINKS DRAWN:', {
                validLinks,
                totalLinks: graph.links.length,
                invalidLinks: graph.links.length - validLinks
            });
        }

        // Draw nodes with enhanced styling and hover effects
        let validNodes = 0;
        graph.nodes.forEach(d => {
            if (d.x === undefined || d.y === undefined) return;

            const isHovered = graph.hoveredNode === d;
            const radius = isHovered ? 14 : 10;

            // Enhanced shadow for depth
            ctx.shadowColor = "rgba(0, 0, 0, 0.3)";
            ctx.shadowBlur = isHovered ? 8 : 4;
            ctx.shadowOffsetX = 1;
            ctx.shadowOffsetY = 1;

            // Draw node circle with smart color mapping
            ctx.beginPath();
            ctx.arc(d.x, d.y, radius, 0, 2 * Math.PI);
            ctx.fillStyle = this.getSmartNodeColor(d);
            ctx.fill();

            // Draw border with node-type-specific colors
            if (isHovered) {
                ctx.strokeStyle = "#2563eb";  // Blue for hover
                ctx.lineWidth = 3;
            } else {
                // Use darker outline based on node type
                const nodeColor = this.getSmartNodeColor(d);
                ctx.strokeStyle = this.getDarkerOutlineColor(nodeColor);
                ctx.lineWidth = 2;
            }
            ctx.stroke();

            // Reset shadow
            ctx.shadowColor = "transparent";
            ctx.shadowBlur = 0;
            ctx.shadowOffsetX = 0;
            ctx.shadowOffsetY = 0;
            validNodes++;
        });

        if (shouldLog) {
            console.log('NODES DRAWN:', {
                validNodes,
                totalNodes: graph.nodes.length,
                invalidNodes: graph.nodes.length - validNodes
            });
        }

        // Draw node labels with bold styling and better colors
        graph.nodes.forEach(d => {
            if (d.x === undefined || d.y === undefined) return;

            const isHovered = graph.hoveredNode === d;
            ctx.font = isHovered ? "bold 12px system-ui, -apple-system, sans-serif" : "bold 11px system-ui, -apple-system, sans-serif";
            ctx.textAlign = "center";
            ctx.textBaseline = "middle";

            const displayName = d.displayName || d.id || 'Node';

            // Enhanced text with better contrast - dark text with white outline
            ctx.fillStyle = "#1a1a1a";  // Dark text for better readability
            ctx.lineWidth = 2;
            ctx.strokeStyle = "#ffffff";  // White outline for contrast
            ctx.strokeText(displayName, d.x, d.y + (isHovered ? 25 : 22));
            ctx.fillText(displayName, d.x, d.y + (isHovered ? 25 : 22));
        });

        ctx.restore();
    },


    /**
     * Set up canvas drag functionality
     */
    setupD3Drag() {
        // Use D3.js drag pattern (working from index.html)
        d3.select(AppState.canvas)
            .call(d3.drag()
                .container(AppState.canvas)
                .subject(() => this.findNodeForDrag())
                .on("start", () => this.dragstarted())
                .on("drag", () => this.dragged())
                .on("end", () => this.dragended()));

        // Separate click handler for when not dragging
        AppState.canvas.addEventListener('click', (event) => {
            const node = this.findNodeFromEvent(event);
            if (node) {
                this.showNodeDetails(node, event);
            }
        });
    },

    /**
     * Get connected nodes for a given node
     */
    getConnectedNodes(node, path) {
        if (!node || !path || !path.links) return [];

        const connectedNodes = [];

        path.links.forEach(link => {
            // If this node is the source, add the target
            if ((link.source.id || link.source) === node.id) {
                const targetNode = link.target.displayName || link.target.id || link.target;
                connectedNodes.push(targetNode);
            }
            // If this node is the target, add the source
            else if ((link.target.id || link.target) === node.id) {
                const sourceNode = link.source.displayName || link.source.id || link.source;
                connectedNodes.push(sourceNode);
            }
        });

        return [...new Set(connectedNodes)]; // Remove duplicates
    },

    /**
     * Find node for D3 drag (similar to index.html pattern)
     */
    findNodeForDrag() {
        if (!AppState.simulation || !AppState.allPaths[AppState.currentPathIndex]) return null;
        return AppState.simulation.find(d3.event.x, d3.event.y, 20);
    },

    /**
     * D3.js drag start (using d3.event for D3.js v5)
     */
    dragstarted() {
        if (!d3.event.active) AppState.simulation.alphaTarget(0.3).restart();
        d3.event.subject.fx = d3.event.subject.x;
        d3.event.subject.fy = d3.event.subject.y;
    },

    /**
     * D3.js drag event (using d3.event for D3.js v5)
     */
    dragged() {
        d3.event.subject.fx = d3.event.x;
        d3.event.subject.fy = d3.event.y;
    },

    /**
     * D3.js drag end (using d3.event for D3.js v5)
     */
    dragended() {
        if (!d3.event.active) AppState.simulation.alphaTarget(0);
        d3.event.subject.fx = null;
        d3.event.subject.fy = null;
    },

    /**
     * Draw link with arrow
     * @param {CanvasRenderingContext2D} ctx - Canvas context
     * @param {Object} source - Source node
     * @param {Object} target - Target node
     */
    drawLinkWithArrow(ctx, source, target) {
        const dx = target.x - source.x;
        const dy = target.y - source.y;
        const angle = Math.atan2(dy, dx);

        // Calculate arrow position (stop at node edge)
        const nodeRadius = 10;
        const arrowDistance = Math.sqrt(dx * dx + dy * dy) - nodeRadius;
        const arrowX = source.x + Math.cos(angle) * arrowDistance;
        const arrowY = source.y + Math.sin(angle) * arrowDistance;

        // Draw line
        ctx.beginPath();
        ctx.moveTo(source.x, source.y);
        ctx.lineTo(arrowX, arrowY);
        ctx.stroke();

        // Draw arrowhead
        const arrowSize = 8;
        ctx.beginPath();
        ctx.moveTo(arrowX, arrowY);
        ctx.lineTo(
            arrowX - arrowSize * Math.cos(angle - Math.PI / 6),
            arrowY - arrowSize * Math.sin(angle - Math.PI / 6)
        );
        ctx.lineTo(
            arrowX - arrowSize * Math.cos(angle + Math.PI / 6),
            arrowY - arrowSize * Math.sin(angle + Math.PI / 6)
        );
        ctx.closePath();
        ctx.fillStyle = "#666";
        ctx.fill();
    },

    /**
     * Get smart node color with colorblind-friendly palette and fallbacks
     * @param {Object} node - Node object
     * @returns {string} Hex color code
     */
    getSmartNodeColor(node) {
        const displayName = node.displayName || node.id || '';

        // Primary detection: Check node type or display name patterns
        if (node.nodeType === 'Source' || displayName.toLowerCase().includes('source')) {
            console.log(`Node ${displayName}: detected as Source, using colorblind-friendly blue`);
            return '#3b82f6'; // Colorblind-friendly blue
        } else if (node.nodeType === 'Sink' || displayName.toLowerCase().includes('sink')) {
            console.log(`Node ${displayName}: detected as Sink, using colorblind-friendly orange`);
            return '#f97316'; // Colorblind-friendly orange (changed from red)
        } else if (node.nodeType === 'Sanitiser' || displayName.toLowerCase().includes('sanitiser') || displayName.toLowerCase().includes('sanitizer')) {
            console.log(`Node ${displayName}: detected as Sanitizer, using colorblind-friendly green`);
            return '#10b981'; // Colorblind-friendly green
        }

        // Secondary detection: Check if node has color property and map it
        if (node.color) {
            if (!node.color || typeof node.color !== 'string') {
                console.log(`Node ${displayName} has no color and no type, using default gray`);
                return '#6B7280'; // Default gray
            }

            // Enhanced color mapping for better accessibility
            const colorMap = {
                'red': '#f97316',      // Orange instead of red for colorblind users
                'blue': '#3b82f6',     // Clear blue
                'green': '#10b981',    // Clear green
                'orange': '#f97316',   // Orange
                'purple': '#8b5cf6',   // Purple
                'yellow': '#eab308',   // Yellow
                'cyan': '#06b6d4',     // Cyan
                'pink': '#ec4899'      // Pink
            };

            console.log(`Node ${displayName}: original color = ${node.color}, mapping to = ${colorMap[node.color] || '#6B7280'}`);
            return colorMap[node.color] || '#6B7280';
        }

        // Default fallback
        console.log(`Node ${displayName}: no color or type detected, using default gray`);
        return '#6B7280'; // Default gray for unclassified nodes
    },

    /**
     * Get darker outline color for node borders
     * @param {string} fillColor - The node's fill color
     * @returns {string} Darker hex color for outline
     */
    getDarkerOutlineColor(fillColor) {
        const colorOutlineMap = {
            '#3b82f6': '#1d4ed8',  // Blue -> Darker blue
            '#f97316': '#ea580c',  // Orange -> Darker orange
            '#10b981': '#047857',  // Green -> Darker green
            '#8b5cf6': '#7c3aed',  // Purple -> Darker purple
            '#eab308': '#ca8a04',  // Yellow -> Darker yellow
            '#06b6d4': '#0891b2',  // Cyan -> Darker cyan
            '#ec4899': '#db2777',  // Pink -> Darker pink
            '#6B7280': '#374151'   // Gray -> Darker gray
        };

        return colorOutlineMap[fillColor] || '#374151';  // Default to dark gray
    }
};