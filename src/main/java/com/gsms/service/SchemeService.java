package com.gsms.service;

import com.gsms.dao.DepartmentDAO;
import com.gsms.dao.SchemeDAO;
import com.gsms.exception.GsmsException;
import com.gsms.exception.InvalidOperationException;
import com.gsms.model.Department;
import com.gsms.model.Scheme;

import java.util.List;

// Read-only scheme and department lookups, open to every role.
public class SchemeService {

    private final SchemeDAO schemeDAO = new SchemeDAO();
    private final DepartmentDAO departmentDAO = new DepartmentDAO();

    public List<Scheme> allSchemes() throws GsmsException {
        return schemeDAO.findAll();
    }

    public Scheme getScheme(int id) throws GsmsException {
        Scheme s = schemeDAO.findById(id);
        if (s == null) {
            throw new InvalidOperationException("Scheme " + id + " not found.");
        }
        return s;
    }

    public List<Department> departments() throws GsmsException {
        return departmentDAO.findAll();
    }
}
