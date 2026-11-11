package com.railway;

import javax.swing.*;
import java.awt.*;
import java.time.LocalTime;
import java.util.List;

public class RailwayApp extends JFrame {
    private final RailwayService service = RailwayService.sampleData();
    private final ReservationService reservationService = new ReservationService(service);
    private final JTextField destination = new JTextField("Plovdiv", 14);
    private final JTextField earliest = new JTextField("09:30", 6);
    private final JSpinner age = new JSpinner(new SpinnerNumberModel(30, 0, 120, 1));
    private final JComboBox<TicketType> ticketType = new JComboBox<>(TicketType.values());
    private final JComboBox<Railcard> railcard = new JComboBox<>(Railcard.values());
    private final JCheckBox withChild = new JCheckBox("Travelling with child under 14");
    private final DefaultListModel<Train> listModel = new DefaultListModel<>();
    private final JList<Train> trainList = new JList<>(listModel);

    public RailwayApp() {
        super("Railway Ticketing Portal - Lab 3");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(690, 450);
        setLocationRelativeTo(null);
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.add(new JLabel("Destination:")); fields.add(destination);
        fields.add(new JLabel("Earliest departure (HH:mm):")); fields.add(earliest);
        fields.add(new JLabel("Ticket type:")); fields.add(ticketType);
        fields.add(new JLabel("Passenger age:")); fields.add(age);
        fields.add(new JLabel("Railcard (choose only one):")); fields.add(railcard);
        fields.add(new JLabel("Child discount:")); fields.add(withChild);
        JButton search = new JButton("Search trains");
        JButton book = new JButton("Book selected train");
        search.addActionListener(e -> search());
        book.addActionListener(e -> book());
        JPanel buttons = new JPanel(); buttons.add(search); buttons.add(book);
        add(fields, BorderLayout.NORTH);
        add(new JScrollPane(trainList), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    private void search() {
        try {
            List<Train> results = service.searchTrains(destination.getText(), LocalTime.parse(earliest.getText().trim()));
            listModel.clear();
            for (Train train : results) listModel.addElement(train);
            if (results.isEmpty()) showMessage("No matching trains found.");
        } catch (RuntimeException ex) { showMessage("Invalid search: " + ex.getMessage()); }
    }

    private void book() {
        try {
            Booking booking = reservationService.createReservation(null, trainList.getSelectedValue(),
                (TicketType) ticketType.getSelectedItem(),
                new Passenger((Integer) age.getValue(), PassengerType.ADULT, false),
                (Railcard) railcard.getSelectedItem(), withChild.isSelected(), null);
            showMessage("Booking confirmed!\nReference: " + booking.getReference()
                + "\nTrain: " + booking.getTrain() + "\nTotal: " + booking.getPrice() + " BGN");
        } catch (RuntimeException ex) { showMessage("Booking failed: " + ex.getMessage()); }
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RailwayApp().setVisible(true));
    }
}
