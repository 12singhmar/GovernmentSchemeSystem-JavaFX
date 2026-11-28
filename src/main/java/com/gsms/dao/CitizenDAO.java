package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.Citizen;
import com.gsms.util.DBConnection;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class CitizenDAO extends JdbcDAO implements BaseDAO<Citizen> {

    static Citizen map(ResultSet rs) throws SQLException {
        Citizen c = new Citizen();
        c.setId(rs.getInt("citizen_id"));
        c.setAadhaarNumber(rs.getString("aadhaar_number"));
        c.setFullName(rs.getString("full_name"));
        c.setGender(rs.getString("gender"));
        c.setDateOfBirth(date(rs, "date_of_birth"));
        c.setCategory(rs.getString("category"));
        c.setAnnualIncome(rs.getDouble("annual_income"));
        c.setOccupation(rs.getString("occupation"));
        c.setLandHoldingAcres(rs.getDouble("land_holding_acres"));
        c.setLocationType(rs.getString("location_type"));
        c.setVillageTown(rs.getString("village_town"));
        c.setDistrict(rs.getString("district"));
        c.setState(rs.getString("state"));
        c.setPincode(rs.getString("pincode"));
        c.setPhone(rs.getString("phone"));
        c.setBankAccount(rs.getString("bank_account"));
        c.setIfscCode(rs.getString("ifsc_code"));
        c.setVerified(yes(rs, "is_verified"));
        c.setRegistrationDate(date(rs, "registration_date"));
        return c;
    }

    @Override
    public Optional<Citizen> findById(int id) throws DataAccessException {
        return queryOne("SELECT * FROM citizen WHERE citizen_id = ?", CitizenDAO::map, id);
    }

    public Optional<Citizen> findById(Connection con, int id) throws DataAccessException {
        return queryOne(con, "SELECT * FROM citizen WHERE citizen_id = ?", CitizenDAO::map, id);
    }

    @Override
    public List<Citizen> findAll() throws DataAccessException {
        return query("SELECT * FROM citizen ORDER BY full_name", CitizenDAO::map);
    }

    /** Name, Aadhaar, district or state containing the text. */
    public List<Citizen> search(String text) throws DataAccessException {
        String like = "%" + text.trim() + "%";
        return query("SELECT * FROM citizen WHERE full_name LIKE ? OR aadhaar_number LIKE ? OR district LIKE ?"
                + " OR state LIKE ? ORDER BY full_name", CitizenDAO::map, like, like, like, like);
    }

    public boolean aadhaarExists(String aadhaar) throws DataAccessException {
        return count("SELECT COUNT(*) FROM citizen WHERE aadhaar_number = ?", aadhaar) > 0;
    }

    public boolean bankAccountExists(String account, int exceptCitizenId) throws DataAccessException {
        return count("SELECT COUNT(*) FROM citizen WHERE bank_account = ? AND citizen_id <> ?",
                account, exceptCitizenId) > 0;
    }

    @Override
    public int insert(Citizen c) throws DataAccessException {
        try (Connection con = DBConnection.getConnection()) {
            return insert(con, c);
        } catch (SQLException e) {
            throw wrap(e, "insert citizen");
        }
    }

    public int insert(Connection con, Citizen c) throws DataAccessException {
        return insert(con, "INSERT INTO citizen (aadhaar_number, full_name, gender, date_of_birth, category,"
                        + " annual_income, occupation, land_holding_acres, location_type, village_town, district,"
                        + " state, pincode, phone, bank_account, ifsc_code, is_verified)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'N')",
                c.getAadhaarNumber(), c.getFullName(), c.getGender(), c.getDateOfBirth(), c.getCategory(),
                c.getAnnualIncome(), c.getOccupation(), c.getLandHoldingAcres(), c.getLocationType(),
                c.getVillageTown(), c.getDistrict(), c.getState(), c.getPincode(), c.getPhone(),
                c.getBankAccount(), c.getIfscCode());
    }

    /** Profile edit. Aadhaar, gender and date of birth are identity fields and cannot be changed here. */
    @Override
    public boolean update(Citizen c) throws DataAccessException {
        return update("UPDATE citizen SET full_name = ?, category = ?, annual_income = ?, occupation = ?,"
                        + " land_holding_acres = ?, location_type = ?, village_town = ?, district = ?, state = ?,"
                        + " pincode = ?, phone = ?, bank_account = ?, ifsc_code = ? WHERE citizen_id = ?",
                c.getFullName(), c.getCategory(), c.getAnnualIncome(), c.getOccupation(), c.getLandHoldingAcres(),
                c.getLocationType(), c.getVillageTown(), c.getDistrict(), c.getState(), c.getPincode(),
                c.getPhone(), c.getBankAccount(), c.getIfscCode(), c.getId()) == 1;
    }

    public boolean setVerified(int citizenId, boolean verified) throws DataAccessException {
        return update("UPDATE citizen SET is_verified = ? WHERE citizen_id = ?", verified, citizenId) == 1;
    }

    @Override
    public boolean delete(int id) throws DataAccessException {
        return update("DELETE FROM citizen WHERE citizen_id = ?", id) == 1;
    }
}
