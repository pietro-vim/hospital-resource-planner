package it.unipmn.hrp.client;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

import it.unipmn.hrp.service.interfaces.IAuditLogService;
import it.unipmn.hrp.service.interfaces.IAutenticazioneService;
import it.unipmn.hrp.service.interfaces.IBackupService;
import it.unipmn.hrp.service.interfaces.IGestioneAnagraficaService;
import it.unipmn.hrp.service.interfaces.IGestioneRichiesteService;
import it.unipmn.hrp.service.interfaces.IGestioneTurniService;
import it.unipmn.hrp.service.interfaces.IGestioneUtentiAvanzataService;
import it.unipmn.hrp.service.interfaces.IImportExportService;
import it.unipmn.hrp.service.interfaces.IKpiService;
import it.unipmn.hrp.service.interfaces.IMonitoraggioService;
import it.unipmn.hrp.service.interfaces.INotificaService;
import it.unipmn.hrp.service.interfaces.IPianificazioneOttimizzataService;
import it.unipmn.hrp.service.interfaces.IRepartoService;
import it.unipmn.hrp.service.interfaces.ISkillService;
import it.unipmn.hrp.service.interfaces.IStatisticheService;
import it.unipmn.hrp.service.interfaces.IValidazioneTurniService;

/**
 * Punto di accesso lato client a tutti i servizi RMI esposti da {@link it.unipmn.hrp.server.HRPServer}.
 * Mi connetto al registry RMI all'avvio dell'applicazione tramite {@link #connect()} e poi fornisco
 * metodi statici per ottenere il riferimento remoto a ciascun service (es. {@link #getGestioneTurniService()}).
 * I controller JavaFX mi usano per invocare la logica di business senza conoscere l'implementazione concreta.
 *
 * @author Pietro Mezzatesta
 */
public class ServiceLocator {
    /** Host del server RMI (localhost per la configurazione di default). */
    public static final String SERVER_HOST = "localhost";
    /** Porta del registry RMI (1099 per la configurazione di default). */
    public static final int SERVER_PORT = 1099;

    private static Registry registry;

    /**
     * Stabilisce la connessione al registry RMI, verificando che il server sia effettivamente raggiungibile.
     */
    public static void connect() throws Exception {
        registry = LocateRegistry.getRegistry(SERVER_HOST, SERVER_PORT);
        registry.list(); // forces actual TCP connection — throws ConnectException if server is down
    }

    public static IAuditLogService getAuditLogService() throws Exception {
        return (IAuditLogService) registry.lookup("AuditLogService");
    }

    public static IAutenticazioneService getAutenticazioneService() throws Exception {
        return (IAutenticazioneService) registry.lookup("AutenticazioneService");
    }

    public static IBackupService getBackupService() throws Exception {
        return (IBackupService) registry.lookup("BackupService");
    }

    public static IGestioneAnagraficaService getGestioneAnagraficaService() throws Exception {
        return (IGestioneAnagraficaService) registry.lookup("GestioneAnagraficaService");
    }

    public static IGestioneRichiesteService getGestioneRichiesteService() throws Exception {
        return (IGestioneRichiesteService) registry.lookup("GestioneRichiesteService");
    }

    public static IGestioneTurniService getGestioneTurniService() throws Exception {
        return (IGestioneTurniService) registry.lookup("GestioneTurniService");
    }

    public static IGestioneUtentiAvanzataService getGestioneUtentiAvanzataService() throws Exception {
        return (IGestioneUtentiAvanzataService) registry.lookup("GestioneUtentiAvanzataService");
    }

    public static IImportExportService getImportExportService() throws Exception {
        return (IImportExportService) registry.lookup("ImportExportService");
    }

    public static IKpiService getKpiService() throws Exception {
        return (IKpiService) registry.lookup("KpiService");
    }

    public static IMonitoraggioService getMonitoraggioService() throws Exception {
        return (IMonitoraggioService) registry.lookup("MonitoraggioService");
    }

    public static INotificaService getNotificaService() throws Exception {
        return (INotificaService) registry.lookup("NotificaService");
    }

    public static IPianificazioneOttimizzataService getPianificazioneOttimizzataService() throws Exception {
        return (IPianificazioneOttimizzataService) registry.lookup("PianificazioneOttimizzataService");
    }

    public static IRepartoService getRepartoService() throws Exception {
        return (IRepartoService) registry.lookup("RepartoService");
    }

    public static ISkillService getSkillService() throws Exception {
        return (ISkillService) registry.lookup("SkillService");
    }

    public static IStatisticheService getStatisticheService() throws Exception {
        return (IStatisticheService) registry.lookup("StatisticheService");
    }

    public static IValidazioneTurniService getValidazioneTurniService() throws Exception {
        return (IValidazioneTurniService) registry.lookup("ValidazioneTurniService");
    }
}
