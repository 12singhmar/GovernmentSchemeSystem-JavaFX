package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.EligibilityRule;

import java.sql.Connection;

/** Rules are read through SchemeDAO's join; this DAO only writes them. */
public class EligibilityRuleDAO extends JdbcDAO {

    /** Insert the scheme's rule, or replace it if one already exists (one rule per scheme). */
    public void save(Connection con, EligibilityRule r) throws DataAccessException {
        update(con, "INSERT INTO scheme_eligibility_rules (scheme_id, min_age, max_age, max_income, min_income,"
                        + " allowed_categories, location_type, gender_restriction, min_land_acres)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
                        + " ON CONFLICT(scheme_id) DO UPDATE SET min_age = excluded.min_age, max_age = excluded.max_age,"
                        + " max_income = excluded.max_income, min_income = excluded.min_income,"
                        + " allowed_categories = excluded.allowed_categories, location_type = excluded.location_type,"
                        + " gender_restriction = excluded.gender_restriction, min_land_acres = excluded.min_land_acres",
                r.getSchemeId(), r.getMinAge(), r.getMaxAge(), r.getMaxIncome(), r.getMinIncome(),
                r.getAllowedCategories(), r.getLocationType(), r.getGenderRestriction(), r.getMinLandAcres());
    }
}
