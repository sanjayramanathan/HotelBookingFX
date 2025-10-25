import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class HotelBooking extends Application {

    // --- Room Model ---
    static class Room {
        int number;
        String type;
        boolean available;
        double basePrice;

        Room(int number, String type, double basePrice, boolean available) {
            this.number = number;
            this.type = type;
            this.basePrice = basePrice;
            this.available = available;
        }

        public String toString() {
            return number + " - " + type + (available ? " (Available)" : " (Booked)");
        }
    }

    // --- Booking Model ---
    static class Booking {
        Room room;
        String customer;
        String phone;
        int adults, children;
        LocalDate in, out;
        double amount;

        Booking(Room room, String customer, String phone, int adults, int children, LocalDate in, LocalDate out, double amount) {
            this.room = room;
            this.customer = customer;
            this.phone = phone;
            this.adults = adults;
            this.children = children;
            this.in = in;
            this.out = out;
            this.amount = amount;
        }

        public Room getRoom() { return room; }
        public String getCustomer() { return customer; }
        public String getPhone() { return phone; }
        public int getAdults() { return adults; }
        public int getChildren() { return children; }
        public LocalDate getIn() { return in; }
        public LocalDate getOut() { return out; }
        public double getAmount() { return amount; }
    }

    ObservableList<Room> rooms = FXCollections.observableArrayList();
    ObservableList<Booking> bookings = FXCollections.observableArrayList();

    @Override
    public void start(Stage stage) {

        addRooms();

        Label title = new Label("🏨 Hotel Booking Management");
        title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #2a2a2a;");

        TextField txtName = new TextField();
        txtName.setPromptText("Customer Name");

        TextField txtPhone = new TextField();
        txtPhone.setPromptText("Phone Number (10 digits)");

        // Restrict phone input
        txtPhone.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.matches("\\d*")) txtPhone.setText(newVal.replaceAll("[^\\d]", ""));
            if (txtPhone.getText().length() > 10) txtPhone.setText(txtPhone.getText().substring(0, 10));
        });

        ComboBox<Room> cmbRoom = new ComboBox<>();
        cmbRoom.getItems().setAll(rooms.filtered(r -> r.available));
        cmbRoom.setPromptText("Select Available Room");

        Spinner<Integer> spnAdults = new Spinner<>(1, 6, 1);
        Spinner<Integer> spnChildren = new Spinner<>(0, 4, 0);

        // --- Check-in DatePicker ---
        DatePicker dpIn = new DatePicker();
        dpIn.setPromptText("Check-in Date");
        dpIn.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                if (date.isBefore(LocalDate.now())) {
                    setDisable(true);
                    setStyle("-fx-background-color: #ffc0cb;");
                }
            }
        });

        // --- Check-out DatePicker ---
        DatePicker dpOut = new DatePicker();
        dpOut.setPromptText("Check-out Date");
        dpOut.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                LocalDate checkInDate = dpIn.getValue();
                if (date.isBefore(LocalDate.now()) || (checkInDate != null && date.isBefore(checkInDate.plusDays(1)))) {
                    setDisable(true);
                    setStyle("-fx-background-color: #ffc0cb;");
                }
            }
        });

        Label lblAmount = new Label("Total Amount: ₹0.00");
        lblAmount.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1e88e5;");

        Button btnCalc = new Button("💰 Calculate Amount");
        btnCalc.setStyle("-fx-background-color: #64b5f6; -fx-text-fill: white; -fx-font-weight: bold;");

        Button btnBook = new Button("✅ Confirm Booking");
        btnBook.setStyle("-fx-background-color: #2a9df4; -fx-text-fill: white; -fx-font-weight: bold;");

        Label lblStatus = new Label();
        lblStatus.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");

        // --- Professional TableView ---
        TableView<Booking> table = new TableView<>();
        table.setItems(bookings);
        table.setPrefHeight(300);

        TableColumn<Booking, Integer> colRoom = new TableColumn<>("Room No");
        colRoom.setCellValueFactory(data -> new javafx.beans.property.SimpleIntegerProperty(data.getValue().room.number).asObject());

        TableColumn<Booking, String> colType = new TableColumn<>("Room Type");
        colType.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().room.type));

        TableColumn<Booking, String> colCustomer = new TableColumn<>("Customer");
        colCustomer.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().customer));

        TableColumn<Booking, String> colPhone = new TableColumn<>("Phone");
        colPhone.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().phone));

        TableColumn<Booking, Integer> colAdults = new TableColumn<>("Adults");
        colAdults.setCellValueFactory(data -> new javafx.beans.property.SimpleIntegerProperty(data.getValue().adults).asObject());

        TableColumn<Booking, Integer> colChildren = new TableColumn<>("Children");
        colChildren.setCellValueFactory(data -> new javafx.beans.property.SimpleIntegerProperty(data.getValue().children).asObject());

        TableColumn<Booking, LocalDate> colIn = new TableColumn<>("Check-in");
        colIn.setCellValueFactory(data -> new javafx.beans.property.SimpleObjectProperty<>(data.getValue().in));

        TableColumn<Booking, LocalDate> colOut = new TableColumn<>("Check-out");
        colOut.setCellValueFactory(data -> new javafx.beans.property.SimpleObjectProperty<>(data.getValue().out));

        TableColumn<Booking, Double> colAmount = new TableColumn<>("Amount (₹)");
        colAmount.setCellValueFactory(data -> new javafx.beans.property.SimpleDoubleProperty(data.getValue().amount).asObject());

        table.getColumns().addAll(colRoom, colType, colCustomer, colPhone, colAdults, colChildren, colIn, colOut, colAmount);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // --- Calculate Amount ---
        btnCalc.setOnAction(e -> {
            Room room = cmbRoom.getValue();
            LocalDate in = dpIn.getValue();
            LocalDate out = dpOut.getValue();
            int adults = spnAdults.getValue();
            int children = spnChildren.getValue();

            if (room == null || in == null || out == null || !out.isAfter(in)) {
                lblAmount.setText("⚠ Please select valid room and dates.");
                lblAmount.setStyle("-fx-text-fill: red;");
                return;
            }

            long days = ChronoUnit.DAYS.between(in, out);
            if (days == 0) days = 1;

            double total = room.basePrice * days + (adults * 150 * days) + (children * 75 * days);
            lblAmount.setText(String.format("Total Amount: ₹%.2f for %d day(s)", total, days));
            lblAmount.setStyle("-fx-text-fill: #1e88e5; -fx-font-weight: bold;");
        });

        // --- Booking Action ---
        btnBook.setOnAction(e -> {
            String name = txtName.getText().trim();
            String phone = txtPhone.getText().trim();
            Room room = cmbRoom.getValue();
            LocalDate in = dpIn.getValue();
            LocalDate out = dpOut.getValue();
            int adults = spnAdults.getValue();
            int children = spnChildren.getValue();

            if (name.isEmpty() || phone.isEmpty() || room == null || in == null || out == null) {
                lblStatus.setText("⚠ Please fill all fields correctly!");
                lblStatus.setStyle("-fx-text-fill: red;");
                return;
            }
            if (phone.length() != 10) {
                lblStatus.setText("⚠ Enter a valid 10-digit phone number!");
                lblStatus.setStyle("-fx-text-fill: red;");
                return;
            }

            long days = ChronoUnit.DAYS.between(in, out);
            if (days == 0) days = 1;

            double amount = room.basePrice * days + (adults * 150 * days) + (children * 75 * days);

            room.available = false;
            Booking booking = new Booking(room, name, phone, adults, children, in, out, amount);
            bookings.add(booking);

            cmbRoom.getItems().setAll(rooms.filtered(r -> r.available));
            lblStatus.setText("✅ Booking confirmed for " + name + " (Room " + room.number + ")");
            lblStatus.setStyle("-fx-text-fill: green;");

            txtName.clear();
            txtPhone.clear();
            dpIn.setValue(null);
            dpOut.setValue(null);
            cmbRoom.setValue(null);
            lblAmount.setText("Total Amount: ₹0.00");
        });

        // --- Layout ---
        VBox root = new VBox(12,
                title,
                new HBox(10, new Label("Name:"), txtName),
                new HBox(10, new Label("Phone:"), txtPhone),
                new HBox(10, new Label("Room:"), cmbRoom),
                new HBox(10, new Label("Adults:"), spnAdults, new Label("Children:"), spnChildren),
                new HBox(10, new Label("Check-in:"), dpIn, new Label("Check-out:"), dpOut),
                btnCalc, lblAmount,
                btnBook,
                lblStatus,
                new Label("📋 Booking Log:"),
                table
        );

        root.setPadding(new Insets(20));
        root.setAlignment(Pos.TOP_LEFT);
        root.setStyle("-fx-font-size: 14px; -fx-background-color: #f8f9fa;");

        Scene scene = new Scene(root, 950, 700);
        stage.setScene(scene);
        stage.setTitle("Hotel Booking Management System");
        stage.show();
    }

    // --- Initialize rooms ---
    void addRooms() {
        int roomNo = 101;
        for (int i = 0; i < 5; i++) rooms.add(new Room(roomNo++, "Single", 700, true));
        for (int i = 0; i < 5; i++) rooms.add(new Room(roomNo++, "Double", 900, true));
        for (int i = 0; i < 4; i++) rooms.add(new Room(roomNo++, "Deluxe", 1200, true));
        for (int i = 0; i < 4; i++) rooms.add(new Room(roomNo++, "Suite", 1500, true));
        for (int i = 0; i < 4; i++) rooms.add(new Room(roomNo++, "Family", 1700, true));
        for (int i = 0; i < 3; i++) rooms.add(new Room(roomNo++, "Presidential Suite", 2500, true));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
