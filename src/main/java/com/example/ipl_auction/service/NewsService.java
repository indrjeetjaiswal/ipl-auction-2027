package com.example.ipl_auction.service;

import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class NewsService {

    private static final String RSS_URL =
        "https://news.google.com/rss/search?q=IPL+cricket+OR+Cricbuzz&hl=en-IN&gl=IN&ceid=IN:en";

    public List<Map<String, String>> fetchLiveSportsNews(int limit) {
        List<Map<String, String>> articles = new ArrayList<>();
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(RSS_URL))
                    .header("User-Agent", "Mozilla/5.0")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            Document doc = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder()
                    .parse(new ByteArrayInputStream(response.body().getBytes(StandardCharsets.UTF_8)));

            NodeList items = doc.getElementsByTagName("item");
            int count = Math.min(items.getLength(), limit);

            for (int i = 0; i < count; i++) {
                Element item = (Element) items.item(i);
                String rawTitle = getTagValue(item, "title");
                String link = getTagValue(item, "link");
                String pubDate = getTagValue(item, "pubDate");
                String source = getTagValue(item, "source");

                String title = rawTitle;
                if (!source.isEmpty() && rawTitle.endsWith(" - " + source)) {
                    title = rawTitle.substring(0, rawTitle.length() - (" - " + source).length()).trim();
                }

                String shortDate = pubDate.length() >= 16 ? pubDate.substring(0, 16) : pubDate;

                Map<String, String> article = new HashMap<>();
                article.put("title", title);
                article.put("link", link);
                article.put("source", source.isEmpty() ? "Sports News" : source);
                article.put("date", shortDate);
                articles.add(article);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return articles;
    }

    private String getTagValue(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        if (list.getLength() > 0 && list.item(0).getTextContent() != null) {
            return list.item(0).getTextContent().trim();
        }
        return "";
    }
}
