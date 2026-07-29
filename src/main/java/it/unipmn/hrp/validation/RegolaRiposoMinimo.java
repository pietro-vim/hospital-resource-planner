package it.unipmn.hrp.validation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import it.unipmn.hrp.enums.TipoTurno;
import it.unipmn.hrp.model.Turno;

/**
 * Implemento la regola che garantisce almeno 11 ore di riposo ininterrotto tra due turni
 * consecutivi assegnati allo stesso operatore, come imposto dal D.Lgs 66/2003.
 * Esisto per tutelare la salute del personale sanitario e per mantenere la conformità
 * legale del piano turni generato dal sistema HRP.
 * Calcolo gli orari di inizio e fine di ciascun turno in base al tipo (MATTINO, POMERIGGIO,
 * NOTTE) e verifico che la distanza temporale tra ogni coppia di turni rispetti la soglia minima.
 *
 * @author Ossama Boulakhdar
 */
public class RegolaRiposoMinimo implements RegolaValidazione {

    private static final int ORE_RIPOSO_MINIMO = 11;

    /**
     * Verifico che tra il turno proposto e ciascuno dei turni esistenti vi siano almeno
     * 11 ore di riposo, restituendo un errore descrittivo se il vincolo non è rispettato.
     *
     * @param turno           turno che si vuole assegnare all'operatore
     * @param turniEsistenti  turni già assegnati all'operatore da confrontare con il nuovo
     * @return risultato con errore se il riposo minimo non viene rispettato, altrimenti OK
     */
    @Override
    public ValidationResult valida(Turno turno, List<Turno> turniEsistenti) {
        if (turno.getTipo() == TipoTurno.RIPOSO) {
            return ValidationResult.ok();
        }

        LocalDateTime inizioNuovo = inizioTurno(turno.getData(), turno.getTipo());
        LocalDateTime fineNuovo = fineTurno(turno.getData(), turno.getTipo());

        for (Turno esistente : turniEsistenti) {
            if (esistente.getTipo() == TipoTurno.RIPOSO) {
                continue;
            }

            LocalDateTime inizioEsistente = inizioTurno(esistente.getData(), esistente.getTipo());
            LocalDateTime fineEsistente = fineTurno(esistente.getData(), esistente.getTipo());

            if (!fineEsistente.isAfter(inizioNuovo)) {
                long oreRiposo = java.time.temporal.ChronoUnit.HOURS.between(fineEsistente, inizioNuovo);
                if (oreRiposo < ORE_RIPOSO_MINIMO) {
                    return ValidationResult.errore(
                        "Riposo insufficiente: tra " + esistente.getTipo() + " del " + esistente.getData()
                                + " e " + turno.getTipo() + " del " + turno.getData()
                                + " servono almeno " + ORE_RIPOSO_MINIMO + " ore.");
                }
            }

            if (!fineNuovo.isAfter(inizioEsistente)) {
                long oreRiposo = java.time.temporal.ChronoUnit.HOURS.between(fineNuovo, inizioEsistente);
                if (oreRiposo < ORE_RIPOSO_MINIMO) {
                    return ValidationResult.errore(
                        "Riposo insufficiente: tra " + turno.getTipo() + " del " + turno.getData()
                                + " e " + esistente.getTipo() + " del " + esistente.getData()
                                + " servono almeno " + ORE_RIPOSO_MINIMO + " ore.");
                }
            }
        }
        return ValidationResult.ok();
    }

    /**
     * Restituisco il datetime di inizio del turno in base al giorno e al tipo (MATTINO, POMERIGGIO, NOTTE).
     *
     * @param giorno data del turno
     * @param tipo   tipo di turno di cui calcolare l'orario di inizio
     * @return datetime di inizio del turno specificato
     */
    private LocalDateTime inizioTurno(LocalDate giorno, TipoTurno tipo) {
        return switch (tipo) {
            case MATTINO -> giorno.atTime(7, 0);
            case POMERIGGIO -> giorno.atTime(14, 0);
            case NOTTE -> giorno.atTime(21, 0);
            default -> giorno.atStartOfDay();
        };
    }

    /**
     * Restituisco il datetime di fine del turno, tenendo conto che il turno notturno termina
     * il giorno successivo alle 7:00.
     *
     * @param giorno data del turno
     * @param tipo   tipo di turno di cui calcolare l'orario di fine
     * @return datetime di fine del turno specificato
     */
    private LocalDateTime fineTurno(LocalDate giorno, TipoTurno tipo) {
        return switch (tipo) {
            case MATTINO -> giorno.atTime(14, 0);
            case POMERIGGIO -> giorno.atTime(21, 0);
            case NOTTE -> giorno.plusDays(1).atTime(7, 0);
            default -> giorno.atStartOfDay();
        };
    }
}
