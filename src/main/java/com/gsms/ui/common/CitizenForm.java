package com.gsms.ui.common;

import com.gsms.model.Citizen;
import com.gsms.util.Validator;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.util.List;

/**
 * The editable citizen fields, shared by registration and My Profile.
 * Identity fields (Aadhaar, gender, date of birth) are added by RegisterView only.
 */
public class CitizenForm {

    public static final List<String> STATES = List.of(
            "Andhra Pradesh", "Assam", "Bihar", "Chhattisgarh", "Gujarat", "Himachal Pradesh", "Jharkhand",
            "Karnataka", "Kerala", "Madhya Pradesh", "Maharashtra", "Odisha", "Punjab", "Rajasthan",
            "Tamil Nadu", "Telangana", "Uttar Pradesh", "Uttarakhand", "West Bengal");

    public final TextField fullName = Ui.field("As on Aadhaar");
    public final ComboBox<String> category = new ComboBox<>();
    public final TextField income = Ui.field("e.g. 85000");
    public final TextField occupation = Ui.field("e.g. Farmer");
    public final TextField land = Ui.field("0 if none");
    public final ComboBox<String> location = new ComboBox<>();
    public final TextField village = Ui.field("Village or town");
    public final TextField district = Ui.field("District");
    public final ComboBox<String> state = new ComboBox<>();
    public final TextField pincode = Ui.field("6 digits");
    public final TextField phone = Ui.field("10 digits");
    public final TextField bank = Ui.field("Account number");
    public final TextField ifsc = Ui.field("e.g. SBIN0001234");

    public CitizenForm() {
        category.getItems().addAll("GEN", "OBC", "SC", "ST");
        location.getItems().addAll("RURAL", "URBAN");
        state.getItems().addAll(STATES);
        state.setEditable(true);
        land.setText("0");
    }

    /** Adds the fields to a wide (two pairs per row) grid starting at the given row. */
    public int addTo(GridPane g, int row) {
        Ui.put(g, row, 0, "Full name *", fullName);
        Ui.put(g, row++, 1, "Category *", category);
        Ui.put(g, row, 0, "Annual income (₹) *", income);
        Ui.put(g, row++, 1, "Occupation", occupation);
        Ui.put(g, row, 0, "Land holding (acres)", land);
        Ui.put(g, row++, 1, "Rural / Urban *", location);
        Ui.put(g, row, 0, "Village / town *", village);
        Ui.put(g, row++, 1, "District *", district);
        Ui.put(g, row, 0, "State *", state);
        Ui.put(g, row++, 1, "Pincode", pincode);
        Ui.put(g, row, 0, "Phone", phone);
        Ui.put(g, row++, 1, "Bank account *", bank);
        Ui.put(g, row++, 0, "IFSC code *", ifsc);
        return row;
    }

    public void load(Citizen c) {
        fullName.setText(c.getFullName());
        category.setValue(c.getCategory());
        income.setText(String.format("%.0f", c.getAnnualIncome()));
        occupation.setText(c.getOccupation());
        land.setText(String.valueOf(c.getLandHoldingAcres()));
        location.setValue(c.getLocationType());
        village.setText(c.getVillageTown());
        district.setText(c.getDistrict());
        state.setValue(c.getState());
        pincode.setText(c.getPincode());
        phone.setText(c.getPhone());
        bank.setText(c.getBankAccount());
        ifsc.setText(c.getIfscCode());
    }

    /** Copies the fields into c; number-format problems are added to v. */
    public void copyInto(Citizen c, Validator v) {
        c.setFullName(trim(fullName.getText()));
        c.setCategory(category.getValue());
        c.setAnnualIncome(v.parseDouble("Annual income", income.getText(), 0));
        c.setOccupation(trim(occupation.getText()));
        c.setLandHoldingAcres(Validator.isBlank(land.getText()) ? 0 : v.parseDouble("Land holding", land.getText(), 0));
        c.setLocationType(location.getValue());
        c.setVillageTown(trim(village.getText()));
        c.setDistrict(trim(district.getText()));
        c.setState(state.getEditor() != null && state.isEditable() ? trim(state.getEditor().getText()) : state.getValue());
        c.setPincode(trim(pincode.getText()));
        c.setPhone(trim(phone.getText()));
        c.setBankAccount(trim(bank.getText()));
        c.setIfscCode(trim(ifsc.getText()));
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
