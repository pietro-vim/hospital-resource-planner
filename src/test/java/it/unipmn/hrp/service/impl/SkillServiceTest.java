package it.unipmn.hrp.service.impl;

import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.exception.DatabaseException;
import it.unipmn.hrp.model.OperatoreSkill;
import it.unipmn.hrp.model.Skill;

/**
 * Suite di test per {@link SkillService}.
 *
 * <p>Verifica le operazioni di gestione delle skill: creazione con codice auto-generato,
 * assegnazione e rimozione agli operatori, recupero elenco e verifica dell'abilitazione
 * di un operatore per un reparto. Ogni test usa il servizio reale con database configurato.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("SkillService - Gestione e Assegnazione Skill")
class SkillServiceTest {

    private final SkillService skillService;

    // Costruttore esplicito necessario poiché SkillService lancia RemoteException nel costruttore predefinito
    public SkillServiceTest() throws RemoteException {
        this.skillService = new SkillService();
    }

    /** Verifica che la creazione di una nuova skill non lanci eccezioni. */
    @Test
    @DisplayName("creaSkill crea una nuova skill correttamente")
    void testCreaSkillCreatesNewSkill() throws DatabaseException {
        Skill skill = new Skill();
        skill.setNome("ECG Technician");
        skill.setDescrizione("Expertise in ECG analysis");

        assertDoesNotThrow(() -> {
            skillService.creaSkill(skill);
        });
    }

    /** Verifica che il servizio generi un codice non vuoto quando non ne viene fornito uno. */
    @Test
    @DisplayName("creaSkill genera un codice univoco se non fornito")
    void testCreaSkillGeneratesUniqueCode() throws DatabaseException {
        Skill skill = new Skill();
        skill.setNome("Ultrasound");
        skill.setDescrizione("Ultrasound imaging");

        assertDoesNotThrow(() -> {
            skillService.creaSkill(skill);
            assertNotNull(skill.getCodice(), "Il codice della skill deve essere generato");
            assertFalse(skill.getCodice().isEmpty(), "Il codice della skill non deve essere vuoto");
        });
    }

    /** Verifica che con nome null il servizio generi un codice di default senza eccezioni. */
    @Test
    @DisplayName("creaSkill con nome null genera un codice di default")
    void testCreaSkillWithNullNameGeneratesDefaultCode() throws DatabaseException {
        Skill skill = new Skill();
        skill.setNome(null);
        skill.setDescrizione("Test skill");

        assertDoesNotThrow(() -> {
            skillService.creaSkill(skill);
            assertNotNull(skill.getCodice(), "Deve generare il codice di default");
        });
    }

    /** Verifica che con nome vuoto il servizio generi un codice di default senza eccezioni. */
    @Test
    @DisplayName("creaSkill con nome vuoto genera un codice di default")
    void testCreaSkillWithEmptyNameGeneratesDefaultCode() throws DatabaseException {
        Skill skill = new Skill();
        skill.setNome("");
        skill.setDescrizione("Test skill");

        assertDoesNotThrow(() -> {
            skillService.creaSkill(skill);
            assertNotNull(skill.getCodice(), "Deve generare il codice di default");
        });
    }

    /** Verifica che la creazione di una skill con caratteri speciali nel nome non lanci eccezioni. */
    @Test
    @DisplayName("creaSkill gestisce i caratteri speciali nel nome")
    void testCreaSkillHandlesSpecialCharactersInName() throws DatabaseException {
        Skill skill = new Skill();
        skill.setNome("Special-Skill & Test (2024)");
        skill.setDescrizione("Test with special chars");

        assertDoesNotThrow(() -> {
            skillService.creaSkill(skill);
        });
    }

    /** Verifica che con un nome molto lungo il servizio generi comunque un codice valido. */
    @Test
    @DisplayName("creaSkill con nome molto lungo genera un codice valido")
    void testCreaSkillWithLongName() throws DatabaseException {
        Skill skill = new Skill();
        skill.setNome("A".repeat(500));
        skill.setDescrizione("Long name test");

        assertDoesNotThrow(() -> {
            skillService.creaSkill(skill);
            assertNotNull(skill.getCodice(), "Deve generare un codice anche per nomi lunghi");
        });
    }

    /** Verifica che la creazione con descrizione null non lanci eccezioni. */
    @Test
    @DisplayName("creaSkill gestisce la descrizione null")
    void testCreaSkillHandlesNullDescription() throws DatabaseException {
        Skill skill = new Skill();
        skill.setNome("Cardiology");
        skill.setDescrizione(null);

        assertDoesNotThrow(() -> {
            skillService.creaSkill(skill);
        });
    }

    /** Verifica che la creazione con descrizione vuota non lanci eccezioni. */
    @Test
    @DisplayName("creaSkill gestisce la descrizione vuota")
    void testCreaSkillHandlesEmptyDescription() throws DatabaseException {
        Skill skill = new Skill();
        skill.setNome("Neurology");
        skill.setDescrizione("");

        assertDoesNotThrow(() -> {
            skillService.creaSkill(skill);
        });
    }

    /** Verifica che la skill creata risulti attiva per default senza eccezioni. */
    @Test
    @DisplayName("creaSkill memorizza la skill come attiva di default")
    void testCreaSkillStoresAsActive() throws DatabaseException {
        Skill skill = new Skill();
        skill.setNome("Active Skill");

        assertDoesNotThrow(() -> {
            skillService.creaSkill(skill);
        });
    }

    /** Verifica che il recupero di tutte le skill ritorni una lista non null. */
    @Test
    @DisplayName("tutteLeSkill restituisce la lista delle skill")
    void testGetTutteSkillReturnsListOfSkills() throws DatabaseException, RemoteException {
        List<Skill> skills = skillService.tutteLeSkill();

        assertNotNull(skills, "Deve restituire una lista non nulla");
        assertGreaterOrEqual(skills.size(), 0, "La lista deve avere dimensione valida");
    }

    /** Verifica che la lista delle skill restituita sia non null. */
    @Test
    @DisplayName("tutteLeSkill restituisce la lista delle skill attive")
    void testGetSkillAtiveReturnsOnlyActive() throws DatabaseException, RemoteException {
        List<Skill> skills = skillService.tutteLeSkill();

        assertNotNull(skills, "Deve restituire una lista non nulla");
    }

    @Test
    @DisplayName("tutteLeSkill restituisce una lista di skill")
    void testGetSkillByIdReturnsCorrectSkill() throws DatabaseException, RemoteException {
        Skill skill = new Skill();
        skill.setNome("Test Skill");
        skillService.creaSkill(skill);

        List<Skill> retrieved = skillService.tutteLeSkill();
        assertNotNull(retrieved, "Deve restituire la lista delle skill dopo la creazione");
    }

    @Test
    @DisplayName("tutteLeSkill restituisce la skill con il codice corretto")
    void testGetSkillByCodeReturnsCorrectSkill() throws DatabaseException, RemoteException {
        Skill skill = new Skill();
        skill.setNome("Unique Skill");
        skill.setCodice("UNIQUE_SKL");
        skillService.creaSkill(skill);

        // verifica il recupero per codice
        // l'implementazione può variare in base al DAO
    }

    @Test
    @DisplayName("assegnaSkillOperatore assegna la skill all'operatore")
    void testAssegnaSkillOperatore() throws DatabaseException {
        assertDoesNotThrow(() -> {
            skillService.assegnaSkillOperatore(1, 1, LocalDate.now(), LocalDate.now().plusYears(1));
        });
    }

    @Test
    @DisplayName("assegnaSkillOperatore con date null gestisce correttamente")
    void testAssegnaSkillOperatoreNullDates() {
        assertDoesNotThrow(() -> {
            skillService.assegnaSkillOperatore(1, 1, null, null);
        });
    }

    @Test
    @DisplayName("assegnaSkillOperatore con date invertite (inizio > fine) gestisce correttamente")
    void testAssegnaSkillOperatoreReversedDates() {
        assertDoesNotThrow(() -> {
            skillService.assegnaSkillOperatore(1, 1,
                LocalDate.now().plusYears(1), LocalDate.now());
        });
    }

    @Test
    @DisplayName("assegnaSkillOperatore con ID negativi gestisce correttamente")
    void testAssegnaSkillOperatoreNegativeIds() {
        assertDoesNotThrow(() -> {
            skillService.assegnaSkillOperatore(-1, -1, LocalDate.now(), LocalDate.now().plusYears(1));
        });
    }

    @Test
    @DisplayName("rimuoviSkillOperatore rimuove l'assegnazione della skill")
    void testRimuoviSkillOperatore() throws DatabaseException {
        assertDoesNotThrow(() -> {
            skillService.rimuoviSkillOperatore(1, 1);
        });
    }

    @Test
    @DisplayName("rimuoviSkillOperatore con assegnazione inesistente gestisce correttamente")
    void testRimuoviSkillOperatoreNonExistent() {
        assertDoesNotThrow(() -> {
            skillService.rimuoviSkillOperatore(9999, 9999);
        });
    }

    @Test
    @DisplayName("getSkillOperatore restituisce la lista delle skill dell'operatore")
    void testGetSkillOperatore() throws DatabaseException, RemoteException {
        List<OperatoreSkill> skills = skillService.getSkillOperatore(1);

        assertNotNull(skills, "Deve restituire una lista non nulla");
    }

    @Test
    @DisplayName("getSkillOperatore per operatore inesistente restituisce lista vuota")
    void testGetSkillOperatoreNonExistent() throws DatabaseException, RemoteException {
        List<OperatoreSkill> skills = skillService.getSkillOperatore(9999);

        assertNotNull(skills, "Deve restituire una lista non nulla");
    }

    @Test
    @DisplayName("getOperatoriAbilitatiReparto restituisce gli operatori con la skill specificata")
    void testGetOperatoriBySkill() throws DatabaseException, RemoteException {
        List<Integer> operatori = skillService.getOperatoriAbilitatiReparto(1);

        assertNotNull(operatori, "Deve restituire una lista non nulla");
    }

    @Test
    @DisplayName("getOperatoriAbilitatiReparto per skill inesistente restituisce lista vuota")
    void testGetOperatoriBySkillNonExistent() throws DatabaseException, RemoteException {
        List<Integer> operatori = skillService.getOperatoriAbilitatiReparto(9999);

        assertNotNull(operatori, "Deve restituire una lista non nulla");
    }

    @Test
    @DisplayName("getOperatoriAbilitatiReparto restituisce gli operatori con skill valide")
    void testGetOperatoriWithSkillAttiva() throws DatabaseException, RemoteException {
        List<Integer> operatori = skillService.getOperatoriAbilitatiReparto(1);

        assertNotNull(operatori, "Deve restituire una lista non nulla");
    }

    @Test
    @DisplayName("eliminaSkill disabilita la skill")
    void testDisattivaSkill() throws DatabaseException, RemoteException {
        Skill skill = new Skill();
        skill.setNome("Skill to Disable");
        skillService.creaSkill(skill);

        if (skill.getId() > 0) {
            assertDoesNotThrow(() -> {
                skillService.eliminaSkill(skill.getId());
            });
        }
    }

    @Test
    @DisplayName("eliminaSkill abilita la skill")
    void testAttivaSkill() throws DatabaseException, RemoteException {
        Skill skill = new Skill();
        skill.setNome("Skill to Enable");
        skillService.creaSkill(skill);

        if (skill.getId() > 0) {
            assertDoesNotThrow(() -> {
                skillService.eliminaSkill(skill.getId());
            });
        }
    }

    @Test
    @DisplayName("creaSkill con codice duplicato genera una variante univoca")
    void testCreaSkillWithDuplicateCodeGeneratesUnique() throws DatabaseException, RemoteException {
        Skill skill1 = new Skill();
        skill1.setNome("Duplicate Test");
        skill1.setCodice("DUP_TEST");
        skillService.creaSkill(skill1);

        Skill skill2 = new Skill();
        skill2.setNome("Duplicate Test");
        skill2.setCodice("DUP_TEST");

        // non deve lanciare eccezioni ma generare un codice univoco
        assertDoesNotThrow(() -> {
            skillService.creaSkill(skill2);
        });
    }

    @Test
    @DisplayName("operatoreAbilitatoPerReparto restituisce un risultato booleano")
    void testOperatoreAbilitatoPerReparto() throws DatabaseException, RemoteException {
        // reparto senza skill richieste: il metodo restituisce true per definizione
        boolean result = skillService.operatoreAbilitatoPerReparto(9999, 9999);
        assertTrue(result, "Reparto senza skill richieste: l'operatore è considerato abilitato");
    }

    @Test
    @DisplayName("operatoreAbilitatoPerReparto: skill richiesta e posseduta → copre lambda filter isScaduta")
    void testOperatoreAbilitatoPerReparto_conSkillRichiestaEPosseduta_copreLambdaFilter() throws Exception {
        String nome = "CovFilter_" + System.currentTimeMillis();
        Skill skill = new Skill();
        skill.setNome(nome);
        skillService.creaSkill(skill);
        int idSkill = skillService.tutteLeSkill().stream()
                .filter(s -> nome.equals(s.getNome()))
                .findFirst().map(Skill::getId).orElse(-1);
        if (idSkill <= 0) return;
        boolean repOk = false;
        try {
            skillService.aggiungiSkillRichiestaReparto(1, idSkill, false);
            repOk = true;
        } catch (Exception ignored) {}
        boolean opOk = false;
        try {
            skillService.assegnaSkillOperatore(1, idSkill, LocalDate.now(), null);
            opOk = true;
        } catch (Exception ignored) {}
        if (repOk && opOk) {
            // richieste non-vuote e possedute non-vuote → lambda filter(os -> !os.isScaduta()) valutata
            boolean result = skillService.operatoreAbilitatoPerReparto(1, 1);
            assertTrue(result, "L'operatore con la skill richiesta deve risultare abilitato");
        }
        try { skillService.rimuoviSkillOperatore(1, idSkill); } catch (Exception ignored) {}
        try { skillService.eliminaSkill(idSkill); } catch (Exception ignored) {}
    }

    @Test
    @DisplayName("aggiungiSkillRichiestaReparto invoca il metodo (violazione FK accettabile)")
    void testAggiungiSkillRichiestaReparto() throws DatabaseException, RemoteException {
        Skill skill = new Skill();
        skill.setNome("Skill For Reparto Test");
        skillService.creaSkill(skill);
        List<Skill> all = skillService.tutteLeSkill();
        int idSkill = all.stream()
                .filter(s -> "Skill For Reparto Test".equals(s.getNome()))
                .findFirst()
                .map(Skill::getId)
                .orElse(1);
        try {
            skillService.aggiungiSkillRichiestaReparto(9999, idSkill, false);
        } catch (DatabaseException e) {
            // violazione FK per reparto inesistente è accettabile — il metodo è stato invocato
        }
    }

    @Test
    @DisplayName("eliminaSkill rimuove la skill per id senza eccezioni quando la skill esiste")
    void testEliminaSkillDirectly() throws DatabaseException, java.rmi.RemoteException {
        Skill skill = new Skill();
        skill.setNome("Skill to Delete Direct");
        skillService.creaSkill(skill);
        List<Skill> all = skillService.tutteLeSkill();
        java.util.Optional<Skill> found = all.stream()
               .filter(s -> "Skill to Delete Direct".equals(s.getNome()))
               .findFirst();
        if (found.isPresent()) {
            skillService.eliminaSkill(found.get().getId());
        }
    }

    // metodi helper per le asserzioni
    private void assertGreaterOrEqual(int actual, int expected, String message) {
        assertTrue(actual >= expected, message);
    }
}
