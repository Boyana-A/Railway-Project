package com.railway;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class CustomerService {
    private final Map<String, CustomerProfile> customers = new LinkedHashMap<>();

    private void validateCustomer(String firstName, String lastName,
                                  String email, String phoneNumber,
                                  LocalDate dateOfBirth) {
        if (firstName == null || firstName.isBlank()
                || lastName == null || lastName.isBlank()
                || email == null || email.isBlank()
                || phoneNumber == null || phoneNumber.isBlank()
                || dateOfBirth == null || dateOfBirth.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Invalid customer information");
        }
    }

    public CustomerProfile addCustomer(String firstName, String lastName,
                                       String email, String phoneNumber,
                                       LocalDate dateOfBirth) {
        validateCustomer(firstName, lastName, email, phoneNumber, dateOfBirth);

        String id = UUID.randomUUID().toString();
        CustomerProfile customer = new CustomerProfile(
                id, firstName, lastName, email, phoneNumber, dateOfBirth);
        customers.put(id, customer);
        return customer;
    }
}

