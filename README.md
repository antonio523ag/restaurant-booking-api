# Restaurant Booking API

API REST per la prenotazione dei tavoli di un ristorante.
**Java 21 · Spring Boot 4.1 · Spring Security + JWT (stateless) · Spring Data JPA · H2 · MapStruct · Lombok**

---

## Avvio

```bash
mvn spring-boot:run
# oppure
mvn clean package && java -jar target/restaurant-booking-api-1.0.0-SNAPSHOT.jar
```

L'applicazione parte su `http://localhost:8080`. Il database H2 è in memoria: a ogni avvio Hibernate ricrea lo schema e `data.sql` ricarica i dati iniziali (le date delle prenotazioni sono relative a **oggi**).

**H2 Console:** `http://localhost:8080/h2-console`
JDBC URL `jdbc:h2:mem:restaurantdb` · utente `sa` · password vuota.

> In produzione la chiave JWT va passata con la variabile d'ambiente `JWT_SECRET` (Base64, almeno 256 bit).

---

## Utenti precaricati

| Ruolo | Email | Password |
|---|---|---|
| `ROLE_ADMIN` | `admin@restaurant.it` | `Admin123!` |
| `ROLE_STAFF` | `staff@restaurant.it` | `Staff123!` |
| `ROLE_CUSTOMER` | `mario.rossi@email.it` | `Customer123!` |
| `ROLE_CUSTOMER` | `giulia.bianchi@email.it` | `Customer123!` |

## Dati precaricati

**Tavoli** (capienza totale 26 coperti)

| N. | Posti |
|---|---|
| 1 | 2 |
| 2 | 2 |
| 3 | 4 |
| 4 | 4 |
| 5 | 6 |
| 6 | 8 |

**Prenotazioni**

| Cliente | Data | Fascia | Ospiti | Tavolo | Stato |
|---|---|---|---|---|---|
| Mario Rossi | oggi | DINNER | 2 | 1 | `CONFIRMED` |
| Giulia Bianchi | oggi | LUNCH | 4 | 3 | `COMPLETED` |
| Mario Rossi | domani | DINNER | 6 | 5 | `CANCELLED` |
| Giulia Bianchi | oggi + 2 | LUNCH | 3 | 3 | `CONFIRMED` |

---

## Architettura

```
org.elis.restaurant
├── config/       SecurityConfig, JwtProperties, PasswordEncoderConfig, AuthenticationManagerConfig, ClockConfig
├── security/     JwtService, JwtAuthenticationFilter, CustomUserDetailsService, AuthenticatedUser
├── entity/       User, Role, RestaurantTable, Reservation, ReservationStatus, TimeSlot
├── dto/          Request/Response (record) con Bean Validation
├── mapper/       MapStruct: ReservationMapper, TableMapper, UserMapper
├── repository/   UserRepository, RestaurantTableRepository, ReservationRepository (query derivate + JPQL)
├── service/      ReservationService, TableService, UserService, NotificationService (+ LoggingNotificationService)
├── facade/       AuthFacade, TableFacade, ReservationFacade
├── controller/   AuthController, TableController, ReservationController
└── exception/    eccezioni custom + GlobalExceptionHandler (@RestControllerAdvice) + ApiError
```

Flusso di una richiesta: `Controller → Facade → Service → Repository`. I controller chiamano solo le facade; le facade coordinano i servizi, applicano i controlli di proprietà e mappano entità ↔ DTO.

### Regole di business (in `ReservationService.createReservation`)

1. Data nel passato → `InvalidReservationDateException` (**400**). Anche il DTO ha `@FutureOrPresent`.
2. Stesso utente **o** stessa email con una prenotazione `CONFIRMED` nella stessa data e fascia → `DuplicateReservationException` (**409**).
3. Viene assegnato il tavolo **attivo e libero più piccolo** con `seats >= guests`. Un tavolo è occupato per data e fascia se ha una prenotazione `CONFIRMED` o `SEATED`.
4. Nessun tavolo adatto → `CapacityExceededException` (**409**) e **nessuna** notifica.
5. Creazione riuscita → `NotificationService.sendConfirmation(reservation)` (stub che scrive `[EMAIL SIMULATA]` nel log).

Stati: `CONFIRMED → SEATED → COMPLETED` oppure `CONFIRMED → CANCELLED`. Ogni altra transizione → `InvalidReservationStateException` (**409**).

---

## Endpoint

| Metodo | Path | Accesso | Descrizione |
|---|---|---|---|
| POST | `/api/auth/register` | pubblico | Registra un utente `CUSTOMER` |
| POST | `/api/auth/login` | pubblico | Restituisce il JWT |
| GET | `/api/tables/availability?date=&timeSlot=` | pubblico | Disponibilità per data/fascia |
| GET | `/api/tables` · `/api/tables/{id}` | ADMIN, STAFF | Elenco/dettaglio tavoli |
| POST | `/api/tables` | ADMIN | Crea tavolo |
| PUT | `/api/tables/{id}` | ADMIN | Modifica tavolo |
| DELETE | `/api/tables/{id}` | ADMIN | Elimina (204) o disattiva se ha storico (200) |
| POST | `/api/reservations` | CUSTOMER | Crea prenotazione |
| GET | `/api/reservations/my` | CUSTOMER | Le mie prenotazioni |
| GET | `/api/reservations?date=` | ADMIN | Tutte le prenotazioni (filtro data opzionale) |
| GET | `/api/reservations/daily?date=` | STAFF, ADMIN | Prenotazioni del giorno (default oggi) |
| GET | `/api/reservations/{id}` | tutti i ruoli | Dettaglio (il CUSTOMER solo le proprie) |
| PATCH | `/api/reservations/{id}/seat` | STAFF | `CONFIRMED → SEATED` |
| PATCH | `/api/reservations/{id}/complete` | STAFF | `SEATED → COMPLETED` |
| DELETE | `/api/reservations/{id}` | ADMIN, CUSTOMER (proprie) | Cancellazione logica → `CANCELLED` |

Codici di errore: 400 validazione/data passata · 401 token mancante/non valido o credenziali errate · 403 ruolo non autorizzato o prenotazione altrui · 404 risorsa inesistente · 409 conflitto di business.

---

## Esempi `curl`

Gli esempi usano `jq` per estrarre il token. Senza `jq`, copia a mano il valore di `accessToken` dalla risposta del login.

```bash
BASE=http://localhost:8080
# data tra 3 giorni (funziona su Linux e macOS)
DATA=$(date -v+3d +%F 2>/dev/null || date -d '+3 day' +%F)
OGGI=$(date +%F)
```

### 1. Disponibilità (pubblico)

```bash
curl -s "$BASE/api/tables/availability?date=$OGGI&timeSlot=DINNER" | jq
```

### 2. Registrazione e login di un nuovo cliente

```bash
curl -s -X POST $BASE/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Anna Verdi","email":"anna.verdi@email.it","password":"Password123!"}' | jq

ANNA=$(curl -s -X POST $BASE/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"anna.verdi@email.it","password":"Password123!"}' | jq -r .accessToken)
```

### 3. Il cliente prenota (riceve il tavolo più piccolo adatto)

```bash
curl -s -X POST $BASE/api/reservations \
  -H "Authorization: Bearer $ANNA" -H "Content-Type: application/json" \
  -d "{\"customerName\":\"Anna Verdi\",\"customerEmail\":\"anna.verdi@email.it\",
       \"reservationDate\":\"$DATA\",\"timeSlot\":\"DINNER\",\"guests\":3}" | jq
# -> 201, tavolo da 4 posti. Nel log dell'app compare "[EMAIL SIMULATA] ..."

# Ripetendo la stessa richiesta -> 409 DuplicateReservationException
```

### 4. Le mie prenotazioni / cancellazione

```bash
curl -s $BASE/api/reservations/my -H "Authorization: Bearer $ANNA" | jq

curl -s -X DELETE $BASE/api/reservations/5 -H "Authorization: Bearer $ANNA" | jq   # -> status CANCELLED
curl -s -X DELETE $BASE/api/reservations/1 -H "Authorization: Bearer $ANNA" | jq   # -> 403 (è di Mario)
```

### 5. Superamento capienza

```bash
MARIO=$(curl -s -X POST $BASE/api/auth/login -H "Content-Type: application/json" \
  -d '{"email":"mario.rossi@email.it","password":"Customer123!"}' | jq -r .accessToken)

curl -s -X POST $BASE/api/reservations \
  -H "Authorization: Bearer $MARIO" -H "Content-Type: application/json" \
  -d "{\"customerName\":\"Mario Rossi\",\"customerEmail\":\"mario.rossi@email.it\",
       \"reservationDate\":\"$DATA\",\"timeSlot\":\"LUNCH\",\"guests\":10}" | jq
# -> 409 CapacityExceededException (il tavolo più grande ha 8 posti), nessuna email
```

### 6. Staff: prenotazioni del giorno e cambi di stato

```bash
STAFF=$(curl -s -X POST $BASE/api/auth/login -H "Content-Type: application/json" \
  -d '{"email":"staff@restaurant.it","password":"Staff123!"}' | jq -r .accessToken)

curl -s $BASE/api/reservations/daily -H "Authorization: Bearer $STAFF" | jq
curl -s -X PATCH $BASE/api/reservations/1/seat     -H "Authorization: Bearer $STAFF" | jq   # CONFIRMED -> SEATED
curl -s -X PATCH $BASE/api/reservations/1/complete -H "Authorization: Bearer $STAFF" | jq   # SEATED -> COMPLETED
curl -s -X PATCH $BASE/api/reservations/1/seat     -H "Authorization: Bearer $STAFF" | jq   # -> 409 stato non valido
```

### 7. Admin: tavoli e prenotazioni

```bash
ADMIN=$(curl -s -X POST $BASE/api/auth/login -H "Content-Type: application/json" \
  -d '{"email":"admin@restaurant.it","password":"Admin123!"}' | jq -r .accessToken)

curl -s $BASE/api/tables -H "Authorization: Bearer $ADMIN" | jq

curl -s -X POST $BASE/api/tables \
  -H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json" \
  -d '{"tableNumber":7,"seats":10,"active":true}' | jq

curl -s -X PUT $BASE/api/tables/7 \
  -H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json" \
  -d '{"tableNumber":7,"seats":12,"active":true}' | jq

curl -s "$BASE/api/reservations?date=$OGGI" -H "Authorization: Bearer $ADMIN" | jq
curl -s -X DELETE $BASE/api/reservations/4 -H "Authorization: Bearer $ADMIN" | jq       # -> CANCELLED
curl -s -o /dev/null -w "%{http_code}\n" -X DELETE $BASE/api/tables/7 -H "Authorization: Bearer $ADMIN"  # -> 204
```

### 8. Errori di sicurezza

```bash
curl -s $BASE/api/reservations/my | jq                                    # -> 401 senza token
curl -s $BASE/api/tables -H "Authorization: Bearer $MARIO" | jq           # -> 403 CUSTOMER
```

---

## Test

La cartella `src/test` è volutamente vuota. Le dipendenze di test sono già nel `pom.xml`.
I test da implementare sono descritti in **[TESTING_README.md](TESTING_README.md)**.
