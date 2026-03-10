package com.example.pos;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HelloController implements Initializable {
    @FXML private CheckBox papStewMoroho, papPorkMoroho, libete, likahare, papaMalane, papChickenMoroho;
    @FXML private CheckBox whiteCheese, cheeseBaconPotato, springRoll;
    @FXML private RadioButton malvaPudding, fruitSalad, cake, iceCream, custard;
    @FXML private ComboBox<String> drinksCombo;
    @FXML private Label totalLabel, changeLabel, statusLabel;
    @FXML private TextField cashPaidField;
    @FXML private Label dateLabel, timeLabel, dayLabel, orderIdLabel, orderSummaryLabel;
    @FXML private TextArea logArea;
    @FXML private ImageView logoImageView;
    @FXML private Button generateButton, resetButton, exitButton;

    private double totalAmount = 0.0;
    private int orderCounter = 1;

    @Override
    public void initialize(URL location, ResourceBundle resources) {

        // Load logo
        try {
            URL logoUrl = getClass().getResource("sthando-logo.png");
            if (logoUrl != null) logoImageView.setImage(new Image(logoUrl.toExternalForm()));
        } catch (Exception e) {
            System.err.println("Logo not found: " + e.getMessage());
        }

        ToggleGroup dessertsGroup = new ToggleGroup();
        malvaPudding.setToggleGroup(dessertsGroup);
        fruitSalad.setToggleGroup(dessertsGroup);
        cake.setToggleGroup(dessertsGroup);
        iceCream.setToggleGroup(dessertsGroup);
        custard.setToggleGroup(dessertsGroup);
        drinksCombo.getItems().addAll(
                "— Select Drink —",
                "Motoho          M10",
                "Metsi / Water   M5",
                "Maheu           M8",
                "Fanta           M8"
        );
        drinksCombo.setValue("— Select Drink —");
        startClock();

        for (CheckBox cb : new CheckBox[]{
                papStewMoroho, papPorkMoroho, libete, likahare, papaMalane, papChickenMoroho,
                whiteCheese, cheeseBaconPotato, springRoll}) {
            cb.selectedProperty().addListener((o, ov, nv) -> onItemChanged());
        }
        dessertsGroup.selectedToggleProperty().addListener((o, ov, nv) -> onItemChanged());
        drinksCombo.getSelectionModel().selectedItemProperty().addListener((o, ov, nv) -> onItemChanged());
        cashPaidField.textProperty().addListener((o, ov, nv) -> updateChange());


        generateButton.setOnAction(e -> generateReceipt());
        resetButton.setOnAction(e -> resetFields());

        appendLog("System initialized — Sthando Restaurant POS ready.");
        updateOrderId();
    }

    private void startClock() {
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss");
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("dd / MM / yyyy");
        DateTimeFormatter dayFmt  = DateTimeFormatter.ofPattern("EEEE");
        Timeline clock = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            LocalDateTime now = LocalDateTime.now();
            timeLabel.setText(now.format(timeFmt));
            dateLabel.setText(now.format(dateFmt));
            dayLabel.setText(now.format(dayFmt).toUpperCase());
        }));
        clock.setCycleCount(Animation.INDEFINITE);
        clock.play();
        LocalDateTime now = LocalDateTime.now();
        timeLabel.setText(now.format(timeFmt));
        dateLabel.setText(now.format(dateFmt));
        dayLabel.setText(now.format(dayFmt).toUpperCase());
    }

    private void onItemChanged() {
        calculateTotal();
        updateChange();
        updateOrderSummary();
    }

    private void calculateTotal() {
        totalAmount = 0.0;
        if (isSelected(papStewMoroho))    totalAmount += 25;
        if (isSelected(papPorkMoroho))    totalAmount += 28;
        if (isSelected(libete))           totalAmount += 15;
        if (isSelected(likahare))         totalAmount += 15;
        if (isSelected(papaMalane))       totalAmount += 20;
        if (isSelected(papChickenMoroho)) totalAmount += 30;
        if (isSelected(whiteCheese))      totalAmount += 12;
        if (isSelected(cheeseBaconPotato))totalAmount += 18;
        if (isSelected(springRoll))       totalAmount += 12;
        if (isSelected(malvaPudding))     totalAmount += 7;
        if (isSelected(fruitSalad))       totalAmount += 6;
        if (isSelected(cake))             totalAmount += 10;
        if (isSelected(iceCream))         totalAmount += 8;
        if (isSelected(custard))          totalAmount += 6;

        String drink = drinksCombo.getValue();
        if (drink != null && !drink.startsWith("—"))
            totalAmount += parsePriceFromString(drink);

        totalLabel.setText(String.format("M %.2f", totalAmount));
        setStatus(totalAmount > 0
                ? String.format("Order total: M %.2f — Enter cash to calculate change", totalAmount)
                : "System ready — Select items to begin");
    }

    private void updateChange() {
        String cashStr = cashPaidField.getText().trim();
        if (cashStr.isEmpty() || !cashStr.matches("\\d+(\\.\\d{1,2})?")) {
            changeLabel.setText("M 0.00");
            changeLabel.setStyle("-fx-font-family:'Courier New';-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:#27AE60;");
            return;
        }
        double cash = Double.parseDouble(cashStr);
        double change = cash - totalAmount;
        if (change < 0) {
            changeLabel.setText(String.format("- M %.2f", Math.abs(change)));
            changeLabel.setStyle("-fx-font-family:'Courier New';-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:#E74C3C;");
            setStatus("⚠  Insufficient cash — M " + String.format("%.2f", Math.abs(change)) + " short");
        } else {
            changeLabel.setText(String.format("M %.2f", change));
            changeLabel.setStyle("-fx-font-family:'Courier New';-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:#27AE60;");
            setStatus(String.format("Change due: M %.2f", change));
        }
    }

    private void updateOrderSummary() {
        StringBuilder sb = new StringBuilder();
        if (isSelected(papStewMoroho))    sb.append("• Papa+Stew+Moroho M25\n");
        if (isSelected(papPorkMoroho))    sb.append("• Papa+Pork+Moroho M28\n");
        if (isSelected(libete))           sb.append("• Libete ........ M15\n");
        if (isSelected(likahare))         sb.append("• Likahare ...... M15\n");
        if (isSelected(papaMalane))       sb.append("• Papa+Malane ... M20\n");
        if (isSelected(papChickenMoroho)) sb.append("• Papa+Chicken .. M30\n");
        if (isSelected(whiteCheese))      sb.append("• White Cheese .. M12\n");
        if (isSelected(cheeseBaconPotato))sb.append("• Cheese Bacon .. M18\n");
        if (isSelected(springRoll))       sb.append("• Spring Roll ... M12\n");
        if (isSelected(malvaPudding))     sb.append("• Malva Pudding . M7\n");
        if (isSelected(fruitSalad))       sb.append("• Fruit Salad ... M6\n");
        if (isSelected(cake))             sb.append("• Cake .......... M10\n");
        if (isSelected(iceCream))         sb.append("• Ice Cream ..... M8\n");
        if (isSelected(custard))          sb.append("• Custard ....... M6\n");
        String drink = drinksCombo.getValue();
        if (drink != null && !drink.startsWith("—"))
            sb.append("• ").append(drink.replaceAll("\\s+M\\d+", "").trim()).append("\n");
        orderSummaryLabel.setText(sb.length() > 0 ? sb.toString().trim() : "No items selected");
    }

    private void generateReceipt() {
        calculateTotal();
        if (totalAmount <= 0.0) {
            showAlert("No Items", "Please select at least one item before generating a receipt.");
            return;
        }
        String cashStr = cashPaidField.getText().trim();
        if (cashStr.isEmpty() || !cashStr.matches("\\d+(\\.\\d{1,2})?")) {
            showAlert("Cash Required", "Please enter a valid cash amount.");
            return;
        }
        double cashPaid = Double.parseDouble(cashStr);
        if (cashPaid < totalAmount) {
            showAlert("Insufficient Cash",
                    String.format("Cash paid (M%.2f) is less than total (M%.2f).", cashPaid, totalAmount));
            return;
        }
        double change = cashPaid - totalAmount;
        LocalDateTime now = LocalDateTime.now();
        String timestamp = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String txnId = String.format("TXN-%04d", orderCounter);

        StringBuilder r = new StringBuilder();
        r.append("\n");
        r.append("       STHANDO RESTAURANT         \n");
        r.append("      ✦  Point of Sale  ✦       \n");
        r.append("\n");
        r.append("  ").append(txnId).append("  |  ").append(timestamp).append("\n");
        r.append("──────────────────────────────────────\n");
        r.append("  ITEMS ORDERED:\n");
        if (isSelected(papStewMoroho))    r.append("  Papa+Stew+Moroho ......... M25.00\n");
        if (isSelected(papPorkMoroho))    r.append("  Papa+Pork+Moroho ......... M28.00\n");
        if (isSelected(libete))           r.append("  Libete ................... M15.00\n");
        if (isSelected(likahare))         r.append("  Likahare ................. M15.00\n");
        if (isSelected(papaMalane))       r.append("  Papa+Malane .............. M20.00\n");
        if (isSelected(papChickenMoroho)) r.append("  Papa+Chicken+Moroho ...... M30.00\n");
        if (isSelected(whiteCheese))      r.append("  White Cheese ............. M12.00\n");
        if (isSelected(cheeseBaconPotato))r.append("  Cheese Bacon Potato ....... M18.00\n");
        if (isSelected(springRoll))       r.append("  Spring Roll .............. M12.00\n");
        if (isSelected(malvaPudding))     r.append("  Malva Pudding ............. M7.00\n");
        if (isSelected(fruitSalad))       r.append("  Fruit Salad ............... M6.00\n");
        if (isSelected(cake))             r.append("  Cake ..................... M10.00\n");
        if (isSelected(iceCream))         r.append("  Ice Cream ................. M8.00\n");
        if (isSelected(custard))          r.append("  Custard ................... M6.00\n");
        String drink = drinksCombo.getValue();
        if (drink != null && !drink.startsWith("—")) {
            double dp = parsePriceFromString(drink);
            r.append(String.format("  %-28s M%.2f%n", drink.replaceAll("\\s+M\\d+", "").trim(), dp));
        }
        r.append("──────────────────────────────────────\n");
        r.append(String.format("  TOTAL  ..................... M%.2f%n", totalAmount));
        r.append(String.format("  CASH PAID  ................. M%.2f%n", cashPaid));
        r.append(String.format("  CHANGE  .................... M%.2f%n", change));
        r.append("══════════════════════════════════════\n");
        r.append("  Thank you! Come again.\n");
        r.append("══════════════════════════════════════\n\n");

        showAlert("Receipt — " + txnId, r.toString());
        saveReceiptToFile(r.toString());
        appendLog("[" + timestamp + "] " + txnId
                + " | Total: M" + String.format("%.2f", totalAmount)
                + " | Cash: M" + String.format("%.2f", cashPaid)
                + " | Change: M" + String.format("%.2f", change));

        orderCounter++;
        updateOrderId();
        setStatus("Receipt generated for " + txnId + " — Ready for next order");
    }

    private void saveReceiptToFile(String receipt) {
        try (BufferedWriter w = new BufferedWriter(new FileWriter("transactions.txt", true))) {
            w.write(receipt);
            w.newLine();
        } catch (IOException e) {
            appendLog("[ERROR] Could not write to transactions.txt");
        }
    }

    private void resetFields() {
        for (CheckBox cb : new CheckBox[]{
                papStewMoroho, papPorkMoroho, libete, likahare, papaMalane, papChickenMoroho,
                whiteCheese, cheeseBaconPotato, springRoll}) {
            cb.setSelected(false);
        }
        malvaPudding.setSelected(false);
        fruitSalad.setSelected(false);
        cake.setSelected(false);
        iceCream.setSelected(false);
        custard.setSelected(false);
        drinksCombo.setValue("— Select Drink —");
        totalAmount = 0.0;
        totalLabel.setText("M 0.00");
        changeLabel.setText("M 0.00");
        cashPaidField.clear();
        orderSummaryLabel.setText("No items selected");
        setStatus("Order reset — Ready for new order");
        appendLog("[RESET] Order cleared.");
    }
    @FXML
    private void exitApp() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Exit System");
        confirm.setHeaderText(null);
        confirm.setContentText("Are you sure you want to exit the POS system?");
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                appendLog("[EXIT] System closed by user.");
                Stage stage = (Stage) logArea.getScene().getWindow();
                if (stage != null) stage.close();
            }
        });
    }
    private void updateOrderId() {
        if (orderIdLabel != null)
            orderIdLabel.setText(String.format("TXN #%04d", orderCounter));
    }

    private void setStatus(String msg) {
        if (statusLabel != null) statusLabel.setText(msg);
    }

    private void appendLog(String entry) {
        if (logArea != null) logArea.appendText(entry + "\n");
    }

    private boolean isSelected(CheckBox cb)   { return cb != null && cb.isSelected(); }
    private boolean isSelected(RadioButton rb) { return rb != null && rb.isSelected(); }

    private double parsePriceFromString(String s) {
        Matcher m = Pattern.compile("M(\\d+(?:\\.\\d{1,2})?)").matcher(s);
        if (m.find()) {
            try { return Double.parseDouble(m.group(1)); }
            catch (NumberFormatException ignored) {}
        }
        return 0.0;
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
