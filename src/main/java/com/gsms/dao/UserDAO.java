package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.Role;
import com.gsms.model.UserAccount;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class UserDAO extends JdbcDAO {

    private static UserAccount map(ResultSet rs) throws SQLException {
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

    /** Usernames are case-insensitive (COLLATE NOCASE on the column). */
    public Optional<UserAccount> findByUsername(String username) throws DataAccessException {
        return queryOne("SELECT * FROM user_account WHERE username = ?", UserDAO::map, username.trim());
    }

    public Optional<UserAccount> findByOfficerId(int officerId) throws DataAccessException {
        return queryOne("SELECT * FROM user_account WHERE officer_id = ?", UserDAO::map, officerId);
    }

    public List<UserAccount> findByRole(Role role) throws DataAccessException {
        return query("SELECT * FROM user_account WHERE role = ? ORDER BY username", UserDAO::map, role);
    }

    public boolean usernameExists(String username) throws DataAccessException {
        return count("SELECT COUNT(*) FROM user_account WHERE username = ?", username.trim()) > 0;
    }

    public int insert(Connection con, UserAccount u) throws DataAccessException {
        return insert(con, "INSERT INTO user_account (username, password, role, citizen_id, officer_id, is_active)"
                        + " VALUES (?, ?, ?, ?, ?, ?)",
                u.getUsername().trim(), u.getPassword(), u.getRole(), u.getCitizenId(), u.getOfficerId(), u.isActive());
    }

    public void updateLastLogin(int userId) throws DataAccessException {
        update("UPDATE user_account SET last_login = datetime('now','localtime') WHERE user_id = ?", userId);
    }

    public boolean updatePassword(int userId, String newPassword) throws DataAccessException {
        return update("UPDATE user_account SET password = ? WHERE user_id = ?", newPassword, userId) == 1;
    }

    public boolean setActive(int userId, boolean active) throws DataAccessException {
        return update("UPDATE user_account SET is_active = ? WHERE user_id = ?", active, userId) == 1;
    }
}
