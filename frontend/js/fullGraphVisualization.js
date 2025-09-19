/* Full Graph Visualization Module - D3.js GraphML Parsing & Rendering */

const FullGraphVisualization = {
    // Canvas and D3 state
    canvas: null,
    context: null,
    width: 0,
    height: 0,
    simulation: null,
    transform: d3.zoomIdentity,
    zoom: null,

    // Graph data
    nodes: [],
    links: [],
    currentGraphFile: null,

    init() {
        console.log('Initializing Full Graph Visualization...');
        this.setupCanvas();
        this.setupZoom();
        this.setupZoomControls();
        console.log('Full Graph Visualization initialized');
    },

    setupCanvas() {
        this.canvas = document.getElementById('full-graph-canvas');
        if (!this.canvas) {
            console.error('Full graph canvas not found');
            return;
        }

        this.context = this.canvas.getContext('2d');
        this.resizeCanvas();
        this.setupCanvasEvents();
    },

    setupCanvasEvents() {
        if (!this.canvas) return;

        // Click handler is set up in setupDrag() to avoid conflicts

        // Mouse move for hover effects
        this.canvas.addEventListener('mousemove', (event) => {
            const node = this.findNodeAtPosition(event);
            this.canvas.style.cursor = node ? 'pointer' : 'default';

            // Update hover state
            this.nodes.forEach(n => n.hovered = false);
            if (node) {
                node.hovered = true;
                this.redraw();
            }
        });
    },

    setupZoom() {
        if (!this.canvas) return;

        // Create D3 zoom behavior
        this.zoom = d3.zoom()
            .scaleExtent([0.1, 5])
            .filter(() => {
                // Only allow zoom if NOT dragging a node
                if (!this.nodes.length || !d3.event) return true;

                try {
                    const [x, y] = d3.mouse(this.canvas);
                    const [transformedX, transformedY] = this.transform.invert([x, y]);

                    const node = this.nodes.find(n => {
                        if (n.x === undefined || n.y === undefined) return false;
                        const dx = transformedX - n.x;
                        const dy = transformedY - n.y;
                        return Math.sqrt(dx * dx + dy * dy) <= 12;
                    });

                    return !node; // Allow zoom only when NOT over a node
                } catch (e) {
                    return true;
                }
            })
            .on('zoom', () => {
                this.transform = d3.event.transform;
                this.redraw();
            });

        // Apply zoom to canvas
        d3.select(this.canvas).call(this.zoom);
    },

    setupZoomControls() {
        // Zoom control buttons
        const zoomInBtn = document.getElementById('full-graph-zoom-in');
        const zoomOutBtn = document.getElementById('full-graph-zoom-out');
        const resetZoomBtn = document.getElementById('full-graph-reset-zoom');
        const centerBtn = document.getElementById('full-graph-center');

        if (zoomInBtn) {
            zoomInBtn.addEventListener('click', () => this.zoomIn());
        }
        if (zoomOutBtn) {
            zoomOutBtn.addEventListener('click', () => this.zoomOut());
        }
        if (resetZoomBtn) {
            resetZoomBtn.addEventListener('click', () => this.resetZoom());
        }
        if (centerBtn) {
            centerBtn.addEventListener('click', () => this.centerGraph());
        }
    },

    zoomIn() {
        if (!this.canvas || !this.zoom) return;
        d3.select(this.canvas).transition().duration(300).call(
            this.zoom.scaleBy, 1.5
        );
    },

    zoomOut() {
        if (!this.canvas || !this.zoom) return;
        d3.select(this.canvas).transition().duration(300).call(
            this.zoom.scaleBy, 1 / 1.5
        );
    },

    resetZoom() {
        if (!this.canvas || !this.zoom) return;
        d3.select(this.canvas).transition().duration(500).call(
            this.zoom.transform,
            d3.zoomIdentity
        );
    },

    centerGraph() {
        if (!this.canvas || !this.zoom || !this.nodes.length) return;

        // Calculate bounding box of all nodes
        const bounds = this.getGraphBounds();
        const dx = bounds.maxX - bounds.minX;
        const dy = bounds.maxY - bounds.minY;
        const x = (bounds.minX + bounds.maxX) / 2;
        const y = (bounds.minY + bounds.maxY) / 2;

        // Calculate scale to fit graph in view with padding
        const scale = Math.min(this.width / (dx + 100), this.height / (dy + 100), 2);

        const transform = d3.zoomIdentity
            .translate(this.width / 2, this.height / 2)
            .scale(scale)
            .translate(-x, -y);

        d3.select(this.canvas).transition().duration(750).call(
            this.zoom.transform,
            transform
        );
    },

    getGraphBounds() {
        if (!this.nodes.length) {
            return { minX: 0, maxX: this.width, minY: 0, maxY: this.height };
        }

        let minX = Infinity, maxX = -Infinity;
        let minY = Infinity, maxY = -Infinity;

        this.nodes.forEach(node => {
            if (node.x !== undefined && node.y !== undefined) {
                minX = Math.min(minX, node.x);
                maxX = Math.max(maxX, node.x);
                minY = Math.min(minY, node.y);
                maxY = Math.max(maxY, node.y);
            }
        });

        return { minX, maxX, minY, maxY };
    },

    resizeCanvas() {
        if (!this.canvas) return;

        const container = this.canvas.parentElement;
        const rect = container.getBoundingClientRect();

        this.width = rect.width;
        this.height = rect.height;

        this.canvas.width = this.width * window.devicePixelRatio;
        this.canvas.height = this.height * window.devicePixelRatio;
        this.canvas.style.width = this.width + 'px';
        this.canvas.style.height = this.height + 'px';

        this.context.scale(window.devicePixelRatio, window.devicePixelRatio);
    },

    async loadGraphFromFile(filename) {
        console.log(`Loading GraphML file: ${filename}`);
        this.showLoading();

        try {
            // Get the raw GraphML file content
            const graphmlContent = await API.getGraphMLFile(filename);

            // Parse GraphML and extract graph data
            const graphData = this.parseGraphML(graphmlContent);

            // Set up visualization
            this.nodes = graphData.nodes;
            this.links = graphData.links;
            this.currentGraphFile = filename;

            // Initialize D3 force simulation
            this.initializeSimulation();

            // Update info panel
            this.updateGraphInfo();

            // Show canvas and hide placeholder
            this.showCanvas();

            console.log(`Loaded graph with ${this.nodes.length} nodes and ${this.links.length} links`);

        } catch (error) {
            console.error('Error loading GraphML file:', error);
            this.showError(`Failed to load graph: ${error.message}`);
        } finally {
            this.hideLoading();
        }
    },

    parseGraphML(xmlString) {
        console.log('Parsing GraphML content...');

        // Parse XML
        const parser = new DOMParser();
        const xmlDoc = parser.parseFromString(xmlString, 'text/xml');

        // Check for parsing errors
        const parserError = xmlDoc.querySelector('parsererror');
        if (parserError) {
            throw new Error('Invalid XML format');
        }

        // Extract nodes
        const nodeElements = xmlDoc.querySelectorAll('node');
        const nodes = Array.from(nodeElements).map(nodeEl => {
            const id = nodeEl.getAttribute('id');

            // Get node data (labels and type)
            const nodeData = this.extractNodeLabels(nodeEl);
            const nodeType = this.determineNodeType(nodeData);

            return {
                id: id,
                labels: nodeData.labels,
                nodeType: nodeType,
                displayName: nodeData.labels.length > 0 ? nodeData.labels[0] : id,
                x: Math.random() * this.width,
                y: Math.random() * this.height,
                hovered: false
            };
        });

        // Extract edges
        const edgeElements = xmlDoc.querySelectorAll('edge');
        const links = Array.from(edgeElements).map(edgeEl => {
            return {
                source: edgeEl.getAttribute('source'),
                target: edgeEl.getAttribute('target'),
                id: edgeEl.getAttribute('id') || `${edgeEl.getAttribute('source')}-${edgeEl.getAttribute('target')}`
            };
        });

        console.log(`Parsed ${nodes.length} nodes and ${links.length} links`);

        return { nodes, links };
    },

    extractNodeLabels(nodeElement) {
        const labels = [];
        let nodeType = null;

        // Get the key definitions from the document root to understand the structure
        const xmlDoc = nodeElement.ownerDocument;
        const keyElements = xmlDoc.querySelectorAll('key');

        // Create a mapping of key IDs to their meanings
        const keyMappings = {};
        keyElements.forEach(keyEl => {
            const keyId = keyEl.getAttribute('id');
            const attrName = keyEl.getAttribute('attr.name');
            keyMappings[keyId] = attrName;
        });

        // Extract data from the node
        const dataElements = nodeElement.querySelectorAll('data');
        dataElements.forEach(dataEl => {
            const key = dataEl.getAttribute('key');
            const value = dataEl.textContent.trim();

            if (!value) return;

            const attrName = keyMappings[key];

            // Handle different attribute types
            if (attrName === 'label') {
                labels.push(value);
            } else if (attrName === 'type') {
                nodeType = value;
            }
        });

        return { labels, nodeType };
    },

    determineNodeType(nodeData) {
        // Use the explicit type if available
        if (nodeData.nodeType) {
            const type = nodeData.nodeType.toLowerCase();
            if (type === 'source') return 'Source';
            if (type === 'sink') return 'Sink';
            if (type === 'sanitizer' || type === 'sanitiser') return 'Sanitizer';
            if (type === 'internal') return 'Internal';
        }

        // Fallback to label-based detection
        const labelString = nodeData.labels.join(' ').toLowerCase();
        if (labelString.includes('source')) return 'Source';
        if (labelString.includes('sink')) return 'Sink';
        if (labelString.includes('sanitizer') || labelString.includes('sanitiser')) return 'Sanitizer';

        return 'Internal';
    },

    initializeSimulation() {
        // Stop existing simulation
        if (this.simulation) {
            this.simulation.stop();
        }

        // Create new simulation
        this.simulation = d3.forceSimulation(this.nodes)
            .force('link', d3.forceLink(this.links)
                .id(d => d.id)
                .distance(100)
            )
            .force('charge', d3.forceManyBody().strength(-300))
            .force('center', d3.forceCenter(this.width / 2, this.height / 2))
            .force('collision', d3.forceCollide().radius(15))
            .alphaDecay(0.02)
            .on('tick', () => this.redraw());

        // Setup drag functionality
        this.setupDrag();
    },

    setupDrag() {
        // Initialize drag tracking variables
        this.isDragging = false;
        this.dragStartPos = null;
        this.dragThreshold = 5; // pixels - minimum movement to consider it a drag

        // Use the working pattern from visualization.js
        d3.select(this.canvas)
            .call(d3.drag()
                .container(this.canvas)
                .subject(() => this.findNode())
                .on('start', () => this.dragstarted())
                .on('drag', () => this.dragged())
                .on('end', () => this.dragended()));

        // Separate click handler to avoid conflicts with drag/zoom
        this.canvas.addEventListener('click', (event) => {
            // Only handle click if it's not a significant drag operation
            if (!this.isDragging || (this.dragDistance !== undefined && this.dragDistance < this.dragThreshold)) {
                const node = this.findNodeFromEvent(event);
                if (node) {
                    this.showNodePopup(node, event);
                }
            }

            // Reset drag tracking after click
            this.isDragging = false;
            this.dragDistance = 0;
        });
    },

    findNode() {
        if (!this.simulation) return null;
        try {
            const [x, y] = d3.mouse(this.canvas);
            const [transformedX, transformedY] = this.transform.invert([x, y]);
            return this.simulation.find(transformedX, transformedY, 15);
        } catch (e) {
            console.warn('Error finding drag subject:', e);
            return null;
        }
    },

    dragstarted() {
        this.isDragging = true;
        this.dragStartPos = { x: d3.event.x, y: d3.event.y };
        this.dragDistance = 0;

        if (!d3.event.active) this.simulation.alphaTarget(0.3).restart();
        d3.event.subject.fx = d3.event.subject.x;
        d3.event.subject.fy = d3.event.subject.y;
    },

    dragged() {
        if (d3.event.subject) {
            try {
                // Calculate drag distance
                if (this.dragStartPos) {
                    const dx = d3.event.x - this.dragStartPos.x;
                    const dy = d3.event.y - this.dragStartPos.y;
                    this.dragDistance = Math.sqrt(dx * dx + dy * dy);
                }

                const [x, y] = d3.mouse(this.canvas);
                const [transformedX, transformedY] = this.transform.invert([x, y]);
                d3.event.subject.fx = transformedX;
                d3.event.subject.fy = transformedY;
            } catch (e) {
                console.warn('Error during drag:', e);
            }
        }
    },

    dragended() {
        if (!d3.event.active) this.simulation.alphaTarget(0);
        d3.event.subject.fx = null;
        d3.event.subject.fy = null;

        // Don't automatically reset isDragging here - let click handler decide
        // based on drag distance
    },

    redraw() {
        if (!this.context || !this.nodes.length) return;

        this.context.save();
        this.context.clearRect(0, 0, this.width, this.height);

        // Apply zoom transformation
        this.context.translate(this.transform.x, this.transform.y);
        this.context.scale(this.transform.k, this.transform.k);

        // Draw links
        this.drawLinks();

        // Draw nodes
        this.drawNodes();

        this.context.restore();
    },

    drawLinks() {
        this.context.strokeStyle = '#999';
        this.context.lineWidth = 2;
        this.context.globalAlpha = 0.6;

        this.links.forEach(link => {
            const source = typeof link.source === 'object' ? link.source : this.nodes.find(n => n.id === link.source);
            const target = typeof link.target === 'object' ? link.target : this.nodes.find(n => n.id === link.target);

            if (source && target && source.x !== undefined && target.x !== undefined) {
                this.drawLinkWithArrow(this.context, source, target);
            }
        });

        this.context.globalAlpha = 1;
    },

    /**
     * Draw link with arrow (copied from visualization.js)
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
        ctx.fillStyle = '#999';
        ctx.fill();
    },

    drawNodes() {
        this.nodes.forEach(node => {
            if (node.x === undefined || node.y === undefined) return;

            const radius = node.hovered ? 12 : 10;
            const color = this.getNodeColor(node);

            // Draw node
            this.context.beginPath();
            this.context.arc(node.x, node.y, radius, 0, 2 * Math.PI);
            this.context.fillStyle = color;
            this.context.fill();

            // Draw border
            this.context.strokeStyle = node.hovered ? '#000' : '#fff';
            this.context.lineWidth = node.hovered ? 3 : 2;
            this.context.stroke();

            // Draw label
            this.drawNodeLabel(node);
        });
    },

    drawNodeLabel(node) {
        if (!node.displayName) return;

        this.context.font = node.hovered ? 'bold 12px system-ui' : '11px system-ui';
        this.context.textAlign = 'center';
        this.context.textBaseline = 'middle';

        // Text with outline
        this.context.strokeStyle = '#fff';
        this.context.lineWidth = 3;
        this.context.strokeText(node.displayName, node.x, node.y + 20);

        this.context.fillStyle = '#333';
        this.context.fillText(node.displayName, node.x, node.y + 20);
    },

    getNodeColor(node) {
        switch (node.nodeType) {
            case 'Source': return '#3b82f6';    // Blue
            case 'Sink': return '#f97316';      // Orange
            case 'Sanitizer': return '#10b981'; // Green
            case 'Internal': return '#6b7280';  // Gray
            default: return '#9ca3af';          // Light gray
        }
    },

    findNodeAtPosition(event) {
        const [x, y] = this.getMousePosition(event);

        return this.nodes.find(node => {
            if (node.x === undefined || node.y === undefined) return false;

            const dx = x - node.x;
            const dy = y - node.y;
            const distance = Math.sqrt(dx * dx + dy * dy);

            return distance <= 12;
        });
    },

    getMousePosition(event) {
        const rect = this.canvas.getBoundingClientRect();
        const x = event.clientX - rect.left;
        const y = event.clientY - rect.top;
        return this.transform.invert([x, y]);
    },

    showNodePopup(node, event) {
        const popup = document.getElementById('node-info-popup');
        if (!popup) {
            console.error('Popup element not found!');
            return;
        }

        // Fix: Move popup to document body to avoid container clipping (only for Full Graph Explorer)
        const unsafePathView = document.getElementById('unsafe-path-view');
        const currentlyInFullGraph = !unsafePathView || !unsafePathView.classList.contains('active');

        if (currentlyInFullGraph && popup.parentElement !== document.body) {
            document.body.appendChild(popup);
        } else if (!currentlyInFullGraph && popup.parentElement === document.body) {
            unsafePathView.appendChild(popup);
        }

        // Get node type from the node data
        const nodeType = this.getNodeTypeFromNode(node);

        // Populate popup content
        const nodeIdElement = document.getElementById('node-id-value');
        const nodeTypeElement = document.getElementById('node-type-value');
        const nodeDisplayElement = document.getElementById('node-display-value');
        const nodePositionElement = document.getElementById('node-position-value');
        const nodeConnectionsElement = document.getElementById('node-connections-value');

        if (nodeIdElement) nodeIdElement.textContent = node.id || 'Unknown';
        if (nodeTypeElement) nodeTypeElement.textContent = nodeType;
        if (nodeDisplayElement) nodeDisplayElement.textContent = node.displayName || node.id || 'Unknown';
        if (nodePositionElement) nodePositionElement.textContent = 'N/A (Full Graph)';
        if (nodeConnectionsElement) nodeConnectionsElement.textContent = 'N/A (Full Graph)';

        // Position popup near click location
        if (event) {
            // Show popup and position it
            popup.classList.remove('hidden');
            popup.style.display = 'block';
            popup.style.visibility = 'visible';
            popup.style.position = 'fixed';
            popup.style.zIndex = '10000';

            // Calculate position with viewport bounds checking
            let left = event.clientX + 10;
            let top = event.clientY - 10;

            // Simple bounds checking with fallback dimensions
            const popupWidth = 320; // approximate popup width
            const popupHeight = 200; // approximate popup height

            if (left + popupWidth > window.innerWidth) {
                left = event.clientX - popupWidth - 10;
            }
            if (top + popupHeight > window.innerHeight) {
                top = event.clientY - popupHeight - 10;
            }

            left = Math.max(10, left);
            top = Math.max(10, top);

            popup.style.left = left + 'px';
            popup.style.top = top + 'px';

            // Clear any override styles and let CSS handle styling
            popup.style.width = '';
            popup.style.height = '';
            popup.style.backgroundColor = '';
            popup.style.border = '';
        }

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
            if (color.includes('orange') || color === '#f97316') return 'Sink';
            if (color.includes('green') || color === '#10b981') return 'Sanitiser';
        }

        return 'Internal';
    },

    /**
     * Find node from event (copied from visualization.js)
     */
    findNodeFromEvent(event) {
        if (!this.nodes || this.nodes.length === 0) return null;

        const rect = this.canvas.getBoundingClientRect();
        const mouseX = event.clientX - rect.left;
        const mouseY = event.clientY - rect.top;

        // Transform coordinates based on zoom
        const [worldX, worldY] = this.transform.invert([mouseX, mouseY]);

        return this.nodes.find(node => {
            if (node.x === undefined || node.y === undefined) return false;
            const distance = Math.sqrt(Math.pow(worldX - node.x, 2) + Math.pow(worldY - node.y, 2));
            return distance <= 15; // Slightly larger hit area for clicks
        });
    },

    /**
     * Get node type from node properties
     */
    getNodeTypeFromNode(node) {
        if (!node) return 'Unknown';

        // Check node type property first
        if (node.nodeType) return node.nodeType;

        // Try to determine from display name or ID
        const name = (node.displayName || node.id || '').toLowerCase();
        if (name.includes('source')) return 'Source';
        if (name.includes('sink')) return 'Sink';
        if (name.includes('sanitiser') || name.includes('sanitizer')) return 'Sanitizer';

        // Try to determine from color
        if (node.color) {
            const color = node.color.toLowerCase();
            if (color.includes('blue') || color === '#3b82f6') return 'Source';
            if (color.includes('red') || color === '#ef4444' || color.includes('orange') || color === '#f97316') return 'Sink';
            if (color.includes('green') || color === '#10b981') return 'Sanitizer';
        }

        return 'Internal';
    },


    // UI state management
    showLoading() {
        document.getElementById('full-graph-loading-overlay')?.classList.remove('hidden');
    },

    hideLoading() {
        document.getElementById('full-graph-loading-overlay')?.classList.add('hidden');
    },

    showCanvas() {
        const canvas = document.getElementById('full-graph-canvas');
        const placeholder = document.getElementById('full-graph-placeholder');

        if (canvas) canvas.style.display = 'block';
        if (placeholder) placeholder.style.display = 'none';
    },

    showError(message) {
        const placeholder = document.getElementById('full-graph-placeholder');
        if (placeholder) {
            placeholder.textContent = message;
            placeholder.style.display = 'flex';
        }
    },

    updateGraphInfo() {
        const totalNodes = document.getElementById('total-nodes-count');
        const totalEdges = document.getElementById('total-edges-count');
        const graphType = document.getElementById('graph-type-info');

        if (totalNodes) totalNodes.textContent = this.nodes.length;
        if (totalEdges) totalEdges.textContent = this.links.length;
        if (graphType) graphType.textContent = this.currentGraphFile || 'Loaded';
    }
};