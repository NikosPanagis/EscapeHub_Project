package com.ihu.escapehub.source;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenLibrarySearchResponse(List<Doc> docs) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Doc(
            String title,
            @JsonProperty("author_name") List<String> authorNames,
            @JsonProperty("first_publish_year") Integer firstPublishYear
    ) {
    }
}
