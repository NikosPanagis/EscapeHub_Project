package com.ihu.escapehub.source;

import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

public class SnapshotSource implements DataSource {

    private final ObjectMapper objectMapper;

    public SnapshotSource(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public List<BookInfo> searchBooks(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String fileName = "snapshots/openlibrary-" + slug(query) + ".json";
        ClassPathResource resource = new ClassPathResource(fileName);
        if (!resource.exists()) {
            throw new IllegalStateException("Δεν υπάρχει snapshot για την αναζήτηση: " + query);
        }
        try (InputStream is = resource.getInputStream()) {
            OpenLibrarySearchResponse response = objectMapper.readValue(is, OpenLibrarySearchResponse.class);
            return OpenLibraryMapper.toBooks(response);
        } catch (IOException e) {
            throw new IllegalStateException("Δεν μπόρεσα να διαβάσω το snapshot: " + fileName, e);
        }
    }

    @Override
    public List<PersonInfo> findPerson(String name) {
        throw new UnsupportedOperationException("Δεν υπάρχουν ακόμα snapshots για πρόσωπα.");
    }

    private static String slug(String query) {
        return query.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "-");
    }
}