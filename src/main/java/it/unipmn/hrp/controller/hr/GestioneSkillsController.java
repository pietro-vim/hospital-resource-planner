package it.unipmn.hrp.controller.hr;

import java.time.LocalDate;
import java.util.List;

import it.unipmn.hrp.client.ServiceLocator;
import it.unipmn.hrp.enums.TipoSkill;
import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.Operatore;
import it.unipmn.hrp.model.OperatoreSkill;
import it.unipmn.hrp.model.Skill;
import it.unipmn.hrp.service.interfaces.IGestioneAnagraficaService;
import it.unipmn.hrp.service.interfaces.ISkillService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Gestisco la schermata di amministrazione del catalogo skill e la loro assegnazione agli operatori,
 * accessibile esclusivamente al ruolo HR. Permetto di creare ed eliminare skill dal catalogo
 * e di associare o rimuovere una skill da un singolo operatore con le relative date di acquisizione
 * e scadenza. Interagisco con {@link ISkillService} per le operazioni sulle skill e con
 * {@link IGestioneAnagraficaService} per recuperare l'elenco degli operatori disponibili.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
public class GestioneSkillsController extends HRBaseController {

    private ISkillService              skillService;
    private IGestioneAnagraficaService anagService;

    @FXML private TextField               nomeSkillField;
    @FXML private ComboBox<TipoSkill>     tipoSkillCombo;
    @FXML private TextField               descSkillField;
    @FXML private TableView<Skill>        skillsTable;
    @FXML private TableColumn<Skill, String> colSkillId;
    @FXML private TableColumn<Skill, String> colSkillNome;
    @FXML private TableColumn<Skill, String> colSkillTipo;
    @FXML private TableColumn<Skill, String> colSkillDesc;

    @FXML private ComboBox<Operatore>     operatoreCombo;
    @FXML private DatePicker              dataAcqPicker;
    @FXML private DatePicker              dataScadPicker;
    @FXML private TableView<OperatoreSkill> opSkillsTable;
    @FXML private TableColumn<OperatoreSkill, String> colOpSkillNome;
    @FXML private TableColumn<OperatoreSkill, String> colOpAcq;
    @FXML private TableColumn<OperatoreSkill, String> colOpScad;

    private final ObservableList<Skill>          skills    = FXCollections.observableArrayList();
    private final ObservableList<OperatoreSkill> opSkills  = FXCollections.observableArrayList();

    /**
     * Inizializzo il controller recuperando i servizi tramite {@link ServiceLocator}
     * e configurando le colonne delle tabelle skill e operatore-skill.
     */
    @FXML
    public void initialize() {
        try {
            skillService = ServiceLocator.getSkillService();
            anagService = ServiceLocator.getGestioneAnagraficaService();
        } catch (Exception e) {
            mostraErrore("Errore connessione servizi skill: " + e.getMessage());
            return;
        }
        colSkillId.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colSkillNome.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getNome()));
        colSkillTipo.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getTipo() != null ? d.getValue().getTipo().name() : ""));
        colSkillDesc.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getDescrizione() != null ? d.getValue().getDescrizione() : ""));
        skillsTable.setItems(skills);

        colOpSkillNome.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getNomeSkill()));
        colOpAcq.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getDataAcquisizione() != null
                        ? d.getValue().getDataAcquisizione().toString() : ""));
        colOpScad.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getScadenza() != null
                        ? d.getValue().getScadenza().toString() : ""));
        opSkillsTable.setItems(opSkills);

        tipoSkillCombo.setItems(FXCollections.observableArrayList(TipoSkill.values()));

        operatoreCombo.setOnAction(e -> aggiornaTabellaOpSkill());

        caricaSkills();
        caricaOperatori();
    }

    /**
     * Carica skills.
     */
    private void caricaSkills() {
        try {
            skills.setAll(skillService.tutteLeSkill());
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore caricamento skill: " + e.getMessage());
        }
    }

    /**
     * Carica operatori.
     */
    private void caricaOperatori() {
        try {
            List<Operatore> ops = anagService.getTuttiOperatori();
            operatoreCombo.setItems(FXCollections.observableArrayList(ops));
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore caricamento operatori: " + e.getMessage());
        }
    }

    /**
     * Aggiorna tabella op skill.
     */
    private void aggiornaTabellaOpSkill() {
        Operatore op = operatoreCombo.getValue();
        if (op == null) { opSkills.clear(); return; }
        try {
            opSkills.setAll(skillService.getSkillOperatore(op.getId()));
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore caricamento skill operatore: " + e.getMessage());
        }
    }

    /**
     * Creo una nuova skill nel catalogo leggendo nome, tipo e descrizione dai campi del form.
     *
     * @param event evento JavaFX generato dal pulsante "Aggiungi Skill"
     */
    @FXML
    public void handleAggiungiSkill(ActionEvent event) {
        String nome = nomeSkillField.getText().trim();
        TipoSkill tipo = tipoSkillCombo.getValue();
        if (nome.isEmpty() || tipo == null) { mostraInfo("Nome e tipo sono obbligatori."); return; }
        Skill s = new Skill();
        s.setNome(nome);
        s.setTipo(tipo);
        s.setDescrizione(descSkillField.getText().trim());
        try {
            skillService.creaSkill(s);
            nomeSkillField.clear(); descSkillField.clear();
            caricaSkills();
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore inserimento skill: " + e.getMessage());
        }
    }

    /**
     * Elimino la skill selezionata nella tabella del catalogo.
     *
     * @param event evento JavaFX generato dal pulsante "Elimina Skill"
     */
    @FXML
    public void handleEliminaSkill(ActionEvent event) {
        Skill sel = skillsTable.getSelectionModel().getSelectedItem();
        if (sel == null) { mostraInfo("Seleziona una skill da eliminare."); return; }
        try {
            skillService.eliminaSkill(sel.getId());
            caricaSkills();
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore eliminazione skill: " + e.getMessage());
        }
    }

    /**
     * Assegno all'operatore selezionato la skill evidenziata nella tabella del catalogo,
     * registrando le date di acquisizione e di scadenza opzionali.
     *
     * @param event evento JavaFX generato dal pulsante "Assegna"
     */
    @FXML
    public void handleAssegna(ActionEvent event) {
        Operatore op   = operatoreCombo.getValue();
        Skill     skill = skillsTable.getSelectionModel().getSelectedItem();
        if (op == null || skill == null) { mostraInfo("Seleziona operatore e skill."); return; }
        LocalDate acq  = dataAcqPicker.getValue() != null ? dataAcqPicker.getValue() : LocalDate.now();
        LocalDate scad = dataScadPicker.getValue();
        try {
            skillService.assegnaSkillOperatore(op.getId(), skill.getId(), acq, scad);
            aggiornaTabellaOpSkill();
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore assegnazione skill: " + e.getMessage());
        }
    }

    /**
     * Rimuovo la skill selezionata dalla lista delle competenze dell'operatore corrente.
     *
     * @param event evento JavaFX generato dal pulsante "Rimuovi"
     */
    @FXML
    public void handleRimuovi(ActionEvent event) {
        Operatore     op    = operatoreCombo.getValue();
        OperatoreSkill sel  = opSkillsTable.getSelectionModel().getSelectedItem();
        if (op == null || sel == null) { mostraInfo("Seleziona operatore e skill da rimuovere."); return; }
        try {
            skillService.rimuoviSkillOperatore(op.getId(), sel.getIdSkill());
            aggiornaTabellaOpSkill();
        } catch (DatabaseException | java.rmi.RemoteException e) {
            mostraErrore("Errore rimozione skill: " + e.getMessage());
        }
    }
}
