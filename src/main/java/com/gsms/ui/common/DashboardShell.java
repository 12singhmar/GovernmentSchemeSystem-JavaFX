package com.gsms.ui.common;

import com.gsms.exception.GsmsException;
import com.gsms.service.AuthService;
import com.gsms.util.AlertHelper;
import com.gsms.util.LoggerUtil;
import com.gsms.util.Navigator;
import com.gsms.util.Session;
import javafx.scene.Node;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shared dashboard layout (BorderPane): header with the user's name and Logout on top,
 * navigation buttons on the left, the selected page in the centre.
 * Each page is rebuilt when opened, so it always shows fresh data.
 */
public class DashboardShell {

    private static final Logger LOG = LoggerUtil.getLogger(DashboardShell.class);

    @FunctionalInterface
    public interface Page {
        Node build() throws GsmsException;
    }

    private final BorderPane root = new BorderPane();
    private final VBox nav = new VBox();
    private final ToggleGroup group = new ToggleGroup();
    private final Map<String, Page> pages = new LinkedHashMap<>();
    private final Map<String, ToggleButton> buttons = new LinkedHashMap<>();
    private String current;

    public DashboardShell(String roleTitle) {
        // right side of the masthead: who is logged in, and the account links
        Label user = new Label(Session.getProfile().getFullName());
        user.getStyleClass().add("masthead-user");
        Label role = new Label(roleTitle + " (" + Session.getUsername() + ")");
        role.getStyleClass().add("masthead-role");
        VBox who = new VBox(user, role);
        who.setAlignment(Pos.CENTER_RIGHT);
        Hyperlink password = new Hyperlink("Change password");
        password.setOnAction(e -> ChangePasswordDialog.show());
        Button logout = new Button("Logout");
        logout.setOnAction(e -> {
            new AuthService().logout();
            Navigator.showLogin();
        });

        nav.getStyleClass().add("nav");
        root.setTop(Ui.masthead(who, password, logout));
        root.setLeft(nav);
    }

    public BorderPane getRoot() {
        return root;
    }

    public DashboardShell section(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("nav-section");
        nav.getChildren().add(l);
        return this;
    }

    public DashboardShell page(String label, Page page) {
        ToggleButton b = new ToggleButton(label);
        b.getStyleClass().add("nav-button");
        b.setToggleGroup(group);
        b.setOnAction(e -> open(label));
        nav.getChildren().add(b);
        pages.put(label, page);
        buttons.put(label, b);
        return this;
    }

    /** Shows a page by its menu label (also used by other screens to jump, e.g. after applying). */
    public void open(String label) {
        Page page = pages.get(label);
        if (page == null) {
            return;
        }
        current = label;
        buttons.get(label).setSelected(true);
        try {
            Node content = page.build();
            ScrollPane scroll = new ScrollPane(content);
            scroll.setFitToWidth(true);
            scroll.setFitToHeight(true);
            scroll.getStyleClass().add("page-scroll");
            root.setCenter(scroll);
        } catch (GsmsException e) {
            AlertHelper.showError(e);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Page " + label + " failed", e);
            AlertHelper.error("Could not open " + label, String.valueOf(e.getMessage()));
        }
    }

    public void refresh() {
        if (current != null) {
            open(current);
        }
    }

    public String getCurrent() {
        return current;
    }

    public Iterable<String> pageLabels() {
        return pages.keySet();
    }

    public DashboardShell openFirst() {
        if (!pages.isEmpty()) {
            open(pages.keySet().iterator().next());
        }
        return this;
    }
}
