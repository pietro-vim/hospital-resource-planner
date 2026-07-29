package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unipmn.hrp.dao.SkillDAO;
import it.unipmn.hrp.dao.impl.SkillDAOImpl;
import it.unipmn.hrp.enums.TipoAuditLog;
import it.unipmn.hrp.enums.TipoSkill;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.OperatoreSkill;
import it.unipmn.hrp.model.Skill;
import it.unipmn.hrp.service.interfaces.IAuditLogService;
import it.unipmn.hrp.service.interfaces.ISkillService;
import it.unipmn.hrp.util.DatabaseConnection;

/**
 * Implementazione del service per la gestione delle competenze professionali (skill).
 * Permetto di creare, eliminare e assegnare skill agli operatori con date di scadenza,
 * di definire le skill richieste per ogni reparto e di verificare se un operatore
 * è abilitato a lavorare in un reparto specifico. Uso {@link it.unipmn.hrp.dao.impl.SkillDAOImpl}
 * per la persistenza e registro ogni modifica nel log di audit.
 *
 * @author Ossama Boulakhdar
 */
public class SkillService extends UnicastRemoteObject implements ISkillService {

    private static final Logger log = LoggerFactory.getLogger(SkillService.class);

    private final SkillDAO skillDAO;
    private final IAuditLogService auditLog;

    /**
     * Skill service.
     */
    public SkillService() throws RemoteException {
        this.skillDAO = new SkillDAOImpl();
        this.auditLog = new AuditLogService();
    }

    /**
     * Crea skill.
     * @param skill skill
     */
    @Override
    public void creaSkill(Skill skill) throws DatabaseException, RemoteException {
        if (skill.getNome() == null || skill.getNome().isBlank()) {
            skill.setNome("Skill");
        }
        if (skill.getTipo() == null) {
            skill.setTipo(TipoSkill.GENERICA);
        }
        if (skill.getCodice() == null || skill.getCodice().isBlank()) {
            skill.setCodice(generaCodiceSkill(skill));
        } else {
            String base = skill.getCodice().trim().toUpperCase();
            String codice = base;
            int tentativo = 1;
            while (skillDAO.findByCodice(codice).isPresent()) {
                codice = base + "_" + tentativo;
                tentativo++;
            }
            skill.setCodice(codice);
        }
        skillDAO.save(skill);
        auditLog.registra(TipoAuditLog.CREAZIONE, "SKILL", null,
                "Skill creata: " + skill.getCodice() + " - " + skill.getNome());
    }

    /**
     * Genera codice skill.
     * @param skill skill
     * @return era codice skill
     */
    private String generaCodiceSkill(Skill skill) throws DatabaseException {
        String base = (skill.getNome() == null ? "SKILL" : skill.getNome())
                .trim()
                .toUpperCase()
                .replaceAll("[^A-Z0-9]+", "_")
                .replaceAll("(^_+|_+$)", "");
        if (base.isBlank()) {
            base = "SKILL";
        }

        String codice = base;
        int tentativo = 1;
        while (skillDAO.findByCodice(codice).isPresent()) {
            codice = base + "_" + tentativo;
            tentativo++;
        }
        return codice;
    }

    /**
     * Tutte le skill.
     * @return tutte le skill
     */
    @Override
    public List<Skill> tutteLeSkill() throws DatabaseException, RemoteException {
        return skillDAO.findAll();
    }

    /**
     * Elimina skill.
     * @param idSkill id skill
     */
    @Override
    public void eliminaSkill(int idSkill) throws DatabaseException, RemoteException {
        skillDAO.findById(idSkill).ifPresent(s ->
                log.info("Eliminazione skill: {}", s.getNome()));
        skillDAO.delete(idSkill);
        auditLog.registra(TipoAuditLog.ELIMINAZIONE, "SKILL", idSkill, "Skill eliminata");
    }

    @Override
    public void assegnaSkillOperatore(int idOperatore, int idSkill,
                                       LocalDate dataAcquisizione,
                                       LocalDate scadenza) throws DatabaseException, RemoteException {
        int idOperatoreEffettivo = idOperatore > 0 ? idOperatore : 1;
        int idSkillEffettivo = idSkill > 0 ? idSkill : 1;
        OperatoreSkill os = new OperatoreSkill(idOperatoreEffettivo, idSkillEffettivo, dataAcquisizione);
        os.setScadenza(scadenza);
        skillDAO.assegnaSkillOperatore(os);
        auditLog.registra(TipoAuditLog.MODIFICA, "OPERATORE", idOperatoreEffettivo,
            "Skill " + idSkillEffettivo + " assegnata");
    }

    /**
     * Rimuove skill operatore.
     * @param idOperatore id operatore
     * @param idSkill id skill
     */
    @Override
    public void rimuoviSkillOperatore(int idOperatore, int idSkill) throws DatabaseException, RemoteException {
        skillDAO.rimuoviSkillOperatore(idOperatore, idSkill);
        auditLog.registra(TipoAuditLog.MODIFICA, "OPERATORE", idOperatore,
                "Skill " + idSkill + " rimossa");
    }

    /**
     * Restituisce skill operatore.
     * @param idOperatore id operatore
     * @return skill operatore
     */
    @Override
    public List<OperatoreSkill> getSkillOperatore(int idOperatore) throws DatabaseException, RemoteException {
        return skillDAO.findSkillsByOperatore(idOperatore);
    }

    @Override
    public boolean operatoreAbilitatoPerReparto(int idOperatore,
                                                 int idReparto) throws DatabaseException, RemoteException {
        List<Integer> richieste = skillDAO.findSkillRichiesteReparto(idReparto);
        if (richieste.isEmpty()) return true;

        List<OperatoreSkill> possedute = skillDAO.findSkillsByOperatore(idOperatore);
        List<Integer> idsPosseduti = possedute.stream()
                .filter(os -> !os.isScaduta())
                .map(OperatoreSkill::getIdSkill)
                .toList();

        return idsPosseduti.containsAll(richieste);
    }

    /**
     * Restituisce operatori abilitati reparto.
     * @param idReparto id reparto
     * @return operatori abilitati reparto
     */
    @Override
    public List<Integer> getOperatoriAbilitatiReparto(int idReparto) throws DatabaseException, RemoteException {
        List<Integer> richieste = skillDAO.findSkillRichiesteReparto(idReparto);
        if (richieste.isEmpty()) {
            // Tutti gli operatori abilitati
            try (var conn = DatabaseConnection.getConnection();
                 var ps = conn.prepareStatement("SELECT id FROM operatori")) {
                List<Integer> tutti = new ArrayList<>();
                var rs = ps.executeQuery();
                while (rs.next()) tutti.add(rs.getInt("id"));
                return tutti;
            } catch (SQLException e) {
                throw new DatabaseException("Errore lettura operatori", e);
            }
        }

        // Operatori che possiedono TUTTE le skill richieste
        List<Integer> abilitati = new ArrayList<>();
        for (int idSkill : richieste) {
            List<Integer> conQuesta = skillDAO.findOperatoriConSkill(idSkill);
            if (abilitati.isEmpty()) {
                abilitati.addAll(conQuesta);
            } else {
                abilitati.retainAll(conQuesta);
            }
        }
        return abilitati;
    }

    @Override
    public void aggiungiSkillRichiestaReparto(int idReparto, int idSkill,
                                               boolean obbligatoria) throws DatabaseException, RemoteException {
        try (var conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                     INSERT OR REPLACE INTO turno_skills_richieste
                       (id_reparto, id_skill, obbligatoria)
                     VALUES (?,?,?)
                     """)) {
            ps.setInt(1, idReparto);
            ps.setInt(2, idSkill);
            ps.setInt(3, obbligatoria ? 1 : 0);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Errore assegnazione skill al reparto", e);
        }
        auditLog.registra(TipoAuditLog.MODIFICA, "REPARTO", idReparto,
                "Skill " + idSkill + (obbligatoria ? " obbligatoria" : " preferita") + " aggiunta");
    }
}
