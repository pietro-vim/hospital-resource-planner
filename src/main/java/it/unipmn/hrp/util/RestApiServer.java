package it.unipmn.hrp.util;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.service.impl.KpiService;

/**
 * Implemento un server HTTP opzionale che espone i dati HRP verso sistemi esterni non Java.
 * Il protocollo RMI interno non è accessibile da applicazioni mobile o dashboard BI, quindi
 * ho previsto questo componente per colmare il gap con endpoint {@code /api/health} e
 * {@code /api/kpi} su porta configurabile. Vengo abilitato solo se nella tabella
 * {@code config_app} è presente {@code rest.api.enabled = true}; uso {@link AppConfig}
 * per porta e token e {@link it.unipmn.hrp.service.impl.KpiService} per i dati KPI.
 *
 * @author Pietro Mezzatesta
 */
public class RestApiServer {

    private static final Logger log = LoggerFactory.getLogger(RestApiServer.class);

    /** Istanza del server HTTP del JDK; è {@code null} finché {@link #start()} non viene invocato. */
    private HttpServer server;

    /** Pool a 4 thread che gestisce le richieste HTTP in ingresso. */
    private ExecutorService executor;

    /** Porta TCP su cui rimango in ascolto, letta da {@code AppConfig("rest.api.port")}, default 8080. */
    private final int port;

    /** Token segreto per autorizzare le richieste a {@code /api/kpi}, letto da {@code AppConfig}. */
    private final String apiToken;

    /**
     * Inizializzo il server leggendo porta e token da {@link AppConfig}; non apro ancora alcuna socket.
     *
     * @param port porta TCP su cui il server resterà in ascolto
     */
    public RestApiServer(int port) {
        this.port = port;
        String configuredToken = AppConfig.getInstance().get("rest.api.token", "");
        this.apiToken = configuredToken == null ? "" : configuredToken.trim();
    }

    /**
     * Avvio il server HTTP registrando gli endpoint e iniziando ad accettare connessioni in ingresso.
     *
     * @throws IOException se la porta è già occupata o i permessi di rete sono insufficienti
     */
    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/health", this::handleHealth);
        server.createContext("/api/kpi", this::handleKpi);
        executor = Executors.newFixedThreadPool(4);
        server.setExecutor(executor);
        server.start();
        log.info("REST API server avviato su porta {}", port);
    }

    /**
     * Fermo il server HTTP e rilascio tutte le risorse associate, incluso il pool di thread.
     * Il metodo è sicuro da chiamare anche se il server non è mai stato avviato.
     */
    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
            if (executor != null) {
                executor.shutdownNow();
                executor = null;
            }
            log.info("REST API server fermato");
        }
    }

    /**
     * Gestisco le richieste all'endpoint pubblico {@code /api/health}, rispondendo sempre HTTP 200.
     *
     * @param ex contesto della richiesta e risposta HTTP
     * @throws IOException se la scrittura sulla socket fallisce
     */
    private void handleHealth(HttpExchange ex) throws IOException {
        respond(ex, 200, "{\"status\":\"ok\"}");
    }

    /**
     * Gestisco le richieste a {@code /api/kpi} verificando il token e restituendo i KPI del reparto.
     * Valido i parametri {@code idReparto}, {@code dal} e {@code al} e rispondo 400 o 401 in caso di errore.
     *
     * @param ex contesto della richiesta e risposta HTTP
     * @throws IOException se la scrittura sulla socket fallisce
     */
    private void handleKpi(HttpExchange ex) throws IOException {
        try {
            if (!isAuthorized(ex)) {
                respond(ex, 401, "{\"error\":\"Unauthorized\"}");
                return;
            }
            String query = ex.getRequestURI().getQuery();
            String idStr  = param(query, "idReparto");
            String dalStr = param(query, "dal");
            String alStr  = param(query, "al");
            if (idStr == null || dalStr == null || alStr == null) {
                respond(ex, 400, "{\"error\":\"Missing parameters\"}");
                return;
            }
            int idReparto   = Integer.parseInt(idStr);
            LocalDate dal   = LocalDate.parse(dalStr);
            LocalDate al    = LocalDate.parse(alStr);
            KpiService kpiSvc = new KpiService();
            it.unipmn.hrp.dto.KpiRepartoDTO kpi = kpiSvc.getKpiReparto(idReparto, dal, al);
            respond(ex, 200, toJson(kpi));
        } catch (NumberFormatException | DateTimeParseException e) {
            respond(ex, 400, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        } catch (DatabaseException | java.rmi.RemoteException e) {
            log.error("Errore endpoint /api/kpi", e);
            respond(ex, 500, "{\"error\":\"Errore interno\"}");
        }
    }

    /**
     * Verifico che il token nella query string corrisponda a quello configurato in {@link AppConfig}.
     *
     * @param ex richiesta HTTP da cui estrarre il token
     * @return {@code true} se il token è valido, {@code false} altrimenti
     */
    private boolean isAuthorized(HttpExchange ex) {
        String queryToken = param(ex.getRequestURI().getQuery(), "token");
        return apiToken.equals(queryToken);
    }

    /**
     * Invio una risposta HTTP con corpo JSON al client impostando l'header Content-Type corretto.
     *
     * @param ex   contesto della richiesta e risposta HTTP
     * @param code codice di stato HTTP da restituire
     * @param body corpo della risposta come stringa JSON
     * @throws IOException se la scrittura sulla socket del client fallisce
     */
    private void respond(HttpExchange ex, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    /**
     * Estraggo il valore di un parametro specifico dalla query string HTTP.
     *
     * @param query query string completa dell'URL (può essere {@code null})
     * @param name  nome del parametro da cercare
     * @return il valore del parametro, oppure {@code null} se non presente
     */
    private String param(String query, String name) {
        if (query == null || query.isEmpty()) {
            return null;
        }
        for (String pair : query.split("&")) {
            int idx = pair.indexOf('=');
            String key = idx >= 0 ? pair.substring(0, idx) : pair;
            if (name.equals(key)) {
                return idx >= 0 ? pair.substring(idx + 1) : "";
            }
        }
        return null;
    }

    /**
     * Serializzo un {@link it.unipmn.hrp.dto.KpiRepartoDTO} in JSON minimale senza librerie esterne,
     * usando la reflection per trovare i getter disponibili e adattarmi a future rinominazioni del DTO.
     *
     * @param k il DTO KPI da serializzare; se {@code null} restituisce {@code {}}
     * @return stringa JSON con i campi principali del DTO
     */
    private String toJson(it.unipmn.hrp.dto.KpiRepartoDTO k) {
        if (k == null) {
            return "{}";
        }
        Object idVal  = getFirstAvailableProperty(k, new String[]{"getIdReparto", "getId", "getRepartoId", "getReparto"});
        Object dalVal = getFirstAvailableProperty(k, new String[]{"getDal", "getDataInizio", "getStartDate", "getFrom"});
        Object alVal  = getFirstAvailableProperty(k, new String[]{"getAl", "getDataFine", "getEndDate", "getTo"});
        String idStr  = idVal == null ? "null" : String.valueOf(idVal);
        return "{" +
            "\"idReparto\":"  + idStr + "," +
            "\"dal\":\""      + escapeJson(String.valueOf(dalVal)) + "\"," +
            "\"al\":\""       + escapeJson(String.valueOf(alVal))  + "\"" +
        "}";
    }

    /**
     * Recupero il valore del primo getter disponibile tra quelli forniti usando la reflection Java.
     * Scorro la lista nell'ordine indicato e restituisco il risultato del primo metodo trovato.
     *
     * @param obj         oggetto su cui cercare il getter
     * @param methodNames lista ordinata di nomi di metodi da provare
     * @return il valore restituito dal primo getter trovato, oppure {@code null}
     */
    private Object getFirstAvailableProperty(Object obj, String[] methodNames) {
        if (obj == null) return null;
        for (String name : methodNames) {
            try {
                java.lang.reflect.Method m = obj.getClass().getMethod(name);
                return m.invoke(obj);
            } catch (ReflectiveOperationException e) {
                if (!(e instanceof NoSuchMethodException)) {
                    log.warn("Impossibile invocare metodo {} su {}: {}", name, obj.getClass().getName(), e.toString());
                }
            }
        }
        return null;
    }

    /**
     * Sostituisco i caratteri speciali JSON in una stringa per renderla sicura come valore JSON.
     *
     * @param s la stringa da rendere sicura; se {@code null} viene trattata come stringa vuota
     * @return la stringa con i caratteri speciali correttamente sostituiti
     */
    private String escapeJson(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
