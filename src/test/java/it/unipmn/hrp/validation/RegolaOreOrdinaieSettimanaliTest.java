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
 * Verifica il comportamento della classe {@link RegolaOreOrdinaieSettimanali}, che emette un
 * avviso quando le ore settimanali superano le 36h ordinarie previste dal CCNL Sanità.
 * La regola non blocca mai l'assegnazione ({@code isValido} è sempre {@code true}):
 * il superamento delle 36h è consentito come straordinario fino al limite assoluto di 48h.
 * I turni hanno i seguenti valori di default: MATTINO=7h, POMERIGGIO=7h, NOTTE=10h.
 * La finestra settimanale è calcolata tramite {@code DateUtils.inizioSettimana/fineSettimana}.
 * I test operano interamente in memoria senza alcun database reale.
 *
 * @author Pietro Mezzatesta
 * @author Ossama Boulakhdar
 */
@DisplayName("RegolaOreOrdinaieSettimanali – avviso >36h settimanali CCNL")
class RegolaOreOrdinaieSettimanaliTest {

    private RegolaOreOrdinaieSettimanali regola;
    /** Lunedì 1 giugno 2026, usato come giorno di riferimento della settimana. */
    private static final LocalDate LUNEDI = LocalDate.of(2026, 6, 1);

    /**
     * Inizializza una nuova istanza della regola prima di ogni test.
     */
    @BeforeEach
    void setUp() {
        regola = new RegolaOreOrdinaieSettimanali();
    }

    /**
     * Verifica che con nessun turno precedente nella settimana un singolo MATTINO (7h)
     * non superi le 36h e restituisca OK senza avvisi.
     */
    @Test
    @DisplayName("primo turno della settimana (7h) → OK")
    void primoTurno_settimanaVuota_ritornaOk() {
        Turno turno = turno(LUNEDI, TipoTurno.MATTINO);
        ValidationResult result = regola.valida(turno, List.of());
        assertTrue(result.isValido());
        assertTrue(result.getMessaggi().isEmpty());
    }

    /**
     * Verifica che con 35h accumulate (5 turni MATTINO) e un sesto MATTINO proposto
     * (42h totali), la regola emetta un avviso ma mantenga {@code isValido=true}
     * e che il messaggio contenga il prefisso {@code [AVVISO]} e il limite di 36h.
     */
    @Test
    @DisplayName("5 turni MATTINO (35h) + 1 MATTINO proposto (42h totali) → AVVISO valido=true")
    void trentacinqueOreEsistenti_seiTurniMattino_avviso() {
        List<Turno> esistenti = turniStessaSettimana(5, TipoTurno.MATTINO, LUNEDI);
        Turno proposta = turno(LUNEDI.plusDays(5), TipoTurno.MATTINO);
        ValidationResult result = regola.valida(proposta, esistenti);
        assertTrue(result.isValido(), "L'avviso non deve bloccare l'assegnazione");
        assertFalse(result.getMessaggi().isEmpty(), "Deve esserci un messaggio di avviso");
        assertTrue(result.getMessaggi().get(0).contains("AVVISO"), "Il messaggio deve contenere [AVVISO]");
        assertTrue(result.getMessaggi().get(0).contains("36"), "Il messaggio deve citare il limite di 36h");
    }

    /**
     * Verifica che 3 turni MATTINO (21h) più un MATTINO proposto (28h totali)
     * rimangano sotto la soglia di 36h e restituiscano OK senza avvisi.
     */
    @Test
    @DisplayName("3 MATTINO (21h) + 1 MATTINO proposto = 28h totali → OK")
    void ventunOreEsistenti_conProposta_sottoSoglia_ritornaOk() {
        List<Turno> esistenti = turniStessaSettimana(3, TipoTurno.MATTINO, LUNEDI);
        Turno proposta = turno(LUNEDI.plusDays(3), TipoTurno.MATTINO);
        ValidationResult result = regola.valida(proposta, esistenti);
        assertTrue(result.isValido());
        assertTrue(result.getMessaggi().isEmpty());
    }

    /**
     * Verifica che i turni della settimana precedente non vengano sommati al totale
     * corrente e che la validazione restituisca OK senza avvisi.
     */
    @Test
    @DisplayName("turni settimana precedente non sommati al totale")
    void turniSettimanaPassata_nonContano() {
        Turno vecchio = turno(LUNEDI.minusWeeks(1), TipoTurno.MATTINO);
        List<Turno> esistenti = new ArrayList<>();
        esistenti.add(vecchio);
        esistenti.addAll(turniStessaSettimana(4, TipoTurno.MATTINO, LUNEDI));

        Turno proposta = turno(LUNEDI.plusDays(4), TipoTurno.MATTINO);
        ValidationResult result = regola.valida(proposta, esistenti);
        // 4 mattino esistenti (28h) + 1 proposto (7h) = 35h ≤ 36 → OK
        assertTrue(result.isValido());
        assertTrue(result.getMessaggi().isEmpty(), "Il turno della scorsa settimana non deve essere sommato");
    }

    /**
     * Verifica che un mix di turni MATTINO e NOTTE con un totale di 31h rimanga
     * sotto la soglia di 36h e restituisca OK senza avvisi.
     */
    @Test
    @DisplayName("mix MATTINO e NOTTE sotto soglia → OK")
    void mixTipiTurno_sottoSoglia_ritornaOk() {
        List<Turno> esistenti = turniStessaSettimana(3, TipoTurno.MATTINO, LUNEDI);
        Turno proposta = turno(LUNEDI.plusDays(3), TipoTurno.NOTTE);
        ValidationResult result = regola.valida(proposta, esistenti);
        // 21 + 10 = 31h ≤ 36 → OK
        assertTrue(result.isValido());
        assertTrue(result.getMessaggi().isEmpty());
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
     * Crea una lista di {@code n} turni dello stesso tipo in giorni consecutivi
     * a partire dalla data di inizio settimana fornita.
     *
     * @param n il numero di turni da creare
     * @param tipo il tipo di turno per tutti i turni creati
     * @param inizioSettimana la data del primo giorno della settimana
     * @return la lista dei turni creati
     */
    private static List<Turno> turniStessaSettimana(int n, TipoTurno tipo, LocalDate inizioSettimana) {
        List<Turno> lista = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            lista.add(turno(inizioSettimana.plusDays(i), tipo));
        }
        return lista;
    }
}
