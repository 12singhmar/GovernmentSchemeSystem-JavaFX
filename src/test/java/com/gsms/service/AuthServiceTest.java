package com.gsms.service;

import com.gsms.exception.InvalidLoginException;
import com.gsms.exception.ValidationException;
import com.gsms.model.Citizen;
import com.gsms.model.Role;
import com.gsms.model.UserAccount;
import com.gsms.util.Session;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest extends TestDb {

    @Test
    void validLoginOpensTheRightRole() throws Exception {
        assertEquals(Role.ADMIN, auth.login("admin", "admin123").getRole());
        assertEquals(Role.OFFICER, auth.login("EMP003", "officer123").getRole()); // usernames ignore case
        assertEquals(Role.CITIZEN, auth.login("ramu", "citizen123").getRole());
        assertEquals("Ramu Prasad Yadav", Session.getProfile().getFullName());
    }

    @Test
    void wrongPasswordAndUnknownUserGiveTheSameMessage() {
        InvalidLoginException wrong = assertThrows(InvalidLoginException.class, () -> auth.login("admin", "nope"));
        InvalidLoginException unknown = assertThrows(InvalidLoginException.class, () -> auth.login("ghost", "x"));
        assertEquals(wrong.getMessage(), unknown.getMessage());
        assertThrows(InvalidLoginException.class, () -> auth.login("", ""));
        assertFalse(Session.isLoggedIn());
    }

    @Test
    void disabledAccountCannotLogIn() throws Exception {
        loginAs("admin");
        int userId = number("SELECT user_id FROM user_account WHERE username = 'savitri'").intValue();
        new AdminService().setLoginActive(userId, false);
        Session.end();
        InvalidLoginException e = assertThrows(InvalidLoginException.class, () -> auth.login("savitri", "citizen123"));
        assertTrue(e.getMessage().contains("disabled"));
    }

    private static Citizen newCitizen() {
        Citizen c = new Citizen();
        c.setFullName("Test Person");
        c.setAadhaarNumber("123412341234");
        c.setGender("F");
        c.setDateOfBirth(LocalDate.of(1995, 5, 5));
        c.setCategory("OBC");
        c.setAnnualIncome(90000);
        c.setOccupation("Tailor");
        c.setLocationType("RURAL");
        c.setVillageTown("Village-1");
        c.setDistrict("Patna");
        c.setState("Bihar");
        c.setPincode("800001");
        c.setPhone("9876543210");
        c.setBankAccount("TESTACC000001");
        c.setIfscCode("sbin0001234");
        return c;
    }

    @Test
    void registrationCreatesCitizenAndLogin() throws Exception {
        UserAccount u = auth.registerCitizen(newCitizen(), "testuser", "secret1", "secret1");
        assertEquals(Role.CITIZEN, u.getRole());
        assertEquals(Role.CITIZEN, auth.login("testuser", "secret1").getRole());
        assertEquals("SBIN0001234", text("SELECT ifsc_code FROM citizen WHERE aadhaar_number = '123412341234'"));
    }

    @Test
    void duplicateUsernameIsRejected() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> auth.registerCitizen(newCitizen(), "Ramu", "secret1", "secret1"));
        assertTrue(e.getMessage().contains("already taken"));
    }

    @Test
    void invalidRegistrationListsEveryProblem() throws Exception {
        Citizen c = newCitizen();
        c.setAadhaarNumber("12AB");
        c.setIfscCode("bad");
        c.setFullName("");
        ValidationException e = assertThrows(ValidationException.class,
                () -> auth.registerCitizen(c, "ab", "123", "456"));
        assertTrue(e.getErrors().size() >= 5, e.getErrors().toString());
        assertEquals(0, number("SELECT COUNT(*) FROM citizen WHERE full_name = ''").intValue());
    }
}
