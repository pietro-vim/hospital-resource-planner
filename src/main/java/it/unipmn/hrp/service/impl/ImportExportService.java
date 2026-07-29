package it.unipmn.hrp.service.impl;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.CertificazioneDAO;
import it.unipmn.hrp.dao.OperatoreDAO;
import it.unipmn.hrp.dao.RepartoDAO;
import it.unipmn.hrp.dao.UtenteDAO;
import it.unipmn.hrp.dao.impl.CertificazioneDAOImpl;
import it.unipmn.hrp.dao.impl.OperatoreDAOImpl;
import it.unipmn.hrp.dao.impl.RepartoDAOImpl;
import it.unipmn.hrp.dao.impl.UtenteDAOImpl;
import it.unipmn.hrp.dto.CsvCertificazioneDTO;
import it.unipmn.hrp.dto.CsvOperatoreDTO;
import it.unipmn.hrp.enums.TipoCertificazione;
import it.unipmn.hrp.model.Certificazione;
import it.unipmn.hrp.enums.Ruolo;
import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.enums.TipoContratto;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.Reparto;
import it.unipmn.hrp.model.Utente;
import it.unipmn.hrp.service.interfaces.IAuditLogService;
import it.unipmn.hrp.service.interfaces.IImportExportService;
import it.unipmn.hrp.util.PasswordHasher;

/**
 * Gestisco l'importazione e l'esportazione di dati nel sistema HRP tramite file CSV.
 * Mi occupo di leggere file CSV di operatori e certificazioni con rilevamento automatico
 * del delimitatore, di persistere i record validi nel database attraverso i rispettivi DAO,
 * e di generare stringhe CSV per l'esportazione degli stessi dati.
 * Collaboro con {@code OperatoreDAO}, {@code RepartoDAO}, {@code UtenteDAO} e
 * {@code CertificazioneDAO} per la persistenza, e con {@code IAuditLogService} per
 * tracciare ogni operazione di import ed export nel registro di audit.
 *
 * @author Pietro Mezzatesta
 */
public class ImportExportService extends UnicastRemoteObject implements IImportExportService {

    private static final Logger log = LoggerFactory.getLogger(ImportExportService.class);

    private final OperatoreDAO operatoreDAO;
    private final RepartoDAO repartoDAO;
    private final UtenteDAO utenteDAO;
    private final CertificazioneDAO certificazioneDAO;
    private final IAuditLogService auditLog;

    /**
     * Inizializzo il service creando le istanze concrete dei DAO e del servizio di audit log.
     *
     * @throws RemoteException se la registrazione RMI fallisce
     */
    public ImportExportService() throws RemoteException {
        this.operatoreDAO      = new OperatoreDAOImpl();
        this.repartoDAO        = new RepartoDAOImpl();
        this.utenteDAO         = new UtenteDAOImpl();
        this.certificazioneDAO = new CertificazioneDAOImpl();
        this.auditLog          = new AuditLogService();
    }

    // ─── CSV IMPORT ───────────────────────────────────────────────────────────

    /**
     * Leggo un file CSV di operatori rilevando automaticamente il delimitatore usato (virgola o
     * punto e virgola) e restituisco la lista di DTO pronti per la validazione e l'importazione.
     *
     * @param csvFile file CSV da leggere, con intestazione nella prima riga
     * @return lista di {@code CsvOperatoreDTO} con i dati letti dal file
     * @throws IOException     se si verifica un errore di lettura del file
     * @throws RemoteException se la chiamata RMI fallisce
     */
    @Override
    public List<CsvOperatoreDTO> leggiCsvOperatori(File csvFile) throws IOException, RemoteException {
        List<CsvOperatoreDTO> risultati = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(csvFile), StandardCharsets.UTF_8))) {
            String riga;
            boolean primaRiga = true;
            Character delimitatore = null;
            while ((riga = br.readLine()) != null) {
                if (riga == null || riga.isBlank()) {
                    continue;
                }
                if (delimitatore == null) {
                    delimitatore = deduciDelimitatore(riga);
                }
                if (primaRiga) { primaRiga = false; continue; } // salta header

                List<String> campi = parseCsvLine(riga, delimitatore);
                if (campi.size() < 10) {
                    continue;
                }
                CsvOperatoreDTO dto = new CsvOperatoreDTO();
                dto.setNome(trim(campi.get(0)));
                dto.setCognome(trim(campi.get(1)));
                dto.setCodiceFiscale(trim(campi.get(2)));
                dto.setDataNascita(trim(campi.get(3)));
                dto.setEmail(trim(campi.get(4)));
                dto.setTelefono(trim(campi.get(5)));
                dto.setMatricola(trim(campi.get(6)));
                dto.setCodiceReparto(trim(campi.get(7)));
                dto.setTipoContratto(trim(campi.get(8)));
                dto.setDataAssunzione(trim(campi.get(9)));
                dto.setUsernameUtente(campi.size() > 10 ? trim(campi.get(10)) : "");
                dto.setRuoloUtente(campi.size() > 11 ? trim(campi.get(11)) : "");
                risultati.add(dto);
            }
        }
        log.info("CSV letto: {} operatori trovati", risultati.size());
        return risultati;
    }

    /**
     * Persisto nel database la lista di operatori letti dal CSV, creando anche l'account utente
     * associato se lo username è presente. Le righe con errori vengono saltate con un avviso nel log.
     *
     * @param operatori lista di DTO operatori da importare
     * @return numero di operatori effettivamente inseriti con successo
     * @throws DatabaseException se si verifica un errore generale durante l'importazione
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public int importaOperatoriDaCsv(List<CsvOperatoreDTO> operatori) throws DatabaseException, RemoteException {
        int inseriti = 0;
        for (CsvOperatoreDTO dto : operatori) {
            try {
                // Trova reparto per codice
                Optional<Reparto> rep = repartoDAO.findByCodice(dto.getCodiceReparto());
                int idReparto = rep.map(Reparto::getId).orElse(0);

                Operatore op = new Operatore(0,
                        dto.getNome(), dto.getCognome(), dto.getCodiceFiscale(),
                        dto.getDataNascita() != null && !dto.getDataNascita().isBlank()
                                ? LocalDate.parse(dto.getDataNascita()) : null,
                        dto.getEmail(), dto.getTelefono(), dto.getMatricola(), idReparto,
                        TipoContratto.valueOf(dto.getTipoContratto().toUpperCase()),
                        LocalDate.parse(dto.getDataAssunzione()));
                operatoreDAO.save(op);

                // Crea utente associato
                if (dto.getUsernameUtente() != null && !dto.getUsernameUtente().isBlank()) {
                    if (!utenteDAO.existsByUsername(dto.getUsernameUtente())) {
                        Utente u = new Utente();
                        u.setUsername(dto.getUsernameUtente());
                        String salt = PasswordHasher.generaSalt();
                        // Password temporanea = "hrp_" + matricola
                        u.setPasswordHash(PasswordHasher.hash("hrp_" + dto.getMatricola(), salt));
                        u.setRuolo(Ruolo.valueOf(dto.getRuoloUtente().toUpperCase()));
                        utenteDAO.save(u);
                    }
                }
                inseriti++;
            } catch (Exception e) {
                log.warn("Errore import riga {}: {}", dto.getMatricola(), e.getMessage());
            }
        }
        auditLog.registra(TipoAuditLog.IMPORT, "OPERATORI_CSV", null,
                "Import CSV: " + inseriti + "/" + operatori.size() + " operatori inseriti");
        return inseriti;
    }

    // ─── CSV EXPORT ───────────────────────────────────────────────────────────

    /**
     * Genero una stringa CSV con tutti gli operatori presenti nel database, con intestazione
     * e un operatore per riga.
     *
     * @return stringa CSV contenente tutti gli operatori
     * @throws DatabaseException se si verifica un errore durante la lettura dal database
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public String esportaOperatoriCsv() throws DatabaseException, RemoteException {
        List<Operatore> tutti = operatoreDAO.findAll();
        StringBuilder sb = new StringBuilder();
        sb.append("Nome,Cognome,CodiceFiscale,DataNascita,Email,Telefono,Matricola,"
                + "IdReparto,TipoContratto,DataAssunzione\n");
        for (Operatore op : tutti) {
            sb.append(csv(op.getNome())).append(",")
              .append(csv(op.getCognome())).append(",")
              .append(csv(op.getCodiceFiscale())).append(",")
              .append(op.getDataNascita() != null ? op.getDataNascita() : "").append(",")
              .append(csv(op.getEmail())).append(",")
              .append(csv(op.getTelefono())).append(",")
              .append(csv(op.getMatricola())).append(",")
              .append(op.getIdReparto()).append(",")
              .append(op.getTipoContratto()).append(",")
              .append(op.getDataAssunzione()).append("\n");
        }
        auditLog.registra(TipoAuditLog.EXPORT, "OPERATORI_CSV", null,
                "Export CSV: " + tutti.size() + " operatori");
        return sb.toString();
    }

    /**
     * Scrivo la stringa CSV fornita su un file nel percorso indicato con codifica UTF-8.
     *
     * @param contenutoCsv stringa CSV da scrivere su disco
     * @param destinazione file di destinazione in cui salvare il contenuto
     * @throws IOException     se si verifica un errore durante la scrittura del file
     * @throws RemoteException se la chiamata RMI fallisce
     */
    @Override
    public void salvaCsvFile(String contenutoCsv, File destinazione) throws IOException, RemoteException {
        Files.writeString(destinazione.toPath(), contenutoCsv, StandardCharsets.UTF_8);
    }

    // ─── CERTIFICAZIONI CSV ───────────────────────────────────────────────────

    /**
     * Leggo un file CSV di certificazioni rilevando automaticamente il delimitatore e restituisco
     * la lista di DTO con i dati di ogni certificazione da importare.
     *
     * @param csvFile file CSV da leggere con formato: Matricola, Tipo, DataRilascio, DataScadenza, Ente
     * @return lista di {@code CsvCertificazioneDTO} con i dati letti
     * @throws IOException     se si verifica un errore di lettura del file
     * @throws RemoteException se la chiamata RMI fallisce
     */
    @Override
    public List<CsvCertificazioneDTO> leggiCsvCertificazioni(File csvFile) throws IOException, RemoteException {
        List<CsvCertificazioneDTO> risultati = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(csvFile), StandardCharsets.UTF_8))) {
            String riga;
            boolean primaRiga = true;
            Character delimitatore = null;
            while ((riga = br.readLine()) != null) {
                if (riga.isBlank()) continue;
                if (delimitatore == null) delimitatore = deduciDelimitatore(riga);
                if (primaRiga) { primaRiga = false; continue; }
                List<String> campi = parseCsvLine(riga, delimitatore);
                if (campi.size() < 4) continue;
                CsvCertificazioneDTO dto = new CsvCertificazioneDTO();
                // Formato: Matricola,Tipo,DataRilascio,DataScadenza,Ente
                dto.setMatricola(trim(campi.get(0)));
                dto.setTipo(trim(campi.get(1)));
                dto.setDataRilascio(trim(campi.get(2)));
                dto.setDataScadenza(campi.size() > 3 ? trim(campi.get(3)) : "");
                dto.setEnte(campi.size() > 4 ? trim(campi.get(4)) : "");
                risultati.add(dto);
            }
        }
        log.info("CSV certificazioni letto: {} righe trovate", risultati.size());
        return risultati;
    }

    /**
     * Persisto nel database le certificazioni lette dal CSV, verificando che la matricola esista
     * e che l'operatore sia nella lista degli autorizzati. Imposto il campo errore del DTO per
     * ogni riga processata.
     *
     * @param lista                 lista di DTO certificazioni da importare
     * @param idOperatoriConsentiti lista di id operatori autorizzati, oppure {@code null} per consentire tutti
     * @return numero di certificazioni inserite con successo
     * @throws DatabaseException se si verifica un errore generale durante l'importazione
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public int importaCertificazioniDaCsv(List<CsvCertificazioneDTO> lista,
                                          List<Integer> idOperatoriConsentiti)
            throws DatabaseException, RemoteException {
        int inseriti = 0;
        for (CsvCertificazioneDTO dto : lista) {
            try {
                Optional<Operatore> opOpt = operatoreDAO.findByMatricola(dto.getMatricola());
                if (opOpt.isEmpty()) {
                    dto.setErrore("Matricola non trovata: " + dto.getMatricola());
                    continue;
                }
                int idOp = opOpt.get().getId();
                if (idOperatoriConsentiti != null && !idOperatoriConsentiti.contains(idOp)) {
                    dto.setErrore("Operatore non autorizzato");
                    continue;
                }
                TipoCertificazione tipo = TipoCertificazione.valueOf(dto.getTipo().toUpperCase());
                java.time.LocalDate rilascio = java.time.LocalDate.parse(dto.getDataRilascio());
                java.time.LocalDate scadenza = (dto.getDataScadenza() != null && !dto.getDataScadenza().isBlank())
                        ? java.time.LocalDate.parse(dto.getDataScadenza()) : null;
                Certificazione cert = new Certificazione(0, idOp, tipo, rilascio, scadenza,
                        dto.getEnte() != null ? dto.getEnte() : "");
                certificazioneDAO.save(cert);
                dto.setErrore("OK");
                inseriti++;
            } catch (Exception e) {
                dto.setErrore("Errore: " + e.getMessage());
                log.warn("Errore import certificazione riga {}: {}", dto.getMatricola(), e.getMessage());
            }
        }
        auditLog.registra(TipoAuditLog.IMPORT, "CERTIFICAZIONI_CSV", null,
                "Import CSV: " + inseriti + "/" + lista.size() + " certificazioni inserite");
        return inseriti;
    }

    /**
     * Genero una stringa CSV con tutte le certificazioni degli operatori indicati, includendo
     * matricola, nome, tipo, date di rilascio e scadenza, ente e stato di validità.
     *
     * @param idOperatori lista degli identificativi degli operatori di cui esportare le certificazioni
     * @return stringa CSV con le certificazioni degli operatori selezionati
     * @throws DatabaseException se si verifica un errore durante la lettura dal database
     * @throws RemoteException   se la chiamata RMI fallisce
     */
    @Override
    public String esportaCertificazioniCsv(List<Integer> idOperatori) throws DatabaseException, RemoteException {
        StringBuilder sb = new StringBuilder();
        sb.append("Matricola,Operatore,Tipo,DataRilascio,DataScadenza,Ente,Valida\n");
        for (int idOp : idOperatori) {
            Optional<Operatore> opOpt = operatoreDAO.findById(idOp);
            if (opOpt.isEmpty()) continue;
            Operatore op = opOpt.get();
            for (Certificazione c : certificazioneDAO.findByOperatore(idOp)) {
                sb.append(csv(op.getMatricola())).append(",")
                  .append(csv(op.getNomeCompleto())).append(",")
                  .append(c.getTipo().name()).append(",")
                  .append(c.getDataRilascio()).append(",")
                  .append(c.getDataScadenza() != null ? c.getDataScadenza() : "").append(",")
                  .append(csv(c.getEnte())).append(",")
                  .append(c.isValida() ? "Si" : "Scaduta").append("\n");
            }
        }
        auditLog.registra(TipoAuditLog.EXPORT, "CERTIFICAZIONI_CSV", null,
                "Export CSV certificazioni: " + idOperatori.size() + " operatori");
        return sb.toString();
    }

    /**
     * Rimuovo gli spazi iniziali e finali dalla stringa, restituendo una stringa vuota se il
     * valore in ingresso è {@code null}.
     *
     * @param s stringa da cui rimuovere gli spazi
     * @return stringa ripulita, mai {@code null}
     */
    private String trim(String s) { return s == null ? "" : s.trim(); }

    /**
     * Deduco il delimitatore del CSV confrontando la frequenza di punto e virgola e virgola
     * nella prima riga del file.
     *
     * @param riga prima riga del file CSV da analizzare
     * @return il carattere delimitatore rilevato, {@code ';'} o {@code ','}
     */
    private Character deduciDelimitatore(String riga) {
        long puntiVirgola = riga.chars().filter(ch -> ch == ';').count();
        long virgole = riga.chars().filter(ch -> ch == ',').count();
        return puntiVirgola > virgole ? ';' : ',';
    }

    /**
     * Analizzo una riga CSV gestendo correttamente i campi racchiusi tra virgolette doppie
     * e le virgolette doppie escapate al loro interno.
     *
     * @param line      riga CSV da analizzare
     * @param delimiter carattere delimitatore da utilizzare per la separazione dei campi
     * @return lista dei campi estratti dalla riga
     */
    private List<String> parseCsvLine(String line, char delimiter) {
        List<String> campi = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    campo.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == delimiter && !inQuotes) {
                campi.add(campo.toString());
                campo.setLength(0);
            } else {
                campo.append(c);
            }
        }
        campi.add(campo.toString());
        return campi;
    }

    /**
     * Formatto un valore stringa per l'inclusione in un CSV, racchiudendolo tra virgolette doppie
     * se contiene una virgola ed escapando le virgolette interne.
     *
     * @param s valore da formattare, può essere {@code null}
     * @return stringa formattata per il CSV, mai {@code null}
     */
    private String csv(String s) {
        if (s == null) return "";
        return s.contains(",") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }
}
