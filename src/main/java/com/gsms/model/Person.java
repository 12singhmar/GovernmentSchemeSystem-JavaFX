package com.gsms.model;

/** Common parent of every kind of user. Each subclass says which Role it has. */
public abstract class Person {

    protected int id;
    protected String fullName;
    protected String phone;

    protected Person() {
    }

    protected Person(int id, String fullName) {
        this.id = id;
        this.fullName = fullName;
    }

    public abstract Role getRole();

    /** Text shown in the dashboard header, e.g. "Ramu Prasad Yadav (Citizen)". */
    public String getDisplayName() {
        return fullName + " (" + getRole().label() + ")";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    @Override
    public String toString() {
        return fullName;
    }
}
