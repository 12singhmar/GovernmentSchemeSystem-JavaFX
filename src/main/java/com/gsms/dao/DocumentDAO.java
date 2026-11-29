package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.CitizenDocument;
import com.gsms.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DocumentDAO extends JdbcDAO {

    public List<CitizenDocument> findByCitizen(int citizenId) throws DataAccessException {
        List<CitizenDocument> docs = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, "SELECT * FROM citizen_documents WHERE citizen_id = ? ORDER BY doc_type",
                     citizenId);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CitizenDocument d = new CitizenDocument();
                d.setId(rs.getInt("doc_id"));
                d.setCitizenId(rs.getInt("citizen_id"));
                d.setDocType(rs.getString("doc_type"));
                d.setDocNumber(rs.getString("doc_number"));
                d.setUploadDate(date(rs, "upload_date"));
                d.setStatus(rs.getString("status"));
                d.setVerifiedBy(intOrNull(rs, "verified_by"));
                docs.add(d);
            }
        } catch (SQLException e) {
            throw error(e);
        }
        return docs;
    }

    public void insert(CitizenDocument d) throws DataAccessException {
        execute("INSERT INTO citizen_documents (citizen_id, doc_type, doc_number) VALUES (?, ?, ?)",
                d.getCitizenId(), d.getDocType(), d.getDocNumber());
    }

    // A citizen can only remove a document that nobody has checked yet.
    public boolean deletePending(int docId, int citizenId) throws DataAccessException {
        return execute("DELETE FROM citizen_documents WHERE doc_id = ? AND citizen_id = ? AND status = 'PENDING'",
                docId, citizenId) == 1;
    }

    public boolean setStatus(int docId, String status, int officerId) throws DataAccessException {
        return execute("UPDATE citizen_documents SET status = ?, verified_by = ? WHERE doc_id = ?",
                status, officerId, docId) == 1;
    }
}
