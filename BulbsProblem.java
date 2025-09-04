// Import necessary Java classes
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Stack;

// Main class for the bulbs problem
public class BulbsProblem {
    static List<Bulb> bulbs; // List of bulbs
    static int n = 0; // Size of the problem
    static int maximum = 0; // Maximum count of lit bulbs

    // Main method
    public static void main(String[] args) {
        // Read file and create graph
        if (!readFile(args[0]))
            System.out.println("Error reading the file. Please check its existence.");
        else {
            Graph graph = createGraph();
            if (LightUpAllBulbs(graph)) {
                System.out.println("It is possible to light up all bulbs");
                System.out.println("Number of bulbs: " + bulbs.size());
            } else {
                System.out.println("It is not possible to light up all bulbs");
                // Start the timer
                long startTime = System.currentTimeMillis(); // Start the timer
                howMany(graph);
                long endTime = System.currentTimeMillis(); // End the timer
                long elapsedTime = endTime - startTime; // Calculate elapsed time
                System.out.println("Time taken for calculation: " + elapsedTime + " milliseconds for a " + n+"x"+n+" grid.");
                System.out.println("Lightable bulbs : " + maximum + "/" + bulbs.size());
            }

        } 
    }

    // Method to read file and initialize bulbs list
    private static boolean readFile(String filename) {
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            bulbs = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(" ");
                int[] bulbConditions = new int[4];
                for (int i = 0; i < 4; i++)
                    bulbConditions[i] = Integer.parseInt(parts[i + 2]);
                Bulb bulb = new Bulb(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), bulbConditions);
                bulbs.add(bulb);
                n = Math.max(n, Math.max(bulb.row, bulb.col));
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    // Method to create the graph based on bulb conditions
    public static Graph createGraph() {
        Graph graph = new Graph(2 * n);
        for (Bulb bulb : bulbs) {
            int row = bulb.row - 1;
            int col = bulb.col + n - 1;
            graph.addEdges(row, col, bulb.conditions);
        }

        return graph;
    }

    // Method to check if all bulbs can be lit up
    private static boolean LightUpAllBulbs(Graph graph) {
        Kosaraju getSCCS = new Kosaraju(graph);
        List<List<Switch>> sccs = getSCCS.execute();
        for (List<Switch> scc : sccs) {
            for (Switch node : scc) {
                if (scc.contains(graph.negation(node)) && scc.contains(node))
                    return false;
            }
        }
        return true;
    }

    // Method to count the number of lit bulbs given a configuration
    private static int count(boolean[] config,Graph graph) {
        int res = 0;
        for (List<Edge> edges : graph.adjacency)
            for (Edge edge : edges) 
                if (config[edge.getSource().getIndex()] == (edge.getSource().getState()) && config[(edge.getDestination().getIndex())] == (edge.getDestination().getState())) {
                    res++;
                    break;
                }
        return res;
    }

    // Method to recursively optimize and find the maximum number of lit bulbs
    private static int findMaxBulbs(Graph graph,boolean[] currentConfig, int[] indexes, int index) {
        if (index == currentConfig.length) {
            maximum = Math.max(maximum, count(currentConfig, graph));
            return maximum;
        }
        if (maximum > graph.processAffectedness(index) + count(currentConfig, graph)) {
            return maximum;
        }

        currentConfig[indexes[index]] = true;
        int maxWithTrue = findMaxBulbs(graph,currentConfig, indexes, index + 1);

        currentConfig[indexes[index]] = false;
        int maxWithFalse = findMaxBulbs(graph,currentConfig, indexes, index + 1);
        maximum = Math.max(maxWithTrue, maxWithFalse);

        return maximum;
    }

    // Method to calculate the maximum number of lit bulbs
    private static void howMany(Graph graph) {
        graph.populateAffected();
        boolean[] currentConfig = new boolean[graph.getSize() / 2];
        Arrays.fill(currentConfig, false);
        int[] indexes = new int[graph.getSize() / 2];   

        for (int i = 0; i < graph.getSize() / 2; i++)
            indexes[i] = graph.getNode(2 * i).getIndex();

        findMaxBulbs(graph,currentConfig, indexes, 0);
    }


}

// Class representing a bulb
class Bulb {
    final int row; // Row position of the bulb
    final int col; // Column position of the bulb
    final int[] conditions; // Conditions required to light up the bulb

    // Constructor for Bulb class
    Bulb(int row, int col, int[] conditions) {
        this.row = row;
        this.col = col;
        this.conditions = conditions;
    }
}

// Class representing a switch
class Switch {
    private final int id; // ID of the switch
    private final boolean state; // State of the switch (ON or OFF)
    int affectedBulbs; // Number of bulbs affected by this switch

    // Constructor for Switch class
    Switch(int id, boolean state) {
        this.id = id;
        this.state = state;
    }

    // Getter for switch ID
    int getId() {
        return id;
    }

    // Getter for the number of affected bulbs
    int getAffected() {
        return affectedBulbs;
    }

    // Getter for the index of the switch
    int getIndex() {
        return state ? (id - 1) / 2 : id / 2;
    }

    // Getter for the state of the switch
    boolean getState() {
        return state;
    }
}

// Class representing an edge between switches
class Edge {
    private Switch src; // Source switch of the edge
    private Switch dest; // Destination switch of the edge

    // Constructor for Edge class
    Edge(Switch src, Switch dest) {
        this.src = src;
        this.dest = dest;
    }

    // Getter for the source switch
    Switch getSource() {
        return src;
    }

    // Getter for the destination switch
    Switch getDestination() {
        return dest;
    }
}

class Kosaraju{
    Graph g;
    List<List<Switch>> sccs = new ArrayList<>();
    Kosaraju(Graph g){
        this.g = g;
    }

    // Returs all SCCs of the graph
    public List<List<Switch>> execute() {
        int n = g.nodes.size();
        Stack<Switch> priority = new Stack<>();
        boolean[] visited = new boolean[n];

        for (Switch node : g.nodes)
            if (!visited[node.getId()])
                Pdfs(node,priority,visited);

        visited = new boolean[n];
        g.satisfability = reverse();

        while (!priority.isEmpty()) {
            Switch node = priority.pop();
            if (!visited[node.getId()]) {
                List<Switch> temp = new ArrayList<>();
                dfs(node,temp,visited);
                sccs.add(temp);
            }
        }
        return sccs;
    }

    public List<List<Edge>> reverse() {
        int n = g.nodes.size();
        List<List<Edge>> reversed = new ArrayList<>();
        for (int i = 0; i < n; i++)
            reversed.add(new ArrayList<>());
        
        for (List<Edge> edges : g.satisfability)
            for (Edge edge : edges)
                reversed.get(edge.getDestination().getId()).add(new Edge(edge.getDestination(), edge.getSource()));
        return reversed;
    }

    public void dfs(Switch node,List<Switch> temp, boolean[] visited) {
        temp.add(node);
        visited[node.getId()] = true;
        for (Edge edge : g.satisfability.get(node.getId()))
            if (!visited[edge.getDestination().getId()])
                dfs(edge.getDestination(),temp, visited);
    }
    
    public void Pdfs(Switch node, Stack<Switch> priority, boolean[] visited) {
        visited[node.getId()] = true;
        for (Edge edge : g.satisfability.get(node.getId()))
            if (!visited[edge.getDestination().getId()])
                Pdfs(edge.getDestination(),priority, visited);
        priority.add(node);
    }
        
}

// Class representing the graph
class Graph {
    List<Switch> nodes; // List of switches in the graph
    List<List<Edge>> adjacency; // List of clauses representing graph edges
    List<List<Edge>> satisfability;
    // Constructor for Graph class
    Graph(int n) {
        nodes = new ArrayList<>(2 * n);
        adjacency = new ArrayList<>();
        satisfability = new ArrayList<>();
        // Create switches and add them to the graph
        for (int id = 0; id < n; id++) {
            nodes.add(new Switch(2 * id, false));
            nodes.add(new Switch(2 * id + 1, true));
            adjacency.add(new ArrayList<>());
            adjacency.add(new ArrayList<>());
            satisfability.add(new ArrayList<>());
            satisfability.add(new ArrayList<>());
        }
    }

    // Method to add edges to the graph based on bulb conditions
    void addEdges(int row, int col, int[] conditions) {
        int negativeRowNodeIndex = 2 * row;
        int negativeColNodeIndex = 2 * col;
        int positiveRowNodeIndex = negativeRowNodeIndex + 1;
        int positiveColNodeIndex = negativeColNodeIndex + 1;
        List<Edge> tempEdges = new ArrayList<>();
        // Add edges based on bulb conditions
        if (conditions[0] == 1) {
            tempEdges.add(new Edge(nodes.get(positiveRowNodeIndex), nodes.get(positiveColNodeIndex)));

        } else {
            satisfability.get(positiveRowNodeIndex).add(new Edge(getNode(positiveRowNodeIndex), getNode(negativeColNodeIndex)));
            satisfability.get(positiveColNodeIndex).add(new Edge(getNode(positiveColNodeIndex), getNode(negativeRowNodeIndex)));
        }
        if (conditions[1] == 1) {
            tempEdges.add(new Edge(nodes.get(positiveRowNodeIndex), nodes.get(negativeColNodeIndex)));

        } else {
            satisfability.get(positiveRowNodeIndex).add(new Edge(getNode(positiveRowNodeIndex), getNode(positiveColNodeIndex)));
            satisfability.get(negativeColNodeIndex).add(new Edge(getNode(negativeColNodeIndex), getNode(negativeRowNodeIndex)));
        }
        if (conditions[2] == 1) {
            tempEdges.add(new Edge(nodes.get(negativeRowNodeIndex), nodes.get(positiveColNodeIndex)));

        } else {
            satisfability.get(negativeRowNodeIndex).add(new Edge(getNode(negativeRowNodeIndex), getNode(negativeColNodeIndex)));
            satisfability.get(positiveColNodeIndex).add(new Edge(getNode(positiveColNodeIndex), getNode(positiveRowNodeIndex)));
        }
        if (conditions[3] == 1) {
            tempEdges.add(new Edge(nodes.get(negativeRowNodeIndex), nodes.get(negativeColNodeIndex)));

        } else {
            satisfability.get(negativeRowNodeIndex).add(new Edge(getNode(negativeRowNodeIndex), getNode(positiveColNodeIndex)));
            satisfability.get(negativeColNodeIndex).add(new Edge(getNode(negativeColNodeIndex), getNode(positiveRowNodeIndex)));
        }
        adjacency.add(tempEdges);
    }

    // Method to get the size of the graph
    public int getSize() {
        return nodes.size();
    }

    // Method to get a node (switch) from the graph
    public Switch getNode(int index) {
        return nodes.get(index);
    }

    public Switch negation(Switch n) {
        return getNode(n.getState() ? n.getId() - 1: n.getId() + 1);
    }

    // Method to process affectedness of switches in the graph
    public int processAffectedness(int index) {
        int affected = 0;
        for (int i = index; i < nodes.size() / 2; i++) {
            Switch node = nodes.get(2 * i);
            affected += node.getAffected();
        }
        return affected;
    }

    // Method to populate affected count for switches in the graph
    public void populateAffected() {
        int[] values = new int[nodes.size()];

        // Count the number of outgoing edges from each node
        for (List<Edge> edges : adjacency) {
            for (Edge edge : edges) {
                Switch source = edge.getSource();
                Switch destination = edge.getDestination();

                if (source.getState()) {
                    values[source.getIndex()]++;
                }
                if (destination.getState()) {
                    values[destination.getIndex()]++;
                }
            }
        }

        // Set the affected count for each node
        for (Switch node : nodes) {
            node.affectedBulbs = values[node.getIndex()];
        }

        // Sort nodes based on affected count (from the biggest affected count to lowest)
        nodes.sort((node1, node2) -> Integer.compare(node2.getAffected(), node1.getAffected()));
    }

}
