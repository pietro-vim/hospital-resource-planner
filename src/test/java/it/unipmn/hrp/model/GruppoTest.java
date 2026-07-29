package it.unipmn.hrp.model;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.Ruolo;

/**
 * Verifica il comportamento della classe {@link Gruppo}, che rappresenta un gruppo di utenti
 * con un ruolo base comune all'interno del sistema HRP.
 * Testa costruttori, getter/setter e la corretta inizializzazione e sostituzione della lista di utenti
 * tramite unit test puri senza dipendenze esterne.
 *
 * @author Ossama Boulakhdar
 * @author Pietro Mezzatesta
 */
@DisplayName("Gruppo – costruttori, getter/setter e gestione utenti")
class GruppoTest {

    /**
     * Verifica che il costruttore con nome e ruolo imposti correttamente i campi e inizializzi
     * una lista di utenti vuota e non nulla.
     */
    @Test
    @DisplayName("costruttore (nome, ruolo) → campi corretti e lista utenti vuota")
    void costruttoreNomeRuolo_campiCorrettiListaVuota() {
        Gruppo g = new Gruppo("Team Cardiologia", Ruolo.PERSONALE_SANITARIO);
        assertEquals("Team Cardiologia", g.getNome());
        assertEquals(Ruolo.PERSONALE_SANITARIO, g.getRuoloBase());
        assertNotNull(g.getIdUtenti(), "La lista idUtenti deve essere inizializzata");
        assertTrue(g.getIdUtenti().isEmpty(), "La lista utenti deve essere vuota alla creazione");
    }

    /**
     * Verifica che il costruttore no-arg inizializzi la lista degli utenti come lista vuota e non nulla.
     */
    @Test
    @DisplayName("costruttore no-arg → lista utenti inizializzata vuota")
    void costruttoreNoArg_listaUtentiInizializzata() {
        Gruppo g = new Gruppo();
        assertNotNull(g.getIdUtenti());
        assertTrue(g.getIdUtenti().isEmpty());
    }

    /**
     * Verifica che tutti i setter aggiornino correttamente i campi del gruppo e che i getter
     * restituiscano i valori impostati.
     */
    @Test
    @DisplayName("setter e getter → valori aggiornati correttamente")
    void setterGetter_valoriAggiornati() {
        Gruppo g = new Gruppo();
        g.setId(7);
        g.setNome("Team PS");
        g.setDescrizione("Pronto Soccorso");
        g.setRuoloBase(Ruolo.CAPO_REPARTO);
        g.setIdUtenti(List.of(1, 2, 3));

        assertEquals(7, g.getId());
        assertEquals("Team PS", g.getNome());
        assertEquals("Pronto Soccorso", g.getDescrizione());
        assertEquals(Ruolo.CAPO_REPARTO, g.getRuoloBase());
        assertEquals(3, g.getIdUtenti().size());
    }

    /**
     * Verifica che la descrizione sia null per default quando non viene impostata esplicitamente.
     */
    @Test
    @DisplayName("descrizione default è null")
    void descrizioneDefault_null() {
        Gruppo g = new Gruppo("G1", Ruolo.HR);
        assertNull(g.getDescrizione());
    }

    /**
     * Verifica che {@code setIdUtenti()} sostituisca correttamente la lista degli utenti associati al gruppo.
     */
    @Test
    @DisplayName("setIdUtenti con lista → lista correttamente sostituita")
    void setIdUtenti_listaCorretta() {
        Gruppo g = new Gruppo("G", Ruolo.HR);
        g.setIdUtenti(List.of(10, 20, 30));
        assertEquals(List.of(10, 20, 30), g.getIdUtenti());
    }
}
