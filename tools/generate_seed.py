"""
Generates src/main/resources/db/seed.sql for the SQLite version of GSMS.

Replaces the Oracle procedures generate_citizen_data / generate_sample_applications
with a deterministic generator (fixed random seed), so every rebuild gives the
same demo data. All people and identifiers are fictional.

Usage (from the GovernmentSchemeSystem folder):
    python tools/generate_seed.py            # writes seed.sql
    python tools/generate_seed.py --build    # also builds data/gsms.db and runs checks
"""
import random
import sqlite3
import sys
from datetime import date, timedelta
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DB_DIR = ROOT / "src" / "main" / "resources" / "db"
SEED_FILE = DB_DIR / "seed.sql"
SCHEMA_FILE = DB_DIR / "schema.sql"
DB_FILE = ROOT / "data" / "gsms.db"

REF_DATE = date(2026, 11, 28)  # "today" for the demo data; keeps output stable
RANDOM_CITIZENS = 150
rng = random.Random(42)


def q(v):
    """SQL literal."""
    if v is None:
        return "NULL"
    if isinstance(v, (int, float)):
        return repr(round(v, 2)) if isinstance(v, float) else str(v)
    if isinstance(v, date):
        return f"'{v.isoformat()}'"
    return "'" + str(v).replace("'", "''") + "'"


def insert(table, row):
    cols = ", ".join(row)
    vals = ", ".join(q(v) for v in row.values())
    return f"INSERT INTO {table} ({cols}) VALUES ({vals});"


# ---------------------------------------------------------------- reference data
# Department heads replaced with fictional names (Oracle script used real ministers).
DEPARTMENTS = [
    ("Ministry of Agriculture & Farmers Welfare", "MOA", "Agriculture", "R. K. Malhotra", 1947),
    ("Ministry of Housing & Urban Affairs", "MOHUA", "Housing", "S. Venkataraman", 1952),
    ("Ministry of Health & Family Welfare", "MOHFW", "Health", "Dr. Meera Kapoor", 1947),
    ("Ministry of Rural Development", "MRD", "Rural Development", "Harish Chandra Rawat", 1952),
    ("Ministry of Women & Child Development", "MWCD", "WCD", "Anjali Deshmukh", 1985),
    ("Ministry of Social Justice & Empowerment", "MSJE", "Social Justice", "Prakash Ambedkar Rao", 1998),
    ("Ministry of New & Renewable Energy", "MNRE", "Energy", "Neelam Sethi", 1992),
]

# name, code, dept, type, description, launch, end_date, base, max
SCHEMES = [
    ("Kisan Samman Yojana", "KSY-2019", 1, "MAJOR",
     "Annual income support for small and marginal farmers. Paid in three instalments via DBT.",
     "2019-02-24", None, 6000, 8000),
    ("Gramin Awas Yojana", "GAY-2016", 2, "MAJOR",
     "Housing subsidy for rural BPL families to build pucca houses.",
     "2016-11-20", None, 120000, 250000),
    ("Swasthya Suraksha Yojana", "SSY-2018", 3, "MAJOR",
     "Health insurance coverage upto 5 lakh per family per year for economically weaker sections.",
     "2018-09-23", None, 300000, 500000),
    ("Gramin Rozgar Guarantee Scheme", "GRGS-2005", 4, "MAJOR",
     "Guarantees 100 days of wage employment per year to rural adult households.",
     "2005-02-02", None, 15000, 25000),
    ("Ujjwala Rasoi Yojana", "URY-2016", 4, "MAJOR",
     "Free LPG connections for BPL women in rural areas to reduce dependence on firewood.",
     "2016-05-01", None, 1600, 3200),
    ("Surya Shakti Solar Subsidy", "SSSS-2024", 7, "MINOR",
     "Rooftop solar panel subsidy for households to reduce electricity bills.",
     "2024-02-13", None, 30000, 78000),
    ("Naari Shakti Udyam Yojana", "NSUY-2020", 5, "MINOR",
     "Micro-enterprise support and training for women from SC/ST/OBC backgrounds.",
     "2020-03-08", None, 50000, 100000),
    ("SC ST Scholarship Scheme", "SCSS-2008", 6, "MINOR",
     "Merit-cum-means scholarship for SC/ST students in higher education.",
     "2008-07-01", None, 12000, 36000),
    # Demo: this one has ended, so applying must be blocked ("within its dates").
    ("Kisan Yantra Anudan", "KYA-2021", 1, "MINOR",
     "Subsidy on modern farming equipment for small and marginal farmers.",
     "2021-06-01", "2026-03-31", 25000, 100000),
    ("Divyang Sahayata Yojana", "DSY-2015", 6, "MINOR",
     "Assistive devices and monthly pension for persons with benchmark disabilities.",
     "2015-12-03", None, 3000, 10000),
]

# scheme_id -> min_age, max_age, max_income, min_income, categories, location, gender, min_land
RULES = {
    1: (18, 75, 250000, 0, "ALL", "ALL", "ALL", 0.1),
    2: (21, 70, 300000, 0, "ALL", "RURAL", "ALL", 0),
    3: (0, 120, 500000, 0, "ALL", "ALL", "ALL", 0),
    4: (18, 60, None, 0, "ALL", "RURAL", "ALL", 0),
    5: (18, 120, 200000, 0, "ALL", "ALL", "F", 0),
    6: (21, 120, 1500000, 100000, "ALL", "ALL", "ALL", 0),
    7: (18, 55, 500000, 0, "SC,ST,OBC", "ALL", "F", 0),
    8: (18, 30, 250000, 0, "SC,ST", "ALL", "ALL", 0),
    9: (18, 70, 350000, 0, "ALL", "ALL", "ALL", 0.5),
    10: (0, 120, None, 0, "ALL", "ALL", "ALL", 0),
}

# FY 2024-25 budgets from the Oracle script, except Divyang Sahayata, which is
# deliberately tiny so the "insufficient fund pool" error can be demonstrated.
BUDGETS = {1: 75e9, 2: 54e9, 3: 76e9, 4: 89e9, 5: 16e9, 6: 7.5e9,
           7: 2e9, 8: 4.5e9, 9: 3.5e9, 10: 5000}

OFFICERS = [
    ("Central Supervisor NIC", "SUP000", 1, "National Coordinator GSMS", None, None, "0110000000", "2020-01-01"),
    ("Rajendra Kumar Sharma", "EMP001", 1, "District Agriculture Officer", "Lucknow", "Uttar Pradesh", "9415001111", "2010-06-15"),
    ("Sunita Devi Yadav", "EMP002", 2, "Block Development Officer", "Varanasi", "Uttar Pradesh", "9415002222", "2012-03-20"),
    ("Amarjit Singh Gill", "EMP003", 3, "District Health Officer", "Ludhiana", "Punjab", "9814003333", "2008-09-01"),
    ("Priya Ramesh Nair", "EMP004", 4, "Programme Officer MGNREGS", "Patna", "Bihar", "7234004444", "2015-01-10"),
    ("Mohan Lal Verma", "EMP005", 1, "Agriculture Extension Officer", "Jaipur", "Rajasthan", "9928005555", "2011-07-22"),
    ("Fatima Begum Khan", "EMP006", 5, "Child Development Project Officer", "Bhopal", "Madhya Pradesh", "9301006666", "2013-04-05"),
    ("Venkatesh Subramaniam", "EMP007", 7, "Solar Energy Manager", "Chennai", "Tamil Nadu", "9445007777", "2016-08-18"),
    ("Kavita Arun Patil", "EMP008", 2, "Housing Welfare Officer", "Pune", "Maharashtra", "9423008888", "2014-11-30"),
    ("Suresh Chandra Meena", "EMP009", 6, "Social Welfare Officer", "Ajmer", "Rajasthan", "9928009999", "2009-05-12"),
    ("Anitha Krishnaswamy", "EMP010", 3, "Primary Health Officer", "Coimbatore", "Tamil Nadu", "9445010000", "2017-02-28"),
    ("Gurpreet Singh Bhatia", "EMP011", 4, "Block Level Facilitator", "Amritsar", "Punjab", "9814011111", "2010-10-10"),
    ("Dinesh Prasad Dubey", "EMP012", 1, "Senior Agriculture Officer", "Gorakhpur", "Uttar Pradesh", "9415012222", "2007-03-15"),
    ("Meena Ravi Kumar", "EMP013", 5, "District Women Welfare Officer", "Hyderabad", "Telangana", "9040013333", "2012-09-25"),
    ("Bikram Jit Mahato", "EMP014", 4, "MGNREGS Programme Officer", "Ranchi", "Jharkhand", "7004014444", "2014-04-01"),
    ("Sarita Bhatt", "EMP015", 3, "Block Medical Officer", "Dehradun", "Uttarakhand", "9456015555", "2016-12-10"),
    ("Ramesh Narayan Pillai", "EMP016", 2, "Urban Housing Officer", "Thiruvananthapuram", "Kerala", "9744016666", "2011-07-04"),
    ("Lakshmi Bai Sahu", "EMP017", 6, "Tribal Welfare Officer", "Raipur", "Chhattisgarh", "7049017777", "2013-08-20"),
    ("Arjun Dev Thakur", "EMP018", 7, "Renewable Energy Officer", "Shimla", "Himachal Pradesh", "9816018888", "2019-01-15"),
    ("Parveen Akhtar", "EMP019", 4, "Rural Development Officer", "Guwahati", "Assam", "9435019999", "2015-03-22"),
    ("Sukhdev Singh Sandhu", "EMP020", 1, "Kisan Seva Kendra Manager", "Bathinda", "Punjab", "9814020000", "2008-11-11"),
    ("Geeta Rani Mishra", "EMP021", 5, "Anganwadi Supervisor", "Prayagraj", "Uttar Pradesh", "9415021111", "2010-05-30"),
    ("Md Iqbal Hussain", "EMP022", 3, "District Immunisation Officer", "Muzaffarpur", "Bihar", "7234022222", "2013-02-14"),
    ("Devika Shankar Rao", "EMP023", 6, "SC ST Development Officer", "Vijayawada", "Andhra Pradesh", "8332023333", "2017-07-01"),
    ("Harcharan Singh Mann", "EMP024", 1, "Agriculture Technology Manager", "Patiala", "Punjab", "9814024444", "2009-04-06"),
    ("Rekha Jha", "EMP025", 4, "Block Programme Manager", "Darbhanga", "Bihar", "7234025555", "2016-09-18"),
    ("Anil Shankar Tiwari", "EMP026", 2, "PM Awas Officer", "Agra", "Uttar Pradesh", "9415026666", "2012-01-25"),
    ("Manjula Devi Nair", "EMP027", 5, "Child Welfare Officer", "Kozhikode", "Kerala", "9744027777", "2018-03-08"),
    ("Prakash Rao Desai", "EMP028", 7, "Solar Mission Coordinator", "Gandhinagar", "Gujarat", "9979028888", "2020-05-01"),
    ("Champa Bai Rawat", "EMP029", 6, "Divyang Welfare Coordinator", "Indore", "Madhya Pradesh", "9301029999", "2015-11-20"),
    ("Nandita Ghosh", "EMP030", 3, "Health Programme Officer", "Kolkata", "West Bengal", "9831030000", "2014-06-12"),
]

MALE = ["Rajesh", "Suresh", "Dinesh", "Ramesh", "Mahesh", "Arjun", "Pradeep", "Santosh", "Harish",
        "Anil", "Vijay", "Sanjay", "Gurpreet", "Amarjit", "Imran", "Farhan", "Venkatesh", "Bikash",
        "Partha", "Rohit", "Amit", "Vikas", "Ashok", "Deepak", "Govind", "Kuldeep", "Baldev", "Ravi"]
FEMALE = ["Sunita", "Anita", "Kavita", "Savita", "Mamta", "Seema", "Geeta", "Rekha", "Usha", "Meena",
          "Asha", "Nisha", "Manpreet", "Fatima", "Aisha", "Nasreen", "Lakshmi", "Kamala", "Radha",
          "Sudha", "Rohini", "Pushpa", "Madhuri", "Archana", "Priya", "Pooja", "Neha", "Divya", "Ritu"]
SURNAMES = ["Sharma", "Verma", "Gupta", "Singh", "Kumar", "Yadav", "Patel", "Shah", "Joshi", "Mishra",
            "Tiwari", "Pandey", "Rao", "Reddy", "Naidu", "Iyer", "Pillai", "Nair", "Das", "Ghosh",
            "Bose", "Mehta", "Desai", "Khan", "Ansari", "Gill", "Sandhu", "Meena", "Mahato", "Sahu"]
DISTRICTS = {
    "Uttar Pradesh": ["Lucknow", "Varanasi", "Agra", "Kanpur", "Prayagraj", "Gorakhpur"],
    "Maharashtra": ["Pune", "Mumbai", "Nagpur", "Nashik"],
    "Bihar": ["Patna", "Gaya", "Muzaffarpur", "Darbhanga"],
    "West Bengal": ["Kolkata", "Howrah", "Nadia", "Malda"],
    "Madhya Pradesh": ["Bhopal", "Indore", "Gwalior", "Jabalpur"],
    "Rajasthan": ["Jaipur", "Jodhpur", "Udaipur", "Ajmer"],
    "Tamil Nadu": ["Chennai", "Coimbatore", "Madurai"],
    "Punjab": ["Ludhiana", "Amritsar", "Patiala", "Bathinda"],
    "Gujarat": ["Ahmedabad", "Surat", "Vadodara"],
    "Telangana": ["Hyderabad", "Warangal"],
}
STATE_WEIGHTS = [17, 9, 9, 8, 5, 5, 4, 4, 4, 3]
CATEGORIES = ["SC"] * 17 + ["ST"] * 8 + ["OBC"] * 40 + ["GEN"] * 35
OCCUPATIONS = ["Farmer", "Farmer", "Farmer", "Agricultural Labourer", "Agricultural Labourer",
               "Daily Wage Labourer", "Construction Worker", "Small Trader", "Shopkeeper", "Tailor",
               "Weaver", "Artisan", "Government Employee", "Private Sector Employee", "Self Employed",
               "Driver", "Teacher", "ASHA Worker", "Student", "Unemployed", "Retired", "Domestic Worker"]
IFSC = ["SBIN0001234", "SBIN0005678", "PUNB0012300", "UBIN0012345", "BKID0001234",
        "CNRB0001234", "HDFC0001234", "ICIC0001234", "BARB0001234", "IOBA0001234"]


# ---------------------------------------------------------------- business rules
# Python copies of the Java service rules, so generated applications are valid.
def age_on(dob, on=REF_DATE):
    return on.year - dob.year - ((on.month, on.day) < (dob.month, dob.day))


def eligible(c, sid):
    s = SCHEMES[sid - 1]
    if s[6] and date.fromisoformat(s[6]) < REF_DATE:
        return False
    mn, mx, maxinc, mininc, cats, loc, gen, land = RULES[sid]
    a = age_on(c["date_of_birth"])
    return (mn <= a <= mx
            and (maxinc is None or c["annual_income"] <= maxinc)
            and c["annual_income"] >= mininc
            and (cats == "ALL" or c["category"] in cats.split(","))
            and (loc == "ALL" or c["location_type"] == loc)
            and (gen == "ALL" or c["gender"] == gen)
            and (land == 0 or c["land_holding_acres"] >= land))


def benefit(c, sid):
    base, mx = SCHEMES[sid - 1][7], SCHEMES[sid - 1][8]
    inc = c["annual_income"]
    f = 1.0 if inc <= 50000 else .88 if inc <= 150000 else .75 if inc <= 300000 else .60 if inc <= 500000 else .40
    b = base * f
    if c["category"] in ("SC", "ST"):
        b *= 1.20
    elif c["category"] == "OBC":
        b *= 1.10
    if c["location_type"] == "RURAL":
        b *= 1.08
    if age_on(c["date_of_birth"]) >= 60:
        b *= 1.12
    return min(round(b, 2), mx)


def priority(c):
    inc = c["annual_income"]
    s = 50 if inc <= 50000 else 44 if inc <= 100000 else 36 if inc <= 200000 else 26 if inc <= 350000 else 16 if inc <= 500000 else 5
    s += {"ST": 25, "SC": 22, "OBC": 14}.get(c["category"], 5)
    s += 15 if c["location_type"] == "RURAL" else 5
    if age_on(c["date_of_birth"]) >= 60:
        s += 10
    return s


# ---------------------------------------------------------------- citizens
def dob_for_age(a):
    return REF_DATE - timedelta(days=a * 365 + rng.randint(30, 330))


citizens = []


def add_citizen(**c):
    n = len(citizens) + 1
    c.setdefault("aadhaar_number", f"7000{n:08d}")
    c.setdefault("bank_account", f"ACCT{n:012d}")
    c.setdefault("ifsc_code", rng.choice(IFSC))
    c.setdefault("pincode", str(rng.randint(110001, 799999)))
    c.setdefault("phone", f"9{rng.randint(100000000, 999999999)}")
    c.setdefault("is_verified", "Y")
    c.setdefault("registration_date", REF_DATE - timedelta(days=rng.randint(10, 365)))
    citizens.append(c)
    return n


# Demo personas with logins - each one exercises a test case from the plan.
PERSONAS = [
    # username, notes, citizen fields
    ("ramu", "eligible farmer: Kisan Samman, Gramin Awas, Swasthya; already has a disbursed KSY payment",
     dict(full_name="Ramu Prasad Yadav", gender="M", date_of_birth=date(1978, 4, 12), category="OBC",
          annual_income=85000, occupation="Farmer", land_holding_acres=2.5, location_type="RURAL",
          village_town="Village-214", district="Gorakhpur", state="Uttar Pradesh")),
    ("savitri", "rural SC woman: Ujjwala, Naari Shakti eligible; has a pending Ujjwala application",
     dict(full_name="Savitri Devi Paswan", gender="F", date_of_birth=date(1990, 9, 3), category="SC",
          annual_income=60000, occupation="Domestic Worker", land_holding_acres=0, location_type="RURAL",
          village_town="Village-88", district="Gaya", state="Bihar")),
    ("arjunm", "urban GEN, income 9L: INELIGIBLE for most schemes (income/location); Solar eligible",
     dict(full_name="Arjun Mehta", gender="M", date_of_birth=date(1985, 1, 20), category="GEN",
          annual_income=900000, occupation="Private Sector Employee", land_holding_acres=0,
          location_type="URBAN", village_town="Ahmedabad", district="Ahmedabad", state="Gujarat")),
    ("kavyas", "ST student age 21: SC ST Scholarship eligible; was REJECTED once, so may re-apply",
     dict(full_name="Kavya Soren", gender="F", date_of_birth=date(2005, 6, 15), category="ST",
          annual_income=120000, occupation="Student", land_holding_acres=0, location_type="RURAL",
          village_town="Village-501", district="Ranchi", state="Jharkhand")),
    ("harbhajan", "senior farmer age 68: Kisan Yantra rule fits but the scheme has ENDED (date check)",
     dict(full_name="Harbhajan Singh Sandhu", gender="M", date_of_birth=date(1958, 2, 2), category="GEN",
          annual_income=180000, occupation="Farmer", land_holding_acres=4.0, location_type="RURAL",
          village_town="Village-37", district="Bathinda", state="Punjab")),
    ("meenak", "Divyang Sahayata applicant: tiny fund pool -> InsufficientFundException on approval",
     dict(full_name="Meena Kumari", gender="F", date_of_birth=date(1972, 11, 30), category="SC",
          annual_income=40000, occupation="Unemployed", land_holding_acres=0, location_type="RURAL",
          village_town="Village-640", district="Varanasi", state="Uttar Pradesh", is_verified="N")),
]
persona_ids = {}
for uname, _, fields in PERSONAS:
    persona_ids[uname] = add_citizen(**fields)

state_names = list(DISTRICTS)
for i in range(RANDOM_CITIZENS):
    g = "M" if rng.random() <= 0.515 else "F"
    r = rng.random() * 100
    a = rng.randint(18, 35) if r <= 45 else rng.randint(36, 55) if r <= 80 else rng.randint(56, 75)
    st = rng.choices(state_names, STATE_WEIGHTS)[0]
    rural = rng.random() <= 0.65
    dist = rng.choice(DISTRICTS[st])
    r = rng.random() * 100
    lo, hi = ((20000, 100000) if r <= 40 else (100000, 250000) if r <= 70 else
              (250000, 500000) if r <= 85 else (500000, 1000000) if r <= 95 else (1000000, 3000000))
    occ = rng.choice(OCCUPATIONS)
    add_citizen(
        full_name=f"{rng.choice(MALE if g == 'M' else FEMALE)} {rng.choice(SURNAMES)}",
        gender=g, date_of_birth=dob_for_age(a), category=rng.choice(CATEGORIES),
        annual_income=float(round(rng.randint(lo, hi), -2)), occupation=occ,
        land_holding_acres=round(rng.uniform(0.5, 8), 1) if occ in ("Farmer", "Agricultural Labourer") else 0,
        location_type="RURAL" if rural else "URBAN",
        village_town=f"Village-{rng.randint(1, 999)}" if rural else dist,
        district=dist, state=st, is_verified="Y" if rng.random() > 0.3 else "N")

# ---------------------------------------------------------------- applications
officers_by_dept = {}
for idx, o in enumerate(OFFICERS, start=1):
    if o[1] != "SUP000":
        officers_by_dept.setdefault(o[2], []).append(idx)
emp_code = {idx: o[1].lower() for idx, o in enumerate(OFFICERS, start=1)}

applications, audits, disbursements = [], [], []
disbursed = {sid: 0.0 for sid in BUDGETS}


def add_application(cid, sid, final_status, apply_date, reason=None):
    c = citizens[cid - 1]
    app_id = len(applications) + 1
    off = rng.choice(officers_by_dept[SCHEMES[sid - 1][2]])
    decided = final_status in ("APPROVED", "REJECTED", "DISBURSED")
    decision_date = apply_date + timedelta(days=rng.randint(3, 25)) if decided else None
    amt = benefit(c, sid) if final_status in ("APPROVED", "DISBURSED") else None
    applications.append(dict(
        citizen_id=cid, scheme_id=sid,
        officer_id=off if final_status != "SUBMITTED" else None,
        apply_date=apply_date, status=final_status, priority_score=float(priority(c)),
        benefit_amount=amt, decision_date=decision_date,
        rejection_reason=reason if final_status == "REJECTED" else None,
        remarks="Self-applied"))
    citizen_user = f"citizen{cid}"
    for u, _, _ in PERSONAS:
        if persona_ids[u] == cid:
            citizen_user = u
    trail = [(None, "SUBMITTED", citizen_user, apply_date)]
    review_day = apply_date + timedelta(days=rng.randint(1, 2))
    if final_status != "SUBMITTED":
        trail.append(("SUBMITTED", "UNDER_REVIEW", emp_code[off], review_day))
    if final_status in ("APPROVED", "DISBURSED"):
        trail.append(("UNDER_REVIEW", "APPROVED", emp_code[off], decision_date))
    if final_status == "REJECTED":
        trail.append(("UNDER_REVIEW", "REJECTED", emp_code[off], decision_date))
    if final_status == "DISBURSED":
        pay_day = decision_date + timedelta(days=rng.randint(1, 5))
        trail.append(("APPROVED", "DISBURSED", emp_code[off], pay_day))
        disbursements.append(dict(
            application_id=app_id, amount=amt, disbursement_date=pay_day, payment_mode="DBT",
            transaction_ref=f"TXN{pay_day.strftime('%Y%m%d')}{app_id:08d}",
            bank_account=c["bank_account"], status="PROCESSED", disbursed_by=off))
        disbursed[sid] += amt
    for old, new, who, d in trail:
        audits.append(dict(application_id=app_id, old_status=old, new_status=new, changed_by=who,
                           change_date=f"{d.isoformat()} {rng.randint(9, 17):02d}:{rng.randint(0, 59):02d}:00"))


# persona applications (fixed, so the demo script is predictable)
P = persona_ids
add_application(P["ramu"], 1, "DISBURSED", REF_DATE - timedelta(days=120))
add_application(P["ramu"], 3, "UNDER_REVIEW", REF_DATE - timedelta(days=6))
add_application(P["savitri"], 5, "SUBMITTED", REF_DATE - timedelta(days=2))
add_application(P["kavyas"], 8, "REJECTED", REF_DATE - timedelta(days=60),
                reason="Income certificate missing; please re-apply with documents")
add_application(P["ramu"], 10, "DISBURSED", REF_DATE - timedelta(days=90))   # drains the DSY pool
add_application(P["meenak"], 10, "UNDER_REVIEW", REF_DATE - timedelta(days=5))  # approving this must fail
add_application(P["meenak"], 3, "SUBMITTED", REF_DATE - timedelta(days=1))

REJECT_REASONS = ["Documents not verified", "Bank account details mismatch",
                  "Income certificate expired", "Duplicate household entry found"]
live = {(a["citizen_id"], a["scheme_id"]) for a in applications}
for cid in range(len(PERSONAS) + 1, len(citizens) + 1):
    for sid in rng.sample(range(1, 11), 3):
        if sid == 10 or (cid, sid) in live or not eligible(citizens[cid - 1], sid):
            continue  # DSY pool kept for the insufficient-funds demo
        st = rng.choices(["SUBMITTED", "UNDER_REVIEW", "APPROVED", "REJECTED", "DISBURSED"],
                         [20, 20, 15, 15, 30])[0]
        days_ago = rng.randint(3, 30) if st in ("SUBMITTED", "UNDER_REVIEW") else rng.randint(35, 300)
        add_application(cid, sid, st, REF_DATE - timedelta(days=days_ago),
                        reason=rng.choice(REJECT_REASONS))
        live.add((cid, sid))

# meenak's DSY payment must leave less than her next benefit in the pool
assert BUDGETS[10] - disbursed[10] < benefit(citizens[P["meenak"] - 1], 10)

# ---------------------------------------------------------------- documents
documents = []
for uname, cid in persona_ids.items():
    c = citizens[cid - 1]
    docs = [("AADHAAR", c["aadhaar_number"]), ("BANK_PASSBOOK", c["bank_account"]),
            ("INCOME_CERT", f"INC/{cid:05d}/2026")]
    if c["category"] != "GEN":
        docs.append(("CASTE_CERT", f"CST/{cid:05d}"))
    if c["land_holding_acres"] > 0:
        docs.append(("LAND_RECORD", f"KHASRA-{rng.randint(100, 999)}"))
    for t, num in docs:
        verified = uname not in ("meenak", "kavyas") or t == "AADHAAR"
        documents.append(dict(citizen_id=cid, doc_type=t, doc_number=num,
                              upload_date=c["registration_date"],
                              status="VERIFIED" if verified else "PENDING",
                              verified_by=2 if verified else None))


# ---------------------------------------------------------------- write SQL
def build_sql():
    out = ["-- ============================================================",
           "--  GSMS demo seed data (SQLite). GENERATED by tools/generate_seed.py",
           "--  Do not edit by hand: change the generator and re-run it.",
           "--  All people, IDs and accounts are fictional demo data.",
           f"--  Reference date: {REF_DATE}",
           "-- ============================================================",
           "PRAGMA foreign_keys = ON;", "BEGIN TRANSACTION;", ""]

    out.append("-- departments")
    for n, code, m, head, yr in DEPARTMENTS:
        out.append(insert("department", dict(department_name=n, department_code=code, ministry=m,
                                             head_name=head, established_year=yr)))
    out.append("\n-- schemes")
    for n, code, d, t, desc, launch, end, base, mx in SCHEMES:
        out.append(insert("scheme", dict(scheme_name=n, scheme_code=code, department_id=d, scheme_type=t,
                                         description=desc, launch_date=launch, end_date=end,
                                         base_benefit_amount=float(base), max_benefit_amount=float(mx))))
    out.append("\n-- eligibility rules")
    for sid, (mn, mx, maxi, mini, cats, loc, gen, land) in RULES.items():
        out.append(insert("scheme_eligibility_rules", dict(
            scheme_id=sid, min_age=mn, max_age=mx, max_income=None if maxi is None else float(maxi),
            min_income=float(mini), allowed_categories=cats, location_type=loc,
            gender_restriction=gen, min_land_acres=float(land))))
    out.append("\n-- fund pools (disbursed_amount = sum of seeded disbursements)")
    for sid, b in BUDGETS.items():
        out.append(insert("scheme_fund_pool", dict(scheme_id=sid, financial_year="2026-27",
                                                   total_budget=float(b),
                                                   disbursed_amount=round(disbursed[sid], 2),
                                                   last_updated=REF_DATE)))
    out.append("\n-- officers")
    for n, code, d, des, dist, st, ph, jd in OFFICERS:
        out.append(insert("officer", dict(officer_name=n, employee_code=code, department_id=d,
                                          designation=des, assigned_district=dist, assigned_state=st,
                                          phone=ph, join_date=jd)))
    out.append(f"\n-- citizens ({len(PERSONAS)} demo personas + {RANDOM_CITIZENS} generated)")
    for c in citizens:
        out.append(insert("citizen", c))

    out.append("\n-- user accounts (plain-text passwords: academic demo only)")
    out.append(insert("user_account", dict(username="admin", password="admin123", role="ADMIN")))
    for idx, o in enumerate(OFFICERS, start=1):
        out.append(insert("user_account", dict(username=o[1].lower(), password="officer123",
                                               role="OFFICER", officer_id=idx)))
    for uname, note, _ in PERSONAS:
        out.append(f"-- {uname}: {note}")
        out.append(insert("user_account", dict(username=uname, password="citizen123",
                                               role="CITIZEN", citizen_id=persona_ids[uname])))
    for cid in range(len(PERSONAS) + 1, len(citizens) + 1):
        out.append(insert("user_account", dict(username=f"citizen{cid}", password="citizen123",
                                               role="CITIZEN", citizen_id=cid)))

    out.append("\n-- citizen documents")
    for d in documents:
        out.append(insert("citizen_documents", d))
    out.append(f"\n-- applications ({len(applications)})")
    for a in applications:
        out.append(insert("application", a))
    out.append(f"\n-- disbursements ({len(disbursements)})")
    for d in disbursements:
        out.append(insert("fund_disbursement", d))
    out.append(f"\n-- audit trail ({len(audits)})")
    for a in audits:
        out.append(insert("application_audit_log", a))
    out += ["", "COMMIT;", ""]
    return "\n".join(out)


def build_db():
    DB_FILE.parent.mkdir(parents=True, exist_ok=True)
    if DB_FILE.exists():
        DB_FILE.unlink()
    con = sqlite3.connect(DB_FILE)
    con.execute("PRAGMA foreign_keys = ON")
    con.executescript(SCHEMA_FILE.read_text(encoding="utf-8"))
    con.executescript(SEED_FILE.read_text(encoding="utf-8"))
    return con


if __name__ == "__main__":
    SEED_FILE.write_text(build_sql(), encoding="utf-8")
    print(f"wrote {SEED_FILE.relative_to(ROOT)}: {len(citizens)} citizens, "
          f"{len(applications)} applications, {len(disbursements)} disbursements, {len(audits)} audit rows")
    if "--build" in sys.argv:
        con = build_db()
        print(f"built {DB_FILE.relative_to(ROOT)}")
        for t in ["department", "scheme", "scheme_eligibility_rules", "scheme_fund_pool", "officer",
                  "citizen", "user_account", "citizen_documents", "application",
                  "fund_disbursement", "application_audit_log"]:
            print(f"  {t:26s} {con.execute(f'SELECT COUNT(*) FROM {t}').fetchone()[0]}")
        con.close()
