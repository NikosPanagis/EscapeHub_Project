package com.ihu.escapehub.source;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.List;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OpenLibrarySourceTest {

    private static final OpenLibraryProperties PROPERTIES = new OpenLibraryProperties(
            "https://openlibrary.org", "EscapeHub-Test/0.3 (+https://example.org)",
            Duration.ofSeconds(3), Duration.ofSeconds(5), Duration.ZERO, 10);

    private MockRestServiceServer server;
    private OpenLibrarySource source;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = OpenLibraryConfig.configure(RestClient.builder(), PROPERTIES);
        server = MockRestServiceServer.bindTo(builder).build();
        source = new OpenLibrarySource(builder.build(), new MinIntervalRateLimiter(Duration.ZERO), 10);
    }

    @Test
    void searchBooks_sendsUserAgentAndMapsAnswer() {
        server.expect(requestTo("https://openlibrary.org/search.json"
                        + "?q=dracula&fields=title,author_name,first_publish_year&limit=10"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.USER_AGENT, "EscapeHub-Test/0.3 (+https://example.org)"))
                .andRespond(withSuccess(new ClassPathResource("openlibrary/search-dracula.json"),
                        MediaType.APPLICATION_JSON));

        List<BookInfo> books = source.searchBooks("dracula");

        server.verify();
        assertEquals(3, books.size());
        assertEquals(new BookInfo("Dracula", "Bram Stoker", 1897), books.get(0));
    }

    @Test
    void searchBooks_encodesSpacesAndTrimsQuery() {
        server.expect(requestTo("https://openlibrary.org/search.json"
                        + "?q=bram%20stoker&fields=title,author_name,first_publish_year&limit=10"))
                .andRespond(withSuccess("{\"docs\":[]}", MediaType.APPLICATION_JSON));

        assertTrue(source.searchBooks("  bram stoker ").isEmpty());
        server.verify();
    }

    @Test
    void searchBooks_specialCharacters_areFullyEncoded() {
        server.expect(requestTo("https://openlibrary.org/search.json"
                        + "?q=1%2B1%20%7B1897%7D%20%26%20Dracula"
                        + "&fields=title,author_name,first_publish_year&limit=10"))
                .andRespond(withSuccess("{\"docs\":[]}", MediaType.APPLICATION_JSON));

        assertTrue(source.searchBooks("1+1 {1897} & Dracula").isEmpty());
        server.verify();
    }

    @Test
    void searchBooks_interruptedWhileWaiting_throwsSourceUnavailable() {
        MinIntervalRateLimiter interruptedLimiter = new MinIntervalRateLimiter(
                Duration.ofSeconds(1), () -> 0L, d -> {
                    throw new InterruptedException();
                });
        interruptedLimiter.acquire();
        OpenLibrarySource interruptedSource = new OpenLibrarySource(
                RestClient.builder().build(), interruptedLimiter, 10);

        try {
            assertThrows(SourceUnavailableException.class, () -> interruptedSource.searchBooks("dracula"));
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void searchBooks_blankQuery_doesNotCallTheApi() {
        assertTrue(source.searchBooks("   ").isEmpty());
        assertTrue(source.searchBooks(null).isEmpty());
        server.verify();
    }

    @Test
    void searchBooks_serverError_throwsSourceUnavailable() {
        server.expect(requestTo(startsWith("https://openlibrary.org/search.json")))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        SourceUnavailableException e = assertThrows(SourceUnavailableException.class,
                () -> source.searchBooks("dracula"));
        assertEquals("Open Library", e.getSourceName());
    }

    @Test
    void searchBooks_tooManyRequests_throwsSourceUnavailable() {
        server.expect(requestTo(startsWith("https://openlibrary.org/search.json")))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThrows(SourceUnavailableException.class, () -> source.searchBooks("dracula"));
    }

    @Test
    void searchBooks_timeout_throwsSourceUnavailableKeepingCause() {
        server.expect(requestTo(startsWith("https://openlibrary.org/search.json")))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));

        SourceUnavailableException e = assertThrows(SourceUnavailableException.class,
                () -> source.searchBooks("dracula"));
        assertInstanceOf(SocketTimeoutException.class, e.getCause().getCause());
    }

    @Test
    void searchBooks_invalidJson_throwsSourceUnavailable() {
        server.expect(requestTo(startsWith("https://openlibrary.org/search.json")))
                .andRespond(withSuccess("<html>maintenance</html>", MediaType.APPLICATION_JSON));

        assertThrows(SourceUnavailableException.class, () -> source.searchBooks("dracula"));
    }

    @Test
    void searchBooks_usesTheRateLimiterBeforeEveryCall() {
        int[] acquired = {0};
        MinIntervalRateLimiter countingLimiter =
                new MinIntervalRateLimiter(Duration.ZERO, System::nanoTime, d -> { }) {
                    @Override
                    public synchronized void acquire() {
                        acquired[0]++;
                        super.acquire();
                    }
                };
        RestClient.Builder builder = OpenLibraryConfig.configure(RestClient.builder(), PROPERTIES);
        MockRestServiceServer countingServer = MockRestServiceServer.bindTo(builder).build();
        OpenLibrarySource countingSource = new OpenLibrarySource(builder.build(), countingLimiter, 10);
        countingServer.expect(ExpectedCount.twice(),
                        requestTo(startsWith("https://openlibrary.org/search.json")))
                .andRespond(withSuccess("{\"docs\":[]}", MediaType.APPLICATION_JSON));

        countingSource.searchBooks("dracula");
        countingSource.searchBooks("stoker");

        countingServer.verify();
        assertEquals(2, acquired[0]);
    }
}
