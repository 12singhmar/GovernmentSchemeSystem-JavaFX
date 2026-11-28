package com.gsms.service;

import com.gsms.dao.EligibilityRuleDAO;
import com.gsms.dao.FundDAO;
import com.gsms.dao.SchemeDAO;
import com.gsms.exception.GsmsException;
import com.gsms.model.FundPool;
import com.gsms.model.Scheme;
import com.gsms.util.ConfigLoader;
import com.gsms.util.LoggerUtil;
import com.gsms.util.Session;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Backs up scheme configuration (schemes, eligibility rules, budgets) with Java serialization,
 * and can restore it. Applications and payments are not touched by a restore.
 */
public class BackupService {

    private static final Logger LOG = LoggerUtil.getLogger(BackupService.class);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final SchemeDAO schemeDAO = new SchemeDAO();
    private final EligibilityRuleDAO ruleDAO = new EligibilityRuleDAO();
    private final FundDAO fundDAO = new FundDAO();

    public File backupFolder() {
        return new File(ConfigLoader.get("backup.dir", "backups"));
    }

    public File backupSchemes() throws GsmsException {
        Session.requireAdmin();
        List<Scheme> schemes = schemeDAO.findAll();
        LocalDateTime now = LocalDateTime.now();
        SchemeBackup backup = new SchemeBackup(now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                Session.getUsername(), new ArrayList<>(schemes));
        File folder = backupFolder();
        folder.mkdirs();
        File file = new File(folder, "schemes-" + now.format(STAMP) + ".ser");
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file))) {
            out.writeObject(backup);
        } catch (IOException e) {
            throw new GsmsException("Backup failed: " + e.getMessage(), e);
        }
        LOG.info("Backed up " + schemes.size() + " schemes to " + file + " by " + Session.getUsername());
        return file;
    }

    /** Backup files, newest first. */
    public List<File> listBackups() {
        File[] files = backupFolder().listFiles((dir, name) -> name.endsWith(".ser"));
        List<File> list = files == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(files));
        list.sort(Comparator.comparing(File::getName).reversed());
        return list;
    }

    public SchemeBackup read(File file) throws GsmsException {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            return (SchemeBackup) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            throw new GsmsException("Could not read backup " + file.getName() + ": " + e.getMessage(), e);
        }
    }

    /**
     * Puts back each scheme's details, rule and budget, matching by scheme id, in one transaction.
     * A budget lower than what has already been paid out is raised to that amount.
     * @return how many schemes were restored
     */
    public int restore(SchemeBackup backup) throws GsmsException {
        Session.requireAdmin();
        int restored = Transaction.run("restore backup", con -> {
            int n = 0;
            for (Scheme s : backup.getSchemes()) {
                if (schemeDAO.findById(con, s.getId()).isEmpty()) {
                    continue; // deleted since the backup; skip rather than recreate with a new id
                }
                schemeDAO.update(con, s);
                if (s.getRule() != null) {
                    ruleDAO.save(con, s.getRule());
                }
                if (s.getFundPool() != null) {
                    FundPool pool = s.getFundPool();
                    Optional<FundPool> current = fundDAO.findByScheme(con, s.getId());
                    if (current.isPresent() && pool.getTotalBudget() < current.get().getDisbursedAmount()) {
                        pool.setTotalBudget(current.get().getDisbursedAmount());
                    }
                    fundDAO.saveBudget(con, pool);
                }
                n++;
            }
            return n;
        });
        LOG.info("Restored " + restored + " schemes from backup of " + backup.getCreatedAt() + " by " + Session.getUsername());
        return restored;
    }
}
