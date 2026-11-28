package com.gsms.service;

import com.gsms.exception.InvalidOperationException;
import com.gsms.exception.ValidationException;
import com.gsms.model.Officer;
import com.gsms.model.Role;
import com.gsms.model.Scheme;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminAndFilesTest extends TestDb {

    private final AdminService admin = new AdminService();

    @Test
    void budgetCannotDropBelowWhatWasPaid() throws Exception {
        loginAs("admin");
        Scheme s = admin.schemes().stream().filter(x -> x.getId() == 10).findFirst().orElseThrow();
        s.getFundPool().setTotalBudget(100);   // 3,136 already paid
        ValidationException e = assertThrows(ValidationException.class, () -> admin.saveScheme(s));
        assertTrue(e.getMessage().contains("already paid"));
    }

    @Test
    void schemeWithApplicationsCannotBeDeleted() throws Exception {
        loginAs("admin");
        assertThrows(InvalidOperationException.class, () -> admin.deleteScheme(1));
        assertThrows(InvalidOperationException.class, () -> admin.deleteDepartment(1));
    }

    @Test
    void createSchemeWithRuleAndBudget() throws Exception {
        loginAs("admin");
        Scheme s = admin.schemes().get(0);
        s.setId(0);
        s.setName("Test Scheme");
        s.setCode("TST-1");
        s.setEndDate(LocalDate.now().plusYears(1));
        Scheme saved = admin.saveScheme(s);
        assertTrue(saved.getId() > 10);
        assertEquals(0, saved.getFundPool().getDisbursedAmount());
        assertEquals(s.getRule().getMaxAge(), saved.getRule().getMaxAge());
    }

    @Test
    void newOfficerGetsALogin() throws Exception {
        loginAs("admin");
        Officer o = new Officer();
        o.setFullName("New Officer");
        o.setEmployeeCode("EMP099");
        o.setDepartmentId(3);
        o.setJoinDate(LocalDate.now());
        admin.saveOfficer(o, "welcome1");
        assertEquals(Role.OFFICER, auth.login("emp099", "welcome1").getRole());
        loginAs("admin");
        assertThrows(ValidationException.class, () -> admin.saveOfficer(o.getId() == 0 ? o : copyAsNew(o), "welcome1"));
    }

    private static Officer copyAsNew(Officer o) {
        Officer c = new Officer();
        c.setFullName(o.getFullName());
        c.setEmployeeCode(o.getEmployeeCode());
        c.setDepartmentId(o.getDepartmentId());
        c.setJoinDate(o.getJoinDate());
        return c;
    }

    @Test
    void everyReportRunsAndExports() throws Exception {
        loginAs("admin");
        ReportService reports = new ReportService();
        for (String name : reports.reportNames()) {
            ReportTable t = reports.run(name);
            assertFalse(t.rows().isEmpty(), name + " returned no rows");
            assertEquals(t.headers().size(), t.rows().get(0).size());
        }
        ReportTable t = reports.run("Fund usage");
        File csv = reports.export(t, new File("target/test-exports/fund.csv"));
        File txt = reports.export(t, new File("target/test-exports/fund.txt"));
        List<String> lines = Files.readAllLines(csv.toPath(), StandardCharsets.UTF_8);
        assertEquals(t.rows().size() + 1, lines.size());
        assertTrue(Files.readString(txt.toPath()).contains("FUND USAGE"));
    }

    @Test
    void backupAndRestoreRoundTrip() throws Exception {
        loginAs("admin");
        BackupService backups = new BackupService();
        File file = backups.backupSchemes();
        assertTrue(file.exists());
        SchemeBackup read = backups.read(file);
        assertEquals(10, read.getSchemes().size());
        assertEquals("admin", read.getCreatedBy());

        Scheme s = admin.schemes().get(0);
        String original = s.getDescription();
        s.setDescription("changed after backup");
        admin.saveScheme(s);
        assertEquals(10, backups.restore(read));
        assertEquals(original, new SchemeService().getScheme(s.getId()).getDescription());
    }
}
