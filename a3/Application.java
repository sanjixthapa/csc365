import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.util.*;
import java.util.List;

public class Application extends JFrame {
    List<WebData> pages;
    JComboBox<String> startCombo, endCombo;
    JTextArea results;

    public static void main() {
        SwingUtilities.invokeLater(() -> new Application().setVisible(true));
    }

    public Application() {
        loadData();
        setupGUI();
    }

    private void loadData() {
        try (ObjectInputStream input = new ObjectInputStream(new FileInputStream("data/graph.dat"))) {
            pages = (List<WebData>) input.readObject();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Error loading data/graph.dat." +
                    "\nRun Loader.java first!");
            System.exit(1);
        }
    }

    private void setupGUI() {
        setTitle("Wikipedia Graph");
        setSize(1200, 1000);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JPanel topPanel = new JPanel();
        topPanel.add(new JLabel("From:"));
        startCombo = new JComboBox<>();
        endCombo = new JComboBox<>();

        startCombo.setPrototypeDisplayValue("XXXXXXXXXXXXXXXXXXXX");
        endCombo.setPrototypeDisplayValue("XXXXXXXXXXXXXXXXXXXX");

        List<String> titles = new ArrayList<>();
        if (pages != null) {
            for (WebData page : pages) titles.add(page.pageTitle);
        }
        Collections.sort(titles);

        for (String title : titles) {
            startCombo.addItem(title);
            endCombo.addItem(title);
        }

        if (titles.size() > 1) {
            endCombo.setSelectedIndex(1);
        }

        topPanel.add(startCombo);
        topPanel.add(new JLabel("To:"));
        topPanel.add(endCombo);

        JButton pathBtn = new JButton("Shortest Path");
        pathBtn.addActionListener(e -> findPath());
        topPanel.add(pathBtn);

        JButton connBtn = new JButton("Check Connectivity");
        connBtn.addActionListener(e -> showConnectivity());
        topPanel.add(connBtn);

        add(topPanel, BorderLayout.NORTH);

        results = new JTextArea();
        results.setFont(new Font("Monospaced", Font.PLAIN, 14));
        results.setEditable(false);
        add(new JScrollPane(results), BorderLayout.CENTER);
    }

    void findPath() {
        String startTitle = (String) startCombo.getSelectedItem();
        String endTitle = (String) endCombo.getSelectedItem();
        WebData start = findPageByTitle(startTitle);
        WebData end = findPageByTitle(endTitle);

        if (start == null || end == null) return;

        Map<String, Double> distance = new HashMap<>();
        Map<String, String> previous = new HashMap<>();
        PriorityQueue<Item> queue = new PriorityQueue<>();
        Set<String> visited = new HashSet<>();

        distance.put(start.pageURL, 0.0);
        queue.add(new Item(start.pageURL, 0.0));

        while (!queue.isEmpty()) {
            Item current = queue.poll();
            if (visited.contains(current.url)) continue;
            visited.add(current.url);

            if (current.url.equals(end.pageURL)) break;

            WebData currentPage = findPageByUrl(current.url);
            if (currentPage == null) continue;

            for (String linkUrl : currentPage.links) {
                WebData linkedPage = findPageByUrl(linkUrl);
                if (linkedPage == null) continue;

                Double weightObj = (Double) currentPage.edgeWeights.get(linkUrl);
                double weight = (weightObj != null) ? weightObj : 10.0;

                double newDistance = distance.getOrDefault(current.url, Double.MAX_VALUE) + weight;

                if (newDistance < distance.getOrDefault(linkUrl, Double.MAX_VALUE)) {
                    distance.put(linkUrl, newDistance);
                    previous.put(linkUrl, current.url);
                    queue.add(new Item(linkUrl, newDistance));
                }
            }
        }
        StringBuilder output = new StringBuilder();
        if (!previous.containsKey(end.pageURL)) {
            output.append("No path found between these pages.");
        } else {
            List<String> path = new ArrayList<>();
            String curr = end.pageURL;
            while (curr != null) {
                path.add(curr);
                curr = previous.get(curr);
            }
            Collections.reverse(path);

            output.append("Path found (").append(path.size() - 1).append(" hops):\n\n");
            double totalDistance = 0;

            for (int i = 0; i < path.size(); i++) {
                WebData page = findPageByUrl(path.get(i));
                output.append("[").append(i).append("] ").append(page.pageTitle);
                output.append(" (").append(page.pageURL).append(")\n");

                if (i < path.size() - 1) {
                    WebData nextPage = findPageByUrl(path.get(i + 1));

                    Double weightObj = (Double) page.edgeWeights.get(nextPage.pageURL);
                    double weight = (weightObj != null) ? weightObj : 10.0;

                    totalDistance += weight;
                    output.append("   ↓ weight: ").append(String.format("%.2f", weight)).append("\n");

                    output.append("   (Other links: ");
                    int count = 0;
                    for (String other : page.links) {
                        if (!other.equals(nextPage.pageURL)) {
                            WebData p = findPageByUrl(other);
                            if (p != null) {
                                output.append(p.pageTitle).append(", ");
                                if (++count > 3) { output.append("..."); break; }
                            }
                        }
                    }
                    output.append(")\n");
                }
            }
            output.append("\nTotal Weighted Distance: ").append(String.format("%.2f", totalDistance));
        }
        results.setText(output.toString());
    }

    void showConnectivity() {
        List<Set<String>> components = new ArrayList<>();
        Set<String> globalVisited = new HashSet<>();

        for (WebData page : pages) {
            if (!globalVisited.contains(page.pageURL)) {
                Set<String> component = new HashSet<>();
                dfs(page.pageURL, globalVisited, component);
                components.add(component);
            }
        }
        StringBuilder output = new StringBuilder();
        output.append("Connectivity Report:\n");
        output.append("Total disjoint sets: ").append(components.size()).append("\n\n");

        for (int i = 0; i < components.size(); i++) {
            output.append("Component ").append(i + 1).append(": ");
            output.append(components.get(i).size()).append(" pages\n");
        }
        results.setText(output.toString());
    }

    void dfs(String url, Set<String> visited, Set<String> component) {
        visited.add(url);
        component.add(url);

        WebData page = findPageByUrl(url);
        if (page == null) return;

        for (String linkUrl : page.links) {
            if (!visited.contains(linkUrl) && findPageByUrl(linkUrl) != null) {
                dfs(linkUrl, visited, component);
            }
        }
    }

    WebData findPageByTitle(String title) {
        for (WebData page : pages) {
            if (page.pageTitle.equals(title)) return page;
        }
        return null;
    }

    WebData findPageByUrl(String url) {
        for (WebData page : pages) {
            if (page.pageURL.equals(url)) return page;
        }
        return null;
    }

    static class Item implements Comparable<Item> {
        String url;
        double distance;
        Item(String url, double distance) {
            this.url = url;
            this.distance = distance;
        }
        public int compareTo(Item other) {
            return Double.compare(this.distance, other.distance);
        }
    }
}