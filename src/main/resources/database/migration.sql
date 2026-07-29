-- ============================================================
-- HRP - Migration: nuove funzionalità avanzate
-- ============================================================

PRAGMA foreign_keys = ON;

-- --------------------------------------------------------
-- AUDIT LOG - cronologia modifiche
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_log (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    timestamp      TEXT    NOT NULL,          -- ISO-8601 datetime
    username       TEXT    NOT NULL,          -- chi ha effettuato l'azione
    tipo_azione    TEXT    NOT NULL,          -- enum TipoAuditLog
    entita         TEXT    NOT NULL,          -- es. 'TURNO', 'CONTRATTO', 'UTENTE'
    id_entita      INTEGER,                   -- PK dell'entità modificata
    descrizione    TEXT    NOT NULL,          -- descrizione leggibile
    valore_vecchio TEXT,                      -- JSON o stringa stato precedente
    valore_nuovo   TEXT                       -- JSON o stringa stato nuovo
);

CREATE INDEX IF NOT EXISTS idx_audit_timestamp ON audit_log(timestamp);
CREATE INDEX IF NOT EXISTS idx_audit_entita    ON audit_log(entita, id_entita);
CREATE INDEX IF NOT EXISTS idx_audit_user      ON audit_log(username);

-- --------------------------------------------------------
-- PASSI APPROVAZIONE - workflow multi-livello
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS passi_approvazione (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    id_richiesta   INTEGER NOT NULL REFERENCES richieste(id) ON DELETE CASCADE,
    livello        INTEGER NOT NULL,          -- 1=supervisore, 2=HR, ...
    ruolo_richiesto TEXT   NOT NULL,          -- enum Ruolo
    stato          TEXT    NOT NULL DEFAULT 'IN_ATTESA', -- IN_ATTESA|APPROVATO|RIFIUTATO
    id_approvatore INTEGER REFERENCES utenti(id),
    timestamp_azione TEXT,                   -- ISO-8601 datetime
    note           TEXT
);

CREATE INDEX IF NOT EXISTS idx_passo_richiesta ON passi_approvazione(id_richiesta);

-- --------------------------------------------------------
-- SKILLS - catalogo competenze/qualifiche
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS skills (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    codice      TEXT    NOT NULL UNIQUE,
    nome        TEXT    NOT NULL,
    descrizione TEXT,
    tipo        TEXT    NOT NULL DEFAULT 'GENERICA'  -- enum TipoSkill
);

-- --------------------------------------------------------
-- OPERATORE_SKILLS - assegnazione skill agli operatori
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS operatore_skills (
    id_operatore  INTEGER NOT NULL REFERENCES operatori(id) ON DELETE CASCADE,
    id_skill      INTEGER NOT NULL REFERENCES skills(id)    ON DELETE CASCADE,
    data_acquisizione TEXT,   -- ISO-8601
    scadenza      TEXT,       -- ISO-8601, nullable
    PRIMARY KEY (id_operatore, id_skill)
);

CREATE INDEX IF NOT EXISTS idx_opskill_op    ON operatore_skills(id_operatore);
CREATE INDEX IF NOT EXISTS idx_opskill_skill ON operatore_skills(id_skill);

-- --------------------------------------------------------
-- SKILL REQUISITI TURNO - skill necessaria per un turno/reparto
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS turno_skills_richieste (
    id_reparto INTEGER NOT NULL REFERENCES reparti(id) ON DELETE CASCADE,
    id_skill   INTEGER NOT NULL REFERENCES skills(id)  ON DELETE CASCADE,
    obbligatoria INTEGER NOT NULL DEFAULT 1,           -- 1=obbligatoria, 0=preferita
    PRIMARY KEY (id_reparto, id_skill)
);

-- --------------------------------------------------------
-- NOTIFICHE - avvisi in-app
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifiche (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    id_utente     INTEGER NOT NULL REFERENCES utenti(id) ON DELETE CASCADE,
    tipo          TEXT    NOT NULL,    -- enum TipoNotifica
    titolo        TEXT    NOT NULL,
    messaggio     TEXT    NOT NULL,
    letta         INTEGER NOT NULL DEFAULT 0,
    timestamp     TEXT    NOT NULL,   -- ISO-8601 datetime
    link_entita   TEXT,               -- es. 'richiesta:42'
    canale        TEXT    NOT NULL DEFAULT 'IN_APP'  -- IN_APP|EMAIL|SMS
);

CREATE INDEX IF NOT EXISTS idx_notifica_utente ON notifiche(id_utente, letta);

-- --------------------------------------------------------
-- GRUPPI - gruppi di utenti
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS gruppi (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    nome        TEXT    NOT NULL UNIQUE,
    descrizione TEXT,
    ruolo_base  TEXT    NOT NULL   -- Ruolo ereditato dai membri
);

CREATE TABLE IF NOT EXISTS utente_gruppi (
    id_utente INTEGER NOT NULL REFERENCES utenti(id)  ON DELETE CASCADE,
    id_gruppo INTEGER NOT NULL REFERENCES gruppi(id)  ON DELETE CASCADE,
    PRIMARY KEY (id_utente, id_gruppo)
);

-- --------------------------------------------------------
-- PREFERENZE TURNO - preferenze personali operatori
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS preferenze_turni (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    id_operatore INTEGER NOT NULL REFERENCES operatori(id) ON DELETE CASCADE,
    giorno_settimana INTEGER NOT NULL,  -- 1=LUN ... 7=DOM
    tipo_turno   TEXT    NOT NULL,      -- enum TipoTurno preferito
    peso         INTEGER NOT NULL DEFAULT 1  -- priorità preferenza
);

CREATE INDEX IF NOT EXISTS idx_pref_op ON preferenze_turni(id_operatore);

-- --------------------------------------------------------
-- CONFIGURAZIONE APPLICAZIONE
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS config_app (
    chiave TEXT PRIMARY KEY,
    valore TEXT NOT NULL,
    descrizione TEXT,
    ultima_modifica TEXT
);

-- Valori di default per la configurazione
INSERT OR IGNORE INTO config_app (chiave, valore, descrizione, ultima_modifica) VALUES
    ('db.path',            'src/main/resources/database/hrp.db',     'Percorso file DB SQLite',          datetime('now')),
    ('backup.path',        'backup/',                                  'Directory backup automatici',      datetime('now')),
    ('backup.keep.count',  '10',                                       'Numero backup da conservare',      datetime('now')),
    ('notifica.email.smtp','',                                         'Server SMTP per email',            datetime('now')),
    ('notifica.email.port','587',                                      'Porta SMTP',                       datetime('now')),
    ('notifica.email.user','',                                         'Username SMTP',                    datetime('now')),
    ('notifica.email.from','noreply@hrp.local',                       'Mittente email',                   datetime('now')),
    ('alert.cert.giorni',  '30',                                       'Giorni anticipo scadenza cert.',   datetime('now')),
    ('alert.turno.giorni', '2',                                        'Giorni anticipo reminder turno',   datetime('now')),
    ('pianif.riposo.min.ore','11',                                     'Ore riposo minime tra turni',      datetime('now')),
    ('pianif.copertura.min','1',                                       'Copertura minima per reparto',     datetime('now')),
    ('login.max.tentativi','5',                                        'Tentativi login max prima lockout',datetime('now')),
    ('login.lockout.minuti','15',                                      'Durata lockout in minuti',         datetime('now')),
    ('env',                'dev',                                      'Ambiente: dev o prod',             datetime('now')),
    ('rest.api.port',      '8080',                                     'Porta REST API',                   datetime('now')),
    ('rest.api.enabled',   'false',                                    'Abilita REST API server',          datetime('now'));

-- --------------------------------------------------------
-- BACKUP LOG - storico backup
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS backup_log (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    timestamp  TEXT    NOT NULL,
    percorso   TEXT    NOT NULL,
    dimensione INTEGER,             -- bytes
    esito      TEXT    NOT NULL,    -- OK | ERRORE
    messaggio  TEXT
);

-- --------------------------------------------------------
-- ROTAZIONI - regole di rotazione turni
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS rotazioni (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    nome        TEXT    NOT NULL,
    id_reparto  INTEGER NOT NULL REFERENCES reparti(id),
    sequenza    TEXT    NOT NULL,   -- JSON: ["MATTINO","POMERIGGIO","NOTTE","RIPOSO"]
    attiva      INTEGER NOT NULL DEFAULT 1
);

-- --------------------------------------------------------
-- Estensione tabella UTENTI: lockout e tentativi falliti
-- --------------------------------------------------------
ALTER TABLE utenti ADD COLUMN failed_attempts INTEGER NOT NULL DEFAULT 0;
ALTER TABLE utenti ADD COLUMN lockout_until   TEXT;   -- ISO-8601 datetime, NULL=non bloccato

-- --------------------------------------------------------
-- Estensione tabella TURNI: part-time e note
-- --------------------------------------------------------
ALTER TABLE turni ADD COLUMN ore_part_time INTEGER;   -- NULL=turno standard
ALTER TABLE turni ADD COLUMN note          TEXT;
ALTER TABLE turni ADD COLUMN id_rotazione  INTEGER REFERENCES rotazioni(id);

-- --------------------------------------------------------
-- Estensione tabella RICHIESTE: livello approvazione corrente
-- --------------------------------------------------------
ALTER TABLE richieste ADD COLUMN livello_approvazione_corrente INTEGER NOT NULL DEFAULT 1;
ALTER TABLE richieste ADD COLUMN id_supervisore_approvante INTEGER REFERENCES utenti(id);
ALTER TABLE richieste ADD COLUMN id_hr_approvante          INTEGER REFERENCES utenti(id);

-- --------------------------------------------------------
-- Dati di test: reparto, operatore e utente HR per test funzionalità
-- --------------------------------------------------------
INSERT OR IGNORE INTO reparti (nome,codice,descrizione) VALUES
    ('Reparto Test','TEST','Reparto creato automaticamente per test');

INSERT OR IGNORE INTO operatori (id,nome,cognome,codice_fiscale,data_nascita,email,telefono,matricola,id_reparto,tipo_contratto,data_assunzione) VALUES
    (200,'Mario','Rossi','RSSMRA80A01H501U','1980-01-01','m.rossi@test.local','+390000000','TEST001',(SELECT id FROM reparti WHERE codice='TEST'),'TEMPO_INDETERMINATO','2020-01-01');

-- Contratto di default (solo se non presente)
INSERT OR IGNORE INTO contratti (id_operatore,tipo_contratto,data_inizio,data_fine,ore_settimanali)
    VALUES ((SELECT id FROM operatori WHERE matricola='TEST001'),'TEMPO_INDETERMINATO','2020-01-01',NULL,36);

-- Certificazioni di test: BLS, TSS (valide fino al 2026-12-31)
INSERT OR IGNORE INTO certificazioni (id_operatore,tipo,data_rilascio,data_scadenza,ente) 
    VALUES ((SELECT id FROM operatori WHERE matricola='TEST001'),'BLS','2024-01-01','2026-12-31','Autorità Sanitaria');

INSERT OR IGNORE INTO certificazioni (id_operatore,tipo,data_rilascio,data_scadenza,ente)
    VALUES ((SELECT id FROM operatori WHERE matricola='TEST001'),'TSS','2024-01-01','2026-12-31','Autorità Sanitaria');

-- Utenti di test con id fissi per i test che manipolano failed_attempts/lockout
INSERT OR IGNORE INTO utenti (id,username,password_hash,ruolo,id_operatore,attivo) VALUES
    (1,'hr_user','salt:hash','HR',(SELECT id FROM operatori WHERE matricola='TEST001'),1);
INSERT OR IGNORE INTO utenti (id,username,password_hash,ruolo,id_operatore,attivo) VALUES
    (2,'capo_user','salt:hash','CAPO_REPARTO',(SELECT id FROM operatori WHERE matricola='TEST001'),1);

-- Utente HR di test: username=hr_test3 password=Password123
INSERT OR IGNORE INTO utenti (username,password_hash,ruolo,id_operatore,attivo) VALUES
    ('hr_test3','idX70hr0aqDplKfGcIzpiA==:UzYvuWZo/DWbGZAlKH7Pu2detRzBJGGnjsr4cwexRNE=','HR',(SELECT id FROM operatori WHERE matricola='TEST001'),1);
