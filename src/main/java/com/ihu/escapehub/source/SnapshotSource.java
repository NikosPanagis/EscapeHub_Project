package com.ihu.escapehub.source;

import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class SnapshotSource implements DataSource {

    private static final String PROPERTY_DATE_OF_BIRTH = "P569";
    private static final String PROPERTY_PLACE_OF_BIRTH = "P19";
    private static final String LANGUAGE = "en";

    private final ObjectMapper objectMapper;

    public SnapshotSource(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public List<BookInfo> searchBooks(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        OpenLibrarySearchResponse response = read("openlibrary-" + slug(query), OpenLibrarySearchResponse.class);
        return OpenLibraryMapper.toBooks(response);
    }

    @Override
    public List<PersonInfo> findPerson(String name) {
        if (name == null || name.isBlank()) {
            return List.of();
        }
        String key = slug(name);
        WikidataSource.SearchResponse search = read("wikidata-search-" + key, WikidataSource.SearchResponse.class);
        if (search.search() == null) {
            return List.of();
        }
        List<WikidataSource.SearchHit> hits = search.search().stream()
                .filter(hit -> hit.id() != null)
                .limit(WikidataSource.MAX_RESULTS)
                .toList();
        if (hits.isEmpty()) {
            return List.of();
        }
        Map<String, WikidataSource.Entity> people =
                entitiesOf(read("wikidata-entities-" + key, WikidataSource.EntitiesResponse.class));

        Set<String> placeIds = new LinkedHashSet<>();
        for (WikidataSource.SearchHit hit : hits) {
            String placeId = WikidataSource.entityIdOf(
                    WikidataSource.bestValue(people.get(hit.id()), PROPERTY_PLACE_OF_BIRTH).orElse(null));
            if (placeId != null) {
                placeIds.add(placeId);
            }
        }
        Map<String, WikidataSource.Entity> places = placeIds.isEmpty()
                ? Map.of()
                : entitiesOf(read("wikidata-places-" + key, WikidataSource.EntitiesResponse.class));

        List<PersonInfo> result = new ArrayList<>();
        for (WikidataSource.SearchHit hit : hits) {
            result.add(toPersonInfo(hit, people.get(hit.id()), places));
        }
        return result;
    }

    private <T> T read(String name, Class<T> type) {
        String fileName = "snapshots/" + name + ".json";
        ClassPathResource resource = new ClassPathResource(fileName);
        if (!resource.exists()) {
            throw new IllegalStateException("Δεν υπάρχει snapshot: " + fileName);
        }
        try (InputStream is = resource.getInputStream()) {
            return objectMapper.readValue(is, type);
        } catch (IOException e) {
            throw new IllegalStateException("Δεν μπόρεσα να διαβάσω το snapshot: " + fileName, e);
        }
    }

    private static Map<String, WikidataSource.Entity> entitiesOf(WikidataSource.EntitiesResponse response) {
        return response.entities() == null ? Map.of() : response.entities();
    }

    private static PersonInfo toPersonInfo(WikidataSource.SearchHit hit, WikidataSource.Entity person,
                                           Map<String, WikidataSource.Entity> places) {
        String name = hit.label() == null ? hit.id() : hit.label();
        String description = hit.description() == null ? "" : hit.description();
        Integer birthYear = WikidataSource.yearOf(
                WikidataSource.bestValue(person, PROPERTY_DATE_OF_BIRTH).orElse(null));
        String placeId = WikidataSource.entityIdOf(
                WikidataSource.bestValue(person, PROPERTY_PLACE_OF_BIRTH).orElse(null));
        String birthPlace = placeId == null ? PersonInfo.UNKNOWN_PLACE : labelOf(places.get(placeId));
        return new PersonInfo(hit.id(), name, description, birthYear, birthPlace);
    }

    private static String labelOf(WikidataSource.Entity place) {
        if (place == null || place.labels() == null || place.labels().get(LANGUAGE) == null) {
            return PersonInfo.UNKNOWN_PLACE;
        }
        return place.labels().get(LANGUAGE).value();
    }

    private static String slug(String query) {
        return query.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "-");
    }
}