package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.Role;
import com.gsms.model.UserAccount;
import com.gsms.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UserDAO extends JdbcDAO {

    private UserAccount map(ResultSet rs) throws SQLException {
        UserAccount u = new UserAccount();
        u.setUserId(rs.getInt("user_id"));
        u.setUsername(rs.getString("username"));
        u.setPassword(rs.getString("password"));
        u.setRole(Role.valueOf(rs.getString("role")));
        u.setCitizenId(intOrNull(rs, "citizen_id"));
        u.setOfficerId(intOrNull(rs, "officer_id"));
        u.setActive(yes(rs, "is_active"));
        u.setLastLogin(rs.getString("last_login"));
        return u;
    }

    // Returns the first matching account, or null.
    private UserAccount findOne(String sql, Object value) throws DataAccessException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, sql, value);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw error(e);
        }
    }

    // Usernames are not case-sensitive (the column is COLLATE NOCASE).
    public UserAccount findByUsername(String username) throws DataAccessException {
        return findOne("SELECT * FROM user_account WHERE username = ?", username.trim());
    }

    public UserAccount findByOfficerId(int officerId) throws DataAccessException {
        return findOne("SELECT * FROM user_account WHERE officer_id = ?", officerId);
    }

    public List<UserAccount> findByRole(Role role) throws DataAccessException {
        List<UserAccount> users = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, "SELECT * FROM user_account WHERE role = ? ORDER BY username", role);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(map(rs));
            }
        } catch (SQLException e) {
            throw error(e);
        }
        return users;
    }

    public boolean usernameExists(String username) throws DataAccessException {
        return count("SELECT COUNT(*) FROM user_account WHERE username = ?", username.trim()) > 0;
    }

    public int insert(Connection con, UserAccount u) throws DataAccessException {
        execute(con, "INSERT INTO user_account (username, password, role, citizen_id, officer_id, is_active)"
                        + " VALUES (?, ?, ?, ?, ?, ?)",
                u.getUsername().trim(), u.getPassword(), u.getRole(), u.getCitizenId(), u.getOfficerId(), u.isActive());
        return lastInsertId(con);
    }

    public void updateLastLogin(int userId) throws DataAccessException {
        execute("UPDATE user_account SET last_login = datetime('now','localtime') WHERE user_id = ?", userId);
    }

    public boolean updatePassword(int userId, String newPassword) throws DataAccessException {
        return execute("UPDATE user_account SET password = ? WHERE user_id = ?", newPassword, userId) == 1;
    }

    public boolean setActive(int userId, boolean active) throws DataAccessException {
        return execute("UPDATE user_account SET is_active = ? WHERE user_id = ?", active, userId) == 1;
    }
}
