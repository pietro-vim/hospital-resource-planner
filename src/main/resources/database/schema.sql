-- ============================================================
-- HRP - Hospital Resource Planner
-- Schema SQLite - Inizializzazione database
-- ============================================================

PRAGMA foreign_keys = ON;

-- --------------------------------------------------------
-- REPARTI
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS reparti (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    nome             TEXT    NOT NULL,
    codice           TEXT    NOT NULL UNIQUE,
    descrizione      TEXT,
    id_capo_reparto  INTEGER  -- FK verso operatori (nullable: reparto senza capo)
);

-- --------------------------------------------------------
-- OPERATORI  (estende Persona)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS operatori (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    nome             TEXT    NOT NULL,
    cognome          TEXT    NOT NULL,
    codice_fiscale   TEXT    NOT NULL UNIQUE,
    data_nascita     TEXT,          -- ISO-8601: yyyy-MM-dd
    email            TEXT,
    telefono         TEXT,
    matricola        TEXT    NOT NULL UNIQUE,
    id_reparto       INTEGER REFERENCES reparti(id),
    tipo_contratto   TEXT    NOT NULL, -- enum TipoContratto
    data_assunzione  TEXT    NOT NULL  -- ISO-8601: yyyy-MM-dd
);

-- --------------------------------------------------------
-- UTENTI  (credenziali di accesso)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS utenti (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    username     TEXT    NOT NULL UNIQUE,
    password_hash TEXT   NOT NULL,  -- "salt:sha256hex"
    ruolo        TEXT    NOT NULL,  -- enum Ruolo
    id_operatore INTEGER REFERENCES operatori(id),
    attivo       INTEGER NOT NULL DEFAULT 1  -- 0=disabilitato, 1=attivo
);

-- --------------------------------------------------------
-- CERTIFICAZIONI
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS certificazioni (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    id_operatore     INTEGER NOT NULL REFERENCES operatori(id) ON DELETE CASCADE,
    tipo             TEXT    NOT NULL, -- enum TipoCertificazione
    data_rilascio    TEXT    NOT NULL, -- ISO-8601
    data_scadenza    TEXT    NOT NULL, -- ISO-8601
    ente             TEXT
);

-- --------------------------------------------------------
-- CONTRATTI
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS contratti (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    id_operatore     INTEGER NOT NULL REFERENCES operatori(id) ON DELETE CASCADE,
    tipo_contratto   TEXT    NOT NULL, -- enum TipoContratto
    data_inizio      TEXT    NOT NULL, -- ISO-8601
    data_fine        TEXT,             -- NULL = indeterminato
    ore_settimanali  INTEGER NOT NULL DEFAULT 36
);

-- --------------------------------------------------------
-- TURNI
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS turni (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    data         TEXT    NOT NULL, -- ISO-8601: yyyy-MM-dd
    tipo_turno   TEXT    NOT NULL, -- enum TipoTurno
    id_operatore INTEGER NOT NULL REFERENCES operatori(id),
    id_reparto   INTEGER NOT NULL REFERENCES reparti(id),
    confermato   INTEGER NOT NULL DEFAULT 0  -- 0=bozza, 1=confermato
);

-- --------------------------------------------------------
-- RICHIESTE  (tabella unica con discriminatore tipo)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS richieste (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    tipo             TEXT    NOT NULL, -- 'FERIE' | 'PERMESSO' | 'SCAMBIO'
    id_operatore     INTEGER NOT NULL REFERENCES operatori(id),
    data_richiesta   TEXT    NOT NULL, -- ISO-8601
    stato            TEXT    NOT NULL DEFAULT 'IN_ATTESA', -- enum StatoRichiesta
    note             TEXT,

    -- campi per FERIE
    data_inizio      TEXT,
    data_fine        TEXT,

    -- campi per PERMESSO
    data_permesso    TEXT,
    tipo_permesso    TEXT,  -- enum TipoPermesso
    ore_permesso     INTEGER,

    -- campi per SCAMBIO
    id_turno_proponente  INTEGER REFERENCES turni(id),
    id_turno_desiderato  INTEGER REFERENCES turni(id),
    id_op_destinatario   INTEGER REFERENCES operatori(id),
    accettata_destinatario INTEGER DEFAULT 0  -- 0=in attesa, 1=accettata dal destinatario
);

-- --------------------------------------------------------
-- AUDIT LOG
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_log (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    timestamp      TEXT    NOT NULL,
    username       TEXT    NOT NULL,
    tipo_azione    TEXT    NOT NULL, -- enum TipoAuditLog
    entita         TEXT    NOT NULL,
    id_entita      INTEGER,
    descrizione    TEXT    NOT NULL,
    valore_vecchio TEXT,
    valore_nuovo   TEXT
);

-- --------------------------------------------------------
-- NOTIFICHE
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifiche (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    id_utente   INTEGER NOT NULL REFERENCES utenti(id) ON DELETE CASCADE,
    tipo        TEXT    NOT NULL, -- enum TipoNotifica
    titolo      TEXT    NOT NULL,
    messaggio   TEXT    NOT NULL,
    letta       INTEGER NOT NULL DEFAULT 0,
    timestamp   TEXT    NOT NULL,
    link_entita TEXT,
    canale      TEXT    NOT NULL DEFAULT 'IN_APP' -- enum CanalNotifica
);

-- --------------------------------------------------------
-- CONFIGURAZIONE APPLICATIVA
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS config_app (
    chiave          TEXT PRIMARY KEY,
    valore          TEXT NOT NULL,
    descrizione     TEXT,
    ultima_modifica TEXT
);

-- --------------------------------------------------------
-- WORKFLOW: PASSI DI APPROVAZIONE
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS passi_approvazione (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    id_richiesta     INTEGER NOT NULL REFERENCES richieste(id) ON DELETE CASCADE,
    livello          INTEGER NOT NULL,
    ruolo_richiesto  TEXT    NOT NULL, -- enum Ruolo
    stato            TEXT    NOT NULL DEFAULT 'IN_ATTESA', -- enum StatoRichiesta
    id_approvatore   INTEGER REFERENCES utenti(id),
    timestamp_azione TEXT,
    note             TEXT
);

-- --------------------------------------------------------
-- PREFERENZE TURNI  (shift preferences personali)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS preferenze_turni (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    id_operatore     INTEGER NOT NULL REFERENCES operatori(id) ON DELETE CASCADE,
    giorno_settimana INTEGER NOT NULL, -- 1=Lunedì … 7=Domenica
    tipo_turno       TEXT    NOT NULL, -- enum TipoTurno
    peso             INTEGER NOT NULL DEFAULT 1
);

-- --------------------------------------------------------
-- SKILLS  (qualificazioni professionali)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS skills (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    codice      TEXT    NOT NULL UNIQUE,
    nome        TEXT    NOT NULL,
    descrizione TEXT,
    tipo        TEXT    NOT NULL -- enum TipoSkill
);

-- --------------------------------------------------------
-- OPERATORE_SKILLS  (N:N)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS operatore_skills (
    id_operatore      INTEGER NOT NULL REFERENCES operatori(id) ON DELETE CASCADE,
    id_skill          INTEGER NOT NULL REFERENCES skills(id) ON DELETE CASCADE,
    data_acquisizione TEXT,
    scadenza          TEXT,
    PRIMARY KEY (id_operatore, id_skill)
);

-- --------------------------------------------------------
-- TURNO_SKILLS_RICHIESTE  (skill necessarie per un reparto)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS turno_skills_richieste (
    id_reparto   INTEGER NOT NULL REFERENCES reparti(id)  ON DELETE CASCADE,
    id_skill     INTEGER NOT NULL REFERENCES skills(id)   ON DELETE CASCADE,
    obbligatoria INTEGER NOT NULL DEFAULT 1,  -- 1=obbligatoria, 0=preferita
    PRIMARY KEY (id_reparto, id_skill)
);

-- --------------------------------------------------------
-- GRUPPI  (raggruppamento utenti)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS gruppi (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    nome        TEXT    NOT NULL UNIQUE,
    descrizione TEXT,
    ruolo_base  TEXT    NOT NULL -- enum Ruolo
);

-- --------------------------------------------------------
-- UTENTE_GRUPPI  (N:N)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS utente_gruppi (
    id_utente INTEGER NOT NULL REFERENCES utenti(id) ON DELETE CASCADE,
    id_gruppo INTEGER NOT NULL REFERENCES gruppi(id) ON DELETE CASCADE,
    PRIMARY KEY (id_utente, id_gruppo)
);

-- --------------------------------------------------------
-- Dati di configurazione di default
-- --------------------------------------------------------
INSERT OR IGNORE INTO config_app (chiave, valore, descrizione) VALUES
    ('db.path',              '${user.home}/.hrp/hrp.db', 'Percorso file database'),
    ('backup.path',          'backup/',            'Directory backup'),
    ('backup.keep.count',    '10',                 'Numero massimo backup da conservare'),
    ('login.max.tentativi',  '5',                  'Tentativi login prima del lockout'),
    ('login.lockout.minuti', '15',                 'Durata lockout in minuti'),
    ('pianif.riposo.min.ore','11',                 'Ore riposo minimo tra turni (CCNL)'),
    ('pianif.copertura.min', '1',                  'Copertura minima operatori per turno'),
    ('ferie.annuali',        '30',                 'Giorni di ferie annuali disponibili per default'),
    ('rest.api.port',        '8080',               'Porta REST API'),
    ('rest.api.enabled',     'false',              'Abilita REST API server'),
    ('env',                  'dev',                'Ambiente: dev o prod');

-- --------------------------------------------------------
-- Dati minimi per test automatici (idempotenti)
-- --------------------------------------------------------
INSERT OR IGNORE INTO reparti (id, nome, codice, descrizione)
VALUES (1, 'Reparto Test', 'REP_TEST', 'Reparto baseline per test');

INSERT OR IGNORE INTO operatori
    (id, nome, cognome, codice_fiscale, data_nascita, email, telefono,
     matricola, id_reparto, tipo_contratto, data_assunzione)
VALUES
    (1, 'Operatore', 'Test', 'TSTOPR80A01F205X', '1980-01-01',
     'operatore.test@hrp.local', '0000000000', 'MAT_TEST_1',
     1, 'TEMPO_INDETERMINATO', '2020-01-01');

INSERT OR IGNORE INTO utenti (id, username, password_hash, ruolo, id_operatore, attivo)
VALUES
    (1, 'test_user_1', 'test:hash', 'HR', 1, 1),
    (2, 'test_user_2', 'test:hash', 'PERSONALE_SANITARIO', NULL, 1),
    (3, 'test_user_3', 'test:hash', 'PERSONALE_SANITARIO', NULL, 1),
    (4, 'test_user_4', 'test:hash', 'PERSONALE_SANITARIO', NULL, 1),
    (5, 'test_user_5', 'test:hash', 'PERSONALE_SANITARIO', NULL, 1);

INSERT OR IGNORE INTO skills (id, codice, nome, descrizione, tipo)
VALUES (1, 'SKILL_TEST_1', 'Skill Test Base', 'Skill baseline per test', 'GENERICA');

-- --------------------------------------------------------
-- Colonne aggiuntive per lockout (migration safe: si ignora se già esistono)
-- --------------------------------------------------------
ALTER TABLE utenti ADD COLUMN failed_attempts INTEGER NOT NULL DEFAULT 0;
ALTER TABLE utenti ADD COLUMN lockout_until   TEXT;
ALTER TABLE operatori ADD COLUMN attivo INTEGER NOT NULL DEFAULT 1;

-- --------------------------------------------------------
-- Indici per le query più frequenti
-- --------------------------------------------------------
CREATE INDEX IF NOT EXISTS idx_turni_operatore  ON turni(id_operatore);
CREATE INDEX IF NOT EXISTS idx_turni_reparto    ON turni(id_reparto);
CREATE INDEX IF NOT EXISTS idx_turni_data       ON turni(data);
CREATE INDEX IF NOT EXISTS idx_richieste_op     ON richieste(id_operatore);
CREATE INDEX IF NOT EXISTS idx_richieste_stato  ON richieste(stato);
CREATE INDEX IF NOT EXISTS idx_cert_operatore   ON certificazioni(id_operatore);
CREATE INDEX IF NOT EXISTS idx_contr_operatore  ON contratti(id_operatore);
CREATE INDEX IF NOT EXISTS idx_notifiche_utente ON notifiche(id_utente);
CREATE INDEX IF NOT EXISTS idx_notifiche_letta  ON notifiche(id_utente, letta);
CREATE INDEX IF NOT EXISTS idx_audit_ts         ON audit_log(timestamp);
CREATE INDEX IF NOT EXISTS idx_audit_entita     ON audit_log(entita, id_entita);
CREATE INDEX IF NOT EXISTS idx_passi_richiesta  ON passi_approvazione(id_richiesta);
CREATE INDEX IF NOT EXISTS idx_pref_operatore   ON preferenze_turni(id_operatore);
CREATE INDEX IF NOT EXISTS idx_op_skills        ON operatore_skills(id_operatore);
