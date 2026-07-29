package it.unipmn.hrp.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Test unitari per il DTO {@link it.unipmn.hrp.dto.KpiRepartoDTO}.
 * Verifica il costruttore con nome reparto, tutti i getter e setter, e i valori predefiniti a zero.
 *
 * @author Ossama Boulakhdar
 */
@DisplayName("KpiRepartoDTO – costruttore, getter e setter")
class KpiRepartoDTOTest {

    @Test
    @DisplayName("costruttore (nomeReparto) → nome impostato, numerici a zero")
    void costruttore_nomeImpostato_numericiAZero() {
        KpiRepartoDTO dto = new KpiRepartoDTO("Cardiologia");
        assertEquals("Cardiologia", dto.getNomeReparto());
        assertEquals(0, dto.getTotaleTurniPianificati());
        assertEquals(0, dto.getTurniScoperti());
        assertEquals(0.0, dto.getPercentualeCopertura(), 0.001);
        assertEquals(0, dto.getOreOrdinarie());
        assertEquals(0, dto.getOreStrordinario());
        assertEquals(0, dto.getTotaleAssenze());
        assertEquals(0, dto.getAssenzeFerie());
        assertEquals(0, dto.getAssenzePermessi());
        assertEquals(0.0, dto.getTassoTurnover(), 0.001);
    }

    @Test
    @DisplayName("setter e getter → tutti i campi aggiornati correttamente")
    void setterGetter_tuttiCampi() {
        KpiRepartoDTO dto = new KpiRepartoDTO("PS");
        dto.setNomeReparto("Pronto Soccorso");
        dto.setTotaleTurniPianificati(90);
        dto.setTurniScoperti(5);
        dto.setPercentualeCopertura(94.4);
        dto.setOreOrdinarie(720);
        dto.setOreStrordinario(48);
        dto.setTotaleAssenze(12);
        dto.setAssenzeFerie(8);
        dto.setAssenzePermessi(4);
        dto.setTassoTurnover(0.05);

        assertEquals("Pronto Soccorso", dto.getNomeReparto());
        assertEquals(90, dto.getTotaleTurniPianificati());
        assertEquals(5, dto.getTurniScoperti());
        assertEquals(94.4, dto.getPercentualeCopertura(), 0.001);
        assertEquals(720, dto.getOreOrdinarie());
        assertEquals(48, dto.getOreStrordinario());
        assertEquals(12, dto.getTotaleAssenze());
        assertEquals(8, dto.getAssenzeFerie());
        assertEquals(4, dto.getAssenzePermessi());
        assertEquals(0.05, dto.getTassoTurnover(), 0.001);
    }

    @Test
    @DisplayName("percentuale copertura 100% → valore corretto")
    void percentualeCopertura_centoPer_valorecCorretto() {
        KpiRepartoDTO dto = new KpiRepartoDTO("CHIR");
        dto.setTotaleTurniPianificati(30);
        dto.setTurniScoperti(0);
        dto.setPercentualeCopertura(100.0);
        assertEquals(100.0, dto.getPercentualeCopertura(), 0.001);
    }

    @Test
    @DisplayName("totaleAssenze = assenzeFerie + assenzePermessi")
    void totaleAssenze_sommaFeriePermessi() {
        KpiRepartoDTO dto = new KpiRepartoDTO("MED");
        dto.setAssenzeFerie(10);
        dto.setAssenzePermessi(3);
        dto.setTotaleAssenze(dto.getAssenzeFerie() + dto.getAssenzePermessi());
        assertEquals(13, dto.getTotaleAssenze());
    }
}
