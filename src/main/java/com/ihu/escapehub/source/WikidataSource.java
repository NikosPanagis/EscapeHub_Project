package com.ihu.escapehub.source;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class WikidataSource implements PersonSource {

    static final String SOURCE_NAME = "Wikidata";
    static final int MAX_RESULTS = 5;

    private static final String PROPERTY_DATE_OF_BIRTH = "P569";
    private static final String PROPERTY_PLACE_OF_BIRTH = "P19";
    private static final String LANGUAGE = "en";

    private static final String SEARCH_URI = "/w/api.php?action=wbsearchentities&search={search}"
            + "&language=en&uselang=en&type=item&limit={limit}&format=json";
    private static final String ENTITIES_URI = "/w/api.php?action=wbgetentities&ids={ids}"
            + "&props={props}&languages=en&format=json";

    private final RestClient restClient;

    @Autowired
    public WikidataSource(
            @Value("${escapehub.source.wikidata.base-url:https://www.wikidata.org}") String baseUrl,
            @Value("${escapehub.source.timeout-ms:5000}") long timeoutMillis,
            @Value("${escapehub.source.user-agent:EscapeHub/0.3 (IHU student project)}") String userAgent) {
        this(clientBuilder(baseUrl, userAgent)
                .requestFactory(requestFactory(Duration.ofMillis(timeoutMillis)))
                .build());
    }

    WikidataSource(RestClient restClient) {
        this.restClient = restClient;
    }

    static RestClient.Builder clientBuilder(String baseUrl, String userAgent) {
        return RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.USER_AGENT, userAgent)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
    }

    static JdkClientHttpRequestFactory requestFactory(Duration timeout) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(timeout);
        return factory;
    }

    @Override
    public List<PersonInfo> findPerson(String name) {
        if (name == null || name.isBlank()) {
            return List.of();
        }
        try {
            List<SearchHit> hits = search(name.strip());
            if (hits.isEmpty()) {
                return List.of();
            }
            List<String> personIds = hits.stream().map(SearchHit::id).toList();
            Map<String, Entity> people = fetchEntities(personIds, "claims");

            Set<String> placeIds = new LinkedHashSet<>();
            for (String id : personIds) {
                String placeId = entityIdOf(bestValue(people.get(id), PROPERTY_PLACE_OF_BIRTH).orElse(null));
                if (placeId != null) {
                    placeIds.add(placeId);
                }
            }
            Map<String, Entity> places = placeIds.isEmpty() ? Map.of() : fetchEntities(placeIds, "labels");

            List<PersonInfo> result = new ArrayList<>();
            for (SearchHit hit : hits) {
                result.add(toPersonInfo(hit, people.get(hit.id()), places));
            }
            return result;
        } catch (RestClientException e) {
            throw new SourceUnavailableException(SOURCE_NAME, e);
        }
    }

    private List<SearchHit> search(String name) {
        SearchResponse response = restClient.get()
                .uri(SEARCH_URI, name, MAX_RESULTS)
                .retrieve()
                .body(SearchResponse.class);
        if (response == null || response.search() == null) {
            return List.of();
        }
        return response.search().stream()
                .filter(hit -> hit.id() != null)
                .limit(MAX_RESULTS)
                .toList();
    }

    private Map<String, Entity> fetchEntities(Collection<String> ids, String props) {
        EntitiesResponse response = restClient.get()
                .uri(ENTITIES_URI, String.join("|", ids), props)
                .retrieve()
                .body(EntitiesResponse.class);
        if (response == null || response.entities() == null) {
            return Map.of();
        }
        return response.entities();
    }

    private static PersonInfo toPersonInfo(SearchHit hit, Entity person, Map<String, Entity> places) {
        String name = hit.label() == null ? hit.id() : hit.label();
        String description = hit.description() == null ? "" : hit.description();
        Integer birthYear = yearOf(bestValue(person, PROPERTY_DATE_OF_BIRTH).orElse(null));
        String placeId = entityIdOf(bestValue(person, PROPERTY_PLACE_OF_BIRTH).orElse(null));
        String birthPlace = placeId == null ? PersonInfo.UNKNOWN_PLACE : labelOf(places.get(placeId));
        return new PersonInfo(hit.id(), name, description, birthYear, birthPlace);
    }

    static Optional<Object> bestValue(Entity entity, String property) {
        if (entity == null || entity.claims() == null) {
            return Optional.empty();
        }
        return entity.claims().getOrDefault(property, List.of()).stream()
                .filter(statement -> !"deprecated".equals(statement.rank()))
                .filter(statement -> statement.mainsnak() != null
                        && "value".equals(statement.mainsnak().snaktype())
                        && statement.mainsnak().datavalue() != null)
                .sorted(Comparator.comparingInt(statement -> "preferred".equals(statement.rank()) ? 0 : 1))
                .map(statement -> statement.mainsnak().datavalue().value())
                .findFirst();
    }

    static Integer yearOf(Object value) {
        if (!(value instanceof Map<?, ?> map) || !(map.get("time") instanceof String time)) {
            return null;
        }
        boolean negative = time.startsWith("-");
        String unsigned = time;
        if (negative || time.startsWith("+")) {
            unsigned = time.substring(1);
        }
        int dash = unsigned.indexOf('-');
        if (dash <= 0) {
            return null;
        }
        try {
            int year = Integer.parseInt(unsigned.substring(0, dash));
            return negative ? -year : year;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static String entityIdOf(Object value) {
        if (value instanceof Map<?, ?> map && map.get("id") instanceof String id) {
            return id;
        }
        return null;
    }

    private static String labelOf(Entity place) {
        if (place == null || place.labels() == null || place.labels().get(LANGUAGE) == null) {
            return PersonInfo.UNKNOWN_PLACE;
        }
        return place.labels().get(LANGUAGE).value();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record SearchResponse(List<SearchHit> search) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record SearchHit(String id, String label, String description) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record EntitiesResponse(Map<String, Entity> entities) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Entity(Map<String, List<Statement>> claims, Map<String, Label> labels) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Statement(Snak mainsnak, String rank) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Snak(String snaktype, DataValue datavalue) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record DataValue(Object value) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Label(String value) {
    }
}
