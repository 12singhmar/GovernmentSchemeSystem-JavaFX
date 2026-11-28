package com.gsms.service;

import java.util.List;

/** A report: a title, column names, and rows of text. Shown on screen and written to files. */
public class ReportTable {

    private final String title;
    private final List<String> headers;
    private final List<List<String>> rows;

    public ReportTable(String title, List<String> headers, List<List<String>> rows) {
        this.title = title;
        this.headers = headers;
        this.rows = rows;
    }

    public String getTitle() { return title; }
    public List<String> getHeaders() { return headers; }
    public List<List<String>> getRows() { return rows; }
}
