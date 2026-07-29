package it.unipmn.hrp.enums;

import java.io.Serializable;

/**
 * Definisco le categorie in cui vengono classificate le skill e le qualificazioni
 * professionali del personale sanitario nel sistema HRP.
 * Ogni skill associata a un operatore appartiene a una di queste categorie,
 * che permette di filtrare e ricercare il personale per competenza
 * durante la pianificazione dei turni e l'assegnazione ai reparti specializzati.
 *
 * @author Ossama Boulakhdar
 */
public enum TipoSkill implements Serializable {
    /** Competenze cliniche direttamente legate all'assistenza al paziente. */
    CLINICA,
    /** Competenze tecniche nell'uso di apparecchiature e strumentazioni mediche. */
    TECNICA,
    /** Competenze in materia di sicurezza sul lavoro e gestione delle emergenze. */
    SICUREZZA,
    /** Competenze informatiche per l'uso dei sistemi gestionali ospedalieri. */
    INFORMATICA,
    /** Competenze manageriali per la gestione di team e risorse. */
    MANAGERIALE,
    /** Competenze generiche trasversali non classificabili nelle categorie specifiche. */
    GENERICA
}
