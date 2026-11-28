package com.gsms.model;

public class Department {

    private int id;
    private String name;
    private String code;
    private String ministry;
    private String headName;
    private Integer establishedYear;

    public int getId() { return id; }
    public void setId(int v) { this.id = v; }
    public String getName() { return name; }
    public void setName(String v) { this.name = v; }
    public String getCode() { return code; }
    public void setCode(String v) { this.code = v; }
    public String getMinistry() { return ministry; }
    public void setMinistry(String v) { this.ministry = v; }
    public String getHeadName() { return headName; }
    public void setHeadName(String v) { this.headName = v; }
    public Integer getEstablishedYear() { return establishedYear; }
    public void setEstablishedYear(Integer v) { this.establishedYear = v; }

    @Override
    public String toString() {
        return name;
    }
}
