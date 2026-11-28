package com.gsms.service;

import com.gsms.dao.SchemeDAO;
import com.gsms.exception.GsmsException;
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
import java.util.logging.Logger;

/**
 * Saves all schemes (with their rules and budgets) to a file using Java serialization,
 * and reads such a file back so the admin can see what it contains.
 */
public class BackupService {

    private static final Logger LOG = LoggerUtil.getLogger(BackupService.class);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final SchemeDAO schemeDAO = new SchemeDAO();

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
}
