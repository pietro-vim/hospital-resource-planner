package it.unipmn.hrp.validation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.model.Turno;

/**
 * Verifica il comportamento della classe {@link RegolaNottiBMensili}, che emette un avviso
 * gestionale quando il numero di turni notturni mensili supera il limite previsto dal CCNL
 * Sanità (default 8 notti al mese). La regola non blocca mai l'assegnazione ({@code isValido}
 * rimane {@code true}): il superamento genera solo un messaggio di avviso.
 * I test operano interamente in memoria senza alcun database reale.
 *
 * @author Pietro Mezzatesta
 */
@DisplayName("RegolaNottiBMensili – limite turni notturni mensili")
class RegolaNottiBMensiliTest {

    private RegolaNottiBMensili regola;
    private static final LocalDate GIUGNO_2026 = LocalDate.of(2026, 6, 15);

    /**
     * Inizializza una nuova istanza della regola prima di ogni test.
     */
    @BeforeEach
    void setUp() {
        regola = new RegolaNottiBMensili();
    }

    /**
     * Verifica che un turno MATTINO non sia soggetto al limite di notti mensili
     * e che la regola restituisca OK senza alcun avviso.
     */
    @Test
    @DisplayName("turno MATTINO → OK (regola non applicabile)")
    void mattino_nonApplicabile_ritornOk() {
        Turno turno = turno(GIUGNO_2026, TipoTurno.MATTINO);
        ValidationResult result = regola.valida(turno, List.of());
        assertTrue(result.isValido());
        assertTrue(result.getMessaggi().isEmpty());
    }

    /**
     * Verifica che un turno POMERIGGIO non sia soggetto al limite di notti mensili
     * e che la regola restituisca OK senza alcun avviso.
     */
    @Test
    @DisplayName("turno POMERIGGIO → OK (regola non applicabile)")
    void pomeriggio_nonApplicabile_ritornaOk() {
        Turno turno = turno(GIUGNO_2026, TipoTurno.POMERIGGIO);
        ValidationResult result = regola.valida(turno, List.of());
        assertTrue(result.isValido());
        assertTrue(result.getMessaggi().isEmpty());
    }

    /**
     * Verifica che la prima notte del mese (0 notti esistenti) non superi il limite
     * e restituisca OK senza avvisi.
     */
    @Test
    @DisplayName("prima NOTTE del mese (0 esistenti) → OK")
    void primaNotte_nessunaEsistente_ritornaOk() {
        Turno turno = turno(GIUGNO_2026, TipoTurno.NOTTE);
        ValidationResult result = regola.valida(turno, List.of());
        assertTrue(result.isValido());
        assertTrue(result.getMessaggi().isEmpty());
    }

    /**
     * Verifica che con 7 notti già presenti nel mese, l'aggiunta di una ottava notte
     * raggiunga esattamente il limite (8) e restituisca OK senza avvisi.
     */
    @Test
    @DisplayName("7 notti esistenti + 1 proposta = 8 (al limite) → OK")
    void setteNottiEsistenti_ottavaSulLimite_ritornaOk() {
        List<Turno> esistenti = nottiFisseMese(7, GIUGNO_2026);
        Turno proposta = turno(GIUGNO_2026.plusDays(14), TipoTurno.NOTTE);
        ValidationResult result = regola.valida(proposta, esistenti);
        assertTrue(result.isValido());
        assertTrue(result.getMessaggi().isEmpty());
    }

    /**
     * Verifica che con 8 notti già presenti nel mese, l'aggiunta di una nona notte
     * superi il limite CCNL e generi un avviso; la validazione rimane comunque {@code true}
     * poiché si tratta di un avviso gestionale e non di una violazione bloccante.
     */
    @Test
    @DisplayName("8 notti esistenti + 1 proposta = 9 (oltre limite) → AVVISO (valido=true)")
    void ottoNottiEsistenti_nonaOltreLimite_ritornaAvviso() {
        List<Turno> esistenti = nottiFisseMese(8, GIUGNO_2026);
        Turno proposta = turno(GIUGNO_2026.plusDays(14), TipoTurno.NOTTE);
        ValidationResult result = regola.valida(proposta, esistenti);
        assertTrue(result.isValido(), "AVVISO non blocca l'assegnazione: isValido deve essere true");
        assertFalse(result.getMessaggi().isEmpty(), "Deve esserci almeno un messaggio di avviso");
        assertTrue(result.getMessaggi().get(0).contains("AVVISO"), "Il messaggio deve iniziare con [AVVISO]");
    }

    /**
     * Verifica che le notti di un mese diverso non vengano conteggiate nel totale
     * del mese corrente e che la validazione restituisca OK.
     */
    @Test
    @DisplayName("notti di mese diverso non vengono conteggiate")
    void nottiMeseDiverso_nonConteggiate_ritornaOk() {
        List<Turno> nottimaggio = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            nottimaggio.add(turno(LocalDate.of(2026, 5, i), TipoTurno.NOTTE));
        }
        Turno proposta = turno(GIUGNO_2026, TipoTurno.NOTTE);
        ValidationResult result = regola.valida(proposta, nottimaggio);
        assertTrue(result.isValido());
        assertTrue(result.getMessaggi().isEmpty(), "Notti di maggio non devono impattare il limite di giugno");
    }

    /**
     * Crea un turno di test con data e tipo specificati.
     *
     * @param data la data del turno
     * @param tipo il tipo di turno
     * @return l'istanza {@link Turno} creata
     */
    private static Turno turno(LocalDate data, TipoTurno tipo) {
        return new Turno(0, data, tipo, 1, 1);
    }

    /**
     * Crea una lista di {@code n} turni NOTTE in giorni consecutivi a partire
     * dal primo giorno del mese della data base fornita.
     *
     * @param n il numero di turni notturni da creare
     * @param baseDate la data di riferimento per determinare il mese
     * @return la lista dei turni notturni creati
     */
    private static List<Turno> nottiFisseMese(int n, LocalDate baseDate) {
        List<Turno> lista = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            lista.add(turno(baseDate.withDayOfMonth(i + 1), TipoTurno.NOTTE));
        }
        return lista;
    }
}
