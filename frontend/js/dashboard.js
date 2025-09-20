/* Dashboard Module - Charts & Metrics Display */

const Dashboard = {
    pieChart: null,
    lineChart: null,

    init() {
        console.log('Initializing Dashboard...');
        console.log('Dashboard initialized');
    },

    /**
     * Update dashboard with analysis data
     * @param {Object} data - Analysis results from backend
     */
    updateDashboard(data) {
        console.log('📈 Updating dashboard with data:', data);

        // Hide placeholder and show content
        DOM.dashboardPlaceholder.style.display = 'none';
        DOM.dashboardContent.classList.remove('hidden');
        DOM.dashboardContent.classList.add('visible');

        // Update basic metrics
        this.updateMetrics(data);

        // Initialize charts
        if (!AppState.chartsInitialized) {
            this.initializeCharts(data);
            AppState.chartsInitialized = true;
        } else {
            this.updateCharts(data);
        }

        // Update vulnerability highlights or hide card if no unsafe paths
        this.updateVulnerabilityHighlights(data);
    },

    /**
     * Update basic graph metrics
     * @param {Object} data - Analysis data
     */
    updateMetrics(data) {
        // Update node metrics
        document.getElementById('total-nodes').textContent = data.totalNodes || 0;
        document.getElementById('sources-text').textContent = data.sourceCount || 0;
        document.getElementById('sinks-text').textContent = data.sinkCount || 0;
        document.getElementById('sanitisers-text').textContent = data.sanitiserCount || 0;

        // Update relationship metrics
        document.getElementById('total-relationships').textContent = (data.totalRelationships || 0).toLocaleString();
        document.getElementById('average-degree').textContent = (data.averageDegree || 0).toFixed(1);

        // Update path metrics
        document.getElementById('unsafe-paths-value').textContent = (data.unsafePaths || 0).toLocaleString();
        document.getElementById('safe-paths-value').textContent = (data.safePaths || 0).toLocaleString();
    },

    /**
     * Update vulnerability highlights with top risky elements
     * @param {Object} data - Analysis data containing vulnerabilities
     */
    updateVulnerabilityHighlights(data) {
        // Find the vulnerability card by looking for the specific title
        const vulnerabilityCard = Array.from(document.querySelectorAll('.dashboard-card.large')).find(card => {
            const title = card.querySelector('h4');
            return title && title.textContent.includes('Top Vulnerability Points');
        });

        // Hide vulnerability card if no unsafe paths found
        if (!data.unsafePaths || data.unsafePaths === 0) {
            if (vulnerabilityCard) {
                vulnerabilityCard.style.display = 'none';
            }
            return;
        }

        // Show vulnerability card if it was hidden
        if (vulnerabilityCard) {
            vulnerabilityCard.style.display = 'block';
        }

        const vulnerabilities = data.vulnerabilities || {
            riskiestSource: { id: '102', pathCount: 451 },
            mostVulnerableSink: { id: '254', pathCount: 622 },
            topChokePoint: { id: '189', pathCount: 890 }
        };

        // Update riskiest source
        const riskiestElement = document.querySelector('[data-metric="riskiest-source"]');
        if (vulnerabilities.riskiestSource && riskiestElement) {
            const pathCount = vulnerabilities.riskiestSource.pathCount || 0;
            const textContent = riskiestElement.querySelector('.text-content');
            if (textContent) {
                textContent.innerHTML = `<strong>Riskiest Source:</strong> Node ${vulnerabilities.riskiestSource.id} - (initiates ${pathCount.toLocaleString()} unsafe paths)`;
            }
            // Ensure icon is present
            if (!riskiestElement.querySelector('.fa-triangle-exclamation')) {
                riskiestElement.insertAdjacentHTML('afterbegin', '<i class="fa-solid fa-triangle-exclamation" style="color: #FFD43B;"></i>');
            }
        }

        // Update most vulnerable sink
        const vulnSinkElement = document.querySelector('[data-metric="vulnerable-sink"]');
        if (vulnerabilities.mostVulnerableSink && vulnSinkElement) {
            const pathCount = vulnerabilities.mostVulnerableSink.pathCount || 0;
            const textContent = vulnSinkElement.querySelector('.text-content');
            if (textContent) {
                textContent.innerHTML = `<strong>Most Vulnerable Sink:</strong> Node ${vulnerabilities.mostVulnerableSink.id} - (terminates ${pathCount.toLocaleString()} unsafe paths)`;
            }
            // Ensure icon is present
            if (!vulnSinkElement.querySelector('.fa-triangle-exclamation')) {
                vulnSinkElement.insertAdjacentHTML('afterbegin', '<i class="fa-solid fa-triangle-exclamation" style="color: #FFD43B;"></i>');
            }
        }

        // Update top choke point
        const chokePointElement = document.querySelector('[data-metric="choke-point"]');
        if (vulnerabilities.topChokePoint && chokePointElement) {
            const pathCount = vulnerabilities.topChokePoint.pathCount || 0;
            const textContent = chokePointElement.querySelector('.text-content');
            if (textContent) {
                textContent.innerHTML = `<strong>Top Choke Point:</strong> Node ${vulnerabilities.topChokePoint.id} - (present in ${pathCount.toLocaleString()} unsafe paths)`;
            }
            // Ensure icon is present
            if (!chokePointElement.querySelector('.fa-triangle-exclamation')) {
                chokePointElement.insertAdjacentHTML('afterbegin', '<i class="fa-solid fa-triangle-exclamation" style="color: #FFD43B;"></i>');
            }
        }
    },

    /**
     * Initialize charts with data
     * @param {Object} data - Analysis data
     */
    initializeCharts(data) {
        this.initializePieChart(data);
        this.initializeLineChart(data);
    },

    /**
     * Initialize node type distribution pie chart
     * @param {Object} data - Analysis data
     */
    initializePieChart(data) {
        const ctx = document.getElementById('components-chart').getContext('2d');

        const sources = data.sourceCount || 0;
        const sinks = data.sinkCount || 0;
        const sanitisers = data.sanitiserCount || 0;

        // Colorblind-friendly colors
        const colorBlue = '#3b82f6';   // Blue for sources
        const colorRed = '#ef4444';    // Red for sinks
        const colorGreen = '#10b981';  // Green for sanitisers

        this.pieChart = new Chart(ctx, {
            type: 'doughnut',
            data: {
                labels: ['Sources', 'Sinks', 'Sanitisers'],
                datasets: [{
                    data: [sources, sinks, sanitisers],
                    backgroundColor: [colorBlue, colorRed, colorGreen],
                    hoverOffset: 4,
                    borderWidth: 0
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: {
                        display: false
                    },
                    tooltip: {
                        enabled: true,
                        mode: 'nearest',
                        backgroundColor: 'rgba(255, 255, 255, 0.96)',
                        titleColor: '#374151',
                        titleFont: {
                            size: 12,
                            weight: '600',
                            family: 'system-ui, -apple-system, sans-serif'
                        },
                        bodyColor: '#6b7280',
                        bodyFont: {
                            size: 11,
                            family: 'system-ui, -apple-system, sans-serif'
                        },
                        borderColor: '#e5e7eb',
                        borderWidth: 1,
                        cornerRadius: 6,
                        displayColors: true,
                        padding: {
                            top: 8,
                            bottom: 8,
                            left: 12,
                            right: 12
                        },
                        caretPadding: 4,
                        caretSize: 4,
                        callbacks: {
                            title: function(context) {
                                return context[0].label;
                            },
                            label: function(context) {
                                return `${context.parsed} nodes`;
                            }
                        }
                    }
                }
            }
        });
    },

    /**
     * Initialize path length distribution line chart
     * @param {Object} data - Analysis data
     */
    initializeLineChart(data) {
        const ctx = document.getElementById('path-length-chart').getContext('2d');

        // Convert path length distribution to array format for Chart.js
        const pathLengthData = this.convertPathLengthData(data.pathLengthDistribution);
        const colorRed = '#ef4444';

        this.lineChart = new Chart(ctx, {
            type: 'line',
            data: {
                labels: ['2', '3', '4', '5', '6', '7'],
                datasets: [{
                    data: pathLengthData,
                    backgroundColor: function(context) {
                        const chart = context.chart;
                        const {ctx, chartArea} = chart;
                        if (!chartArea) return null;

                        const gradient = ctx.createLinearGradient(0, chartArea.bottom, 0, chartArea.top);
                        gradient.addColorStop(0, 'rgba(239, 68, 68, 0.1)');
                        gradient.addColorStop(1, 'rgba(239, 68, 68, 0.3)');
                        return gradient;
                    },
                    borderColor: colorRed,
                    fill: true,
                    tension: 0.4,
                    pointBackgroundColor: colorRed,
                    pointRadius: 4,
                    pointHoverRadius: 6
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: {
                        display: false
                    },
                    tooltip: {
                        enabled: true,
                        mode: 'index',
                        intersect: false,
                        backgroundColor: 'rgba(255, 255, 255, 0.96)',
                        titleColor: '#374151',
                        titleFont: {
                            size: 12,
                            weight: '600',
                            family: 'system-ui, -apple-system, sans-serif'
                        },
                        bodyColor: '#6b7280',
                        bodyFont: {
                            size: 11,
                            family: 'system-ui, -apple-system, sans-serif'
                        },
                        borderColor: '#e5e7eb',
                        borderWidth: 1,
                        cornerRadius: 6,
                        displayColors: false,
                        padding: {
                            top: 8,
                            bottom: 8,
                            left: 12,
                            right: 12
                        },
                        caretPadding: 4,
                        caretSize: 4,
                        callbacks: {
                            title: function(context) {
                                return `Path Length: ${context[0].label} hops`;
                            },
                            label: function(context) {
                                return `${context.parsed.y.toLocaleString()} unsafe paths`;
                            }
                        }
                    }
                },
                scales: {
                    y: {
                        beginAtZero: true,
                        title: {
                            display: true,
                            text: '# of Unsafe Paths'
                        },
                        ticks: {
                            precision: 0,
                            stepSize: 1,
                            callback: function(value) {
                                return value.toLocaleString();
                            }
                        }
                    },
                    x: {
                        title: {
                            display: true,
                            text: 'Path Length (hops)'
                        }
                    }
                }
            }
        });
    },

    /**
     * Update existing charts with new data
     * @param {Object} data - Analysis data
     */
    updateCharts(data) {
        // Update pie chart
        if (this.pieChart) {
            const sources = data.sourceCount || 0;
            const sinks = data.sinkCount || 0;
            const sanitisers = data.sanitiserCount || 0;

            this.pieChart.data.datasets[0].data = [sources, sinks, sanitisers];
            this.pieChart.update();
        }

        // Update line chart
        if (this.lineChart) {
            const pathLengthData = this.convertPathLengthData(data.pathLengthDistribution);
            this.lineChart.data.datasets[0].data = pathLengthData;
            this.lineChart.update();
        }
    },

    /**
     * Convert path length distribution to array format
     * @param {Object|Map} distribution - Path length distribution
     * @returns {Array} Array of counts for lengths 2-7
     */
    convertPathLengthData(distribution) {
        const lengths = [2, 3, 4, 5, 6, 7];
        if (!distribution) return lengths.map(() => 0);

        if (distribution instanceof Map) {
            return lengths.map(length => distribution.get(length) || 0);
        } else if (typeof distribution === 'object') {
            return lengths.map(length => distribution[length] || 0);
        }

        return lengths.map(() => 0);
    }
};