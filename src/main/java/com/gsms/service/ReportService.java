package com.gsms.service;

import com.gsms.dao.ReportDAO;
import com.gsms.exception.GsmsException;
import com.gsms.exception.InvalidOperationException;
import com.gsms.model.ApplicationStatus;
import com.gsms.util.LoggerUtil;
import com.gsms.util.Session;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/** Admin reports (replaces generate_scheme_report and the Oracle report queries) and their export. */
public class ReportService {

    private static final Logger LOG = LoggerUtil.getLogger(ReportService.class);

    /** Report name -> SQL. LinkedHashMap keeps the menu order. */
    private static final Map<String, String> REPORTS = new LinkedHashMap<>();

    static {
        REPORTS.put("Scheme-wise summary",
                "SELECT s.scheme_code AS \"Code\", s.scheme_name AS \"Scheme\", s.scheme_type AS \"Type\","
                + " COUNT(a.application_id) AS \"Applications\","
                + " SUM(CASE WHEN a.status IN ('SUBMITTED','UNDER_REVIEW') THEN 1 ELSE 0 END) AS \"Pending\","
                + " SUM(CASE WHEN a.status = 'APPROVED' THEN 1 ELSE 0 END) AS \"Approved\","
                + " SUM(CASE WHEN a.status = 'DISBURSED' THEN 1 ELSE 0 END) AS \"Disbursed\","
                + " SUM(CASE WHEN a.status = 'REJECTED' THEN 1 ELSE 0 END) AS \"Rejected\","
                + " printf('%.2f', p.disbursed_amount) AS \"Paid (Rs)\""
                + " FROM scheme s JOIN scheme_fund_pool p ON p.scheme_id = s.scheme_id"
                + " LEFT JOIN application a ON a.scheme_id = s.scheme_id"
                + " GROUP BY s.scheme_id ORDER BY p.disbursed_amount DESC");
        REPORTS.put("Department-wise summary",
                "SELECT d.department_code AS \"Code\", d.department_name AS \"Department\","
                + " COUNT(DISTINCT s.scheme_id) AS \"Schemes\","
                + " (SELECT COUNT(*) FROM officer o WHERE o.department_id = d.department_id) AS \"Officers\","
                + " COUNT(a.application_id) AS \"Applications\","
                + " SUM(CASE WHEN a.status = 'DISBURSED' THEN 1 ELSE 0 END) AS \"Paid\","
                + " printf('%.2f', IFNULL((SELECT SUM(p.disbursed_amount) FROM scheme_fund_pool p JOIN scheme s2"
                + "   ON s2.scheme_id = p.scheme_id WHERE s2.department_id = d.department_id), 0)) AS \"Paid (Rs)\""
                + " FROM department d LEFT JOIN scheme s ON s.department_id = d.department_id"
                + " LEFT JOIN application a ON a.scheme_id = s.scheme_id"
                + " GROUP BY d.department_id ORDER BY d.department_name");
        REPORTS.put("Fund usage",
                "SELECT scheme_name AS \"Scheme\", financial_year AS \"Year\","
                + " printf('%.2f', total_budget) AS \"Budget (Rs)\","
                + " printf('%.2f', disbursed_amount) AS \"Paid (Rs)\","
                + " printf('%.2f', remaining_budget) AS \"Remaining (Rs)\","
                + " printf('%.2f', utilization_pct) AS \"Used %\", budget_status AS \"Status\""
                + " FROM v_scheme_fund_status ORDER BY utilization_pct DESC");
        REPORTS.put("Application status counts",
                "SELECT status AS \"Status\", COUNT(*) AS \"Applications\","
                + " printf('%.1f', COUNT(*) * 100.0 / (SELECT COUNT(*) FROM application)) AS \"Share %\""
                + " FROM application GROUP BY status ORDER BY COUNT(*) DESC");
        REPORTS.put("Officer performance",
                "SELECT officer_name AS \"Officer\", department_name AS \"Department\","
                + " IFNULL(assigned_state, '-') AS \"State\", total_handled AS \"Handled\","
                + " approved AS \"Approved\", rejected AS \"Rejected\", avg_days AS \"Avg days to decide\""
                + " FROM v_officer_performance WHERE total_handled > 0 ORDER BY total_handled DESC");
        REPORTS.put("State-wise beneficiaries",
                "SELECT c.state AS \"State\", COUNT(DISTINCT c.citizen_id) AS \"Beneficiaries\","
                + " COUNT(f.disbursement_id) AS \"Payments\", printf('%.2f', IFNULL(SUM(f.amount), 0)) AS \"Paid (Rs)\""
                + " FROM fund_disbursement f JOIN application a ON a.application_id = f.application_id"
                + " JOIN citizen c ON c.citizen_id = a.citizen_id GROUP BY c.state ORDER BY SUM(f.amount) DESC");
    }

    private final ReportDAO reportDAO = new ReportDAO();

    public List<String> reportNames() {
        return new ArrayList<>(REPORTS.keySet());
    }

    public ReportTable run(String name) throws GsmsException {
        Session.requireAdmin();
        String sql = REPORTS.get(name);
        if (sql == null) {
            throw new InvalidOperationException("Unknown report: " + name);
        }
        ReportDAO.Rows rows = reportDAO.run(sql);
        return new ReportTable(name, rows.headers, rows.data);
    }

    public Map<ApplicationStatus, Integer> statusCounts() throws GsmsException {
        return reportDAO.statusCounts();
    }

    public double totalDisbursed() throws GsmsException {
        return reportDAO.totalDisbursed();
    }

    /** Small numbers for dashboard summary cards. */
    public Map<String, Integer> overviewCounts() throws GsmsException {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("Schemes", reportDAO.countRows("scheme"));
        m.put("Citizens", reportDAO.countRows("citizen"));
        m.put("Officers", reportDAO.countRows("officer"));
        m.put("Applications", reportDAO.countRows("application"));
        return m;
    }

    /**
     * Writes the table with character streams: .csv gives comma-separated values,
     * anything else gives a fixed-width text report.
     */
    public File export(ReportTable table, File file) throws GsmsException {
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        boolean csv = file.getName().toLowerCase().endsWith(".csv");
        try (BufferedWriter out = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            if (csv) {
                writeCsvRow(out, table.headers());
                for (List<String> row : table.rows()) {
                    writeCsvRow(out, row);
                }
            } else {
                writeText(out, table);
            }
        } catch (IOException e) {
            throw new GsmsException("Could not write " + file + ": " + e.getMessage(), e);
        }
        LOG.info("Exported '" + table.title() + "' to " + file + " by " + Session.getUsername());
        return file;
    }

    private static void writeCsvRow(BufferedWriter out, List<String> cells) throws IOException {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                out.write(',');
            }
            String c = cells.get(i);
            if (c.contains(",") || c.contains("\"") || c.contains("\n")) {
                c = "\"" + c.replace("\"", "\"\"") + "\"";
            }
            out.write(c);
        }
        out.newLine();
    }

    private static void writeText(BufferedWriter out, ReportTable t) throws IOException {
        int[] widths = new int[t.headers().size()];
        for (int i = 0; i < widths.length; i++) {
            widths[i] = t.headers().get(i).length();
            for (List<String> row : t.rows()) {
                widths[i] = Math.max(widths[i], row.get(i).length());
            }
        }
        out.write("GOVERNMENT SCHEME MANAGEMENT SYSTEM");
        out.newLine();
        out.write(t.title().toUpperCase());
        out.newLine();
        out.write("Generated " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                + " by " + Session.getUsername());
        out.newLine();
        out.newLine();
        StringBuilder rule = new StringBuilder();
        for (int i = 0; i < widths.length; i++) {
            out.write(pad(t.headers().get(i), widths[i]));
            rule.append("-".repeat(widths[i])).append("  ");
        }
        out.newLine();
        out.write(rule.toString());
        out.newLine();
        for (List<String> row : t.rows()) {
            for (int i = 0; i < widths.length; i++) {
                out.write(pad(row.get(i), widths[i]));
            }
            out.newLine();
        }
        out.newLine();
        out.write(t.rows().size() + " rows");
        out.newLine();
    }

    private static String pad(String s, int width) {
        return s + " ".repeat(width - s.length() + 2);
    }
}
