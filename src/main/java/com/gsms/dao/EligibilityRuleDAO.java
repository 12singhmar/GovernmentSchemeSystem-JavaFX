package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.EligibilityRule;

import java.sql.Connection;

// Rules are read together with the scheme in SchemeDAO. This class only saves them.
public class EligibilityRuleDAO extends JdbcDAO {

    // One rule per scheme: insert it, or replace the existing one.
    public void save(Connection con, EligibilityRule r) throws DataAccessException {
        execute(con, "INSERT INTO scheme_eligibility_rules (scheme_id, min_age, max_age, max_income, min_income,"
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
