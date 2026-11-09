package edu.bluemoon.apartments.data;

public class AdminResident {
    private final long id;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String phone;
    private final String unitNumber;
    private final boolean active;

    public AdminResident(
            long id,
            String firstName,
            String lastName,
            String email,
            String phone,
            String unitNumber,
            boolean active
    ) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.unitNumber = unitNumber;
        this.active = active;
    }

    public long getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getUnitNumber() {
        return unitNumber;
    }

    public boolean isActive() {
        return active;
    }
}