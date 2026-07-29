package it.unipmn.hrp.server;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

import it.unipmn.hrp.service.impl.AuditLogService;
import it.unipmn.hrp.service.impl.AutenticazioneService;
import it.unipmn.hrp.service.impl.BackupService;
import it.unipmn.hrp.service.impl.GestioneAnagraficaService;
import it.unipmn.hrp.service.impl.GestioneRichiesteService;
import it.unipmn.hrp.service.impl.GestioneTurniService;
import it.unipmn.hrp.service.impl.GestioneUtentiAvanzataService;
import it.unipmn.hrp.service.impl.ImportExportService;
import it.unipmn.hrp.service.impl.KpiService;
import it.unipmn.hrp.service.impl.MonitoraggioService;
import it.unipmn.hrp.service.impl.NotificaService;
import it.unipmn.hrp.service.impl.PianificazioneOttimizzataService;
import it.unipmn.hrp.service.impl.RepartoService;
import it.unipmn.hrp.service.impl.SkillService;
import it.unipmn.hrp.service.impl.StatisticheService;
import it.unipmn.hrp.service.impl.ValidazioneTurniService;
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
import it.unipmn.hrp.util.DatabaseConnection;

/**
 * Processo server dell'applicazione HRP che espone tutti i service tramite Java RMI.
 * All'avvio apro la connessione al database SQLite, istanzio tutti i service e li registro
 * nel registry RMI sulla porta 1099. Il client si connette tramite
 * {@link it.unipmn.hrp.client.ServiceLocator} per ottenere i riferimenti remoti.
 * Il server rimane attivo fino a quando l'utente preme INVIO sulla console.
 *
 * @author Ossama Boulakhdar
 */
public class HRPServer {
    /**
     * Avvia il server RMI: connette il database, registra i service e attende l'arresto manuale.
     * @param args argomenti della riga di comando (non utilizzati)
     */
    public static void main(String[] args) {
        try {
            DatabaseConnection.getConnection();
            System.out.println("Database connesso.");

            IAuditLogService auditLogService = new AuditLogService();
            IGestioneUtentiAvanzataService utentiAvanzataService = new GestioneUtentiAvanzataService();
            IAutenticazioneService autenticazioneService = new AutenticazioneService();
            IRepartoService repartoService = new RepartoService();
            ISkillService skillService = new SkillService();
            IValidazioneTurniService validazioneTurniService = new ValidazioneTurniService();
            IGestioneTurniService gestioneTurniService = new GestioneTurniService();
            IGestioneAnagraficaService gestioneAnagraficaService = new GestioneAnagraficaService();
            IGestioneRichiesteService gestioneRichiesteService = new GestioneRichiesteService();
            INotificaService notificaService = new NotificaService();
            IKpiService kpiService = new KpiService();
            IMonitoraggioService monitoraggioService = new MonitoraggioService();
            IPianificazioneOttimizzataService pianificazioneService = new PianificazioneOttimizzataService();
            IImportExportService importExportService = new ImportExportService();
            IBackupService backupService = new BackupService();
            IStatisticheService statisticheService = new StatisticheService();

            Registry registry = LocateRegistry.createRegistry(1099);

            registry.rebind("AuditLogService", auditLogService);
            System.out.println("Registrato AuditLogService");
            registry.rebind("GestioneUtentiAvanzataService", utentiAvanzataService);
            System.out.println("Registrato GestioneUtentiAvanzataService");
            registry.rebind("AutenticazioneService", autenticazioneService);
            System.out.println("Registrato AutenticazioneService");
            registry.rebind("RepartoService", repartoService);
            System.out.println("Registrato RepartoService");
            registry.rebind("SkillService", skillService);
            System.out.println("Registrato SkillService");
            registry.rebind("ValidazioneTurniService", validazioneTurniService);
            System.out.println("Registrato ValidazioneTurniService");
            registry.rebind("GestioneTurniService", gestioneTurniService);
            System.out.println("Registrato GestioneTurniService");
            registry.rebind("GestioneAnagraficaService", gestioneAnagraficaService);
            System.out.println("Registrato GestioneAnagraficaService");
            registry.rebind("GestioneRichiesteService", gestioneRichiesteService);
            System.out.println("Registrato GestioneRichiesteService");
            registry.rebind("NotificaService", notificaService);
            System.out.println("Registrato NotificaService");
            registry.rebind("KpiService", kpiService);
            System.out.println("Registrato KpiService");
            registry.rebind("MonitoraggioService", monitoraggioService);
            System.out.println("Registrato MonitoraggioService");
            registry.rebind("PianificazioneOttimizzataService", pianificazioneService);
            System.out.println("Registrato PianificazioneOttimizzataService");
            registry.rebind("ImportExportService", importExportService);
            System.out.println("Registrato ImportExportService");
            registry.rebind("BackupService", backupService);
            System.out.println("Registrato BackupService");
            registry.rebind("StatisticheService", statisticheService);
            System.out.println("Registrato StatisticheService");

            System.out.println("HRP Server avviato sulla porta 1099");
            System.out.println("Premi INVIO per spegnere il server...");
            System.in.read();
        } catch (Exception e) {
            System.err.println("Errore avvio server: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
