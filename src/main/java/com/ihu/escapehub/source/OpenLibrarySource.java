package com.ihu.escapehub.source;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class OpenLibrarySource implements BookSource {

    static final String SOURCE_NAME = "Open Library";

    static final String FIELDS = "title,author_name,first_publish_year";

    private final RestClient restClient;
    private final MinIntervalRateLimiter rateLimiter;
    private final int maxResults;

    @Autowired
    public OpenLibrarySource(@Qualifier("openLibraryRestClient") RestClient restClient,
                             OpenLibraryProperties properties) {
        this(restClient, new MinIntervalRateLimiter(properties.minInterval()), properties.maxResults());
    }

    OpenLibrarySource(RestClient restClient, MinIntervalRateLimiter rateLimiter, int maxResults) {
        this.restClient = restClient;
        this.rateLimiter = rateLimiter;
        this.maxResults = maxResults;
    }

    @Override
    public List<BookInfo> searchBooks(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String cleanQuery = query.trim();
        try {
            rateLimiter.acquire();
        } catch (IllegalStateException e) {
            throw new SourceUnavailableException(SOURCE_NAME, e);
        }
        try {
            OpenLibrarySearchResponse response = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/search.json")
                            .queryParam("q", "{q}")
                            .queryParam("fields", FIELDS)
                            .queryParam("limit", maxResults)
                            .build(cleanQuery))
                    .retrieve()
                    .body(OpenLibrarySearchResponse.class);
            return OpenLibraryMapper.toBooks(response);
        } catch (RestClientException e) {
            throw new SourceUnavailableException(SOURCE_NAME, e);
        }
    }
}
