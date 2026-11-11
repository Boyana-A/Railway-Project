package com.railway;

import java.time.LocalDate;

public final class CustomerProfile {
    private final String id;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String phoneNumber;
    private final LocalDate dateOfBirth;

    public CustomerProfile(String id, String firstName, String lastName,
                           String email, String phoneNumber, LocalDate dateOfBirth) {
        if (id == null || id.isBlank() || firstName == null || firstName.isBlank()
                || lastName == null || lastName.isBlank() || email == null || email.isBlank()
                || phoneNumber == null || phoneNumber.isBlank() || dateOfBirth == null
                || dateOfBirth.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Invalid customer information");
        }
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.dateOfBirth = dateOfBirth;
    }

    public String getId() {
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

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }
}
