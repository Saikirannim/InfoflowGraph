# Honours Project

# Graphical Visualisation to Detect Suspicious Information Flows in a Software System

**Author**: Saikiran Nimmagadda  
**Supervisor**: Dr Jens Dietrich  
**Institution**: Victoria University of Wellington - School of Engineering and Computer Science

## Overview

This project addresses the critical challenge of detecting information flow vulnerabilities in complex software systems through **graph-based visualisation and analysis**. Using Neo4j graph database technology and Cypher query language, the system models information flows as directed graphs to identify potential security vulnerabilities where sensitive data could reach unauthorised disclosure points.

## Key Features

**Vulnerability Detection**: Identifies unsafe information flow paths from sources to sinks  
**Graph Visualisation**: Interactive visual representation of system components and data flows  
**Performance**: Processes complex graphs with 500+ nodes in under 4 seconds  


## Core Concepts

The system models information flows using three key component types:

- **(BLUE) Sources**: Entry points where untrusted data enters the system (user inputs, external APIs)
- **(GREEN) Sinks**: Exit points where sensitive data could be exposed (databases, public APIs, logs)
- **(GRAY) Sanitisers**: Components that validate/transform data to remove security risks

**Taint Analysis Principle**: Information flow is considered **unsafe** if data can travel from a Source to a Sink without passing through any Sanitiser nodes.

![Diagram of Core Concept](images/diagram.png)

*Diagram of Core Concept*

## Visualisation Examples

### 1. System Overview
**Graph:** `g.10.5.graphml` (AllSafe) - 1 Source, 2 Sinks, 7 Sanitizers  
**Query:**
```cypher
MATCH (n) 
RETURN n
```

![System Overview](images/allSafe.png)

*Complete graph showing all components with Sources (blue), Sinks (green), and Sanitisers (gray)*

---

### 2. Critical Vulnerability Demo
**Graph:** `g.10.0.graphml` (UnSafe) - 3 Sources, 5 Sinks, 0 Sanitisers  
**Query:**
```cypher
MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) 
RETURN path
```

![Critical Vulnerabilities](images/UnSafe.png)

*100% unsafe paths (9/9) - every information flow represents a potential security vulnerability with no protection*

---

### 3. Secure System Demo
**Graph:** `g.10.5.graphml` (AllSafe) - All paths protected by sanitisers  
**Query:**
```cypher
MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) 
WHERE ANY(node IN nodes(path) WHERE node:Sanitiser)
RETURN path
```

![Secure System](images/allSafe3.png)

*100% safe paths (12/12) - every information flow passes through sanitiser nodes for proper security validation*

---

### 4. Real-World Complexity
**Graph:** `flamingo.graphml` - 56 Sources, 84 Sinks, 100 Sanitizers  
**Query:**
```cypher
MATCH path = (source:Source)-[:RELATED*1..3]->(sink:Sink) 
WHERE NONE(node IN nodes(path) WHERE node:Sanitiser)
RETURN path
LIMIT 10
```

![Real-World Analysis](images/flamingo.png)

*Flamingo graph showing 79 unsafe paths vs 7,035 safe paths (99% secure) in a complex 251-node system*

---

### 5. Critical Path Detection
**Query for short unsafe paths (high priority vulnerabilities):**
```cypher
MATCH path = (source:Source)-[:RELATED*1..3]->(sink:Sink) 
WHERE NONE(node IN nodes(path) WHERE node:Sanitiser)
RETURN path, length(path) as pathLength
ORDER BY pathLength
```

![Critical Paths](images/flamingo5.png)

*Short paths (≤3 hops) represent the highest risk vulnerabilities requiring immediate attention*

## Test Results & Security Analysis

| Graph | Nodes | Total Paths | Safe Paths | Unsafe Paths | Critical Paths |
|-------|-------|-------------|------------|--------------|----------------|
| **AllSafe** (g.10.5) | 10 | 12 | 12 | **0** | **0** |
| **Flamingo** | 251 | 7,114 | 7,035 | **79** | **79 (100%)** |
| **Colt** | 520 | 204,783 | 203,357 | **1,426** | **1,249 (88%)** |
| **UnSafe** (g.10.0) | 10 | 9 | **0** | **9** | **9 (100%)** |

### Key Insights from results from test cases

**Unsafe Path Priority**: 88% of vulnerabilities in the Colt graph are critical (≤3 hops)

**Scale Performance**: Successfully analysed graphs ranging from 10 to 520 nodes with response times under 4 seconds



## Technology Stack

- **Database**: Neo4j 5.x with APOC plugins
- **Language**: Java 17 with Neo4j Java Driver 5.28.4
- **Query Language**: Cypher
- **Testing**: JUnit 5
- **Build Tool**: Maven
- **Data Format**: GraphML import/export

## Getting Started

### Prerequisites
- Java 17+
- Neo4j Database (Community or Enterprise)
- Maven 3.6+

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

### Running Tests

Execute test suites to see the system in action:

```bash
# Run all tests
mvn test

# Run specific test scenarios
mvn test -Dtest=AllSafeGraphTest
mvn test -Dtest=UnSafeGraphTest
mvn test -Dtest=Graph2Test  # Colt graph
mvn test -Dtest=Graph3Test  # Flamingo graph
```

### Interactive Analysis

1. **Start Neo4j Browser**: Navigate to `http://localhost:7474`
2. **Run a test case** to populate the database
3. **Execute queries** from the examples above


## Project Structure

```
InfoFlowGraph/
├── src/
│   ├── main/java/nz/ac/vuw/ecs/graphflow/
│   │   ├── connection/          # Database connection utilities
│   │   ├── io/                  # GraphML import/export
│   │   └── model/               # Core data models
│   └── test/java/nz/ac/vuw/ecs/graphflow/test/
│       ├── AllSafeGraphTest.java    # Secure system test
│       ├── UnSafeGraphTest.java     # Vulnerable system test
│       ├── Graph2Test.java          # Colt graph analysis
│       └── Graph3Test.java          # Flamingo graph analysis
├── src/test/resources/          # GraphML test data files
├── images/                      # README screenshots
├── pom.xml                      # Maven configuration
└── README.md
```

## Core Queries

### Node Classification (Setup)
```cypher
// Mark entry nodes as Sources
MATCH (n) 
WHERE NOT ()-[]->(n) 
SET n:Source, 
    n.displayName = 'SOURCE', 
    n.nodeType = 'SOURCE', 
    n.color = '#ff4444' 
RETURN count(n) AS sourceCount

// Mark exit nodes as Sinks
MATCH (n) 
WHERE NOT (n)-[]->() 
SET n:Sink, 
    n.displayName = 'SINK', 
    n.nodeType = 'SINK', 
    n.color = '#4444ff' 
RETURN count(n) AS sinkCount

// Mark random internal nodes as Sanitizers
MATCH (n) 
WHERE NOT n:Source AND NOT n:Sink 
WITH n, rand() AS r 
ORDER BY r 
LIMIT 100 
SET n:Sanitiser, 
    n.displayName = 'SANITISER', 
    n.nodeType = 'SANITISER', 
    n.color = '#44ff44' 
RETURN count(n) AS sanitiserCount
```

### Basic Vulnerability Detection
```cypher
// Count all information flow paths
MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) 
RETURN count(*) AS pathCount

// Count unsafe paths (no sanitization)
MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) 
WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) 
RETURN count(*) AS pathCount

// Count safe paths (through sanitizers)
MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) 
WHERE ANY(node IN nodes(path) WHERE node:Sanitiser) 
RETURN count(*) AS pathCount
```

### On-Demand Path Analysis
```cypher
// Process all paths individually
MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) 
RETURN path

// Process unsafe paths with length analysis
MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) 
WHERE NONE(node IN nodes(path) WHERE node:Sanitiser) 
RETURN path, length(path) as pathLength

// Process safe paths for verification
MATCH path = (source:Source)-[:RELATED*]->(sink:Sink) 
WHERE ANY(node IN nodes(path) WHERE node:Sanitiser) 
RETURN path
```

### Short Unsafe Path Detection
```cypher
// Find short unsafe paths
MATCH path = (source:Source)-[:RELATED*1..3]->(sink:Sink) 
WHERE NONE(node IN nodes(path) WHERE node:Sanitiser)
RETURN path, length(path) as pathLength
ORDER BY pathLength
```

## Future Enhancements

🔮 **Planned Features**:
- Web-based interactive dashboard with D3.js visualization


## Acknowledgments

- **Dr Jens Dietrich** - Project supervision and guidance
- **Engineering, Computer Science, Victoria University of Wellington** - Research facilities and support
- **GraphML Benchmark Sets** - Test data sources from [VIS Dunnerschrech](https://visdunneright.github.io/gd_benchmark_sets/)

## Contact

**Saikiran Nimmagadda**  
Engineering, Computer Science, Victoria University of Wellington  
Email: [nimmagsaik@myvuw.ac.nz]  
Project Repository: [https://gitlab.ecs.vuw.ac.nz/course-work/project489/2025/project/nimmagsaik/honours-project.git]

