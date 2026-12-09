# Integration tests με Testcontainers

Τα integration tests σηκώνουν όλη την εφαρμογή με πραγματική PostgreSQL 16,
σε προσωρινό Docker container. Τρέχουν τοπικά και στο CI χωρίς επιπλέον ρυθμίσεις.

## Προϋπόθεση
Το Docker Desktop πρέπει να είναι ανοιχτό όταν τρέχεις `mvnw verify` ή το test.

## Πώς γράφω ένα νέο integration test
1. Βάλε στην κλάση:
      ```java
   @SpringBootTest
   @Import(TestcontainersConfiguration.class)
   class MyFeatureIntegrationTest {
       // @Autowired τα services που θες να ελέγξεις
   }
   ```
2. Πάρε τα πραγματικά services με `@Autowired` (όχι mocks).
3. Φτιάξε τα δεδομένα σου μέσα στο test (χρήστη, ομάδα κ.λπ.).
   Η βάση είναι άδεια στην αρχή.
4. Έλεγξε το αποτέλεσμα διαβάζοντας ξανά από τη βάση.

Παράδειγμα: `progress/ProgressIntegrationTest`.

## Unit ή integration;
- **Unit** (Mockito): γρήγορο, ελέγχει μία κλάση. Η πρώτη επιλογή.
- **Integration**: ελέγχει ότι τα κομμάτια δουλεύουν μαζί με αληθινή βάση.
  Για λίγα, σημαντικά σενάρια (αποθήκευση, κανόνες που δεν παρακάμπτονται).

## Σημειώσεις
- Κανένα test δεν καλεί τα αληθινά Open Library / Wikidata.
- Όλα τα integration tests μοιράζονται ένα container, αφού έχουν ίδια ρύθμιση.