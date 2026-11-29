package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.Citizen;
import com.gsms.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CitizenDAO extends JdbcDAO {

    private Citizen map(ResultSet rs) throws SQLException {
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

    private List<Citizen> list(String sql, Object... values) throws DataAccessException {
        List<Citizen> citizens = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, sql, values);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                citizens.add(map(rs));
            }
        } catch (SQLException e) {
            throw error(e);
        }
        return citizens;
    }

    // Returns null if there is no such citizen.
    public Citizen findById(Connection con, int id) throws DataAccessException {
        try (PreparedStatement ps = prepare(con, "SELECT * FROM citizen WHERE citizen_id = ?", id);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw error(e);
        }
    }

    public Citizen findById(int id) throws DataAccessException {
        try (Connection con = DBConnection.getConnection()) {
            return findById(con, id);
        } catch (SQLException e) {
            throw error(e);
        }
    }

    public List<Citizen> findAll() throws DataAccessException {
        return list("SELECT * FROM citizen ORDER BY full_name");
    }

    // Matches name, Aadhaar, district or state.
    public List<Citizen> search(String text) throws DataAccessException {
        String like = "%" + text.trim() + "%";
        return list("SELECT * FROM citizen WHERE full_name LIKE ? OR aadhaar_number LIKE ? OR district LIKE ?"
                + " OR state LIKE ? ORDER BY full_name", like, like, like, like);
    }

    public boolean aadhaarExists(String aadhaar) throws DataAccessException {
        return count("SELECT COUNT(*) FROM citizen WHERE aadhaar_number = ?", aadhaar) > 0;
    }

    public boolean bankAccountExists(String account, int exceptCitizenId) throws DataAccessException {
        return count("SELECT COUNT(*) FROM citizen WHERE bank_account = ? AND citizen_id <> ?",
                account, exceptCitizenId) > 0;
    }

    public int insert(Connection con, Citizen c) throws DataAccessException {
        execute(con, "INSERT INTO citizen (aadhaar_number, full_name, gender, date_of_birth, category,"
                        + " annual_income, occupation, land_holding_acres, location_type, village_town, district,"
                        + " state, pincode, phone, bank_account, ifsc_code, is_verified)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'N')",
                c.getAadhaarNumber(), c.getFullName(), c.getGender(), c.getDateOfBirth(), c.getCategory(),
                c.getAnnualIncome(), c.getOccupation(), c.getLandHoldingAcres(), c.getLocationType(),
                c.getVillageTown(), c.getDistrict(), c.getState(), c.getPincode(), c.getPhone(),
                c.getBankAccount(), c.getIfscCode());
        return lastInsertId(con);
    }

    // Aadhaar, gender and date of birth are not part of the update; they cannot be changed.
    public boolean update(Citizen c) throws DataAccessException {
        int rows = execute("UPDATE citizen SET full_name = ?, category = ?, annual_income = ?, occupation = ?,"
                        + " land_holding_acres = ?, location_type = ?, village_town = ?, district = ?, state = ?,"
                        + " pincode = ?, phone = ?, bank_account = ?, ifsc_code = ? WHERE citizen_id = ?",
                c.getFullName(), c.getCategory(), c.getAnnualIncome(), c.getOccupation(), c.getLandHoldingAcres(),
                c.getLocationType(), c.getVillageTown(), c.getDistrict(), c.getState(), c.getPincode(),
                c.getPhone(), c.getBankAccount(), c.getIfscCode(), c.getId());
        return rows == 1;
    }

    public boolean setVerified(int citizenId, boolean verified) throws DataAccessException {
        return execute("UPDATE citizen SET is_verified = ? WHERE citizen_id = ?", verified, citizenId) == 1;
    }

    public boolean delete(int id) throws DataAccessException {
        return execute("DELETE FROM citizen WHERE citizen_id = ?", id) == 1;
    }
}
