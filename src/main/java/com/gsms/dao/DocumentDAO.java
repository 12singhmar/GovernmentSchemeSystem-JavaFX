package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.CitizenDocument;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class DocumentDAO extends JdbcDAO {

    private static CitizenDocument map(ResultSet rs) throws SQLException {
        CitizenDocument d = new CitizenDocument();
        d.setId(rs.getInt("doc_id"));
        d.setCitizenId(rs.getInt("citizen_id"));
        d.setDocType(rs.getString("doc_type"));
        d.setDocNumber(rs.getString("doc_number"));
        d.setUploadDate(date(rs, "upload_date"));
        d.setStatus(rs.getString("status"));
        d.setVerifiedBy(intOrNull(rs, "verified_by"));
        return d;
    }

    public List<CitizenDocument> findByCitizen(int citizenId) throws DataAccessException {
        return query("SELECT * FROM citizen_documents WHERE citizen_id = ? ORDER BY doc_type", DocumentDAO::map, citizenId);
    }

    public int insert(CitizenDocument d) throws DataAccessException {
        return insert("INSERT INTO citizen_documents (citizen_id, doc_type, doc_number) VALUES (?, ?, ?)",
                d.getCitizenId(), d.getDocType(), d.getDocNumber());
    }

    /** A citizen may withdraw only documents nobody has checked yet. */
    public boolean deletePending(int docId, int citizenId) throws DataAccessException {
        return update("DELETE FROM citizen_documents WHERE doc_id = ? AND citizen_id = ? AND status = 'PENDING'",
                docId, citizenId) == 1;
    }

    public boolean setStatus(int docId, String status, int officerId) throws DataAccessException {
        return update("UPDATE citizen_documents SET status = ?, verified_by = ? WHERE doc_id = ?",
                status, officerId, docId) == 1;
    }
}
