

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class MovieQueueBackendPaymentJava extends JFrame {
    static class Booking {
        int id;
        String customer, movie, seat, show, payment, time;
        int amount;

        Booking(int id, String customer, String movie, String seat, String show, String payment, int amount, String time) {
            this.id = id;
            this.customer = customer;
            this.movie = movie;
            this.seat = seat;
            this.show = show;
            this.payment = payment;
            this.amount = amount;
            this.time = time;
        }

        Object[] row() {
            return new Object[]{id, customer, movie, seat, show, payment, amount, time};
        }
    }

    private final java.util.List<Booking> bookings = new ArrayList<>();
    private final Queue<String[]> waitingQueue = new LinkedList<>();
    private final Set<String> bookedSeats = new HashSet<>();
    private final Map<String, JButton> seatButtons = new HashMap<>();
    private final String DB_FILE = "movie_bookings.csv";
    private int bookingCounter = 1;

    private JTextField customerField, upiField, cardField;
    private JComboBox<String> movieBox, showBox, paymentBox;
    private DefaultTableModel model;
    private JTable table;
    private String selectedSeat = "";

    public MovieQueueBackendPaymentJava() {
        setTitle("Movie ticket Booking System");
        setSize(1100, 700);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
    

        loadBackend();
        buildUI();
        refreshTable();
        updateSeatColors();
        setVisible(true);
    }

    private void buildUI() {
        JPanel top = new JPanel(new GridLayout(2, 4, 5,5));
       top.setBackground(new Color(225,235,245));
        customerField = new JTextField();
        upiField = new JTextField();
        cardField = new JTextField();
        movieBox = new JComboBox<>(new String[]{"Dhurandar 2", "wicked", "KGF", "Avengers"});
        showBox = new JComboBox<>(new String[]{"10 AM", "1 PM", "4 PM", "8 PM"});
        paymentBox = new JComboBox<>(new String[]{"UPI", "Cash", "Card"});

        top.add(new JLabel("Customer")); top.add(customerField);
        top.add(new JLabel("Movie")); top.add(movieBox);
        top.add(new JLabel("Show")); top.add(showBox);
        top.add(new JLabel("Payment")); top.add(paymentBox);
        top.add(new JLabel("UPI")); top.add(upiField);
        top.add(new JLabel("Card")); top.add(cardField);
        add(top, BorderLayout.NORTH);

        JPanel seatPanel = new JPanel(new GridLayout(2, 4, 8,8));
        seatPanel.setBorder(BorderFactory.createTitledBorder("Seates"));
        for (String seat : new String[]{"A1","A2","A3","A4","B1","B2","B3","B4"}) {
            JButton btn = new JButton(seat);
            btn.setForeground(Color.WHITE);
            btn.setBorderPainted(false);
            btn.addActionListener(e -> selectedSeat = seat);
            seatButtons.put(seat, btn);
            seatPanel.add(btn);
        }
        add(seatPanel, BorderLayout.WEST);

        model = new DefaultTableModel(new String[]{"ID","Customer","Movie","Seat","Show","Payment","Amount","Time"}, 0);
        table = new JTable(model);
        table.setFont(new Font("Arial", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("Arial",Font.BOLD,13));
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel();
        bottom.setBackground(new Color(210,225,240));
        JButton bookBtn = new JButton("Book");
        JButton cancelBtn = new JButton("Cancel");
        JButton queueBtn = new JButton("Show Queue");
        JButton revenueBtn = new JButton("Revenue");

        bookBtn.addActionListener(e -> bookTicket());
        cancelBtn.addActionListener(e -> cancelTicket());
        queueBtn.addActionListener(e -> showQueue());
        revenueBtn.addActionListener(e -> showRevenue());

        bottom.add(bookBtn);
        bottom.add(cancelBtn);
        bottom.add(queueBtn);
        bottom.add(revenueBtn);
        add(bottom, BorderLayout.SOUTH);
    }

    private boolean paymentSuccess() {
        String mode = Objects.toString(paymentBox.getSelectedItem());
        if (mode.equals("UPI")) return upiField.getText().contains("@");
        if (mode.equals("Card")) return cardField.getText().matches("\\d{16}");
        return true;
    }

    private void bookTicket() {
        String customer = customerField.getText().trim();
        if (customer.isEmpty() || selectedSeat.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter customer and choose seat");
            return;
        }
        if (!paymentSuccess()) {
            JOptionPane.showMessageDialog(this, "Payment failed");
            return;
        }

        String movie = Objects.toString(movieBox.getSelectedItem());
        String show = Objects.toString(showBox.getSelectedItem());
        String payment = Objects.toString(paymentBox.getSelectedItem());

        if (!bookedSeats.contains(selectedSeat)) {
            Booking b = new Booking(
                    bookingCounter++, customer, movie, selectedSeat, show,
                    payment, 200,
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"))
            );
            bookings.add(b);
            bookedSeats.add(selectedSeat);
            saveBackend();
            JOptionPane.showMessageDialog(this, "Seat booked");
        } else {
            waitingQueue.offer(new String[]{customer, movie, show, payment});
            JOptionPane.showMessageDialog(this, customer + " added to waiting queue");
        }

        refreshTable();
        updateSeatColors();
    }

    private void cancelTicket() {
        int row = table.getSelectedRow();
        if (row == -1) return;

        Booking removed = bookings.remove(row);
        bookedSeats.remove(removed.seat);

        if (!waitingQueue.isEmpty()) {
            String[] next = waitingQueue.poll();
            Booking b = new Booking(
                    bookingCounter++, next[0], next[1], removed.seat, next[2],
                    next[3], 200,
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"))
            );
            bookings.add(b);
            bookedSeats.add(removed.seat);
            JOptionPane.showMessageDialog(this, next[0] + " got seat " + removed.seat);
        }

        saveBackend();
        refreshTable();
        updateSeatColors();
    }

    private void showQueue() {
        StringBuilder sb = new StringBuilder();
        for (String[] q : waitingQueue){
            sb.append(q[0]).append("\n");
        }
        JOptionPane.showMessageDialog(
            this, 
            sb.length() == 0 ? "Queue Empty" : sb.toString());
    }

    private void showRevenue() {
        int sum = bookings.stream().mapToInt(b -> b.amount).sum();
        JOptionPane.showMessageDialog(this, "Revenue: ₹" + sum);
    }

    private void refreshTable() {
        model.setRowCount(0);
        for (Booking b : bookings) model.addRow(b.row());
    }

    private void updateSeatColors() {
        for (var e : seatButtons.entrySet()) {
            e.getValue().setBackground(bookedSeats.contains(e.getKey()) ? Color.RED : Color.BLUE);
        }
    }

    private void saveBackend() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(DB_FILE))) {
            for (Booking b : bookings) {
                pw.println(b.id + "," + b.customer + "," + b.movie + "," + b.seat + "," + b.show + "," + b.payment + "," + b.amount + "," + b.time);
            }
        } catch (IOException ignored) {}
    }

    private void loadBackend() {
        File f = new File(DB_FILE);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split(",");
                Booking b = new Booking(Integer.parseInt(p[0]), p[1], p[2], p[3], p[4], p[5], Integer.parseInt(p[6]), p[7]);
                bookings.add(b);
                bookedSeats.add(b.seat);
                bookingCounter = Math.max(bookingCounter, b.id + 1);
            }
        } catch (IOException ignored) {}
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MovieQueueBackendPaymentJava::new);
    }
}
