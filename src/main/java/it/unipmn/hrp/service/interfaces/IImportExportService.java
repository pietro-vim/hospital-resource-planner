package it.unipmn.hrp.service.interfaces;

import java.io.File;
import java.io.IOException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import it.unipmn.hrp.dto.CsvCertificazioneDTO;
import it.unipmn.hrp.dto.CsvOperatoreDTO;
import it.unipmn.hrp.exception.DatabaseException;

/**
 * Interfaccia del servizio per l'importazione e l'esportazione di dati in formato CSV nel sistema HRP.
 * Gestisco l'import di operatori e certificazioni da file CSV con rilevazione automatica del delimitatore,
 * e l'export degli stessi dati in formato CSV pronto per la distribuzione.
 * Viene esposta via RMI ed è invocata dai controller HR; interagisce con OperatoreDAO, CertificazioneDAO
 * e AuditLogService per tracciare ogni operazione di import ed export eseguita.
 *
 * @author Pietro Mezzatesta
 */
public interface IImportExportService extends Remote {

    /**
     * Legge un file CSV di operatori e restituisce una lista di DTO per revisione prima dell'importazione.
     *
     * @param csvFile file CSV da leggere
     * @return lista di DTO con i dati letti dal file
     */
    List<CsvOperatoreDTO> leggiCsvOperatori(File csvFile) throws IOException, RemoteException;

    /**
     * Persiste gli operatori letti dal CSV nel database e restituisce il numero di record inseriti.
     *
     * @param operatori lista di DTO degli operatori da importare
     * @return numero di operatori inseriti con successo
     */
    int importaOperatoriDaCsv(List<CsvOperatoreDTO> operatori) throws DatabaseException, RemoteException;

    /**
     * Esporta tutti gli operatori presenti nel sistema in formato CSV e restituisce la stringa risultante.
     *
     * @return stringa CSV con i dati di tutti gli operatori
     */
    String esportaOperatoriCsv() throws DatabaseException, RemoteException;

    /**
     * Salva il contenuto CSV fornito come stringa nel file di destinazione indicato.
     *
     * @param contenutoCsv stringa con il contenuto CSV da salvare
     * @param destinazione file di destinazione
     */
    void salvaCsvFile(String contenutoCsv, File destinazione) throws IOException, RemoteException;

    /**
     * Legge un file CSV di certificazioni nel formato Matricola,Tipo,DataRilascio,DataScadenza,Ente
     * e restituisce una lista di DTO per revisione prima dell'importazione.
     *
     * @param csvFile file CSV da leggere
     * @return lista di DTO con le certificazioni lette dal file
     */
    List<CsvCertificazioneDTO> leggiCsvCertificazioni(File csvFile) throws IOException, RemoteException;

    /**
     * Persiste le certificazioni importate da CSV, salvando solo le righe il cui operatore
     * è presente nella lista degli identificatori consentiti (passare null per consentire tutti, solo HR).
     *
     * @param lista                  lista di DTO delle certificazioni da importare
     * @param idOperatoriConsentiti  lista degli id operatori autorizzati, oppure null per tutti
     * @return numero di certificazioni inserite con successo
     */
    int importaCertificazioniDaCsv(List<CsvCertificazioneDTO> lista,
                                   List<Integer> idOperatoriConsentiti)
            throws DatabaseException, RemoteException;

    /**
     * Esporta in CSV le certificazioni degli operatori specificati nel formato
     * Matricola,Operatore,Tipo,DataRilascio,DataScadenza,Ente,Valida.
     *
     * @param idOperatori lista degli identificatori degli operatori da esportare
     * @return stringa CSV con le certificazioni degli operatori indicati
     */
    String esportaCertificazioniCsv(List<Integer> idOperatori) throws DatabaseException, RemoteException;
}
