package com.railway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class CustomerServiceTest {
    private CustomerService customerService;

    @BeforeEach
    void setUp() {
        customerService = new CustomerService();
    }

    @Nested
    class AddCustomerTests {
        @Test
        void shouldAddCustomerSuccessfully() {
            // Given
            CustomerProfile customer = customerService.addCustomer(
                    "John", "Doe", "john.doe@example.com", "1234567890", LocalDate.of(1990, 1, 1));

            // When & Then
            assertNotNull(customer);
            assertNotNull(customer.getId());
            assertEquals("John", customer.getFirstName());
            assertEquals("Doe", customer.getLastName());
        }
    }

    @Nested
    class ViewCustomerTests {

        @Test
        void shouldViewCustomersWhenTheyExist() {
            // Given
            CustomerProfile addedCustomer = customerService.addCustomer(
                    "John", "Doe", "john.doe@example.com", "1234567890", LocalDate.of(1990, 1, 1));

            // When
            CustomerProfile customer = customerService.viewCustomer(addedCustomer.getId());

            // Then
            assertEquals(addedCustomer.getId(), customer.getId());
            assertEquals("John", customer.getFirstName());
            assertEquals("Doe", customer.getLastName());
        }

        @Test
        void shouldRejectWhenCustomerDoesNotExist() {
            // Given
            String unknownId = UUID.randomUUID().toString();

            // When & Then
            assertThrows(IllegalArgumentException.class, () ->
                    customerService.viewCustomer(unknownId));
        }

        @Test
        void shouldRejectWhenCustomerIdIsNull() {
            assertThrows(IllegalArgumentException.class, () ->
                    customerService.viewCustomer(null));
        }
    }

    @Nested
    class ViewCustomersTests {

        @Test
        void shouldReturnListOfCustomers() {
            // Given
            CustomerProfile addedCustomer1 = customerService.addCustomer(
                    "John", "Doe", "john@example.com",
                    "1234567890", LocalDate.of(1990, 1, 1));

            CustomerProfile addedCustomer2 = customerService.addCustomer(
                    "Jane", "Smith", "jane@example.com",
                    "1234567891", LocalDate.of(1995, 5, 15));

            CustomerProfile addedCustomer3 = customerService.addCustomer(
                    "Alex", "Brown", "alex@example.com",
                    "1234567892", LocalDate.of(2000, 10, 20));

            // When
            List<CustomerProfile> actualCustomers = customerService.viewCustomers();

            // Then
            assertEquals(
                    List.of(addedCustomer1, addedCustomer2, addedCustomer3),
                    actualCustomers
            );
        }

        @Test
        void shouldReturnEmptyListWhenNoCustomersExist() {
            // When
            List<CustomerProfile> actualCustomers = customerService.viewCustomers();

            // Then
            assertTrue(actualCustomers.isEmpty());
        }
    }

    @Nested
    class EditCustomerTests {
        @Test
        void shouldUpdateCustomerInformation() {
            // Given
            CustomerProfile existingCustomer = customerService.addCustomer(
                    "John", "Doe", "john@example.com",
                    "1234567890", LocalDate.of(1990, 1, 1));


            String id = existingCustomer.getId();
            // When
            CustomerProfile updatedCustomer = customerService.editCustomer(id, "John", "Doe", "john@example.com",
                    "987654321");

            // Then
            assertNotEquals(existingCustomer, updatedCustomer);
            assertEquals(existingCustomer.getFirstName(), updatedCustomer.getFirstName());
            assertEquals(existingCustomer.getLastName(), updatedCustomer.getLastName());
            assertEquals(existingCustomer.getEmail(), updatedCustomer.getEmail());
            assertEquals(existingCustomer.getId(), updatedCustomer.getId());
            assertNotEquals(existingCustomer.getPhoneNumber(), updatedCustomer.getPhoneNumber());
        }
    }
}
