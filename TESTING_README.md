# Guida ai test – Restaurant Booking API

Questo documento descrive **i soli test di Repository e di Service** da implementare.
La cartella `src/test` è vuota: ogni classe indicata qui va creata da te.

Le asserzioni da usare sono quelle di **JUnit 5** (`org.junit.jupiter.api.Assertions`):
`assertEquals`, `assertTrue`, `assertFalse`, `assertNotNull`, `assertThrows`, `assertAll`.
Per i test dei Service serve anche **Mockito** (già incluso in `spring-boot-starter-test`) per simulare i repository; le verifiche finali restano asserzioni JUnit, con `verify(...)` di Mockito solo dove serve controllare che una chiamata **non** sia avvenuta (es. nessuna email).

---

## 0. Preparazione

### 0.1 Struttura consigliata

```
src/test/java/org/elis/restaurant/
├── repository/
│   ├── RestaurantTableRepositoryTest.java
│   ├── ReservationRepositoryTest.java
│   └── UserRepositoryTest.java
└── service/
    ├── ReservationServiceTest.java
    └── TableServiceTest.java
```

### 0.2 Import di Spring Boot 4 (attenzione: i package sono cambiati rispetto a Boot 3)

```java
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;   // non più ...test.autoconfigure.orm.jpa
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import static org.junit.jupiter.api.Assertions.*;
```

La dipendenza `spring-boot-starter-data-jpa-test` è già nel `pom.xml`.

### 0.3 Scheletro di un test di Repository

`data.sql` viene eseguito anche dentro `@DataJpaTest`. Per avere dati **controllati dal test** disattivalo:

```java
@DataJpaTest(properties = "spring.sql.init.mode=never")
class RestaurantTableRepositoryTest {

    @Autowired TestEntityManager em;
    @Autowired RestaurantTableRepository tableRepository;

    static final LocalDate DATE = LocalDate.of(2030, 1, 15);

    private RestaurantTable table(int number, int seats, boolean active) {
        return em.persist(RestaurantTable.builder().tableNumber(number).seats(seats).active(active).build());
    }
    // helper analoghi per User e Reservation; chiudere l'Arrange con em.flush()
}
```

Ogni metodo di test gira in una transazione annullata alla fine: i test sono indipendenti.

### 0.4 Scheletro di un test di Service

`ReservationService` riceve un `Clock`: usane uno **fisso** così "oggi" è sempre lo stesso giorno.

```java
@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock ReservationRepository reservationRepository;
    @Mock TableService tableService;
    @Mock NotificationService notificationService;

    static final ZoneId ZONE = ZoneId.of("Europe/Rome");
    static final LocalDate TODAY = LocalDate.of(2030, 1, 15);
    Clock clock = Clock.fixed(TODAY.atStartOfDay(ZONE).plusHours(10).toInstant(), ZONE);

    ReservationService service;

    @BeforeEach
    void setUp() {
        service = new ReservationService(reservationRepository, tableService, notificationService, clock);
    }
}
```

Per far restituire a `save` l'oggetto passato (con un id), usa:

```java
when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> {
    Reservation r = inv.getArgument(0);
    r.setId(1L);
    return r;
});
```

### 0.5 Concetti chiave da ricordare

* Un tavolo è **occupato** per una data e una fascia se ha una prenotazione `CONFIRMED` o `SEATED` (`ReservationStatus.OCCUPYING`). `COMPLETED` e `CANCELLED` **non** occupano.
* I **coperti residui** sono la somma dei **posti** dei tavoli attivi liberi, non "capienza − ospiti". Esempio: 3 ospiti su un tavolo da 4 tolgono 4 coperti, non 3.
* Il controllo duplicati considera solo le prenotazioni `CONFIRMED`, e scatta per **stesso utente oppure stessa email** (senza distinzione tra maiuscole e minuscole).

---

## 1. Test dei Repository (`@DataJpaTest`)

### 1.1 `RestaurantTableRepositoryTest`

Arrange comune quando indicato "**sala standard**": tavoli attivi n.1 (2 posti), n.2 (2), n.3 (4), n.4 (4), n.5 (6), n.6 (8) → capienza 26.

| # | Metodo di test suggerito | Arrange | Act | Assert |
|---|---|---|---|---|
| R1 | `findByTableNumber_whenExists_returnsTable` | Persisti tavolo n.3 da 4 posti | `findByTableNumber(3)` | `assertTrue(result.isPresent())`; `assertEquals(4, result.get().getSeats())` |
| R2 | `findByTableNumber_whenMissing_returnsEmpty` | Nessun tavolo n.99 | `findByTableNumber(99)` | `assertTrue(result.isEmpty())` |
| R3 | `existsByTableNumber_returnsTrueOnlyForExistingNumber` | Persisti tavolo n.1 | `existsByTableNumber(1)` e `existsByTableNumber(2)` | `assertAll(() -> assertTrue(...1), () -> assertFalse(...2))` |
| R4 | `findByActiveTrueOrderByTableNumberAsc_excludesInactiveTables` | Tavoli n.2 attivo, n.1 attivo, n.3 **non attivo** | `findByActiveTrueOrderByTableNumberAsc()` | `assertEquals(2, list.size())`; `assertEquals(1, list.get(0).getTableNumber())`; `assertEquals(2, list.get(1).getTableNumber())` |
| R5 | `findByActiveTrueAndSeatsGreaterThanEqual_returnsOnlyBigEnoughTablesOrderedBySeats` | Sala standard | `findByActiveTrueAndSeatsGreaterThanEqualOrderBySeatsAsc(5)` | `assertEquals(2, list.size())`; `assertEquals(6, list.get(0).getSeats())`; `assertEquals(8, list.get(1).getSeats())` |
| R6 | `findFreeTablesWithMinSeats_noReservations_returnsSuitableTablesSmallestFirst` | Sala standard, nessuna prenotazione | `findFreeTablesWithMinSeats(DATE, DINNER, 3, OCCUPYING)` | `assertEquals(4, list.size())`; `assertEquals(4, list.get(0).getSeats())` (il primo è il più piccolo adatto); `assertTrue(list.stream().allMatch(t -> t.getSeats() >= 3))` |
| R7 | `findFreeTablesWithMinSeats_excludesTablesWithConfirmedOrSeatedReservation` | Sala standard; prenotazione `CONFIRMED` sul tavolo n.3 e `SEATED` sul n.4 per `DATE`/`DINNER` | `findFreeTablesWithMinSeats(DATE, DINNER, 3, OCCUPYING)` | `assertEquals(2, list.size())`; `assertEquals(6, list.get(0).getSeats())`; `assertFalse(list.stream().anyMatch(t -> t.getTableNumber() == 3))` |
| R8 | `findFreeTablesWithMinSeats_ignoresCancelledAndCompletedReservations` | Sala standard; prenotazione `CANCELLED` sul n.3 e `COMPLETED` sul n.4 per `DATE`/`DINNER` | Come R7 | `assertEquals(4, list.size())`; `assertEquals(3, list.get(0).getTableNumber())` |
| R9 | `findFreeTablesWithMinSeats_reservationOnOtherDateOrSlot_doesNotOccupyTable` | Sala standard; `CONFIRMED` sul n.3 per `DATE`/`LUNCH` e per `DATE+1`/`DINNER` | `findFreeTablesWithMinSeats(DATE, DINNER, 3, OCCUPYING)` | `assertEquals(3, list.get(0).getTableNumber())` (il n.3 è libero a cena di `DATE`) |
| R10 | `findFreeTablesWithMinSeats_excludesInactiveTables` | Tavolo n.3 da 4 **non attivo**, n.5 da 6 attivo | `findFreeTablesWithMinSeats(DATE, DINNER, 4, OCCUPYING)` | `assertEquals(1, list.size())`; `assertEquals(5, list.get(0).getTableNumber())` |
| R11 | `findFreeTablesWithMinSeats_tooManyGuests_returnsEmptyList` | Sala standard | `findFreeTablesWithMinSeats(DATE, DINNER, 9, OCCUPYING)` | `assertTrue(list.isEmpty())` |
| R12 | `calculateRemainingSeats_noReservations_equalsTotalCapacity` | Sala standard | `calculateRemainingSeats(DATE, DINNER, OCCUPYING)` | `assertEquals(26L, result)` |
| R13 | `calculateRemainingSeats_subtractsSeatsOfOccupiedTablesNotGuests` | Sala standard; `CONFIRMED` da **3 ospiti** sul tavolo n.3 (4 posti) per `DATE`/`DINNER` | Come R12 | `assertEquals(22L, result)` (26 − 4) |
| R14 | `calculateRemainingSeats_ignoresCancelledReservations` | Sala standard; `CANCELLED` sul n.6 | Come R12 | `assertEquals(26L, result)` |
| R15 | `calculateRemainingSeats_allTablesBooked_returnsZero` | Un solo tavolo da 4, `CONFIRMED` per `DATE`/`DINNER` | Come R12 | `assertEquals(0L, result)` (`COALESCE` non restituisce `null`) |
| R16 | `calculateRemainingSeats_isIsolatedPerTimeSlot` | Sala standard; `CONFIRMED` sul n.6 per `DATE`/`LUNCH` | Act su `LUNCH` e su `DINNER` | `assertAll(() -> assertEquals(18L, lunch), () -> assertEquals(26L, dinner))` |
| R17 | `sumActiveSeats_ignoresInactiveTables` | Tavoli attivi da 2 e 4, non attivo da 8 | `sumActiveSeats()` | `assertEquals(6L, result)` |
| R18 | `save_duplicateTableNumber_violatesUniqueConstraint` | Persisti tavolo n.1 e `em.flush()` | `tableRepository.saveAndFlush(` nuovo tavolo n.1 `)` | `assertThrows(DataIntegrityViolationException.class, ...)` |
| R19 | `save_nullSeats_violatesNotNullConstraint` | Tavolo n.9 con `seats = null` | `saveAndFlush(...)` | `assertThrows(DataIntegrityViolationException.class, ...)` |
| R20 | `save_nullTableNumber_violatesNotNullConstraint` | Tavolo con `tableNumber = null` | `saveAndFlush(...)` | `assertThrows(DataIntegrityViolationException.class, ...)` |
| R21 | `save_newTable_generatesIdAndDefaultsActiveToTrue` | `RestaurantTable.builder().tableNumber(10).seats(2).build()` (senza `active`) | `saveAndFlush(...)` | `assertAll(() -> assertNotNull(saved.getId()), () -> assertTrue(saved.isActive()))` |

### 1.2 `ReservationRepositoryTest`

Arrange comune: utenti **Mario** (`mario@test.it`) e **Giulia** (`giulia@test.it`), tavoli n.1 (2), n.2 (4), n.3 (6).

| # | Metodo di test suggerito | Arrange | Act | Assert |
|---|---|---|---|---|
| R22 | `existsDuplicate_sameUserSameDateAndSlotConfirmed_returnsTrue` | Mario `CONFIRMED` per `DATE`/`DINNER` | `existsDuplicate(mario.getId(), "altra@mail.it", DATE, DINNER, CONFIRMED)` | `assertTrue(result)` |
| R23 | `existsDuplicate_otherUserSameEmailIgnoringCase_returnsTrue` | Mario `CONFIRMED` con email `mario@test.it` | `existsDuplicate(giulia.getId(), "MARIO@Test.it", DATE, DINNER, CONFIRMED)` | `assertTrue(result)` |
| R24 | `existsDuplicate_differentSlot_returnsFalse` | Mario `CONFIRMED` per `DATE`/`LUNCH` | `existsDuplicate(mario.getId(), "mario@test.it", DATE, DINNER, CONFIRMED)` | `assertFalse(result)` |
| R25 | `existsDuplicate_differentDate_returnsFalse` | Mario `CONFIRMED` per `DATE` | Act su `DATE.plusDays(1)` | `assertFalse(result)` |
| R26 | `existsDuplicate_cancelledReservation_returnsFalse` | Mario `CANCELLED` per `DATE`/`DINNER` | Come R22 | `assertFalse(result)` |
| R27 | `existsDuplicate_differentUserAndEmail_returnsFalse` | Mario `CONFIRMED` per `DATE`/`DINNER` | `existsDuplicate(giulia.getId(), "giulia@test.it", DATE, DINNER, CONFIRMED)` | `assertFalse(result)` |
| R28 | `sumBookedGuests_countsOnlyConfirmedAndSeated` | Per `DATE`/`DINNER`: `CONFIRMED` 2 ospiti, `SEATED` 4, `CANCELLED` 6, `COMPLETED` 3 | `sumBookedGuests(DATE, DINNER, OCCUPYING)` | `assertEquals(6L, result)` |
| R29 | `sumBookedGuests_noReservations_returnsZeroNotNull` | Nessuna prenotazione | Come R28 | `assertNotNull(result)`; `assertEquals(0L, result)` |
| R30 | `isTableBooked_returnsTrueOnlyForOccupiedTableDateAndSlot` | Tavolo n.2 `CONFIRMED` per `DATE`/`DINNER` | `isTableBooked` su (n.2, DATE, DINNER), (n.2, DATE, LUNCH), (n.1, DATE, DINNER) | `assertAll(() -> assertTrue(a), () -> assertFalse(b), () -> assertFalse(c))` |
| R31 | `findByUserId_returnsOnlyThatUsersReservationsOrderedByDate` | Mario: `DATE+2` e `DATE`; Giulia: `DATE+1` | `findByUserIdOrderByReservationDateAscTimeSlotAsc(mario.getId())` | `assertEquals(2, list.size())`; `assertEquals(DATE, list.get(0).getReservationDate())`; `assertTrue(list.stream().allMatch(r -> r.getUser().getId().equals(mario.getId())))` |
| R32 | `findByReservationDate_returnsOnlyReservationsOfThatDay` | 2 prenotazioni a `DATE`, 1 a `DATE+1` | `findByReservationDateOrderByTimeSlotAscIdAsc(DATE)` | `assertEquals(2, list.size())`; `assertTrue(list.stream().allMatch(r -> r.getReservationDate().equals(DATE)))` |
| R33 | `existsByTableId_trueOnlyIfTableHasReservations` | Prenotazione sul tavolo n.1 | `existsByTableId(t1.getId())`, `existsByTableId(t3.getId())` | `assertAll(() -> assertTrue(...), () -> assertFalse(...))` |
| R34 | `countByStatus_countsPerStatus` | 2 `CONFIRMED`, 1 `CANCELLED` | `countByStatus(CONFIRMED)` | `assertEquals(2L, result)` |
| R35 | `save_newReservation_defaultsStatusToConfirmed` | Builder senza `status` | `saveAndFlush(...)` | `assertAll(() -> assertNotNull(saved.getId()), () -> assertEquals(CONFIRMED, saved.getStatus()))` |
| R36 | `save_withoutUser_violatesNotNullConstraint` | Prenotazione con `user = null` | `saveAndFlush(...)` | `assertThrows(DataIntegrityViolationException.class, ...)` |
| R37 | `save_withoutCustomerEmail_violatesNotNullConstraint` | `customerEmail = null` | `saveAndFlush(...)` | `assertThrows(DataIntegrityViolationException.class, ...)` |
| R38 | `save_withoutTimeSlot_violatesNotNullConstraint` | `timeSlot = null` | `saveAndFlush(...)` | `assertThrows(DataIntegrityViolationException.class, ...)` |

### 1.3 `UserRepositoryTest`

| # | Metodo di test suggerito | Arrange | Act | Assert |
|---|---|---|---|---|
| R39 | `findByEmailIgnoreCase_findsUserRegardlessOfCase` | Utente `mario@test.it` | `findByEmailIgnoreCase("MARIO@TEST.IT")` | `assertTrue(result.isPresent())`; `assertEquals(Role.CUSTOMER, result.get().getRole())` |
| R40 | `existsByEmailIgnoreCase_returnsFalseForUnknownEmail` | Nessun utente | `existsByEmailIgnoreCase("x@y.it")` | `assertFalse(result)` |
| R41 | `save_duplicateEmail_violatesUniqueConstraint` | Utente `mario@test.it` + `em.flush()` | `saveAndFlush(` altro utente con la stessa email `)` | `assertThrows(DataIntegrityViolationException.class, ...)` |
| R42 | `save_nullRole_violatesNotNullConstraint` | Utente con `role = null` | `saveAndFlush(...)` | `assertThrows(DataIntegrityViolationException.class, ...)` |

---

## 2. Test dei Service (unit test con Mockito)

### 2.1 `ReservationServiceTest`

Arrange comune: `TODAY = 2030-01-15` (Clock fisso), `user` = `User` con id 1 e ruolo CUSTOMER, `table4` = tavolo n.3 da 4 posti, `save` configurato con `thenAnswer` (vedi 0.4).

Per i test di transizione crea una `Reservation` con id 10 e lo stato di partenza indicato, e configura `when(reservationRepository.findById(10L)).thenReturn(Optional.of(reservation))`.

#### Creazione: casi di successo

| # | Metodo di test suggerito | Arrange | Act | Assert |
|---|---|---|---|---|
| S1 | `createReservation_validRequest_returnsConfirmedReservationWithAssignedTable` | `existsDuplicate(...)` → `false`; `tableService.findSmallestAvailableTable(TODAY.plusDays(3), DINNER, 3)` → `Optional.of(table4)` | `createReservation(user, "Mario Rossi", "mario@test.it", TODAY.plusDays(3), DINNER, 3)` | `assertAll(() -> assertNotNull(r.getId()), () -> assertEquals(CONFIRMED, r.getStatus()), () -> assertEquals(table4, r.getTable()), () -> assertEquals(user, r.getUser()), () -> assertEquals(3, r.getGuests()))` |
| S2 | `createReservation_success_sendsConfirmationOnce` | Come S1 | Come S1 | `verify(notificationService, times(1)).sendConfirmation(r)`; `assertEquals(CONFIRMED, r.getStatus())` |
| S3 | `createReservation_dateIsToday_isAllowed` (caso limite) | Come S1 ma data `TODAY` | Act con `TODAY` | `assertEquals(TODAY, r.getReservationDate())` |
| S4 | `createReservation_assignsTableReturnedByTableService` (tavolo più piccolo) | `findSmallestAvailableTable(..., 3)` → tavolo da 4 (il servizio tavoli ha già scelto il più piccolo) | Act con 3 ospiti | `assertEquals(4, r.getTable().getSeats())`; `verify(tableService).findSmallestAvailableTable(TODAY.plusDays(3), DINNER, 3)` |
| S5 | `createReservation_guestsEqualToSeats_isAllowed` (caso limite `seats >= guests`) | Tavolo da 4, `guests = 4` | Act | `assertEquals(r.getGuests(), r.getTable().getSeats())` |
| S6 | `createReservation_normalizesEmailAndName` | Come S1 | Act con email `"  Mario@Test.IT "` e nome `" Mario "` | `assertAll(() -> assertEquals("mario@test.it", r.getCustomerEmail()), () -> assertEquals("Mario", r.getCustomerName()))` |

#### Creazione: eccezioni attese

| # | Metodo di test suggerito | Arrange | Act | Assert |
|---|---|---|---|---|
| S7 | `createReservation_dateInPast_throwsInvalidReservationDateException` | Nessuno stub | `createReservation(..., TODAY.minusDays(1), DINNER, 2)` | `InvalidReservationDateException ex = assertThrows(...)`; `assertTrue(ex.getMessage().contains("passato"))`; `verify(reservationRepository, never()).save(any())`; `verifyNoInteractions(notificationService, tableService)` |
| S8 | `createReservation_duplicateConfirmedSameDateAndSlot_throwsDuplicateReservationException` | `existsDuplicate(1L, "mario@test.it", date, DINNER, CONFIRMED)` → `true` | Act | `assertThrows(DuplicateReservationException.class, ...)`; `verify(reservationRepository, never()).save(any())`; `verifyNoInteractions(notificationService)` |
| S9 | `createReservation_duplicateCheck_usesConfirmedStatusOnly` | Stub `existsDuplicate(...)` → `false` e tavolo disponibile | Act | Con `ArgumentCaptor<ReservationStatus>`: `assertEquals(CONFIRMED, captor.getValue())` |
| S10 | `createReservation_noTableAvailable_throwsCapacityExceededException` | `existsDuplicate` → `false`; `findSmallestAvailableTable(...)` → `Optional.empty()` | Act con 10 ospiti | `CapacityExceededException ex = assertThrows(...)`; `assertNotNull(ex.getMessage())` |
| S11 | `createReservation_capacityExceeded_doesNotSaveNorNotify` | Come S10 | Come S10 | `verify(reservationRepository, never()).save(any())`; `verify(notificationService, never()).sendConfirmation(any())` |
| S12 | `createReservation_zeroGuests_throwsIllegalArgumentException` | — | `guests = 0` | `assertThrows(IllegalArgumentException.class, ...)` |
| S13 | `createReservation_nullDate_throwsNullPointerException` | — | `date = null` | `assertThrows(NullPointerException.class, ...)` |

#### Transizioni di stato `CONFIRMED → SEATED → COMPLETED`

| # | Metodo di test suggerito | Arrange | Act | Assert |
|---|---|---|---|---|
| S14 | `markAsSeated_fromConfirmed_setsSeated` | Prenotazione `CONFIRMED`; `save` restituisce l'argomento | `markAsSeated(10L)` | `assertEquals(SEATED, result.getStatus())` |
| S15 | `markAsCompleted_fromSeated_setsCompleted` | Prenotazione `SEATED` | `markAsCompleted(10L)` | `assertEquals(COMPLETED, result.getStatus())` |
| S16 | `fullLifecycle_confirmedToSeatedToCompleted` | Una sola prenotazione `CONFIRMED` restituita da `findById` | `markAsSeated(10L)` poi `markAsCompleted(10L)` | `assertAll(() -> assertEquals(SEATED, afterSeat), () -> assertEquals(COMPLETED, afterComplete))` (salva lo stato intermedio in una variabile prima del secondo passaggio) |
| S17 | `markAsCompleted_fromConfirmed_throwsInvalidReservationStateException` (non si salta SEATED) | Prenotazione `CONFIRMED` | `markAsCompleted(10L)` | `assertThrows(InvalidReservationStateException.class, ...)`; `assertEquals(CONFIRMED, reservation.getStatus())` (stato invariato) |
| S18 | `markAsSeated_fromCompleted_throwsInvalidReservationStateException` | Prenotazione `COMPLETED` | `markAsSeated(10L)` | `assertThrows(InvalidReservationStateException.class, ...)` |
| S19 | `markAsSeated_fromCancelled_throwsInvalidReservationStateException` | Prenotazione `CANCELLED` | `markAsSeated(10L)` | `assertThrows(...)`; `verify(reservationRepository, never()).save(any())` |
| S20 | `markAsSeated_reservationNotFound_throwsReservationNotFoundException` | `findById(99L)` → `Optional.empty()` | `markAsSeated(99L)` | `ReservationNotFoundException ex = assertThrows(...)`; `assertTrue(ex.getMessage().contains("99"))` |

#### Cancellazione e letture

| # | Metodo di test suggerito | Arrange | Act | Assert |
|---|---|---|---|---|
| S21 | `cancel_fromConfirmed_setsCancelledAndSendsCancellation` | Prenotazione `CONFIRMED` | `cancel(10L)` | `assertEquals(CANCELLED, result.getStatus())`; `verify(notificationService).sendCancellation(result)` |
| S22 | `cancel_fromSeated_throwsInvalidReservationStateException` | Prenotazione `SEATED` | `cancel(10L)` | `assertThrows(...)`; `verify(notificationService, never()).sendCancellation(any())` |
| S23 | `findByDate_nullDate_usesTodayFromClock` | `findByReservationDateOrderByTimeSlotAscIdAsc(TODAY)` → lista con 1 elemento | `findByDate(null)` | `assertEquals(1, list.size())`; `verify(reservationRepository).findByReservationDateOrderByTimeSlotAscIdAsc(TODAY)` |
| S24 | `countBookedGuests_repositoryReturnsNull_returnsZero` | `sumBookedGuests(...)` → `null` | `countBookedGuests(TODAY, DINNER)` | `assertEquals(0L, result)` |

### 2.2 `TableServiceTest`

```java
@ExtendWith(MockitoExtension.class)
class TableServiceTest {
    @Mock RestaurantTableRepository tableRepository;
    @Mock ReservationRepository reservationRepository;
    @InjectMocks TableService tableService;
}
```

| # | Metodo di test suggerito | Arrange | Act | Assert |
|---|---|---|---|---|
| S25 | `findSmallestAvailableTable_returnsFirstOfOrderedFreeTables` | `findFreeTablesWithMinSeats(DATE, DINNER, 3, OCCUPYING)` → `[tavolo 4 posti, tavolo 6 posti, tavolo 8 posti]` | `findSmallestAvailableTable(DATE, DINNER, 3)` | `assertTrue(result.isPresent())`; `assertEquals(4, result.get().getSeats())` |
| S26 | `findSmallestAvailableTable_noFreeTables_returnsEmptyOptional` | Repository → lista vuota | Come S25 | `assertTrue(result.isEmpty())` |
| S27 | `findSmallestAvailableTable_passesOccupyingStatusesAndGuestsAsMinSeats` | Repository → lista vuota | `findSmallestAvailableTable(DATE, LUNCH, 5)` | `verify(tableRepository).findFreeTablesWithMinSeats(DATE, LUNCH, 5, ReservationStatus.OCCUPYING)`; `assertTrue(ReservationStatus.OCCUPYING.contains(SEATED))` |
| S28 | `findSmallestAvailableTable_zeroGuests_throwsIllegalArgumentException` | — | `guests = 0` | `assertThrows(IllegalArgumentException.class, ...)`; `verifyNoInteractions(tableRepository)` |
| S29 | `calculateRemainingSeats_delegatesToRepository` | `calculateRemainingSeats(DATE, DINNER, OCCUPYING)` → `22L` | `calculateRemainingSeats(DATE, DINNER)` | `assertEquals(22L, result)` |
| S30 | `calculateRemainingSeats_repositoryReturnsNull_returnsZero` | Repository → `null` | Come S29 | `assertEquals(0L, result)` |
| S31 | `create_validTable_isSaved` | `existsByTableNumber(7)` → `false`; `save` restituisce l'argomento | `create(tavolo n.7 da 10 posti)` | `assertAll(() -> assertEquals(7, saved.getTableNumber()), () -> assertEquals(10, saved.getSeats()))` |
| S32 | `create_duplicateTableNumber_throwsDuplicateTableNumberException` | `existsByTableNumber(1)` → `true` | `create(tavolo n.1)` | `assertThrows(DuplicateTableNumberException.class, ...)`; `verify(tableRepository, never()).save(any())` |
| S33 | `create_zeroSeats_throwsIllegalArgumentException` | — | `create(tavolo con 0 posti)` | `assertThrows(IllegalArgumentException.class, ...)` |
| S34 | `update_existingTable_updatesAllFields` | `findById(1L)` → tavolo n.1 (2 posti, attivo); `existsByTableNumber(9)` → `false` | `update(1L, n.9 / 4 posti / non attivo)` | `assertAll(() -> assertEquals(9, t.getTableNumber()), () -> assertEquals(4, t.getSeats()), () -> assertFalse(t.isActive()))` |
| S35 | `update_toNumberUsedByAnotherTable_throwsDuplicateTableNumberException` | `findById(1L)` → tavolo n.1; `existsByTableNumber(2)` → `true` | `update(1L, n.2)` | `assertThrows(DuplicateTableNumberException.class, ...)` |
| S36 | `update_keepingSameNumber_doesNotCheckDuplicates` | `findById(1L)` → tavolo n.1 | `update(1L, n.1 / 6 posti)` | `assertEquals(6, result.getSeats())`; `verify(tableRepository, never()).existsByTableNumber(any())` |
| S37 | `findById_missingTable_throwsTableNotFoundException` | `findById(99L)` → `Optional.empty()` | `findById(99L)` | `assertThrows(TableNotFoundException.class, ...)` |
| S38 | `delete_tableWithoutReservations_isDeletedAndReturnsTrue` | `findById(1L)` → tavolo; `existsByTableId(1L)` → `false` | `delete(1L)` | `assertTrue(result)`; `verify(tableRepository).delete(table)` |
| S39 | `delete_tableWithReservations_isDeactivatedAndReturnsFalse` | `existsByTableId(1L)` → `true` | `delete(1L)` | `assertAll(() -> assertFalse(result), () -> assertFalse(table.isActive()))`; `verify(tableRepository, never()).delete(any())` |

---

## 3. Come eseguire i test

```bash
mvn test                                  # tutti i test
mvn test -Dtest=ReservationServiceTest    # una sola classe
mvn test -Dtest=ReservationServiceTest#createReservation_dateInPast_throwsInvalidReservationDateException
```

**Obiettivo minimo:** tutti i casi R1–R42 e S1–S39 verdi.
**Suggerimento:** scrivi prima i test dei Repository; i test dei Service usano mock, quindi le query JPQL vanno verificate a parte, sul database reale.
