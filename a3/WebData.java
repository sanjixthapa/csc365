import java.io.Serializable;
import java.util.*;

public class WebData implements Serializable {
    String pageURL;
    String pageTitle;
    boolean isRoot;
    HT tfidfVector;
    List<String> links;
    HT edgeWeights;

    WebData(String pageURL, String pageTitle, boolean isRoot, HT tfidfVector, List<String> links) {
        this.pageURL = pageURL;
        this.pageTitle = pageTitle;
        this.isRoot = isRoot;
        this.tfidfVector = tfidfVector;
        this.links = links;
        this.edgeWeights = new HT();
    }
}