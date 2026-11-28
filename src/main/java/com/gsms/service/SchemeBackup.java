package com.gsms.service;

import com.gsms.model.Scheme;

import java.io.Serializable;
import java.util.List;

/** What a backup file holds: when, who, and every scheme with its rule and fund pool. */
public class SchemeBackup implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String createdAt;
    private final String createdBy;
    private final List<Scheme> schemes;

    public SchemeBackup(String createdAt, String createdBy, List<Scheme> schemes) {
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.schemes = schemes;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public List<Scheme> getSchemes() {
        return schemes;
    }
}
