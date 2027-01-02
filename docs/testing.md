# Έλεγχοι (testing)

Ποια είδη tests έχουμε, πώς τρέχουν και ποιο test ελέγχει ποια απαίτηση.

## Πώς τρέχουν

| Τι | Εντολή ή workflow | Πότε |
|---|---|---|
| Όλα τα tests, PMD και κάλυψη | `./mvnw verify` (Windows: `.\mvnw.cmd verify`) | Τοπικά και στο CI, σε κάθε PR |
| Αναφορά κάλυψης (JaCoCo) | `target/site/jacoco/index.html`, ή το artifact `coverage` στο CI | Σε κάθε PR |
| Mutation testing (PIT) | Actions → Quality → Run workflow, artifact `pit-report` | Με το χέρι, κάθε Δευτέρα, και σε PR που αλλάζει το `pom.xml` ή το `quality.yml` |

Χρειάζεται ανοιχτό Docker, γιατί τα integration και τα acceptance tests σηκώνουν δική τους PostgreSQL (Testcontainers). Λεπτομέρειες: [`integration-tests.md`](integration-tests.md).
Κανένα test δεν καλεί τις πραγματικές πηγές.

## Είδη tests

| Είδος | Τι ελέγχει | Παράδειγμα |
|---|---|---|
| Unit | Μία κλάση, με mocks όπου χρειάζεται | `PuzzleServiceTest`, `UnlockServiceTest` |
| Integration | Πολλά κομμάτια μαζί, με πραγματική PostgreSQL | `MissionCompletionIntegrationTest` |
| Acceptance | Μια ιστορία παίκτη, από την αρχή ως το τέλος | `PlayerJourneyAcceptanceTest` |
| Παράκαμψη κανόνων | Απευθείας αιτήματα στο REST API | `UnlockBypassTest` |
| Mutation | Αν τα tests πιάνουν σκόπιμες βλάβες στον κώδικα | PIT, αποτελέσματα στο [`mutation.md`](mutation.md) |

Τα acceptance tests παίζουν την ιστορία μέσα από τα services και το REST API. Τις οθόνες στον browser τις ελέγχει η χειροκίνητη λίστα στο τέλος.

## Ιστορίες παικτών (acceptance)

Όλες στο `acceptance/PlayerJourneyAcceptanceTest`.

| Ιστορία | Test |
|---|---|
| Η ομάδα διαλέγει αποστολή και την ξεκινά | `teamPicksAMissionAndStartsIt` |
| Ο παίκτης απαντά με δικά του λόγια | `playerAnswersInOwnWords` |
| Το τηλεγράφημα θέλει δύο παίκτες | `telegramNeedsTwoPlayers` |
| Ένα μέλος συνεχίζει από όσα βρήκε το άλλο | `teammateContinuesFromTheSharedJournal` |
| Το χρηματοκιβώτιο ανοίγει μόνο με όλα τα στοιχεία | `vaultOpensOnlyWithEvidenceFromEveryPath` |
| Την πρόοδο τη βλέπουν μόνο τα μέλη | `onlyMembersSeeTheProgressOfTheTeam` |

## Απαίτηση → test

| Απαίτηση | Test |
|---|---|
| ΛΑ-01 Εγγραφή | `UserServiceTest`, `UserTeamIntegrationTest` |
| ΛΑ-02 Είσοδος | `AppUserDetailsServiceTest`, `UnlockBypassTest` (401 χωρίς σύνδεση) |
| ΛΑ-03 Δημιουργία ομάδας | `TeamServiceTest`, `UserTeamIntegrationTest` |
| ΛΑ-04 Συμμετοχή σε ομάδα | `TeamServiceTest`, `UserTeamIntegrationTest` |
| ΛΑ-05 Δημιουργός και μέλη | `TeamTest`, `TeamServiceTest` |
| ΛΑ-06 Προβολή αποστολών | `MissionControllerTest`, `CatalogIntegrationTest` |
| ΛΑ-07 Έναρξη | `CatalogServiceTest`, `CatalogIntegrationTest` |
| ΛΑ-08 Συνέχιση | `CatalogIntegrationTest`, `PlayerJourneyAcceptanceTest` |
| ΛΑ-09 Αποθήκευση προόδου | `ProgressIntegrationTest` |
| ΛΑ-10 Μία πλήρης αποστολή | `MissionCompletionIntegrationTest` |
| ΛΑ-11 Τρεις διαδρομές με όποια σειρά | `MissionLoaderTest`, `MissionCompletionIntegrationTest` |
| ΛΑ-12 Τουλάχιστον 4 γρίφοι | `MissionLoaderTest` |
| ΛΑ-13 Κοινό ημερολόγιο | `EvidenceServiceTest`, `PlayerJourneyAcceptanceTest` |
| ΛΑ-14 Κανόνες ξεκλειδώματος | `UnlockServiceTest`, `UnlockedStagesTest`, `PuzzleServiceTest`, `PuzzleServiceRulesTest` |
| ΛΑ-15 Τελικό βήμα | `MissionCompletionIntegrationTest`, `PlayerJourneyAcceptanceTest` |
| ΛΑ-16 Γρίφος με εξωτερικά δεδομένα | `DataPuzzleTest`, `SourceCorrelationTest` |
| ΛΑ-17 Γρίφος με διαδοχικά βήματα | `SequencePuzzleTest`, `SequencePuzzlePanelTest` |
| ΛΑ-18 Γρίφος συνεργασίας | `CoopPuzzleTest`, `CoopServiceTest`, `CoopPuzzleIntegrationTest`, `CoopBroadcasterTest` |
| ΛΑ-19 Δύο πηγές | `OpenLibrarySourceTest`, `WikidataSourceTest` |
| ΛΑ-20 Επεξεργασία απαντήσεων | `OpenLibraryMapperTest`, `WikidataSourceTest` |
| ΛΑ-21 Συνδυασμός πηγών | `SourceCorrelationTest` |
| ΛΑ-22 Ένδειξη προόδου | `ProgressServiceTest`, `ProgressControllerTest` |
| ΛΑ-23 Ολοκλήρωση | `ProgressServiceTest`, `MissionCompletionIntegrationTest` |
| ΛΑ-24 Χρόνος | `MissionViewTest` |
| ΛΑ-25 Web εφαρμογή | Χειροκίνητος έλεγχος |
| ΜΛΑ-01 Αξιοπιστία | `OpenLibrarySourceTest`, `WikidataSourceTest` |
| ΜΛΑ-02 Χρόνος απόκρισης | `WikidataSourceTest`, `OpenLibraryPropertiesTest` |
| ΜΛΑ-03 Σεβασμός όρων χρήσης | `MinIntervalRateLimiterTest`, `OpenLibrarySourceTest` |
| ΜΛΑ-04 Σταθερές απαντήσεις | `SnapshotSourceTest`, `SourceCorrelationTest` |
| ΜΛΑ-05 Επεκτασιμότητα | `SecondMissionIntegrationTest`, `MissionDataTest` |
| ΜΛΑ-06 Ασφάλεια κανόνων | `UnlockBypassTest`, `EvidenceControllerTest` |
| ΜΛΑ-07 Ταυτόχρονη χρήση | `ConcurrentEvidenceIntegrationTest` |
| ΜΛΑ-08 Ελεγξιμότητα | Όλα τα tests των πηγών (mock servers και snapshots) |
| ΜΛΑ-09 Τεχνολογίες | `pom.xml`, δεν χρειάζεται test |
| ΜΛΑ-10 Εγκατάσταση | Smoke test στο `release.yml`, χειροκίνητος έλεγχος |
| ΜΛΑ-11 Ιχνηλασιμότητα | `MainLayoutTest`, smoke test στο `release.yml` |

## Χειροκίνητος έλεγχος πριν από την τελική έκδοση (regression)

Γίνεται από το Docker image της έκδοσης, με δύο browsers για τους δύο παίκτες. Ό,τι αποτυγχάνει γίνεται issue.

- [ ] Η εφαρμογή ξεκινά με το `compose.release.yaml` σε άδειο φάκελο.
- [ ] Εγγραφή και είσοδος δύο νέων παικτών.
- [ ] Ο πρώτος φτιάχνει ομάδα, ο δεύτερος μπαίνει.
- [ ] Ο κατάλογος δείχνει τις αποστολές και το «Ξεκίνα» γίνεται «Συνέχισε».
- [ ] Η κλειδωμένη διαδρομή δεν δείχνει καμία απάντηση.
- [ ] A1 και A2 λύνονται με την Αναζήτηση.
- [ ] B1: λάθος σειρά απορρίπτεται, σωστή σειρά γίνεται δεκτή.
- [ ] C1: το κομμάτι του ενός εμφανίζεται στον άλλο χωρίς «Ανανέωση».
- [ ] Το Ημερολόγιο δείχνει τι βρέθηκε, από ποιον και πότε.
- [ ] Μετά τον F1 εμφανίζεται ολοκλήρωση και χρόνος ομάδας.
- [ ] Η δεύτερη αποστολή παίζεται ως το τέλος.
- [ ] Χωρίς internet, η Αναζήτηση δείχνει μήνυμα και η εφαρμογή συνεχίζει.
- [ ] Η έκδοση και το commit φαίνονται στο μενού.
