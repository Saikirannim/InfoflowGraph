# Honours Project

# Graphical Visualisation to Detect Suspicious Information Flows in a Software System

**Author**: Saikiran Nimmagadda  
**Supervisor**: Dr Jens Dietrich  
**Institution**: Victoria University of Wellington - School of Engineering and Computer Science

## Overview

This project addresses the critical challenge of detecting information flow vulnerabilities in complex software systems through **graph-based visualisation and analysis**. Using Neo4j graph database technology and Cypher query language, the system models information flows as directed graphs to identify potential security vulnerabilities where sensitive data could reach unauthorised disclosure points.

## Key Features

**Vulnerability Detection**: Identifies unsafe information flow paths from sources to sinks
**Interactive Web Dashboard**: Real-time graph visualization with filtering and path exploration
**Multi-View Analysis**: Dashboard overview, full graph view, unsafe path explorer, and safe path analysis
**Performance**: Processes complex graphs with 500+ nodes in under 4 seconds
**Cypher Query Integration**: Live query generation and visualization for custom analysis  


## Core Concepts

The system models information flows using three key component types:

- **(BLUE) Sources**: Entry points where untrusted data enters the system (user inputs, external APIs)
- **(ORANGE) Sinks**: Exit points where sensitive data could be exposed (databases, public APIs, logs)
- **(GRAY) Sanitisers**: Components that validate/transform data to remove security risks

**Taint Analysis Principle**: Information flow is considered **unsafe** if data can travel from a Source to a Sink without passing through any Sanitiser nodes.

![Diagram of Core Concept](images/diagram.png)

*Diagram of Core Concept*

## Test Graphs and Analysis Examples

### 1. AllSafe Graph Test
**Graph:** `allsafe_test.graphml` - Secure system with all paths protected
**Core Query:**
```cypher
MATCH (source) WHERE coalesce(source.id, toString(id(source))) = $sourceId
MATCH (sink:Sink)
CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path
WHERE ANY(n IN nodes(path) WHERE n:Sanitiser)
RETURN count(path) AS safe
```

![System Overview](images/allSafe.png)

*All information flows pass through sanitiser nodes, resulting in 100% safe paths*

---

### 2. Unsafe Graph Test
**Graph:** `Unsafe_test.graphml` - Vulnerable system with no sanitisers
**Core Query:**
```cypher
MATCH (source) WHERE coalesce(source.id, toString(id(source))) = $sourceId
MATCH (sink:Sink)
CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path
WHERE NONE(n IN nodes(path) WHERE n:Sanitiser)
RETURN count(path) AS unsafe
```

![Critical Vulnerabilities](images/UnSafe.png)

*100% unsafe paths - every information flow represents a potential security vulnerability with no protection*

---

### 3. Path Length Distribution Analysis
**Graph:** `modeled_jung.graphml` - 422 Nodes, 957 Edges, 50 Sources, 60 Sinks, 35 Sanitisers
**Query for analyzing vulnerability distribution:**
```cypher
MATCH (source:Source), (sink:Sink)
CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path
WHERE NONE(n IN nodes(path) WHERE n:Sanitiser)
WITH length(path) AS pathLength
RETURN pathLength, count(*) AS count
ORDER BY pathLength
```

![Secure System](images/pathlength.png)

*Path length analysis helps prioritize vulnerabilities - shorter paths are typically higher risk*

---

### 4. Performance Test - Large Scale Analysis
**Graph:** `modeled_colt.graphml` - Real-world complexity test
**Performance Requirement:** Complete analysis under 4 seconds
**Query:**
```cypher
MATCH (source:Source), (sink:Sink)
CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 6) YIELD path
WITH path,
CASE WHEN NONE(n IN nodes(path) WHERE n:Sanitiser) THEN 'unsafe' ELSE 'safe' END AS pathType,
length(path) AS pathLength
RETURN pathType, pathLength, count(*) AS pathCount
```

![Real-World Analysis](images/colt.png)

*Large-scale graph analysis demonstrating system scalability and performance under real-world conditions*

---

### 5. Advanced Filtering Queries
**Graph:** `modeled_colt.graphml`
**Source-specific vulnerability analysis:**
```cypher
MATCH (source) WHERE coalesce(source.id, toString(id(source))) = $sourceId
MATCH (sink:Sink)
CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path
WHERE NONE(n IN nodes(path) WHERE n:Sanitiser)
RETURN path, length(path) as pathLength
ORDER BY pathLength
```

![Critical Paths](images/colt5.png)

*Source-specific analysis enables targeted security assessments and focused remediation efforts*

## Test Results & Security Analysis

| Test Graph | File | Purpose | Expected Result | Performance |
|------------|------|---------|-----------------|-------------|
| **AllSafe** | `allsafe_test.graphml` | Secure system validation | 100% safe paths | ✅ Sub-second |
| **Unsafe** | `Unsafe_test.graphml` | Vulnerability detection | 100% unsafe paths | ✅ Sub-second |
| **Performance** | `modeled_colt.graphml` | Large-scale analysis | Analysis under 4s | ✅ Meets requirement |


**Available Test Graphs:**
- `allsafe_test.graphml` - Fully secure test system
- `Unsafe_test.graphml` - Completely vulnerable test system
- `modeled_colt.graphml` - Large-scale performance test
- `colt.graphml` - Real-world complexity analysis
- `flamingo.graphml` - Advanced path distribution testing
- `query_test.graphml` - Query validation scenarios
- `hospital.graphml` - Healthcare domain example
- `guava.graphml` - Google Guava library graph topology modelled into software system
- `javax.graphml` - Java standard library analysis graph topology modelled into software system

### Key Insights from results from test cases

**Scale Performance**: Successfully analysed graphs ranging from 10 to 520 nodes with response times under 4 seconds



## Technology Stack

**Backend:**
- **Database**: Neo4j 5.x with APOC plugins
- **Language**: Java 17 with Neo4j Java Driver 5.28.4
- **Web Server**: Javalin 6.x
- **Query Language**: Cypher
- **Testing**: JUnit 5
- **Build Tool**: Maven
- **Data Format**: GraphML import/export

**Frontend:**
- **Visualization**: D3.js force-directed graphs
- **UI Framework**: Vanilla JavaScript with modular design
- **Styling**: CSS Grid with responsive design
- **Charts**: Chart.js for dashboard analytics

## Getting Started

### Prerequisites
- Java 17+
- Neo4j Database (Community or Enterprise)
- Maven 3.6+
- Modern web browser

### Installation

1. **Clone the repository**
```bash
git clone https://gitlab.ecs.vuw.ac.nz/course-work/project489/2025/project/nimmagsaik/honours-project.git
cd InfoFlowGraph
```

2. **Start Neo4j Database**
```bash
# Using Neo4j Desktop or
neo4j start
```

3. **Install dependencies**
```bash
mvn clean install
```

4. **Configure database connection**
   Update `connect.java` with your Neo4j credentials:
```java
private static final String URI = "bolt://localhost:7687";
private static final String USERNAME = "neo4j";
private static final String PASSWORD = "northwind1";
```

5. **Start the web application**
```bash
# Run the main application
mvn exec:java -Dexec.mainClass="nz.ac.vuw.ecs.graphflow.WebServer"

# Or run specific test with web interface
mvn test -Dtest=Graph3Test  # Starts server and loads Flamingo graph
```

6. **Access the web interface**
   Open your browser and navigate to `http://localhost:7070`

### Running Tests

Execute test suites to see the system in action:

```bash
# Run all tests
mvn test

# Run specific test scenarios
mvn test -Dtest=AllSafeGraphTest      # Test secure system validation
mvn test -Dtest=UnsafeGraphTest       # Test vulnerability detection
mvn test -Dtest=PerformanceTest       # Test large-scale performance (Colt graph)
mvn test -Dtest=CypherQueryTest       # Test query validation
mvn test -Dtest=GraphManagerTest      # Test graph import/export functionality
```

### Web Interface Features

The application provides four main views accessible at `http://localhost:7070`:

1. **Dashboard View**: Overview with analytics charts and vulnerability metrics
2. **Full Graph View**: Complete system visualization with all nodes and relationships
3. **Unsafe Path Explorer**: Interactive path-by-path analysis of vulnerabilities
4. **Safe Path Explorer**: Analysis of properly sanitized information flows

**Interactive Features:**
- **Dynamic Filtering**: Filter paths by length, source, sink, or specific nodes
- **Real-time Cypher Queries**: View and modify the underlying database queries
- **Path Navigation**: Step through individual paths with detailed node information





## Project Structure

```
InfoFlowGraph/
├── src/
│   ├── main/java/nz/ac/vuw/ecs/graphflow/
│   │   ├── connection/          # Database connection utilities
│   │   ├── io/                  # GraphML import/export
│   │   ├── model/               # Core data models
│   │   └── Main.java            # Web server and application entry point
│   └── test/java/nz/ac/vuw/ecs/graphflow/test/
│       ├── AllSafeGraphTest.java    # Secure system test
│       ├── UnSafeGraphTest.java     # Vulnerable system test
│       ├── Graph2Test.java          # Colt graph analysis
│       └── Graph3Test.java          # Flamingo graph analysis
├── src/test/resources/          # GraphML test data files
├── frontend/                    # Web application frontend
│   ├── index.html              # Main application page
│   ├── css/                    # Stylesheets and responsive design
│   │   ├── styles.css          # Core application styles
│   │   ├── dashboard.css       # Dashboard-specific styles
│   │   └── components.css      # UI component styles
│   └── js/                     # JavaScript modules
│       ├── main.js             # Application initialization
│       ├── navigation.js       # Tab and view management
│       ├── dashboard.js        # Analytics and charts
│       ├── visualization.js    # D3.js graph rendering
│       ├── safeVisualization.js # Safe path visualization
│       ├── pagination.js       # Path navigation controls
│       └── api.js             # Backend communication
├── images/                      # README screenshots
├── pom.xml                      # Maven configuration
└── README.md
```

## Core Cypher Queries Used

### Path Analysis (from test suite)
```cypher
// Main unsafe path detection query
MATCH (source) WHERE coalesce(source.id, toString(id(source))) = $sourceId
MATCH (sink:Sink)
CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path
WHERE NONE(n IN nodes(path) WHERE n:Sanitiser)
RETURN count(path) AS unsafe
```

```cypher
// Main safe path detection query
MATCH (source) WHERE coalesce(source.id, toString(id(source))) = $sourceId
MATCH (sink:Sink)
CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path
WHERE ANY(n IN nodes(path) WHERE n:Sanitiser)
RETURN count(path) AS safe
```

### Advanced Analysis Queries
```cypher
// Path length distribution analysis
MATCH (source:Source), (sink:Sink)
CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', $maxPathLength) YIELD path
WHERE NONE(n IN nodes(path) WHERE n:Sanitiser)
WITH length(path) AS pathLength
RETURN pathLength, count(*) AS count
ORDER BY pathLength
```

```cypher
// Comprehensive path analysis with type classification
MATCH (source:Source), (sink:Sink)
CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 6) YIELD path
WITH path,
CASE WHEN NONE(n IN nodes(path) WHERE n:Sanitiser) THEN 'unsafe' ELSE 'safe' END AS pathType,
length(path) AS pathLength
RETURN pathType, pathLength, count(*) AS pathCount
```

### Web Interface Queries (Dynamic Generation)
```cypher
// Generated query with filters (from main.js)
MATCH (source:Source), (sink:Sink)
WHERE coalesce(source.id, toString(id(source))) = 'sourceId'
AND coalesce(sink.id, toString(id(sink))) = 'sinkId'
CALL apoc.algo.allSimplePaths(source, sink, 'RELATED>', 6) YIELD path
WHERE NONE(node IN nodes(path) WHERE node:Sanitiser)
AND length(path) = 3
AND ANY(node IN nodes(path) WHERE coalesce(node.id, toString(id(node))) = 'nodeId')
RETURN path
```

### Node Setup and Classification
```cypher
// Basic node statistics
MATCH (n) RETURN
  count(CASE WHEN n:Source THEN 1 END) AS sources,
  count(CASE WHEN n:Sink THEN 1 END) AS sinks,
  count(CASE WHEN n:Sanitiser THEN 1 END) AS sanitisers,
  count(n) AS total
```

## Future Enhancements

- Export functionality for graphs and reports
- Performance optimization for larger graphs (1000+ nodes)
- Integration with static analysis tools


## Acknowledgments

- **Dr Jens Dietrich** - Project supervision and guidance
- **Engineering, Computer Science, Victoria University of Wellington** - Research facilities and support
- **GraphML Benchmark Sets** - Test data sources from [VIS Dunnerschrech](https://visdunneright.github.io/gd_benchmark_sets/)

## Contact

**Saikiran Nimmagadda**  
Engineering, Computer Science, Victoria University of Wellington  
Email: [nimmagsaik@myvuw.ac.nz]  
Project Repository: [https://gitlab.ecs.vuw.ac.nz/course-work/project489/2025/project/nimmagsaik/honours-project.git]

