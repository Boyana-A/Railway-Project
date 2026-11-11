package com.railway;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RailwayApp extends JFrame {
    private static final String ALL_CUSTOMERS = "All customers";
    private static final String GUEST_CUSTOMER = "Guest (no customer profile)";

    private final RailwayService railwayService = RailwayService.sampleData();
    private final CustomerService customerService = new CustomerService();
    private final PromotionService promotionService =
            new PromotionService(customerService, Clock.systemDefaultZone());
    private final ReservationService reservationService =
            new ReservationService(railwayService, promotionService);

    private final JTextField destinationField = new JTextField("Plovdiv", 14);
    private final JTextField earliestTimeField = new JTextField("09:30", 7);
    private final JComboBox<TicketType> ticketTypeCombo = new JComboBox<>(TicketType.values());
    private final JComboBox<PassengerType> passengerTypeCombo =
            new JComboBox<>(PassengerType.values());
    private final JSpinner passengerAgeSpinner =
            new JSpinner(new SpinnerNumberModel(30, Passenger.MIN_AGE, Passenger.MAX_AGE, 1));
    private final JCheckBox concessionVerifiedCheckBox =
            new JCheckBox("Eligibility verified");
    private final JComboBox<Railcard> railcardCombo = new JComboBox<>(Railcard.values());
    private final JCheckBox travellingWithChildCheckBox =
            new JCheckBox("Travelling with a child");
    private final JComboBox<CustomerChoice> bookingCustomerCombo = new JComboBox<>();
    private final JTextField couponField = new JTextField(12);
    private final DefaultListModel<Train> trainListModel = new DefaultListModel<>();
    private final JList<Train> trainList = new JList<>(trainListModel);

    private final DefaultTableModel reservationTableModel = readOnlyTableModel(
            "Reference", "Train", "Departure", "Ticket", "Passenger",
            "Customer", "Coupon", "Price (BGN)", "Status");
    private final JTable reservationTable = new JTable(reservationTableModel);
    private final JComboBox<CustomerChoice> reservationCustomerFilter = new JComboBox<>();

    private final JTextField customerIdField = new JTextField();
    private final JTextField firstNameField = new JTextField();
    private final JTextField lastNameField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JTextField dateOfBirthField = new JTextField();
    private final JCheckBox newsletterCheckBox = new JCheckBox("Subscribed to newsletter");
    private final DefaultTableModel customerTableModel = readOnlyTableModel(
            "ID", "First name", "Last name", "Email", "Phone", "Date of birth", "Newsletter");
    private final JTable customerTable = new JTable(customerTableModel);
    private String editingCustomerId;

    public RailwayApp() {
        super("Railway Ticketing");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 620));
        setSize(1100, 720);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Find trains & book", createBookingPanel());
        tabs.addTab("Reservations", createReservationsPanel());
        tabs.addTab("Customers", createCustomersPanel());
        add(tabs, BorderLayout.CENTER);

        passengerTypeCombo.addActionListener(event -> updatePassengerControls());
        customerTable.getSelectionModel().addListSelectionListener(this::customerSelectionChanged);
        reservationCustomerFilter.addActionListener(event -> refreshReservations());
        updatePassengerControls();
        refreshCustomerViews();
        clearCustomerForm();
    }

    private JPanel createBookingPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setBorder(BorderFactory.createTitledBorder("Journey and passenger"));
        addField(fields, 0, "Destination", destinationField);
        addField(fields, 1, "Earliest departure (HH:mm)", earliestTimeField);
        addField(fields, 2, "Ticket type", ticketTypeCombo);
        addField(fields, 3, "Passenger category", passengerTypeCombo);
        addField(fields, 4, "Passenger age", passengerAgeSpinner);
        addField(fields, 5, "Concession proof", concessionVerifiedCheckBox);
        addField(fields, 6, "Railcard", railcardCombo);
        addField(fields, 7, "Family travel", travellingWithChildCheckBox);
        addField(fields, 8, "Customer", bookingCustomerCombo);
        addField(fields, 9, "Coupon code", couponField);

        trainList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        trainList.setFont(trainList.getFont().deriveFont(15f));
        trainList.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JButton searchButton = new JButton("Search trains");
        JButton bookButton = new JButton("Create reservation");
        searchButton.addActionListener(event -> searchTrains());
        bookButton.addActionListener(event -> createReservation());
        JPanel actions = new JPanel();
        actions.add(searchButton);
        actions.add(bookButton);

        panel.add(fields, BorderLayout.NORTH);
        panel.add(new JScrollPane(trainList), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createReservationsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel filter = new JPanel(new BorderLayout(8, 0));
        filter.add(new JLabel("Show reservations for:"), BorderLayout.WEST);
        filter.add(reservationCustomerFilter, BorderLayout.CENTER);

        reservationTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        reservationTable.setAutoCreateRowSorter(true);
        reservationTable.setFillsViewportHeight(true);
        styleTable(reservationTable);

        JButton refreshButton = new JButton("Refresh");
        JButton viewButton = new JButton("View details");
        JButton editButton = new JButton("Edit selected");
        JButton cancelButton = new JButton("Cancel selected");
        refreshButton.addActionListener(event -> refreshReservations());
        viewButton.addActionListener(event -> showSelectedReservation());
        editButton.addActionListener(event -> editSelectedReservation());
        cancelButton.addActionListener(event -> cancelSelectedReservation());

        JPanel actions = new JPanel();
        actions.add(refreshButton);
        actions.add(viewButton);
        actions.add(editButton);
        actions.add(cancelButton);

        panel.add(filter, BorderLayout.NORTH);
        panel.add(new JScrollPane(reservationTable), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createCustomersPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Customer profile"));
        customerIdField.setEditable(false);
        dateOfBirthField.setToolTipText("Enter date as yyyy-MM-dd");
        addField(form, 0, "Customer ID", customerIdField);
        addField(form, 1, "First name", firstNameField);
        addField(form, 2, "Last name", lastNameField);
        addField(form, 3, "Email", emailField);
        addField(form, 4, "Phone", phoneField);
        addField(form, 5, "Date of birth (yyyy-MM-dd)", dateOfBirthField);
        addField(form, 6, "Promotions", newsletterCheckBox);

        JButton saveButton = new JButton("Add customer");
        JButton clearButton = new JButton("Clear");
        saveButton.addActionListener(event -> saveCustomer());
        clearButton.addActionListener(event -> clearCustomerForm());
        JPanel formActions = new JPanel();
        formActions.add(saveButton);
        formActions.add(clearButton);
        addFullWidth(form, 7, formActions);
        customerFormSaveButton = saveButton;

        customerTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        customerTable.setAutoCreateRowSorter(true);
        customerTable.setFillsViewportHeight(true);
        styleTable(customerTable);

        panel.add(form, BorderLayout.WEST);
        panel.add(new JScrollPane(customerTable), BorderLayout.CENTER);
        return panel;
    }

    private JButton customerFormSaveButton;

    private static DefaultTableModel readOnlyTableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static void styleTable(JTable table) {
        table.setRowHeight(26);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(8, 0));
    }

    private static void addField(JPanel panel, int row, String label, java.awt.Component field) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.LINE_START;
        labelConstraints.insets = new Insets(5, 8, 5, 12);
        panel.add(new JLabel(label), labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(5, 0, 5, 8);
        panel.add(field, fieldConstraints);
    }

    private static void addFullWidth(JPanel panel, int row, java.awt.Component component) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.gridwidth = 2;
        constraints.anchor = GridBagConstraints.CENTER;
        constraints.insets = new Insets(8, 8, 8, 8);
        panel.add(component, constraints);
    }

    private void updatePassengerControls() {
        PassengerType type = (PassengerType) passengerTypeCombo.getSelectedItem();
        boolean requiresVerification = type == PassengerType.STUDENT
                || type == PassengerType.DISABILITY_ELIGIBLE;
        concessionVerifiedCheckBox.setEnabled(requiresVerification);
        if (!requiresVerification) {
            concessionVerifiedCheckBox.setSelected(false);
        }
        if (type == PassengerType.CHILD) {
            passengerAgeSpinner.setModel(new SpinnerNumberModel(10, Passenger.MIN_AGE,
                    Passenger.CHILD_UPPER_AGE_EXCLUSIVE - 1, 1));
        } else if (type == PassengerType.STUDENT) {
            passengerAgeSpinner.setModel(new SpinnerNumberModel(18, Passenger.STUDENT_MIN_AGE,
                    Passenger.STUDENT_MAX_AGE, 1));
        } else {
            int currentAge = (Integer) passengerAgeSpinner.getValue();
            passengerAgeSpinner.setModel(new SpinnerNumberModel(
                    Math.min(currentAge, Passenger.MAX_AGE), Passenger.MIN_AGE,
                    Passenger.MAX_AGE, 1));
        }
    }

    private void searchTrains() {
        try {
            List<Train> trains = railwayService.searchTrains(
                    destinationField.getText(), LocalTime.parse(earliestTimeField.getText().trim()));
            trainListModel.clear();
            trains.forEach(trainListModel::addElement);
            if (trains.isEmpty()) {
                showMessage("No trains match that destination and time.", "No trains found",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (IllegalArgumentException exception) {
            showError("Enter a valid departure time using HH:mm and a destination.");
        }
    }

    private void createReservation() {
        Train selectedTrain = trainList.getSelectedValue();
        if (selectedTrain == null) {
            showError("Search for trains and select one before creating a reservation.");
            return;
        }
        try {
            Passenger passenger = selectedPassenger();
            CustomerChoice customerChoice = (CustomerChoice) bookingCustomerCombo.getSelectedItem();
            String customerId = customerChoice == null ? null : customerChoice.id();
            TicketType ticketType = (TicketType) ticketTypeCombo.getSelectedItem();
            Railcard railcard = (Railcard) railcardCombo.getSelectedItem();
            Booking booking = reservationService.createReservation(customerId, selectedTrain,
                    ticketType, passenger, railcard, travellingWithChildCheckBox.isSelected(),
                    couponField.getText());
            showMessage("Reservation created.\nReference: " + booking.getReference()
                            + "\nTotal: " + booking.getPrice() + " BGN",
                    "Booking confirmed", JOptionPane.INFORMATION_MESSAGE);
            couponField.setText("");
            refreshReservations();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            showError(exception.getMessage());
        }
    }

    private Passenger selectedPassenger() {
        return new Passenger((Integer) passengerAgeSpinner.getValue(),
                (PassengerType) passengerTypeCombo.getSelectedItem(),
                concessionVerifiedCheckBox.isSelected());
    }

    private void refreshCustomerViews() {
        String selectedBookingCustomer = selectedCustomerId(bookingCustomerCombo);
        String selectedReservationCustomer = selectedCustomerId(reservationCustomerFilter);

        DefaultComboBoxModel<CustomerChoice> bookingModel = new DefaultComboBoxModel<>();
        bookingModel.addElement(new CustomerChoice(null, GUEST_CUSTOMER, false));
        for (CustomerProfile customer : customerService.viewCustomers()) {
            bookingModel.addElement(new CustomerChoice(customer.getId(),
                    customer.getFirstName() + " " + customer.getLastName(), false));
        }
        bookingCustomerCombo.setModel(bookingModel);
        selectCustomerChoice(bookingCustomerCombo, selectedBookingCustomer);

        DefaultComboBoxModel<CustomerChoice> filterModel = new DefaultComboBoxModel<>();
        filterModel.addElement(new CustomerChoice(null, ALL_CUSTOMERS, true));
        for (CustomerProfile customer : customerService.viewCustomers()) {
            filterModel.addElement(new CustomerChoice(customer.getId(),
                    customer.getFirstName() + " " + customer.getLastName(), false));
        }
        reservationCustomerFilter.setModel(filterModel);
        selectCustomerChoice(reservationCustomerFilter, selectedReservationCustomer);

        refreshCustomers();
        refreshReservations();
    }

    private String selectedCustomerId(JComboBox<CustomerChoice> comboBox) {
        CustomerChoice selected = (CustomerChoice) comboBox.getSelectedItem();
        return selected == null ? null : selected.id();
    }

    private void selectCustomerChoice(JComboBox<CustomerChoice> comboBox, String customerId) {
        for (int i = 0; i < comboBox.getItemCount(); i++) {
            CustomerChoice choice = comboBox.getItemAt(i);
            if (customerId == null ? choice.id() == null : customerId.equals(choice.id())) {
                comboBox.setSelectedIndex(i);
                return;
            }
        }
    }

    private void refreshReservations() {
        if (reservationTableModel == null) {
            return;
        }
        reservationTableModel.setRowCount(0);
        CustomerChoice filter = (CustomerChoice) reservationCustomerFilter.getSelectedItem();
        List<Booking> bookings;
        if (filter == null || filter.all()) {
            bookings = reservationService.viewReservations();
        } else {
            bookings = reservationService.viewReservationsForCustomer(filter.id());
        }
        Map<String, String> customerNames = customerNamesByReservation();
        for (Booking booking : bookings) {
            Passenger passenger = reservationService.viewPassenger(booking.getReference());
            CouponCode coupon = reservationService.viewCoupon(booking.getReference());
            reservationTableModel.addRow(new Object[]{
                    booking.getReference(), booking.getTrain().getDestination(),
                    booking.getTrain().getDeparture(), booking.getTicketType(),
                    passenger.getType() + " (" + passenger.getAge() + ")",
                    customerNames.getOrDefault(booking.getReference(), GUEST_CUSTOMER),
                    coupon == null ? "-" : coupon.name().replace("_", ""),
                    booking.getPrice(), booking.getStatus()
            });
        }
    }

    private Map<String, String> customerNamesByReservation() {
        Map<String, String> names = new HashMap<>();
        for (CustomerProfile customer : customerService.viewCustomers()) {
            String name = customer.getFirstName() + " " + customer.getLastName();
            for (Booking booking : reservationService.viewReservationsForCustomer(customer.getId())) {
                names.put(booking.getReference(), name);
            }
        }
        return names;
    }

    private void showSelectedReservation() {
        Booking booking = selectedReservation();
        if (booking == null) {
            return;
        }
        Passenger passenger = reservationService.viewPassenger(booking.getReference());
        CouponCode coupon = reservationService.viewCoupon(booking.getReference());
        showMessage("Reference: " + booking.getReference()
                        + "\nTrain: " + booking.getTrain()
                        + "\nTicket: " + booking.getTicketType()
                        + "\nPassenger: " + passenger.getType() + ", age " + passenger.getAge()
                        + "\nRailcard: " + reservationService.viewRailcard(booking.getReference())
                        + "\nTravelling with child: "
                        + reservationService.viewTravellingWithChild(booking.getReference())
                        + "\nCoupon: " + (coupon == null ? "None" : coupon.name().replace("_", ""))
                        + "\nPrice: " + booking.getPrice() + " BGN"
                        + "\nStatus: " + booking.getStatus(),
                "Reservation details", JOptionPane.INFORMATION_MESSAGE);
    }

    private Booking selectedReservation() {
        int selectedRow = reservationTable.getSelectedRow();
        if (selectedRow < 0) {
            showError("Select a reservation first.");
            return null;
        }
        int modelRow = reservationTable.convertRowIndexToModel(selectedRow);
        String reference = (String) reservationTableModel.getValueAt(modelRow, 0);
        return reservationService.viewReservation(reference);
    }

    private void editSelectedReservation() {
        Booking booking = selectedReservation();
        if (booking == null) {
            return;
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            showError("Cancelled reservations cannot be edited.");
            return;
        }

        Passenger currentPassenger = reservationService.viewPassenger(booking.getReference());
        JComboBox<Train> trains = new JComboBox<>(railwayService.getTrains().toArray(Train[]::new));
        trains.setSelectedItem(booking.getTrain());
        JComboBox<TicketType> types = new JComboBox<>(TicketType.values());
        types.setSelectedItem(booking.getTicketType());
        JComboBox<PassengerType> passengerTypes = new JComboBox<>(PassengerType.values());
        passengerTypes.setSelectedItem(currentPassenger.getType());
        JSpinner age = new JSpinner(new SpinnerNumberModel(currentPassenger.getAge(),
                Passenger.MIN_AGE, Passenger.MAX_AGE, 1));
        JCheckBox verified = new JCheckBox("Eligibility verified",
                currentPassenger.isConcessionVerified());
        JComboBox<Railcard> railcards = new JComboBox<>(Railcard.values());
        railcards.setSelectedItem(reservationService.viewRailcard(booking.getReference()));
        JCheckBox withChild = new JCheckBox("Travelling with a child",
                reservationService.viewTravellingWithChild(booking.getReference()));
        passengerTypes.addActionListener(event -> configurePassengerAge(passengerTypes, age, verified));
        configurePassengerAge(passengerTypes, age, verified);
        JPanel editor = new JPanel(new GridBagLayout());
        addField(editor, 0, "Train", trains);
        addField(editor, 1, "Ticket type", types);
        addField(editor, 2, "Passenger category", passengerTypes);
        addField(editor, 3, "Passenger age", age);
        addField(editor, 4, "Concession proof", verified);
        addField(editor, 5, "Railcard", railcards);
        addField(editor, 6, "Family travel", withChild);

        int choice = JOptionPane.showConfirmDialog(this, editor, "Edit reservation",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Passenger updatedPassenger = new Passenger((Integer) age.getValue(),
                    (PassengerType) passengerTypes.getSelectedItem(), verified.isSelected());
            reservationService.editReservation(booking.getReference(),
                    (Train) trains.getSelectedItem(), (TicketType) types.getSelectedItem(),
                    updatedPassenger, (Railcard) railcards.getSelectedItem(), withChild.isSelected());
            refreshReservations();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            showError(exception.getMessage());
        }
    }

    private void configurePassengerAge(JComboBox<PassengerType> types, JSpinner age,
                                       JCheckBox verified) {
        PassengerType type = (PassengerType) types.getSelectedItem();
        int value = (Integer) age.getValue();
        if (type == PassengerType.CHILD) {
            age.setModel(new SpinnerNumberModel(Math.min(value, 13), 0, 13, 1));
            verified.setSelected(false);
            verified.setEnabled(false);
        } else if (type == PassengerType.STUDENT) {
            age.setModel(new SpinnerNumberModel(Math.max(14, Math.min(value, 26)), 14, 26, 1));
            verified.setEnabled(true);
        } else {
            age.setModel(new SpinnerNumberModel(value, 0, 120, 1));
            verified.setEnabled(type == PassengerType.DISABILITY_ELIGIBLE);
            if (type == PassengerType.ADULT) {
                verified.setSelected(false);
            }
        }
    }

    private void cancelSelectedReservation() {
        Booking booking = selectedReservation();
        if (booking == null) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Cancel reservation " + booking.getReference() + "? It will remain in history.",
                "Confirm cancellation", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            try {
                reservationService.cancelReservation(booking.getReference());
                refreshReservations();
            } catch (IllegalStateException exception) {
                showError(exception.getMessage());
            }
        }
    }

    private void refreshCustomers() {
        customerTableModel.setRowCount(0);
        for (CustomerProfile customer : customerService.viewCustomers()) {
            customerTableModel.addRow(new Object[]{
                    customer.getId(), customer.getFirstName(), customer.getLastName(),
                    customer.getEmail(), customer.getPhoneNumber(), customer.getDateOfBirth(),
                    promotionService.isNewsletterSubscribed(customer.getId())
            });
        }
    }

    private void customerSelectionChanged(ListSelectionEvent event) {
        if (event.getValueIsAdjusting()) {
            return;
        }
        int selectedRow = customerTable.getSelectedRow();
        if (selectedRow < 0) {
            return;
        }
        int modelRow = customerTable.convertRowIndexToModel(selectedRow);
        editingCustomerId = (String) customerTableModel.getValueAt(modelRow, 0);
        CustomerProfile customer = customerService.viewCustomer(editingCustomerId);
        customerIdField.setText(customer.getId());
        firstNameField.setText(customer.getFirstName());
        lastNameField.setText(customer.getLastName());
        emailField.setText(customer.getEmail());
        phoneField.setText(customer.getPhoneNumber());
        dateOfBirthField.setText(customer.getDateOfBirth().toString());
        dateOfBirthField.setEditable(false);
        newsletterCheckBox.setSelected(promotionService.isNewsletterSubscribed(customer.getId()));
        customerFormSaveButton.setText("Save changes");
    }

    private void saveCustomer() {
        try {
            CustomerProfile customer;
            if (editingCustomerId == null) {
                LocalDate dateOfBirth = LocalDate.parse(dateOfBirthField.getText().trim());
                customer = customerService.addCustomer(firstNameField.getText().trim(),
                        lastNameField.getText().trim(), emailField.getText().trim(),
                        phoneField.getText().trim(), dateOfBirth);
            } else {
                customer = customerService.editCustomer(editingCustomerId,
                        firstNameField.getText().trim(), lastNameField.getText().trim(),
                        emailField.getText().trim(), phoneField.getText().trim());
            }
            promotionService.setNewsletterSubscribed(customer.getId(), newsletterCheckBox.isSelected());
            refreshCustomerViews();
            clearCustomerForm();
            showMessage("Customer profile saved.", "Customer saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (DateTimeParseException exception) {
            showError("Enter the date of birth using yyyy-MM-dd.");
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        }
    }

    private void clearCustomerForm() {
        editingCustomerId = null;
        customerIdField.setText("");
        firstNameField.setText("");
        lastNameField.setText("");
        emailField.setText("");
        phoneField.setText("");
        dateOfBirthField.setText("");
        dateOfBirthField.setEditable(true);
        newsletterCheckBox.setSelected(false);
        customerTable.clearSelection();
        if (customerFormSaveButton != null) {
            customerFormSaveButton.setText("Add customer");
        }
    }

    private void showError(String message) {
        showMessage(message == null || message.isBlank() ? "The operation could not be completed." : message,
                "Unable to complete", JOptionPane.ERROR_MESSAGE);
    }

    private void showMessage(String message, String title, int messageType) {
        JOptionPane.showMessageDialog(this, message, title, messageType);
    }

    private record CustomerChoice(String id, String label, boolean all) {
        @Override
        public String toString() {
            return label;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RailwayApp().setVisible(true));
    }
}
