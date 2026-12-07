package com.ihu.escapehub.source;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class WikidataSourceTest {

    private static final String USER_AGENT = "EscapeHub-test";

    private static final String SEARCH_STOKER = """
            {"search": [
              {"id": "Q36184", "label": "Bram Stoker", "description": "Irish author (1847–1912)",
               "pageid": 39070, "match": {"type": "label", "text": "Bram Stoker"}}
            ]}""";

    private static final String CLAIMS_STOKER = """
            {"entities": {"Q36184": {"type": "item", "id": "Q36184", "claims": {
              "P569": [{"mainsnak": {"snaktype": "value", "property": "P569",
                         "datavalue": {"value": {"time": "+1847-11-08T00:00:00Z", "precision": 11},
                                       "type": "time"}},
                        "type": "statement", "rank": "normal"}],
              "P19":  [{"mainsnak": {"snaktype": "value", "property": "P19",
                         "datavalue": {"value": {"entity-type": "item", "numeric-id": 1761, "id": "Q1761"},
                                       "type": "wikibase-entityid"}},
                        "type": "statement", "rank": "normal"}],
              "P214": [{"mainsnak": {"snaktype": "value", "property": "P214",
                         "datavalue": {"value": "44300644", "type": "string"}},
                        "type": "statement", "rank": "normal"}]
            }}}}""";

    private static final String LABELS_DUBLIN = """
            {"entities": {"Q1761": {"type": "item", "id": "Q1761",
              "labels": {"en": {"language": "en", "value": "Dublin"}}}}}""";

    private MockRestServiceServer server;
    private WikidataSource source;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = WikidataSource.clientBuilder("https://www.wikidata.org", USER_AGENT);
        server = MockRestServiceServer.bindTo(builder).build();
        source = new WikidataSource(builder.build());
    }

    @Test
    void normalAnswerBecomesPersonInfo() {
        server.expect(requestTo(containsString("action=wbsearchentities")))
                .andExpect(requestTo(containsString("search=Bram%20Stoker")))
                .andExpect(header(HttpHeaders.USER_AGENT, USER_AGENT))
                .andRespond(withSuccess(SEARCH_STOKER, MediaType.APPLICATION_JSON));
        server.expect(requestTo(containsString("ids=Q36184")))
                .andExpect(requestTo(containsString("props=claims")))
                .andRespond(withSuccess(CLAIMS_STOKER, MediaType.APPLICATION_JSON));
        server.expect(requestTo(containsString("ids=Q1761")))
                .andExpect(requestTo(containsString("props=labels")))
                .andRespond(withSuccess(LABELS_DUBLIN, MediaType.APPLICATION_JSON));

        List<PersonInfo> people = source.findPerson("  Bram Stoker ");

        assertEquals(List.of(new PersonInfo("Q36184", "Bram Stoker", "Irish author (1847–1912)", 1847, "Dublin")),
                people);
        server.verify();
    }

    @Test
    void noMatchesGiveEmptyListWithoutMoreCalls() {
        server.expect(requestTo(containsString("action=wbsearchentities")))
                .andRespond(withSuccess("{\"search\": []}", MediaType.APPLICATION_JSON));

        assertTrue(source.findPerson("Nobody Atall").isEmpty());
        server.verify();
    }

    @Test
    void blankNameDoesNotCallWikidata() {
        assertTrue(source.findPerson("   ").isEmpty());
        assertTrue(source.findPerson(null).isEmpty());
        server.verify();
    }

    @Test
    void personWithoutBirthDataGetsEmptyFields() {
        server.expect(requestTo(containsString("action=wbsearchentities")))
                .andRespond(withSuccess("{\"search\": [{\"id\": \"Q1\", \"label\": \"Someone\"}]}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo(containsString("props=claims")))
                .andRespond(withSuccess("{\"entities\": {\"Q1\": {\"id\": \"Q1\", \"claims\": {}}}}",
                        MediaType.APPLICATION_JSON));

        List<PersonInfo> people = source.findPerson("Someone");

        assertEquals(List.of(new PersonInfo("Q1", "Someone", "", null, PersonInfo.UNKNOWN_PLACE)), people);
        server.verify();
    }

    @Test
    void serverErrorBecomesSourceUnavailable() {
        server.expect(requestTo(containsString("action=wbsearchentities")))
                .andRespond(withServerError());

        SourceUnavailableException e =
                assertThrows(SourceUnavailableException.class, () -> source.findPerson("Bram Stoker"));
        assertEquals("Wikidata", e.getSourceName());
    }

    @Test
    void tooManyRequestsBecomesSourceUnavailable() {
        server.expect(requestTo(containsString("action=wbsearchentities")))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThrows(SourceUnavailableException.class, () -> source.findPerson("Bram Stoker"));
    }

    @Test
    void networkFailureBecomesSourceUnavailable() {
        server.expect(requestTo(containsString("action=wbsearchentities")))
                .andRespond(withException(new IOException("Connection reset")));

        assertThrows(SourceUnavailableException.class, () -> source.findPerson("Bram Stoker"));
    }

    @Test
    void slowAnswerIsCutByTheTimeout() throws IOException {
        InetAddress loopback = InetAddress.getLoopbackAddress();
        HttpServer slowServer = HttpServer.create(new InetSocketAddress(loopback, 0), 0);
        slowServer.createContext("/", exchange -> {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        slowServer.start();
        try {
            String host = loopback instanceof Inet6Address
                    ? "[" + loopback.getHostAddress() + "]"
                    : loopback.getHostAddress();
            String baseUrl = "http://" + host + ":" + slowServer.getAddress().getPort();
            WikidataSource slowSource = new WikidataSource(baseUrl, 300, USER_AGENT);

            long start = System.nanoTime();
            assertThrows(SourceUnavailableException.class, () -> slowSource.findPerson("Bram Stoker"));
            long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

            assertTrue(elapsedMillis >= 250, "Έπρεπε να περιμένει το timeout, περίμενε " + elapsedMillis + " ms");
            assertTrue(elapsedMillis < 2000, "Το timeout δεν έκοψε την κλήση, περίμενε " + elapsedMillis + " ms");
        } finally {
            slowServer.stop(0);
        }
    }

    @Test
    void readsYearsAndIgnoresDeprecatedStatements() {
        assertEquals(1847, WikidataSource.yearOf(Map.of("time", "+1847-11-08T00:00:00Z")));
        assertEquals(-100, WikidataSource.yearOf(Map.of("time", "-0100-00-00T00:00:00Z")));
        assertNull(WikidataSource.yearOf("not a time"));

        WikidataSource.Entity entity = new WikidataSource.Entity(Map.of("P19", List.of(
                statement("deprecated", "Q1"),
                statement("normal", "Q2"),
                statement("preferred", "Q3"))), null);
        assertEquals("Q3", WikidataSource.entityIdOf(WikidataSource.bestValue(entity, "P19").orElse(null)));
    }

    private static WikidataSource.Statement statement(String rank, String itemId) {
        return new WikidataSource.Statement(
                new WikidataSource.Snak("value", new WikidataSource.DataValue(Map.of("id", itemId))), rank);
    }
}
