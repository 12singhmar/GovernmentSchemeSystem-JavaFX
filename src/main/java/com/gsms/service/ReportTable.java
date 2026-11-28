package com.gsms.service;

import java.util.List;

/** A titled table of text: what the Reports screen shows and what gets exported. */
public record ReportTable(String title, List<String> headers, List<List<String>> rows) {
}
