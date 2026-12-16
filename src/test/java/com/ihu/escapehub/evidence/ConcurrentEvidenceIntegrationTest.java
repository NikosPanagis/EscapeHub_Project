package com.ihu.escapehub.evidence;

import com.ihu.escapehub.TestcontainersConfiguration;
import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ConcurrentEvidenceIntegrationTest {

    private static final int ROUNDS = 20;

    @Autowired UserRepository userRepository;
    @Autowired TeamService teamService;
    @Autowired EvidenceService evidenceService;

    private ExecutorService pool;

    @BeforeEach
    void startPool() {
        pool = Executors.newFixedThreadPool(2);
    }

    @AfterEach
    void stopPool() {
        pool.shutdownNow();
    }

    @Test
    @DisplayName("Δύο παίκτες προσθέτουν διαφορετικά στοιχεία ταυτόχρονα → υπάρχουν και τα δύο")
    void twoDifferentEvidencesAtTheSameTimeAreBothKept() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            User alice = newUser();
            User bob = newUser();
            Long teamId = newTeam(alice, bob);

            List<Boolean> results = runTogether(teamId,
                    alice.getUsername(), "year-1897-stoker",
                    bob.getUsername(), "city-dublin");

            assertEquals(List.of(true, true), results, "round " + round);
            Set<String> keys = evidenceService.listForTeam(teamId).stream()
                    .map(EvidenceEntry::getEvidenceKey)
                    .collect(Collectors.toSet());
            assertEquals(Set.of("year-1897-stoker", "city-dublin"), keys, "round " + round);
        }
    }

    @Test
    @DisplayName("Δύο παίκτες προσθέτουν το ίδιο στοιχείο ταυτόχρονα → μία γραμμή, χωρίς σφάλμα")
    void sameEvidenceAtTheSameTimeIsStoredOnce() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            User alice = newUser();
            User bob = newUser();
            Long teamId = newTeam(alice, bob);

            List<Boolean> results = runTogether(teamId,
                    alice.getUsername(), "word-b-raven",
                    bob.getUsername(), "word-b-raven");

            assertTrue(results.contains(true), "round " + round + ": " + results);
            assertTrue(results.contains(false), "round " + round + ": " + results);
            assertEquals(1, evidenceService.listForTeam(teamId).size(), "round " + round);
        }
    }

    private List<Boolean> runTogether(Long teamId, String firstPlayer, String firstKey,
                                      String secondPlayer, String secondKey) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        List<Future<Boolean>> futures = new ArrayList<>();
        futures.add(pool.submit(() -> {
            ready.countDown();
            start.await();
            return evidenceService.addEvidence(teamId, firstKey, null, firstPlayer);
        }));
        futures.add(pool.submit(() -> {
            ready.countDown();
            start.await();
            return evidenceService.addEvidence(teamId, secondKey, null, secondPlayer);
        }));

        assertTrue(ready.await(10, TimeUnit.SECONDS));
        start.countDown();

        List<Boolean> results = new ArrayList<>();
        for (Future<Boolean> future : futures) {
            results.add(future.get(10, TimeUnit.SECONDS));
        }
        return results;
    }

    private User newUser() {
        return userRepository.save(new User("it-" + UUID.randomUUID().toString().substring(0, 8), "hash"));
    }

    private Long newTeam(User creator, User member) {
        Team team = teamService.createTeam("IT " + UUID.randomUUID(), creator);
        teamService.joinTeam(team.getId(), member);
        return team.getId();
    }
}
