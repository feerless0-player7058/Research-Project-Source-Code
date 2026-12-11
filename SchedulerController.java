package com.template;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

// Controller for scheduler.fxml. The screens are described in the FXML file; this class holds the behavior.
public class SchedulerController {
    static final String STAFF_PIN = "1234";

    private final ComputerScheduler.Scheduler s = new ComputerScheduler.Scheduler(6);
    private ComputerScheduler.Booking mine;

    // fields filled in by FXMLLoader (names match fx:id in scheduler.fxml)
    @FXML private BorderPane rootPane;
    @FXML private TabPane tabs;
    @FXML private TextField nameField;
    @FXML private ComboBox<String> dateBox;
    @FXML private ComboBox<String> hourBox;
    @FXML private Label pc0, pc1, pc2, pc3, pc4, pc5;
    @FXML private Label slotInfo;
    @FXML private TextFlow myStatus;
    @FXML private TextArea staffList;

    private Label[] pcLabels;

    // Called by FXMLLoader after the fields above are filled in
    @FXML
    private void initialize() {
        pcLabels = new Label[] { pc0, pc1, pc2, pc3, pc4, pc5 };

        // Move scheduler.css from the root node to the Scene, so the ComboBox drop-down lists
        // (which open in their own popup window) get the theme too.
        rootPane.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene != null) {
                scene.getStylesheets().addAll(rootPane.getStylesheets());
                rootPane.getStylesheets().clear();
            }
        });

        for (int i = 0; i < ComputerScheduler.DAYS_AHEAD; i++)
            dateBox.getItems().add(LocalDate.now().plusDays(i).format(DateTimeFormatter.ofPattern("EEE, MMM d")));
        for (int h = ComputerScheduler.OPEN_HOUR; h <= ComputerScheduler.LAST_HOUR; h++)
            hourBox.getItems().add(LocalTime.of(h, 0).format(DateTimeFormatter.ofPattern("h a")));
        dateBox.getSelectionModel().selectFirst();
        hourBox.getSelectionModel().selectFirst();
        dateBox.setOnAction(e -> refresh());
        hourBox.setOnAction(e -> refresh());

        // Notification popup + sound
        s.onPromoted = b -> {
            beep();
            info(b.label() + " (" + b.name + "), it's your turn!\n"
                    + "PC " + (b.computer + 1) + " is now yours for " + b.when() + ".");
        };
        refresh();
    }

    // ----- button handlers (onAction="#..." in scheduler.fxml) -----
    @FXML
    private void onBook() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) { info("Please enter your name."); return; }
        LocalDateTime when = selectedSlot();
        if (when.isBefore(LocalDateTime.now().withMinute(0).withSecond(0).withNano(0))) {
            info("That time has already passed.");
            return;
        }
        ComputerScheduler.Booking made = s.book(name, when);
        if (made == null) {                      // hash-table duplicate check: this name already has this time
            info(name + " already has a booking for " + when.format(ComputerScheduler.WHEN) + ".");
            return;
        }
        mine = made;
        refresh();
        tabs.getSelectionModel().select(1);      // go to the waiting screen
    }

    @FXML
    private void onCancelMine() {
        if (mine != null) { s.cancel(mine); mine = null; refresh(); }
    }

    @FXML
    private void onStaffCancel() {
        if (!askPin()) return;
        TextInputDialog d = new TextInputDialog();
        d.setTitle("Input");
        d.setHeaderText(null);
        d.setContentText("Queue number to cancel (e.g. 14):");
        d.initOwner(tabs.getScene().getWindow());
        skin(d);
        try {
            ComputerScheduler.Booking b = s.find(Integer.parseInt(d.showAndWait().get().trim()));   // hash-table lookup
            if (b != null) s.cancel(b);
        } catch (Exception ignored) { }
        refresh();
    }

    @FXML
    private void onStaffReset() {
        if (askPin()) { s.reset(); mine = null; refresh(); }
    }

    // ----- helpers -----
    private LocalDateTime selectedSlot() {
        return LocalDate.now().plusDays(dateBox.getSelectionModel().getSelectedIndex())
                .atTime(ComputerScheduler.OPEN_HOUR + hourBox.getSelectionModel().getSelectedIndex(), 0);   // 1-hour steps
    }

    private void info(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("Message");
        a.initOwner(tabs.getScene().getWindow());
        skin(a);
        a.showAndWait();
    }

    private void beep() {
        try { java.awt.Toolkit.getDefaultToolkit().beep(); } catch (Throwable ignored) { }
    }

    // PIN dialog with a masked field
    private boolean askPin() {
        Dialog<String> d = new Dialog<>();
        d.setTitle("Input");
        d.setHeaderText("Staff PIN:");
        d.initOwner(tabs.getScene().getWindow());
        skin(d);
        PasswordField pin = new PasswordField();
        d.getDialogPane().setContent(pin);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.setResultConverter(bt -> bt == ButtonType.OK ? pin.getText() : null);
        Platform.runLater(pin::requestFocus);
        return STAFF_PIN.equals(d.showAndWait().orElse(null));
    }

    // Give a dialog the same stylesheet as the main window (dialogs are separate windows)
    private void skin(Dialog<?> d) {
        d.getDialogPane().getStylesheets().addAll(tabs.getScene().getStylesheets());
    }

    // Styles live in scheduler.css: .status-text and .status-strong
    private Text text(String s, boolean bold) {
        Text t = new Text(s);
        t.getStyleClass().add(bold ? "status-strong" : "status-text");
        return t;
    }

    private void refresh() {
        // Book screen: computers for the chosen date and hour
        ComputerScheduler.Booking[] pcs = s.computers(selectedSlot());
        int free = 0;
        for (int i = 0; i < pcLabels.length; i++) {
            boolean isFree = pcs[i] == null;
            if (isFree) free++;
            pcLabels[i].setText("PC " + (i + 1) + "\n" + (isFree ? "free" : pcs[i].name));
            pcLabels[i].getStyleClass().removeAll("pc-free", "pc-taken");        // colors come from scheduler.css
            pcLabels[i].getStyleClass().add(isFree ? "pc-free" : "pc-taken");
        }
        slotInfo.setText(free > 0 ? free + " of " + pcs.length + " computers free at this time"
                : "All taken - you'll join the waiting line for this time");
        slotInfo.getStyleClass().remove("slot-full");
        if (free == 0) slotInfo.getStyleClass().add("slot-full");

        // Waiting screen
        if (mine != null && mine.cancelled) mine = null;
        myStatus.getChildren().clear();
        if (mine == null) {
            myStatus.getChildren().add(text("You have no booking.", false));
        } else {
            myStatus.getChildren().addAll(text("Your number: ", false), text(mine.label(), true),
                    text("\n" + mine.when() + "\n", false));
            if (mine.computer >= 0) {
                myStatus.getChildren().addAll(text("Your computer: ", false), text("PC " + (mine.computer + 1), true));
            } else {
                myStatus.getChildren().addAll(text("Waiting - position ", false), text(String.valueOf(s.position(mine)), true),
                        text(" in line for this time", false));
            }
        }

        // Staff screen
        StringBuilder sb = new StringBuilder();
        for (ComputerScheduler.Booking b : s.all()) {
            sb.append(b.label()).append("  ").append(b.name).append("  ").append(b.when())
                    .append("  ").append(b.computer >= 0 ? "PC " + (b.computer + 1) : "waiting").append("\n");
        }
        sb.append("\n").append(s.indexStats()).append("\n");
        staffList.setText(sb.toString());
    }
}