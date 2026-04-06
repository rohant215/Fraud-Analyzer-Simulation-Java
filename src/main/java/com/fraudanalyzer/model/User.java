package com.fraudanalyzer.model;

public class User {
    private String userId;
    private String name;
    private String email;
    private String phone;
    private String address;

    public User() {}
    public User(String userId, String name, String email, String phone, String address) {
        this.userId  = userId;
        this.name    = name;
        this.email   = email;
        this.phone   = phone;
        this.address = address;
    }

    public String getUserId()  { return userId; }
    public String getName()    { return name; }
    public String getEmail()   { return email; }
    public String getPhone()   { return phone; }
    public String getAddress() { return address; }

    public void setUserId(String userId)   { this.userId  = userId; }
    public void setName(String name)       { this.name    = name; }
    public void setEmail(String email)     { this.email   = email; }
    public void setPhone(String phone)     { this.phone   = phone; }
    public void setAddress(String address) { this.address = address; }

    @Override public String toString() {
        return "User{id='" + userId + "', name='" + name + "'}";
    }
}