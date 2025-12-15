import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import java.io.FileOutputStream;
import java.io.ObjectOutputStream;
import java.util.*;

public class Loader {
    static String[] SEEDS = {
            "https://en.wikipedia.org/wiki/Anime",
            "https://en.wikipedia.org/wiki/Climate_change",
            "https://en.wikipedia.org/wiki/World_War_II",
            "https://en.wikipedia.org/wiki/DNA"
    };

    static List<WebData> pages = new ArrayList<>();
    static Set<String> visited = new HashSet<>();
    static Queue<String> queue = new LinkedList<>();
    static HT wordDocCount = new HT();

    public static void main(String[] args) {
        System.out.println("1. Crawling Wikipedia.");
        crawl();
        System.out.println("\n2. Calculating TF-IDF.");
        calculateTfidf();
        System.out.println("\n3. Computing Edge Weights.");
        computeEdgeWeights();
        System.out.println("\n4. Saving Graph.");
        saveGraph();
        System.out.println("\nDone! Run Application.java");
    }

    static void crawl() {
        Collections.addAll(queue, SEEDS);

        while (pages.size() < 400 && !queue.isEmpty()) {
            String url = queue.poll();
            if (visited.contains(url)) continue;
            try {
                Document document = Jsoup.connect(url.trim()).get();
                String title = document.title();
                System.out.println("[" + pages.size() + "] " + title);
                HT wordCounts = Similarity.countWords(document.select("#mw-content-text p").text());
                for (HT.Node node : wordCounts.nodes()) {
                    wordDocCount.add(node.key);
                }
                List<String> links = new ArrayList<>();
                Set<String> candidates = new LinkedHashSet<>();
                Elements linkElements = document.select("#mw-content-text a[href^=/wiki/]");
                for (org.jsoup.nodes.Element link : linkElements) {
                    String href = link.attr("href");
                    if (!href.contains(":") && !href.contains("#")) {
                        candidates.add("https://en.wikipedia.org" + href);
                    }
                }
                for (String candidate : candidates) {
                    if (links.size() >= 10) break;
                    if (visited.contains(candidate) || queue.contains(candidate)) {
                        links.add(candidate);
                    }
                }
                for (String candidate : candidates) {
                    if (links.size() >= 30) break;
                    if (!links.contains(candidate)) {
                        links.add(candidate);
                        if (!visited.contains(candidate) && !queue.contains(candidate)) {
                            queue.add(candidate);
                        }
                    }
                }
                boolean isRoot = false;
                for (String seed : SEEDS) {
                    if (url.equals(seed)) {
                        isRoot = true;
                        break;
                    }
                }
                pages.add(new WebData(url, title, isRoot, wordCounts, links));
                visited.add(url);
                Thread.sleep(100);
            } catch (Exception e) {
                System.out.println("Failed: " + e.getMessage());
            }
        }
    }

    static void calculateTfidf() {
        TfidfCalculator calculator = new TfidfCalculator(wordDocCount, pages.size());
        for (WebData page : pages) {
            page.tfidfVector = calculator.computeTfidf(page.tfidfVector);
        }
    }

    static void computeEdgeWeights() {
        for (WebData page : pages) {
            if (page.edgeWeights == null) {
                page.edgeWeights = new HT();
            }
            for (String linkUrl : page.links) {
                WebData linkedPage = findPageByUrl(linkUrl);
                if (linkedPage != null) {
                    double similarity =
                            Similarity.cosineSimilarity(page.tfidfVector, linkedPage.tfidfVector);
                    double weight = 10.0 - similarity * 9.0;
                    page.edgeWeights.add(linkUrl, weight);
                }
            }
        }
    }

    static void saveGraph() {
        try (ObjectOutputStream output =
                     new ObjectOutputStream(new FileOutputStream("data/graph.dat"))) {
            output.writeObject(pages);
            System.out.println("Saved " + pages.size() + " pages to data/graph.dat");
        } catch (Exception e) {
            System.err.println("Save failed: " + e.getMessage());
        }
    }

    static WebData findPageByUrl(String url) {
        for (WebData page : pages) {
            if (page.pageURL.equals(url)) return page;
        }
        return null;
    }
}