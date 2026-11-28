-- ============================================================
--  GOVERNMENT SCHEME MANAGEMENT SYSTEM  -  SQLite schema
--  Ported from GSMS_ORACLE_FINAL.sql (Oracle 21c) for the
--  JavaFX + JDBC version of the project.
--
--  Porting rules used throughout:
--    NUMBER IDENTITY      -> INTEGER PRIMARY KEY AUTOINCREMENT
--    NUMBER(p,2)          -> REAL
--    VARCHAR2 / CHAR      -> TEXT  (+ CHECK on length / allowed values)
--    DATE                 -> TEXT 'yyyy-MM-dd'  (read with LocalDate.parse)
--    TIMESTAMP            -> TEXT 'yyyy-MM-dd HH:mm:ss'
--    SYSDATE              -> date('now','localtime')
--    REGEXP_LIKE          -> GLOB
--    PL/SQL + triggers    -> Java service layer (see notes at the end)
--
--  The app must run   PRAGMA foreign_keys = ON;   on EVERY connection
--  (DBConnection does this), otherwise SQLite ignores all FOREIGN KEYs.
-- ============================================================

PRAGMA foreign_keys = ON;

DROP VIEW  IF EXISTS v_officer_performance;
DROP VIEW  IF EXISTS v_scheme_fund_status;
DROP VIEW  IF EXISTS v_application_pipeline;
DROP TABLE IF EXISTS application_audit_log;
DROP TABLE IF EXISTS fund_disbursement;
DROP TABLE IF EXISTS application;
DROP TABLE IF EXISTS citizen_documents;
DROP TABLE IF EXISTS user_account;
DROP TABLE IF EXISTS citizen;
DROP TABLE IF EXISTS officer;
DROP TABLE IF EXISTS scheme_fund_pool;
DROP TABLE IF EXISTS scheme_eligibility_rules;
DROP TABLE IF EXISTS scheme;
DROP TABLE IF EXISTS department;

-- ------------------------------------------------------------
-- 1. department
-- ------------------------------------------------------------
CREATE TABLE department (
    department_id    INTEGER PRIMARY KEY AUTOINCREMENT,
    department_name  TEXT    NOT NULL UNIQUE CHECK (length(department_name) <= 100),
    department_code  TEXT    NOT NULL UNIQUE CHECK (length(department_code) <= 10),
    ministry         TEXT    NOT NULL,
    head_name        TEXT,
    established_year INTEGER CHECK (established_year BETWEEN 1947 AND 2100)
);

-- ------------------------------------------------------------
-- 2. scheme
--    NEW: end_date (NULL = open-ended) so the service layer can
--    enforce "scheme must be active and within its dates".
-- ------------------------------------------------------------
CREATE TABLE scheme (
    scheme_id           INTEGER PRIMARY KEY AUTOINCREMENT,
    scheme_name         TEXT    NOT NULL UNIQUE CHECK (length(scheme_name) <= 150),
    scheme_code         TEXT    NOT NULL UNIQUE CHECK (length(scheme_code) <= 20),
    department_id       INTEGER NOT NULL REFERENCES department(department_id),
    scheme_type         TEXT    NOT NULL CHECK (scheme_type IN ('MAJOR','MINOR')),
    description         TEXT    CHECK (length(description) <= 500),
    launch_date         TEXT    NOT NULL CHECK (date(launch_date) IS launch_date),
    end_date            TEXT    CHECK (end_date IS NULL OR date(end_date) IS end_date),
    base_benefit_amount REAL    NOT NULL CHECK (base_benefit_amount > 0),
    max_benefit_amount  REAL    NOT NULL CHECK (max_benefit_amount > 0),
    applicable_states   TEXT    NOT NULL DEFAULT 'ALL',
    is_active           TEXT    NOT NULL DEFAULT 'Y' CHECK (is_active IN ('Y','N')),
    CHECK (max_benefit_amount >= base_benefit_amount),
    CHECK (end_date IS NULL OR end_date >= launch_date)
);

-- ------------------------------------------------------------
-- 3. scheme_eligibility_rules   (one row per scheme)
--    allowed_categories is a comma list, e.g. 'SC,ST,OBC' or 'ALL'
-- ------------------------------------------------------------
CREATE TABLE scheme_eligibility_rules (
    rule_id            INTEGER PRIMARY KEY AUTOINCREMENT,
    scheme_id          INTEGER NOT NULL UNIQUE
                           REFERENCES scheme(scheme_id) ON DELETE CASCADE,
    min_age            INTEGER NOT NULL DEFAULT 18  CHECK (min_age BETWEEN 0 AND 120),
    max_age            INTEGER NOT NULL DEFAULT 120 CHECK (max_age BETWEEN 0 AND 120),
    max_income         REAL,                                   -- NULL = no upper cap
    min_income         REAL    NOT NULL DEFAULT 0 CHECK (min_income >= 0),
    allowed_categories TEXT    NOT NULL DEFAULT 'ALL',
    location_type      TEXT    NOT NULL DEFAULT 'ALL'
                           CHECK (location_type IN ('RURAL','URBAN','ALL')),
    gender_restriction TEXT    NOT NULL DEFAULT 'ALL'
                           CHECK (gender_restriction IN ('M','F','ALL')),
    min_land_acres     REAL    NOT NULL DEFAULT 0 CHECK (min_land_acres >= 0),
    CHECK (max_age >= min_age),
    CHECK (max_income IS NULL OR max_income >= min_income)
);

-- ------------------------------------------------------------
-- 4. scheme_fund_pool   (one pool per scheme)
--    The last CHECK is a safety net under InsufficientFundException:
--    even if Java forgets the check, the UPDATE fails and the
--    transaction rolls back.
-- ------------------------------------------------------------
CREATE TABLE scheme_fund_pool (
    pool_id          INTEGER PRIMARY KEY AUTOINCREMENT,
    scheme_id        INTEGER NOT NULL UNIQUE
                         REFERENCES scheme(scheme_id) ON DELETE CASCADE,
    financial_year   TEXT    NOT NULL CHECK (financial_year GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]'),
    total_budget     REAL    NOT NULL CHECK (total_budget > 0),
    disbursed_amount REAL    NOT NULL DEFAULT 0 CHECK (disbursed_amount >= 0),
    last_updated     TEXT    NOT NULL DEFAULT (date('now','localtime')),
    CHECK (disbursed_amount <= total_budget)
);

-- ------------------------------------------------------------
-- 5. officer
--    An officer reviews applications for schemes owned by their
--    department.
-- ------------------------------------------------------------
CREATE TABLE officer (
    officer_id        INTEGER PRIMARY KEY AUTOINCREMENT,
    officer_name      TEXT    NOT NULL CHECK (length(officer_name) <= 100),
    employee_code     TEXT    NOT NULL UNIQUE CHECK (length(employee_code) <= 20),
    department_id     INTEGER NOT NULL REFERENCES department(department_id),
    designation       TEXT,
    assigned_district TEXT,
    assigned_state    TEXT,
    phone             TEXT    CHECK (phone IS NULL OR length(phone) <= 15),
    join_date         TEXT    NOT NULL CHECK (date(join_date) IS join_date),
    is_active         TEXT    NOT NULL DEFAULT 'Y' CHECK (is_active IN ('Y','N'))
);

-- ------------------------------------------------------------
-- 6. citizen
--    CHANGED: the Oracle 'age' column is dropped. Age is derived
--    from date_of_birth in Java (Period.between(dob, LocalDate.now()))
--    so it never goes stale.
-- ------------------------------------------------------------
CREATE TABLE citizen (
    citizen_id         INTEGER PRIMARY KEY AUTOINCREMENT,
    aadhaar_number     TEXT    NOT NULL UNIQUE
                           CHECK (aadhaar_number GLOB '[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]'),
    full_name          TEXT    NOT NULL CHECK (length(full_name) <= 100),
    gender             TEXT    NOT NULL CHECK (gender IN ('M','F')),
    date_of_birth      TEXT    NOT NULL CHECK (date(date_of_birth) IS date_of_birth),
    category           TEXT    NOT NULL CHECK (category IN ('SC','ST','OBC','GEN')),
    annual_income      REAL    NOT NULL CHECK (annual_income >= 0),
    occupation         TEXT,
    land_holding_acres REAL    NOT NULL DEFAULT 0 CHECK (land_holding_acres >= 0),
    location_type      TEXT    NOT NULL CHECK (location_type IN ('RURAL','URBAN')),
    village_town       TEXT    NOT NULL,
    district           TEXT    NOT NULL,
    state              TEXT    NOT NULL,
    pincode            TEXT    CHECK (pincode IS NULL OR pincode GLOB '[0-9][0-9][0-9][0-9][0-9][0-9]'),
    phone              TEXT    CHECK (phone IS NULL OR length(phone) <= 15),
    bank_account       TEXT    NOT NULL UNIQUE CHECK (length(bank_account) <= 20),
    ifsc_code          TEXT    NOT NULL CHECK (length(ifsc_code) = 11),
    is_verified        TEXT    NOT NULL DEFAULT 'N' CHECK (is_verified IN ('Y','N')),
    registration_date  TEXT    NOT NULL DEFAULT (date('now','localtime'))
);

-- ------------------------------------------------------------
-- 7. user_account   (NEW - logins for all three roles)
--    CITIZEN -> citizen_id set,  OFFICER -> officer_id set,
--    ADMIN   -> neither set.
--    Passwords are plain text: academic demo only, listed as a known
--    limitation in the report (real systems store a salted hash).
-- ------------------------------------------------------------
CREATE TABLE user_account (
    user_id     INTEGER PRIMARY KEY AUTOINCREMENT,
    username    TEXT    NOT NULL UNIQUE COLLATE NOCASE
                    CHECK (length(username) BETWEEN 3 AND 30),
    password    TEXT    NOT NULL CHECK (length(password) >= 6),
    role        TEXT    NOT NULL CHECK (role IN ('CITIZEN','OFFICER','ADMIN')),
    citizen_id  INTEGER UNIQUE REFERENCES citizen(citizen_id) ON DELETE CASCADE,
    officer_id  INTEGER UNIQUE REFERENCES officer(officer_id) ON DELETE CASCADE,
    is_active   TEXT    NOT NULL DEFAULT 'Y' CHECK (is_active IN ('Y','N')),
    created_at  TEXT    NOT NULL DEFAULT (datetime('now','localtime')),
    last_login  TEXT,
    CHECK (
        (role = 'CITIZEN' AND citizen_id IS NOT NULL AND officer_id IS NULL) OR
        (role = 'OFFICER' AND officer_id IS NOT NULL AND citizen_id IS NULL) OR
        (role = 'ADMIN'   AND citizen_id IS NULL     AND officer_id IS NULL)
    )
);

-- ------------------------------------------------------------
-- 8. citizen_documents
-- ------------------------------------------------------------
CREATE TABLE citizen_documents (
    doc_id      INTEGER PRIMARY KEY AUTOINCREMENT,
    citizen_id  INTEGER NOT NULL REFERENCES citizen(citizen_id) ON DELETE CASCADE,
    doc_type    TEXT    NOT NULL CHECK (doc_type IN (
                    'AADHAAR','INCOME_CERT','CASTE_CERT',
                    'LAND_RECORD','BANK_PASSBOOK','RATION_CARD')),
    doc_number  TEXT    CHECK (doc_number IS NULL OR length(doc_number) <= 50),
    upload_date TEXT    NOT NULL DEFAULT (date('now','localtime')),
    status      TEXT    NOT NULL DEFAULT 'PENDING'
                    CHECK (status IN ('PENDING','VERIFIED','REJECTED')),
    verified_by INTEGER REFERENCES officer(officer_id),
    UNIQUE (citizen_id, doc_type)
);

-- ------------------------------------------------------------
-- 9. application
--    The officer's decision lives here, as in the Oracle design:
--    officer_id, decision_date, rejection_reason, remarks.
--    (Oracle called decision_date 'approval_date'; it is set for
--    both APPROVED and REJECTED, so it was renamed.)
--
--    Lifecycle:  SUBMITTED -> UNDER_REVIEW -> APPROVED -> DISBURSED
--                                          \-> REJECTED
-- ------------------------------------------------------------
CREATE TABLE application (
    application_id   INTEGER PRIMARY KEY AUTOINCREMENT,
    citizen_id       INTEGER NOT NULL REFERENCES citizen(citizen_id),
    scheme_id        INTEGER NOT NULL REFERENCES scheme(scheme_id),
    officer_id       INTEGER REFERENCES officer(officer_id),
    apply_date       TEXT    NOT NULL DEFAULT (date('now','localtime'))
                         CHECK (date(apply_date) IS apply_date),
    status           TEXT    NOT NULL DEFAULT 'SUBMITTED'
                         CHECK (status IN ('SUBMITTED','UNDER_REVIEW',
                                           'APPROVED','REJECTED','DISBURSED')),
    priority_score   REAL    NOT NULL DEFAULT 0 CHECK (priority_score BETWEEN 0 AND 100),
    benefit_amount   REAL    CHECK (benefit_amount IS NULL OR benefit_amount > 0),
    decision_date    TEXT    CHECK (decision_date IS NULL OR date(decision_date) IS decision_date),
    rejection_reason TEXT    CHECK (rejection_reason IS NULL OR length(rejection_reason) <= 500),
    remarks          TEXT    CHECK (remarks IS NULL OR length(remarks) <= 400),
    -- a decided application must say who decided and when
    CHECK (status IN ('SUBMITTED','UNDER_REVIEW')
           OR (officer_id IS NOT NULL AND decision_date IS NOT NULL)),
    CHECK (status <> 'REJECTED' OR rejection_reason IS NOT NULL),
    CHECK (status NOT IN ('APPROVED','DISBURSED') OR benefit_amount IS NOT NULL)
);

-- Duplicate guard (replaces trg_no_duplicate_app): one live application
-- per citizen per scheme. A REJECTED one does not block re-applying.
-- ApplicationService checks first and throws DuplicateApplicationException;
-- this index is the database-level backstop.
CREATE UNIQUE INDEX ux_application_active
    ON application (citizen_id, scheme_id)
    WHERE status <> 'REJECTED';

CREATE INDEX ix_application_status  ON application (status);
CREATE INDEX ix_application_scheme  ON application (scheme_id);
CREATE INDEX ix_application_citizen ON application (citizen_id);

-- ------------------------------------------------------------
-- 10. fund_disbursement   (one payment per application)
-- ------------------------------------------------------------
CREATE TABLE fund_disbursement (
    disbursement_id   INTEGER PRIMARY KEY AUTOINCREMENT,
    application_id    INTEGER NOT NULL UNIQUE REFERENCES application(application_id),
    amount            REAL    NOT NULL CHECK (amount > 0),
    disbursement_date TEXT    NOT NULL DEFAULT (date('now','localtime')),
    payment_mode      TEXT    NOT NULL DEFAULT 'DBT'
                          CHECK (payment_mode IN ('DBT','NEFT','RTGS')),
    transaction_ref   TEXT    NOT NULL UNIQUE,
    bank_account      TEXT    NOT NULL,
    status            TEXT    NOT NULL DEFAULT 'PROCESSED'
                          CHECK (status IN ('PROCESSED','FAILED')),
    disbursed_by      INTEGER REFERENCES officer(officer_id)
);

-- ------------------------------------------------------------
-- 11. application_audit_log
--     Written by the service layer for every status change
--     (replaces trg_application_audit). changed_by = username.
-- ------------------------------------------------------------
CREATE TABLE application_audit_log (
    audit_id       INTEGER PRIMARY KEY AUTOINCREMENT,
    application_id INTEGER NOT NULL REFERENCES application(application_id),
    old_status     TEXT,
    new_status     TEXT    NOT NULL,
    changed_by     TEXT    NOT NULL,
    change_date    TEXT    NOT NULL DEFAULT (datetime('now','localtime')),
    note           TEXT
);

CREATE INDEX ix_audit_application ON application_audit_log (application_id);

-- ============================================================
-- Views (ported from Oracle; used by ReportService)
-- ============================================================

CREATE VIEW v_application_pipeline AS
SELECT a.application_id,
       c.full_name,
       c.state,
       c.district,
       c.category,
       c.annual_income,
       c.gender,
       c.location_type,
       s.scheme_id,
       s.scheme_name,
       s.scheme_type,
       s.department_id,
       a.status,
       a.apply_date,
       a.priority_score,
       a.decision_date,
       o.officer_name,
       fd.amount          AS disbursed_amount,
       fd.transaction_ref
FROM application a
JOIN citizen c            ON a.citizen_id     = c.citizen_id
JOIN scheme s             ON a.scheme_id      = s.scheme_id
LEFT JOIN officer o       ON a.officer_id     = o.officer_id
LEFT JOIN fund_disbursement fd ON a.application_id = fd.application_id;

CREATE VIEW v_scheme_fund_status AS
SELECT s.scheme_id,
       s.scheme_name,
       s.scheme_type,
       d.department_name,
       p.financial_year,
       p.total_budget,
       p.disbursed_amount,
       p.total_budget - p.disbursed_amount                     AS remaining_budget,
       ROUND(p.disbursed_amount * 100.0 / p.total_budget, 2)   AS utilization_pct,
       CASE
           WHEN p.disbursed_amount * 1.0 / p.total_budget >= 0.9 THEN 'CRITICAL'
           WHEN p.disbursed_amount * 1.0 / p.total_budget >= 0.5 THEN 'MODERATE'
           ELSE 'HEALTHY'
       END                                                     AS budget_status,
       s.is_active
FROM scheme s
JOIN scheme_fund_pool p ON s.scheme_id     = p.scheme_id
JOIN department d       ON s.department_id = d.department_id;

CREATE VIEW v_officer_performance AS
SELECT o.officer_id,
       o.officer_name,
       o.assigned_state,
       d.department_name,
       COUNT(a.application_id)                                          AS total_handled,
       SUM(CASE WHEN a.status IN ('APPROVED','DISBURSED') THEN 1 ELSE 0 END) AS approved,
       SUM(CASE WHEN a.status = 'REJECTED' THEN 1 ELSE 0 END)           AS rejected,
       IFNULL(ROUND(AVG(CASE WHEN a.decision_date IS NOT NULL
                             THEN julianday(a.decision_date) - julianday(a.apply_date)
                        END), 1), 0)                                    AS avg_days
FROM officer o
JOIN department d       ON o.department_id = d.department_id
LEFT JOIN application a ON o.officer_id    = a.officer_id
GROUP BY o.officer_id, o.officer_name, o.assigned_state, d.department_name;

-- ============================================================
-- Where the Oracle PL/SQL went (Java service layer):
--   check_eligibility()       -> EligibilityService.check()  throws NotEligibleException
--   calculate_benefit()       -> EligibilityService.calculateBenefit()
--   get_priority_score()      -> EligibilityService.priorityScore()
--   is_duplicate_app()        -> ApplicationDAO.hasActiveApplication()
--                                (+ ux_application_active index)
--   apply_scheme()            -> ApplicationService.apply()
--   approve_application()     -> ApplicationService.approve()/reject()
--                                + DisbursementService.disburse()  (one JDBC transaction)
--   trg_fund_pool_update      -> done inside DisbursementService's transaction
--                                (+ CHECK disbursed_amount <= total_budget)
--   trg_application_audit     -> AuditDAO.log() inside each status-change transaction
--   trg_no_duplicate_app      -> ux_application_active
--   generate_scheme_report()  -> ReportService + v_scheme_fund_status
-- ============================================================
