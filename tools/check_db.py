import sqlite3, sys
con = sqlite3.connect(sys.argv[1]); con.execute("PRAGMA foreign_keys = ON")
def expect_fail(label, sql):
    try:
        con.execute("SAVEPOINT t"); con.execute(sql); print("NOT BLOCKED:", label)
    except sqlite3.IntegrityError as e: print("blocked ok :", label, "->", e)
    finally: con.execute("ROLLBACK TO t"); con.execute("RELEASE t")
ramu = con.execute("SELECT citizen_id FROM user_account WHERE username='ramu'").fetchone()[0]
kavya = con.execute("SELECT citizen_id FROM user_account WHERE username='kavyas'").fetchone()[0]
expect_fail("duplicate live application", f"INSERT INTO application(citizen_id,scheme_id) VALUES({ramu},1)")
expect_fail("overdraw fund pool", "UPDATE scheme_fund_pool SET disbursed_amount=disbursed_amount+3888 WHERE scheme_id=10")
expect_fail("bad aadhaar", "INSERT INTO citizen(aadhaar_number,full_name,gender,date_of_birth,category,annual_income,location_type,village_town,district,state,bank_account,ifsc_code) VALUES('12AB','x','M','2000-01-01','GEN',1,'URBAN','a','b','c','zz','SBIN0001234')")
expect_fail("bad date format", "UPDATE scheme SET launch_date='24/02/2019' WHERE scheme_id=1")
expect_fail("FK: unknown scheme", f"INSERT INTO application(citizen_id,scheme_id) VALUES({ramu},999)")
expect_fail("reject without reason", "UPDATE application SET status='REJECTED', officer_id=2, decision_date='2026-11-28' WHERE status='SUBMITTED' AND rejection_reason IS NULL")
expect_fail("officer account w/o officer_id", "INSERT INTO user_account(username,password,role) VALUES('bad','secret1','OFFICER')")
expect_fail("duplicate username (case)", "INSERT INTO user_account(username,password,role) VALUES('ADMIN','secret1','ADMIN')")
con.execute("SAVEPOINT r"); con.execute(f"INSERT INTO application(citizen_id,scheme_id) VALUES({kavya},8)"); print("allowed ok : re-apply after REJECTED"); con.execute("ROLLBACK TO r")
print(con.execute("SELECT scheme_name,total_budget,disbursed_amount,remaining_budget,budget_status FROM v_scheme_fund_status WHERE scheme_id IN (1,10)").fetchall())
bad = con.execute("SELECT p.scheme_id FROM scheme_fund_pool p LEFT JOIN (SELECT a.scheme_id, SUM(f.amount) s FROM fund_disbursement f JOIN application a USING(application_id) GROUP BY a.scheme_id) x USING(scheme_id) WHERE ROUND(p.disbursed_amount,2) <> ROUND(IFNULL(x.s,0),2)").fetchall()
print("pool totals match disbursements:", not bad)
print("status counts:", con.execute("SELECT status,COUNT(*) FROM application GROUP BY status").fetchall())
print(con.execute("PRAGMA foreign_key_check").fetchall() or "foreign_key_check clean")
print(con.execute("SELECT * FROM v_officer_performance ORDER BY total_handled DESC LIMIT 2").fetchall())
