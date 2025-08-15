import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import java.util.*;
public class CustomRoutingSimulator extends Application {
    private static class Node {
        double x, y;
        String name;
        Node(String name, double x, double y) {
            this.name = name;
            this.x = x;
            this.y = y;
        }
    }

    private static class Edge {
        Node from, to;
        int weight;
        Edge(Node from, Node to, int weight) {
            this.from = from;
            this.to = to;
            this.weight = weight;
        }
    }
    private final List<Node> nodes = new ArrayList<>();
    private final List<Edge> edges = new ArrayList<>();
    private Node selectedNode = null;
    private List<Node> highlightedPath = new ArrayList<>();
    private final Canvas canvas = new Canvas(800, 600);
    private final GraphicsContext gc = canvas.getGraphicsContext2D();
    private final Label statusLabel = new Label("Click to add nodes. Right-click to delete. Shift-click two nodes to connect.");
    private final ComboBox<String> sourceBox = new ComboBox<>();
    private final ComboBox<String> destBox = new ComboBox<>();
    @Override
    public void start(Stage primaryStage) {
        VBox root = new VBox(10);
        root.getChildren().addAll(statusLabel, canvas);
        canvas.setOnMouseClicked(e -> {
            double x = e.getX();
            double y = e.getY();
            if (e.getButton() == MouseButton.PRIMARY) {
                Optional<Node> clicked = getNodeAt(x, y);
                if (clicked.isPresent()) {
                    if (e.isShiftDown()) {
                        if (selectedNode == null) {
                            selectedNode = clicked.get();
                        } else {
                            Node target = clicked.get();
                            if (!selectedNode.equals(target)) {
                                int weight = new Random().nextInt(10) + 1;
                                edges.add(new Edge(selectedNode, target, weight));
                            }
                            selectedNode = null;
                            draw();
                        }
                    }
                } else {
                    String nodeName = "N" + (nodes.size() + 1);
                    nodes.add(new Node(nodeName, x, y));
                    draw();
                }
            } else if (e.getButton() == MouseButton.SECONDARY) {
                getNodeAt(x, y).ifPresent(node -> {
                    nodes.remove(node);
                    edges.removeIf(edge -> edge.from == node || edge.to == node);
                    draw();
                });
            }
        });
        Label srcLabel = new Label("Source Node:");
        Label dstLabel = new Label("Destination Node:");
        Button simulateBtn = new Button("Simulate Packet");
        simulateBtn.setOnAction(e -> {
            String from = sourceBox.getValue();
            String to = destBox.getValue();
            if (from != null && to != null && !from.equals(to)) {
                simulatePacket(from, to);
            } else {
                statusLabel.setText("Select different source and destination nodes.");
            }
        });
        root.getChildren().addAll(srcLabel, sourceBox, dstLabel, destBox, simulateBtn);
        Scene scene = new Scene(root);
        primaryStage.setTitle("Custom Routing Simulator");
        primaryStage.setScene(scene);
        primaryStage.show();
        draw();
    }
    private Optional<Node> getNodeAt(double x, double y) {
        return nodes.stream().filter(n -> Math.hypot(n.x - x, n.y - y) < 20).findFirst();
    }

    private void simulatePacket(String fromName, String toName) {
        Map<Node, Integer> dist = new HashMap<>();
        Map<Node, Node> prev = new HashMap<>();
        Set<Node> visited = new HashSet<>();
        Node start = null, end = null;
        for (Node node : nodes) {
            if (node.name.equals(fromName)) start = node;
            if (node.name.equals(toName)) end = node;
            dist.put(node, Integer.MAX_VALUE);
        }
        if (start == null || end == null) {
            statusLabel.setText("Source or destination node not found.");
            return;
        }
        dist.put(start, 0);
        PriorityQueue<Node> pq = new PriorityQueue<>(Comparator.comparingInt(dist::get));
        pq.add(start);
        while (!pq.isEmpty()) {
            Node current = pq.poll();
            if (!visited.add(current)) continue;
            for (Edge edge : edges) {
                if (edge.from == current) {
                    int alt = dist.get(current) + edge.weight;
                    if (alt < dist.get(edge.to)) {
                        dist.put(edge.to, alt);
                        prev.put(edge.to, current);
                        pq.add(edge.to);
                    }
                }
            }
        }
        if (!prev.containsKey(end)) {
            statusLabel.setText("No path found between " + fromName + " and " + toName);
            highlightedPath.clear();
            draw();
            return;
        }
        highlightedPath.clear();
        Node step = end;
        while (step != null) {
            highlightedPath.add(0, step);
            step = prev.get(step);
        }
        statusLabel.setText("Path: " + highlightedPath.stream().map(n -> n.name).toList() + " | Delay: " + dist.get(end));
        draw();
    }
    private void draw() {
        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        for (Edge edge : edges) {
            gc.setStroke(Color.GRAY);
            gc.setLineWidth(1);
            gc.strokeLine(edge.from.x, edge.from.y, edge.to.x, edge.to.y);
            double midX = (edge.from.x + edge.to.x) / 2;
            double midY = (edge.from.y + edge.to.y) / 2;
            gc.strokeText(String.valueOf(edge.weight), midX, midY);
        }
        gc.setStroke(Color.RED);
        gc.setLineWidth(3);
        for (int i = 0; i < highlightedPath.size() - 1; i++) {
            Node from = highlightedPath.get(i);
            Node to = highlightedPath.get(i + 1);
            gc.strokeLine(from.x, from.y, to.x, to.y);
        }
        for (Node node : nodes) {
            gc.setFill(Color.LIGHTBLUE);
            gc.fillOval(node.x - 15, node.y - 15, 30, 30);
            gc.setStroke(Color.BLACK);
            gc.strokeOval(node.x - 15, node.y - 15, 30, 30);
            gc.strokeText(node.name, node.x - 10, node.y + 5);
        }
        Platform.runLater(() -> {
            List<String> names = nodes.stream().map(n -> n.name).toList();
            sourceBox.getItems().setAll(names);
            destBox.getItems().setAll(names);
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}