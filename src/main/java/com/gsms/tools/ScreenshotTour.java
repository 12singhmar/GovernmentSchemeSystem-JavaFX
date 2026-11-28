package com.gsms.tools;

import com.gsms.exception.GsmsException;
import com.gsms.model.Application;
import com.gsms.model.Citizen;
import com.gsms.service.ApplicationService;
import com.gsms.service.AuthService;
import com.gsms.service.BackupService;
import com.gsms.service.DisbursementService;
import com.gsms.service.SchemeService;
import com.gsms.ui.LoginView;
import com.gsms.ui.RegisterView;
import com.gsms.ui.citizen.SchemeDetailsWindow;
import com.gsms.ui.officer.ReviewWindow;
import com.gsms.util.AlertHelper;
import com.gsms.util.DatabaseInitializer;
import com.gsms.util.LoggerUtil;
import com.gsms.util.Navigator;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Drives the real screens on a throw-away copy of the database and saves a PNG of each one
 * (plus every error demo from the testing plan) into docs/screenshots, for Chapter 4 of the report.
 * Run with:  mvn javafx:run -Dmain.class=com.gsms.tools.ScreenshotTour
 */
public class ScreenshotTour extends javafx.application.Application {

    static {
        System.setProperty("db.path", "target/tour/tour.db");
        System.setProperty("backup.dir", "target/tour/backups");
        System.setProperty("log.file", "target/tour/tour.log");
    }

    private static final Logger LOG = LoggerUtil.getLogger(ScreenshotTour.class);
    private static final File OUT = new File("docs/screenshots");

    @FunctionalInterface
    private interface Step {
        void run() throws Exception;
    }

    private final List<Step> steps = new ArrayList<>();
    private final List<String> saved = new ArrayList<>();
    private final List<String> failures = new ArrayList<>();
    private final AuthService auth = new AuthService();
    private Stage stage;
    private Alert lastAlert;
    private Stage window;
    private SchemeDetailsWindow details;
    private ReviewWindow review;
    private LoginView login;

    @Override
    public void init() throws Exception {
        new File("target/tour").mkdirs();
        DatabaseInitializer.rebuild();
        OUT.mkdirs();
    }

    @Override
    public void start(Stage primary) {
        stage = primary;
        Navigator.init(stage);
        AlertHelper.setNonBlockingObserver(a -> lastAlert = a);
        plan();
        Navigator.showLogin();
        stage.show();
        runNext(0);
    }

    // ------------------------------------------------------------------ the tour

    private void plan() {
        // shared screens
        step(() -> {
            login = new LoginView();
            stage.getScene().setRoot(login.build());
        });
        shot("01-login");
        step(() -> {
            login.fill("admin", "wrong-password");
            login.submit();
        });
        shot("02-login-invalid");
        step(() -> stage.getScene().setRoot(new RegisterView().build()));
        shot("03-register");
        step(() -> {
            try {
                auth.registerCitizen(new Citizen(), "", "", "x");
            } catch (GsmsException e) {
                AlertHelper.showError(e);
            }
        });
        alertShot("04-register-validation");
        step(() -> {
            Citizen c = sampleCitizen();
            try {
                auth.registerCitizen(c, "ramu", "secret1", "secret1");
            } catch (GsmsException e) {
                AlertHelper.showError(e);
            }
        });
        alertShot("05-register-duplicate-username");

        // citizen
        loginAs("ramu", "citizen123");
        shot("06-citizen-overview");
        open("My Profile");
        shot("07-citizen-profile");
        open("Browse Schemes");
        shot("08-citizen-browse-schemes");
        step(() -> details = openDetails(2));
        windowShot("09-scheme-details-eligible");
        step(() -> details.apply());
        alertShot("10-apply-success");
        step(() -> details = openDetails(1));
        step(() -> details.apply());
        alertShot("11-apply-duplicate");
        step(this::closeWindow);
        open("My Applications");
        shot("12-citizen-my-applications");
        open("My Payments");
        shot("13-citizen-my-payments");
        open("My Documents");
        shot("14-citizen-my-documents");

        loginAs("arjunm", "citizen123");
        step(() -> details = openDetails(2));
        windowShot("15-scheme-details-not-eligible");
        step(() -> details.apply());
        alertShot("16-apply-not-eligible");
        step(this::closeWindow);

        loginAs("harbhajan", "citizen123");
        step(() -> details = openDetails(9));
        windowShot("17-scheme-ended");
        step(this::closeWindow);

        // officer
        loginAs("emp003", "officer123");
        shot("18-officer-overview");
        open("Pending Applications");
        shot("19-officer-pending");
        step(() -> review = openReview(3, "Ramu"));
        windowShot("20-officer-review");
        step(() -> review.approve(true));
        alertShot("21-approve-and-disburse");
        open("Processed Applications");
        shot("22-officer-processed");
        open("Disbursement");
        shot("23-officer-disbursement");

        loginAs("emp009", "officer123");
        step(() -> review = openReview(10, "Meena"));
        windowShot("24-review-low-funds");
        step(() -> review.approve(true));
        alertShot("25-insufficient-funds");
        step(this::closeWindow);

        loginAs("emp004", "officer123");
        step(() -> {
            System.setProperty(DisbursementService.SIMULATE_FAILURE_KEY, "true");
            review = openReview(5, "Savitri");
        });
        step(() -> review.approve(true));
        alertShot("26-rollback-simulated-failure");
        step(() -> {
            System.clearProperty(DisbursementService.SIMULATE_FAILURE_KEY);
            closeWindow();
            Navigator.getCurrentDashboard().open("Pending Applications");
        });
        shot("27-rollback-still-pending");
        step(() -> review = openReview(5, "Savitri"));
        step(() -> review.reject());
        alertShot("28-reject-needs-reason");
        step(this::closeWindow);

        // admin
        loginAs("admin", "admin123");
        shot("29-admin-overview");
        open("Departments");
        shot("30-admin-departments");
        open("Schemes & Rules");
        shot("31-admin-schemes");
        open("Fund Pools");
        shot("32-admin-fund-pools");
        open("Officers");
        shot("33-admin-officers");
        open("Citizens");
        shot("34-admin-citizens");
        open("Audit Log");
        shot("35-admin-audit-log");
        open("Reports");
        shot("36-admin-reports");
        step(() -> new BackupService().backupSchemes());
        open("Export & Backup");
        step(this::selectFirstBackup);
        shot("37-admin-backup");
    }

    // ------------------------------------------------------------------ step helpers

    private void step(Step s) {
        steps.add(s);
    }

    private void loginAs(String user, String password) {
        step(() -> {
            closeWindow();
            auth.logout();
            auth.login(user, password);
            Navigator.showDashboard();
        });
    }

    private void open(String page) {
        step(() -> Navigator.getCurrentDashboard().open(page));
    }

    private SchemeDetailsWindow openDetails(int schemeId) throws GsmsException {
        closeWindow();
        SchemeDetailsWindow w = new SchemeDetailsWindow(new SchemeService().getScheme(schemeId),
                () -> Navigator.getCurrentDashboard().open("My Applications"));
        window = w.show();
        return w;
    }

    private ReviewWindow openReview(int schemeId, String applicantPrefix) throws GsmsException {
        closeWindow();
        Application a = new ApplicationService().pendingForMyDepartment().stream()
                .filter(x -> x.getSchemeId() == schemeId && x.getCitizenName().startsWith(applicantPrefix))
                .findFirst().orElseThrow(() -> new IllegalStateException("No pending application for " + applicantPrefix));
        ReviewWindow w = new ReviewWindow(a.getId(), () -> { });
        window = w.show();
        return w;
    }

    private void closeWindow() {
        if (window != null) {
            window.close();
            window = null;
        }
    }

    private void selectFirstBackup() {
        // the Backup page's ListView is the first ListView in the scene
        stage.getScene().getRoot().lookupAll(".list-view").stream().findFirst().ifPresent(n -> {
            @SuppressWarnings("unchecked")
            javafx.scene.control.ListView<File> list = (javafx.scene.control.ListView<File>) n;
            list.getSelectionModel().selectFirst();
        });
    }

    private void shot(String name) {
        step(() -> save(stage.getScene(), name));
    }

    private void windowShot(String name) {
        step(() -> save(window.getScene(), name));
    }

    private void alertShot(String name) {
        step(() -> {
            if (lastAlert == null) {
                throw new IllegalStateException("expected an alert for " + name);
            }
            save(lastAlert.getDialogPane().getScene(), name);
            lastAlert.close();
            lastAlert = null;
        });
    }

    private void save(Scene scene, String name) throws IOException {
        WritableImage img = scene.snapshot(null);
        int w = (int) img.getWidth();
        int h = (int) img.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        PixelReader px = img.getPixelReader();
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            px.getPixels(0, y, w, 1, javafx.scene.image.PixelFormat.getIntArgbInstance(), row, 0, w);
            out.setRGB(0, y, w, 1, row, 0, w);
        }
        File f = new File(OUT, name + ".png");
        ImageIO.write(out, "png", f);
        saved.add(f.getName());
    }

    private void runNext(int i) {
        if (i >= steps.size()) {
            finish();
            return;
        }
        try {
            steps.get(i).run();
        } catch (Exception e) {
            failures.add("step " + i + ": " + e);
            LOG.warning("Tour step " + i + " failed: " + e);
        }
        PauseTransition pause = new PauseTransition(Duration.millis(350));
        pause.setOnFinished(e -> runNext(i + 1));
        pause.play();
    }

    private void finish() {
        System.out.println("TOUR: saved " + saved.size() + " screenshots to " + OUT.getAbsolutePath());
        for (String f : failures) {
            System.out.println("TOUR FAILURE: " + f);
        }
        System.out.println(failures.isEmpty() ? "TOUR: OK" : "TOUR: " + failures.size() + " FAILURE(S)");
        Platform.exit();
    }

    private static Citizen sampleCitizen() {
        Citizen c = new Citizen();
        c.setFullName("Demo Person");
        c.setAadhaarNumber("999988887777");
        c.setGender("M");
        c.setDateOfBirth(java.time.LocalDate.of(1990, 1, 1));
        c.setCategory("GEN");
        c.setAnnualIncome(100000);
        c.setLocationType("URBAN");
        c.setVillageTown("Pune");
        c.setDistrict("Pune");
        c.setState("Maharashtra");
        c.setBankAccount("DEMOACC1");
        c.setIfscCode("SBIN0001234");
        return c;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
