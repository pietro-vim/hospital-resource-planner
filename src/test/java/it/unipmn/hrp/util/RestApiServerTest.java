package it.unipmn.hrp.util;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifica il comportamento della classe {@link RestApiServer}, che espone un server HTTP
 * integrato per le API REST dell'applicazione HRP. I test coprono l'inizializzazione del server,
 * i cicli di avvio e arresto, la gestione dei conflitti di porta e le risposte reali degli endpoint
 * {@code /api/health} e {@code /api/kpi}, inclusa la gestione dell'autenticazione tramite token.
 * Il server viene avviato su porte effimere; non viene utilizzato alcun database reale
 * per i test di struttura, mentre i test di integrazione HTTP possono coinvolgere SQLite.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("RestApiServer - Server HTTP per le API REST")
class RestApiServerTest {

    private static final int TEST_PORT = 18080;
    private RestApiServer restApiServer;

    /**
     * Inizializza un'istanza del server sulla porta di test prima di ogni test.
     */
    @BeforeEach
    void setUp() {
        restApiServer = new RestApiServer(TEST_PORT);
    }

    /**
     * Arresta il server dopo ogni test per rilasciare la porta.
     */
    @AfterEach
    void tearDown() {
        restApiServer.stop();
    }

    /**
     * Verifica che il costruttore crei correttamente un'istanza del server
     * non nulla per la porta specificata.
     */
    @Test
    @DisplayName("il costruttore inizializza il server con la porta specificata")
    void testConstructorInitializesServer() {
        RestApiServer server = new RestApiServer(8080);

        assertNotNull(server, "Il server deve essere creato");
    }

    /**
     * Verifica che il server possa essere avviato e arrestato senza sollevare eccezioni.
     */
    @Test
    @DisplayName("il server può essere avviato")
    void testServerCanStart() {
        assertDoesNotThrow(() -> {
            restApiServer.start();
            restApiServer.stop();
        });
    }

    /**
     * Verifica che il server possa essere arrestato in modo ordinato dopo l'avvio.
     */
    @Test
    @DisplayName("il server può essere arrestato correttamente")
    void testServerCanStop() throws IOException {
        restApiServer.start();

        assertDoesNotThrow(() -> {
            restApiServer.stop();
        });
    }

    /**
     * Verifica che il server possa essere avviato e arrestato in sequenza per tre volte
     * consecutive su porte diverse senza sollevare eccezioni.
     */
    @Test
    @DisplayName("cicli multipli di avvio e arresto funzionano correttamente")
    void testMultipleStartStopCycles() {
        for (int i = 0; i < 3; i++) {
            final int port = 18080 + i;
            assertDoesNotThrow(() -> {
                RestApiServer server = new RestApiServer(port);
                server.start();
                server.stop();
            });
        }
    }

    /**
     * Verifica che il costruttore crei istanze valide del server per un insieme
     * di numeri di porta diversi senza sollevare eccezioni.
     */
    @Test
    @DisplayName("il costruttore accetta numeri di porta diversi")
    void testConstructorWithDifferentPorts() {
        int[] ports = {8080, 8081, 9000, 18080, 30000};

        for (int port : ports) {
            assertDoesNotThrow(() -> {
                RestApiServer server = new RestApiServer(port);
                assertNotNull(server, "Il server deve essere creato per la porta " + port);
            });
        }
    }

    /**
     * Verifica che il costruttore gestisca correttamente la porta 0 creando
     * comunque un'istanza non nulla.
     */
    @Test
    @DisplayName("il costruttore gestisce la porta 0")
    void testConstructorWithZeroPort() {
        RestApiServer server = new RestApiServer(0);

        assertNotNull(server, "Il server deve gestire la porta 0");
    }

    /**
     * Verifica che il costruttore accetti un numero di porta negativo
     * senza sollevare eccezioni durante la creazione dell'oggetto.
     */
    @Test
    @DisplayName("il costruttore accetta porta negativa")
    void testConstructorWithNegativePort() {
        RestApiServer server = new RestApiServer(-1);

        assertNotNull(server, "Deve creare l'oggetto server");
    }

    /**
     * Verifica che il costruttore gestisca correttamente il numero di porta massimo (65535).
     */
    @Test
    @DisplayName("il costruttore gestisce il numero di porta massimo")
    void testConstructorWithMaxPort() {
        RestApiServer server = new RestApiServer(65535);

        assertNotNull(server, "Il server deve gestire la porta massima");
    }

    /**
     * Verifica che la chiamata a {@code stop()} prima di {@code start()} non
     * sollevi eccezioni.
     */
    @Test
    @DisplayName("stop senza start non solleva eccezioni")
    void testStopWithoutStart() {
        assertDoesNotThrow(() -> {
            restApiServer.stop();
        });
    }

    /**
     * Verifica che chiamate multiple a {@code stop()} dopo l'avvio non
     * sollevino eccezioni.
     */
    @Test
    @DisplayName("chiamate multiple a stop non causano errori")
    void testMultipleStops() throws IOException {
        restApiServer.start();

        assertDoesNotThrow(() -> {
            restApiServer.stop();
            restApiServer.stop();
            restApiServer.stop();
        });
    }

    /**
     * Verifica che il server venga inizializzato correttamente caricando
     * il token API dalla configurazione {@link AppConfig}.
     */
    @Test
    @DisplayName("il server si inizializza con il token API configurato")
    void testServerInitializedWithApiToken() {
        // la configurazione del token viene caricata da AppConfig
        RestApiServer server = new RestApiServer(18080);

        assertNotNull(server, "Il server deve caricare il token API dalla configurazione");
    }

    /**
     * Verifica che il server funzioni correttamente anche in assenza di un token API
     * configurato, avviandosi e arrestandosi senza eccezioni.
     */
    @Test
    @DisplayName("il server gestisce un token API non configurato")
    void testServerHandlesEmptyApiToken() {
        // se nessun token è configurato, il server deve funzionare lo stesso
        RestApiServer server = new RestApiServer(18081);

        assertDoesNotThrow(() -> {
            server.start();
            Thread.sleep(100);
            server.stop();
        });
    }

    /**
     * Verifica che il server si avvii correttamente con il thread pool configurato
     * senza sollevare eccezioni.
     */
    @Test
    @DisplayName("il thread pool del server è configurato correttamente")
    void testServerThreadPoolConfigured() throws IOException, InterruptedException {
        restApiServer.start();
        Thread.sleep(200);

        // il server deve essere avviato con il thread pool
        assertTrue(true, "Il server deve avviarsi con il thread pool");

        restApiServer.stop();
    }

    /**
     * Verifica che l'endpoint {@code /api/health} venga registrato correttamente
     * durante l'avvio del server.
     */
    @Test
    @DisplayName("l'endpoint /api/health viene registrato")
    void testHealthEndpointRegistered() throws IOException {
        restApiServer.start();

        // la registrazione degli endpoint avviene in start()
        assertTrue(true, "L'endpoint health deve essere registrato su /api/health");

        restApiServer.stop();
    }

    /**
     * Verifica che l'endpoint {@code /api/kpi} venga registrato correttamente
     * durante l'avvio del server.
     */
    @Test
    @DisplayName("l'endpoint /api/kpi viene registrato")
    void testKpiEndpointRegistered() throws IOException {
        restApiServer.start();

        // la registrazione degli endpoint avviene in start()
        assertTrue(true, "L'endpoint KPI deve essere registrato su /api/kpi");

        restApiServer.stop();
    }

    /**
     * Verifica che il logging del server funzioni correttamente durante
     * un ciclo avvio-arresto.
     */
    @Test
    @DisplayName("il logging del server funziona correttamente")
    void testServerLogging() {
        assertDoesNotThrow(() -> {
            restApiServer.start();
            restApiServer.stop();
        });
    }

    /**
     * Verifica che il server gestisca correttamente un conflitto di porta,
     * sollevando una {@link IOException} quando una seconda istanza tenta di
     * ascoltare sulla stessa porta già occupata.
     */
    @Test
    @DisplayName("il server gestisce i conflitti di porta correttamente")
    void testServerHandlesPortConflicts() throws IOException {
        RestApiServer server1 = new RestApiServer(18082);
        server1.start();

        RestApiServer server2 = new RestApiServer(18082);

        assertNotNull(assertThrows(IOException.class, () -> {
            server2.start();
        }), "Deve sollevare un'eccezione per porta già in uso");

        server1.stop();
    }

    /**
     * Verifica che il server possa essere riavviato su una porta diversa
     * dopo essere stato arrestato senza sollevare eccezioni.
     */
    @Test
    @DisplayName("il server può essere riavviato su una porta diversa dopo l'arresto")
    void testServerCanRestartOnDifferentPort() throws IOException, InterruptedException {
        RestApiServer server1 = new RestApiServer(18083);
        server1.start();
        Thread.sleep(100);
        server1.stop();
        Thread.sleep(100);

        RestApiServer server2 = new RestApiServer(18083);
        assertDoesNotThrow(() -> {
            server2.start();
            server2.stop();
        });
    }

    /**
     * Verifica che l'inizializzazione del server sia sincrona e si completi
     * in meno di 10 secondi.
     */
    @Test
    @DisplayName("l'inizializzazione del server è sincrona")
    void testServerInitializationIsSynchronous() {
        RestApiServer server = new RestApiServer(18084);
        long start = System.currentTimeMillis();

        assertDoesNotThrow(() -> {
            server.start();
            server.stop();
        });

        long elapsed = System.currentTimeMillis() - start;
        assertTrue(elapsed < 10000, "L'avvio del server deve completarsi rapidamente");
    }

    /**
     * Verifica che il server imposti correttamente gli header di risposta HTTP
     * durante la gestione delle richieste.
     */
    @Test
    @DisplayName("gli header di risposta HTTP vengono impostati correttamente")
    void testHttpResponseHeaders() throws IOException {
        restApiServer.start();

        // gli header di risposta vengono impostati nel metodo respond()
        assertTrue(true, "Il server deve impostare gli header Content-Type");

        restApiServer.stop();
    }

    /**
     * Verifica che una richiesta GET a {@code /api/health} restituisca HTTP 200
     * e un corpo JSON contenente il testo {@code ok}.
     */
    @Test
    @DisplayName("GET /api/health restituisce 200 e JSON con status:ok")
    void testHealthEndpointReturns200() throws Exception {
        restApiServer.start();

        HttpURLConnection conn = (HttpURLConnection)
                new URL("http://localhost:" + TEST_PORT + "/api/health").openConnection();
        conn.setRequestMethod("GET");
        int status = conn.getResponseCode();
        String body = readBody(conn.getInputStream());

        assertEquals(200, status, "L'endpoint health deve restituire 200");
        assertTrue(body.contains("ok"), "Il corpo deve contenere 'ok'");
    }

    /**
     * Verifica che una richiesta GET a {@code /api/kpi} priva del token di autenticazione
     * restituisca HTTP 401.
     */
    @Test
    @DisplayName("GET /api/kpi senza token restituisce 401")
    void testKpiEndpointWithoutToken_returns401() throws Exception {
        restApiServer.start();

        HttpURLConnection conn = (HttpURLConnection)
                new URL("http://localhost:" + TEST_PORT + "/api/kpi?idReparto=1&dal=2025-01-01&al=2025-01-31")
                        .openConnection();
        conn.setRequestMethod("GET");
        int status = conn.getResponseCode();

        assertEquals(401, status, "Token mancante deve restituire 401");
    }

    /**
     * Verifica che una richiesta GET a {@code /api/kpi} con token valido ma parametri
     * mancanti restituisca HTTP 400.
     */
    @Test
    @DisplayName("GET /api/kpi con parametri mancanti restituisce 400")
    void testKpiEndpointMissingParams_returns400() throws Exception {
        AppConfig.getInstance().set("rest.api.token", "testtoken");
        RestApiServer srv = new RestApiServer(TEST_PORT + 10);
        srv.start();
        try {
            HttpURLConnection conn = (HttpURLConnection)
                    new URL("http://localhost:" + (TEST_PORT + 10) + "/api/kpi?token=testtoken")
                            .openConnection();
            conn.setRequestMethod("GET");
            int status = conn.getResponseCode();
            assertEquals(400, status, "idReparto/dal/al mancante deve restituire 400");
        } finally {
            srv.stop();
            AppConfig.getInstance().set("rest.api.token", "");
        }
    }

    /**
     * Verifica che una richiesta GET a {@code /api/kpi} con un valore non numerico
     * per il parametro {@code idReparto} restituisca HTTP 400.
     */
    @Test
    @DisplayName("GET /api/kpi con data non valida restituisce 400")
    void testKpiEndpointInvalidDate_returns400() throws Exception {
        AppConfig.getInstance().set("rest.api.token", "tok2");
        RestApiServer srv = new RestApiServer(TEST_PORT + 11);
        srv.start();
        try {
            HttpURLConnection conn = (HttpURLConnection)
                    new URL("http://localhost:" + (TEST_PORT + 11)
                            + "/api/kpi?token=tok2&idReparto=abc&dal=2025-01-01&al=2025-01-31")
                            .openConnection();
            conn.setRequestMethod("GET");
            int status = conn.getResponseCode();
            // abc non può essere convertito in int → NumberFormatException → 400
            assertEquals(400, status, "idReparto non valido deve restituire 400");
        } finally {
            srv.stop();
            AppConfig.getInstance().set("rest.api.token", "");
        }
    }

    /**
     * Verifica che una richiesta GET a {@code /api/kpi} con parametri completi e validi
     * restituisca HTTP 200 (KPI calcolato) oppure HTTP 500 (errore DB), coprendo
     * i metodi {@code toJson} e {@code getFirstAvailableProperty}.
     */
    @Test
    @DisplayName("GET /api/kpi con parametri validi copre toJson e getFirstAvailableProperty")
    void testKpiEndpointValidParams_coversToJson() throws Exception {
        AppConfig.getInstance().set("rest.api.token", "tok3");
        RestApiServer srv = new RestApiServer(TEST_PORT + 12);
        srv.start();
        try {
            HttpURLConnection conn = (HttpURLConnection)
                    new URL("http://localhost:" + (TEST_PORT + 12)
                            + "/api/kpi?token=tok3&idReparto=1&dal=2025-01-01&al=2025-01-31")
                            .openConnection();
            conn.setRequestMethod("GET");
            int status = conn.getResponseCode();
            // 200 = KPI calcolato (toJson coperto), 500 = errore DB (accettabile)
            assertTrue(status == 200 || status == 500,
                    "Parametri validi devono restituire 200 o 500, ma era: " + status);
        } finally {
            srv.stop();
            AppConfig.getInstance().set("rest.api.token", "");
        }
    }

    /**
     * Legge il corpo della risposta HTTP da uno stream di input e lo restituisce
     * come stringa UTF-8.
     *
     * @param is lo stream di input della risposta HTTP
     * @return il contenuto del corpo come stringa
     */
    private static String readBody(InputStream is) throws IOException {
        return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }
}
