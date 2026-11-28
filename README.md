# Government Scheme Management System (JavaFX + SQLite)

Desktop version of the GSMS DBMS project for UCS553. Citizens discover schemes, check eligibility,
apply and track; officers review, approve or reject and disburse; admins manage schemes, funds,
officers and citizens and view reports. All data is fictional demo data.

## Run

Needs JDK 21 or newer. Maven is bundled with IntelliJ (or install it separately).

```
mvn javafx:run                      # start the app
mvn test                            # 29 tests covering every business rule
mvn javafx:run -Dmain.class=com.gsms.tools.ScreenshotTour   # regenerate docs/screenshots
```

In IntelliJ: open the folder, then Maven > Plugins > javafx > `javafx:run`.

The database `data/gsms.db` is created from `src/main/resources/db/schema.sql` + `seed.sql` on first
start. Delete the file (or set `db.reset.on.start=true` in `config.properties`) to reset the demo data.

## Demo logins

| Username | Password | Shows |
|---|---|---|
| `admin` | `admin123` | Admin dashboard |
| `emp001`-`emp030` | `officer123` | Officer (sees only their department's schemes) |
| `ramu` | `citizen123` | Eligible farmer; re-applying to Kisan Samman gives the duplicate error |
| `savitri` | `citizen123` | Has an application waiting for review |
| `arjunm` | `citizen123` | Ineligible (income, urban) for most schemes |
| `kavyas` | `citizen123` | Was rejected once, may apply again |
| `harbhajan` | `citizen123` | Kisan Yantra Anudan has ended (date check) |
| `meenak` | `citizen123` | Approving her Divyang Sahayata application fails: insufficient funds |

Officer to use for each demo: `emp003` (health, Ramu's Swasthya application), `emp009` (social justice,
Meena's Divyang application), `emp004` (rural development, Savitri's Ujjwala application).

**Rollback demo:** set `debug.simulate.disbursement.failure=true` in `config.properties`, restart, and
approve-and-disburse anything. The payment row and fund deduction are written, then the forced failure
rolls the whole transaction back; the application stays Under review.

## Structure

```
src/main/java/com/gsms/
  Main.java        JavaFX Application (init / start / stop)
  model/           Person (abstract) -> Citizen, Officer, Admin; Scheme, EligibilityRule, FundPool,
                   Application, ApplicationStatus, Disbursement, AuditEntry, CitizenDocument, ...
  dao/             BaseDAO<T>, JdbcDAO (PreparedStatement helpers) and one DAO per table
  service/         AuthService, EligibilityService, ApplicationService, DisbursementService,
                   AdminService, ReportService, BackupService, Transaction (commit / rollback)
  exception/       GsmsException -> NotEligible, DuplicateApplication, InsufficientFund,
                   InvalidLogin, Validation, InvalidOperation, DataAccess
  ui/              LoginView, RegisterView, common/, citizen/, officer/, admin/
  util/            DBConnection, DatabaseInitializer, ConfigLoader, LoggerUtil, Validator,
                   AlertHelper, Session, Navigator, Fmt
  tools/           ScreenshotTour
src/main/resources/db/   schema.sql, seed.sql
tools/generate_seed.py   regenerates seed.sql (deterministic)
docs/                    original Oracle script, screenshots for the report
```

Layers only call downward: UI -> service -> DAO -> SQLite. The UI never contains SQL.

## Known limitations (for the report)

- Passwords are stored in plain text to stay within the syllabus; real systems store salted hashes.
- Document records hold type and number only; no file upload.
- Single-user desktop app; SQLite allows one writer at a time.
