package com.msms.controller;

import com.msms.dao.AdvanceAndPayrollDAO;
import com.msms.dao.DailyAttendanceDAO;
import com.msms.dao.FactoryDAO;
import com.msms.dao.TransportRouteDAO;
import com.msms.dao.WorkerDAO;
import com.msms.model.AdvanceAndPayroll;
import com.msms.model.DailyAttendance;
import com.msms.model.Factory;
import com.msms.model.TransportRoute;
import com.msms.model.Worker;
import com.msms.service.BillingService;
import com.msms.service.BillingService.FactoryInvoiceSummary;
import com.msms.service.BillingService.WorkerShiftDetail;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.Deflater;

public class BillingController {

    private static final double RENDER_SCALE = 2.5;
    private static final double STANDARD_SHIFT_HOURS = 8.0;

    @FXML private Button btnRefresh;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private ComboBox<Factory> factoryFilterComboBox;
    @FXML private Button btnCalculate;
    @FXML private Button btnPrintInvoice;
    @FXML private Label statusMessageLabel;

    @FXML private Label totalRevenueLabel;
    @FXML private Label totalWagesLabel;
    @FXML private Label totalTransportCostLabel;
    @FXML private Label totalAdvancesLabel;
    @FXML private Label netProfitLabel;

    @FXML private TableView<BillingRow> billingTable;
    @FXML private TableColumn<BillingRow, Integer> colFactoryId;
    @FXML private TableColumn<BillingRow, String> colFactoryName;
    @FXML private TableColumn<BillingRow, Integer> colWorkersCount;
    @FXML private TableColumn<BillingRow, String> colShiftsCount;
    @FXML private TableColumn<BillingRow, String> colWorkerNames;
    @FXML private TableColumn<BillingRow, String> colDailyRate;
    @FXML private TableColumn<BillingRow, String> colTotalBilling;

    private final BillingService billingService = new BillingService();
    private final FactoryDAO factoryDAO = new FactoryDAO();
    private final AdvanceAndPayrollDAO payrollDAO = new AdvanceAndPayrollDAO();
    private final WorkerDAO workerDAO = new WorkerDAO();
    private final TransportRouteDAO routeDAO = new TransportRouteDAO();
    private final DailyAttendanceDAO attendanceDAO = new DailyAttendanceDAO();

    private final ObservableList<BillingRow> billingRows = FXCollections.observableArrayList();
    private final List<FactoryInvoiceSummary> currentSummaries = new ArrayList<>();
    private final NumberFormat numberFormat = NumberFormat.getNumberInstance(Locale.US);

    @FXML
    public void initialize() {
        LocalDate today = LocalDate.now();
        startDatePicker.setValue(today.withDayOfMonth(1));
        endDatePicker.setValue(today);

        setupFactoryConverter();
        setupTable();
        loadFactoriesFilter();
        calculateBillingReport();
    }

    private void setupFactoryConverter() {
        factoryFilterComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Factory f) {
                if (f == null) return "كل المصانع";
                return f.getName() != null ? f.getName() : ("مصنع #" + f.getId());
            }

            @Override
            public Factory fromString(String s) {
                return null;
            }
        });
    }

    private void setupTable() {
        colFactoryId.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().factoryId).asObject());
        colFactoryName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().factoryName));
        colWorkersCount.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().workersCount).asObject());
        colShiftsCount.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().shiftsSummary));
        colWorkerNames.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().workerNamesFormatted));
        colDailyRate.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().dailyRateFormatted));
        colTotalBilling.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().totalBillingFormatted));
        billingTable.setItems(billingRows);
    }

    private void loadFactoriesFilter() {
        try {
            List<Factory> factories = factoryDAO.getAll();
            ObservableList<Factory> items = FXCollections.observableArrayList();
            items.add(null);
            items.addAll(factories);
            factoryFilterComboBox.setItems(items);
            factoryFilterComboBox.setValue(null);
        } catch (SQLException e) {
            showError("خطأ في تحميل المصانع", e.getMessage());
        }
    }

    @FXML
    private void handleRefresh() {
        loadFactoriesFilter();
        calculateBillingReport();
        setStatus("تم تحديث بيانات الفواتير والأرباح.", false);
    }

    @FXML
    private void handleCalculate() {
        calculateBillingReport();
    }

    @FXML
    private void handlePrintInvoice() {
        if (currentSummaries.isEmpty()) {
            calculateBillingReport();
        }
        if (currentSummaries.isEmpty()) {
            setStatus("لا توجد بيانات فواتير لطباعتها في هذه الفترة.", true);
            return;
        }

        BillingRow selectedRow = billingTable.getSelectionModel().getSelectedItem();
        List<FactoryInvoiceSummary> toPrint = new ArrayList<>();

        if (selectedRow != null) {
            for (FactoryInvoiceSummary s : currentSummaries) {
                if (s.getFactoryId() == selectedRow.factoryId) {
                    toPrint.add(s);
                    break;
                }
            }
        } else {
            toPrint.addAll(currentSummaries);
        }

        String baseName = toPrint.size() == 1 ? toPrint.get(0).getFactoryName() : "جميع_المصانع";
        BufferedImage invoiceImage = renderInvoiceImage(toPrint);
        openInvoicePreviewStage(invoiceImage, baseName);
    }

    private void openInvoicePreviewStage(BufferedImage invoiceImage, String baseName) {
        Stage stage = new Stage();
        stage.setTitle("معاينة وطباعة الفاتورة — " + baseName);
        stage.initModality(Modality.APPLICATION_MODAL);
        Window owner = billingTable.getScene() != null ? billingTable.getScene().getWindow() : null;
        if (owner != null) {
            stage.initOwner(owner);
        }

        WritableImage fxImg = toFxImage(invoiceImage);
        ImageView imageView = new ImageView(fxImg);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);
        imageView.setFitWidth(840);

        VBox imgContainer = new VBox(imageView);
        imgContainer.setAlignment(Pos.TOP_CENTER);
        imgContainer.setPadding(new Insets(12));
        imgContainer.setStyle("-fx-background-color: #e2e8f0;");

        ScrollPane scrollPane = new ScrollPane(imgContainer);
        scrollPane.setFitToWidth(true);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        Button btnPrintNow = new Button("طباعة الآن");
        btnPrintNow.getStyleClass().add("btn-primary");
        btnPrintNow.setOnAction(e -> printBufferedImage(invoiceImage));

        Button btnSavePdf = new Button("حفظ كـ PDF");
        btnSavePdf.getStyleClass().add("btn-secondary");
        btnSavePdf.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("حفظ الفاتورة بصيغة PDF");
            String safeName = baseName.replaceAll("[\\\\/:*?\"<>|]", "_");
            chooser.setInitialFileName("فاتورة_" + safeName + ".pdf");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF File (*.pdf)", "*.pdf"));
            File file = chooser.showSaveDialog(stage);
            if (file != null) {
                try {
                    saveBufferedImageAsPdf(invoiceImage, file.toPath());
                    setStatus("تم حفظ ملف PDF بنجاح: " + file.getAbsolutePath(), false);
                    Alert ok = new Alert(Alert.AlertType.INFORMATION);
                    ok.setTitle("تم الحفظ");
                    ok.setHeaderText(null);
                    ok.setContentText("تم حفظ الفاتورة بصيغة PDF بجودة عالية في:\n" + file.getAbsolutePath());
                    ok.showAndWait();
                } catch (Exception ex) {
                    showError("خطأ أثناء حفظ PDF", ex.getMessage());
                }
            }
        });

        Button btnClose = new Button("إغلاق");
        btnClose.getStyleClass().add("btn-secondary");
        btnClose.setOnAction(e -> stage.close());

        HBox actionsBar = new HBox(10, btnPrintNow, btnSavePdf, btnClose);
        actionsBar.setAlignment(Pos.CENTER_LEFT);
        actionsBar.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        VBox root = new VBox(12, scrollPane, actionsBar);
        root.setPadding(new Insets(14));
        root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        root.setStyle("-fx-background-color: #f8fafc;");

        Scene scene = new Scene(root, 900, 660);
        stage.setScene(scene);
        stage.showAndWait();
    }

    private void printBufferedImage(BufferedImage image) {
        PrinterJob job = PrinterJob.getPrinterJob();
        if (!job.printDialog()) {
            return;
        }
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            Graphics2D g2 = (Graphics2D) graphics;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            double availW = pageFormat.getImageableWidth();
            double availH = pageFormat.getImageableHeight();
            double scale = Math.min(availW / image.getWidth(), availH / image.getHeight());
            double drawW = image.getWidth() * scale;
            double drawH = image.getHeight() * scale;
            double x = pageFormat.getImageableX() + (availW - drawW) / 2.0;
            double y = pageFormat.getImageableY() + 10.0;

            g2.drawImage(image, (int) Math.round(x), (int) Math.round(y),
                    (int) Math.round(drawW), (int) Math.round(drawH), null);
            return Printable.PAGE_EXISTS;
        });

        try {
            job.print();
            setStatus("تم إرسال الفاتورة إلى الطابعة بنجاح.", false);
        } catch (PrinterException ex) {
            showError("خطأ أثناء الطباعة", ex.getMessage());
        }
    }

    private BufferedImage renderInvoiceImage(List<FactoryInvoiceSummary> summaries) {
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();

        int logicalWidth = 1240;
        int estimatedRows = summaries.stream()
                .mapToInt(s -> Math.max(1, s.getWorkerDetails().size()))
                .sum();
        int logicalHeight = 380 + summaries.size() * 260 + estimatedRows * 52;

        int pixelWidth = (int) Math.round(logicalWidth * RENDER_SCALE);
        int pixelHeight = (int) Math.round(logicalHeight * RENDER_SCALE);

        BufferedImage img = new BufferedImage(pixelWidth, pixelHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.scale(RENDER_SCALE, RENDER_SCALE);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, logicalWidth, logicalHeight);

        int marginX = 40;
        int contentW = logicalWidth - marginX * 2;
        int y = 36;

        Font titleFont = new Font("Arial", Font.BOLD, 24);
        Font subFont = new Font("Arial", Font.PLAIN, 15);
        Font metaFont = new Font("Arial", Font.BOLD, 15);
        Font headerFont = new Font("Arial", Font.BOLD, 14);
        Font cellFont = new Font("Arial", Font.PLAIN, 14);
        Font totalFont = new Font("Arial", Font.BOLD, 18);

        for (FactoryInvoiceSummary s : summaries) {
            g.setColor(new Color(15, 23, 42));
            drawRtlText(g, "فاتورة توريد عمالة — " + s.getFactoryName(), titleFont, marginX + contentW, y);

            g.setColor(new Color(71, 85, 105));
            drawLtrText(g, "Period: " + start + " -> " + end, subFont, marginX, y + 6);
            y += 38;

            int metaH = 74;
            g.setColor(new Color(241, 245, 249));
            g.fillRoundRect(marginX, y, contentW, metaH, 10, 10);
            g.setColor(new Color(203, 213, 225));
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(marginX, y, contentW, metaH, 10, 10);

            int colW = contentW / 3;
            g.setColor(new Color(30, 41, 59));
            drawRtlText(g, "عدد العمال: " + s.getWorkersCount(), metaFont, marginX + contentW - 18, y + 26);
            drawRtlText(g, "إجمالي الأيام / الورديات: " + s.getTotalShiftsOrDays(), metaFont, marginX + colW * 2 - 18, y + 26);
            drawRtlText(g, "سعر اليومية: " + formatNumber(s.getDailyRate()) + " ج.م", metaFont, marginX + colW - 18, y + 26);

            drawRtlText(g, "ساعات الإضافي: " + s.getTotalOvertimeHours() + " س", metaFont, marginX + contentW - 18, y + 56);
            drawRtlText(g, "قيمة الإضافي: " + formatNumber(Math.round(s.getOvertimeAmount())) + " ج.م", metaFont, marginX + colW * 2 - 18, y + 56);
            drawRtlText(g, "إجمالي الفاتورة: " + formatNumber(Math.round(s.getTotalBilling())) + " ج.م", metaFont, marginX + colW - 18, y + 56);

            y += metaH + 18;

            int wIdx = 55;
            int wName = 230;
            int wShifts = 140;
            int wOvertime = 110;
            int wTotal = 145;
            int wDates = contentW - (wIdx + wName + wShifts + wOvertime + wTotal);

            int xIdx = marginX + contentW - wIdx;
            int xName = xIdx - wName;
            int xShifts = xName - wShifts;
            int xOvertime = xShifts - wOvertime;
            int xDates = xOvertime - wDates;
            int xTotal = marginX;

            int rowH = 38;
            g.setColor(new Color(30, 41, 59));
            g.fillRect(marginX, y, contentW, rowH);
            g.setColor(Color.WHITE);
            drawRtlText(g, "#", headerFont, xIdx + wIdx - 10, y + 24);
            drawRtlText(g, "اسم العامل", headerFont, xName + wName - 12, y + 24);
            drawRtlText(g, "الأيام / الورديات", headerFont, xShifts + wShifts - 12, y + 24);
            drawRtlText(g, "الإضافي", headerFont, xOvertime + wOvertime - 12, y + 24);
            drawRtlText(g, "الأيام / التواريخ", headerFont, xDates + wDates - 12, y + 24);
            drawRtlText(g, "المستحق", headerFont, xTotal + wTotal - 12, y + 24);

            y += rowH;
            double hourlyRate = s.getDailyRate() / 8.0;

            if (s.getWorkerDetails().isEmpty()) {
                g.setColor(Color.WHITE);
                g.fillRect(marginX, y, contentW, rowH);
                g.setColor(new Color(203, 213, 225));
                g.drawRect(marginX, y, contentW, rowH);
                g.setColor(new Color(15, 23, 42));
                drawRtlText(g, "لا يوجد حضور مسجل في هذه الفترة", cellFont, xName + wName - 12, y + 24);
                y += rowH;
            } else {
                int idx = 1;
                for (WorkerShiftDetail d : s.getWorkerDetails()) {
                    String datesStr = d.getAttendanceDates().isEmpty()
                            ? "-"
                            : d.getAttendanceDates().stream()
                                    .map(LocalDate::toString)
                                    .collect(Collectors.joining(" , "));
                    List<String> wrappedDates = wrapText(g, cellFont, datesStr, wDates - 20);
                    int currentRowH = Math.max(rowH, wrappedDates.size() * 22 + 14);

                    g.setColor(idx % 2 == 0 ? new Color(248, 250, 252) : Color.WHITE);
                    g.fillRect(marginX, y, contentW, currentRowH);

                    g.setColor(new Color(203, 213, 225));
                    g.drawRect(xIdx, y, wIdx, currentRowH);
                    g.drawRect(xName, y, wName, currentRowH);
                    g.drawRect(xShifts, y, wShifts, currentRowH);
                    g.drawRect(xOvertime, y, wOvertime, currentRowH);
                    g.drawRect(xDates, y, wDates, currentRowH);
                    g.drawRect(xTotal, y, wTotal, currentRowH);

                    double subtotal = (d.getShiftsCount() * s.getDailyRate()) + (d.getOvertimeHours() * hourlyRate);
                    g.setColor(new Color(15, 23, 42));
                    drawLtrText(g, String.valueOf(idx), cellFont, xIdx + 16, y + 24);
                    drawRtlText(g, d.getWorkerName(), cellFont, xName + wName - 12, y + 24);
                    drawRtlText(g, d.getShiftsCount() + " وردية", cellFont, xShifts + wShifts - 12, y + 24);
                    drawRtlText(g, d.getOvertimeHours() + " س", cellFont, xOvertime + wOvertime - 12, y + 24);

                    int dy = y + 23;
                    for (String line : wrappedDates) {
                        drawLtrText(g, line, cellFont, xDates + 10, dy);
                        dy += 22;
                    }

                    drawRtlText(g, formatNumber(Math.round(subtotal)) + " ج.م", cellFont, xTotal + wTotal - 12, y + 24);

                    y += currentRowH;
                    idx++;
                }
            }

            y += 20;
            g.setColor(new Color(15, 118, 110));
            drawRtlText(g,
                    "الإجمالي المستحق على المصنع (شامل الإضافي): " + formatNumber(Math.round(s.getTotalBilling())) + " ج.م",
                    totalFont,
                    marginX + contentW,
                    y + 18);
            y += 52;
        }

        g.dispose();
        int croppedPixelHeight = Math.min(pixelHeight, (int) Math.round(Math.max(420, y + 24) * RENDER_SCALE));
        return img.getSubimage(0, 0, pixelWidth, croppedPixelHeight);
    }

    private void drawRtlText(Graphics2D g, String text, Font font, int rightX, int baselineY) {
        if (text == null || text.isEmpty()) return;
        g.setFont(font);
        TextLayout layout = new TextLayout(text, font, g.getFontRenderContext());
        float advance = layout.getAdvance();
        layout.draw(g, (float) (rightX - advance), baselineY);
    }

    private void drawLtrText(Graphics2D g, String text, Font font, int leftX, int baselineY) {
        if (text == null || text.isEmpty()) return;
        g.setFont(font);
        TextLayout layout = new TextLayout(text, font, g.getFontRenderContext());
        layout.draw(g, leftX, baselineY);
    }

    private List<String> wrapText(Graphics2D g, Font font, String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            lines.add("-");
            return lines;
        }
        FontMetrics fm = g.getFontMetrics(font);
        String[] parts = text.split(" , ");
        StringBuilder current = new StringBuilder();
        for (String part : parts) {
            String candidate = current.length() == 0 ? part : current + " , " + part;
            if (fm.stringWidth(candidate) <= Math.max(60, maxWidth)) {
                current = new StringBuilder(candidate);
            } else {
                if (current.length() > 0) {
                    lines.add(current.toString());
                }
                current = new StringBuilder(part);
            }
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }

    private String formatNumber(double value) {
        return numberFormat.format(value);
    }

    private WritableImage toFxImage(BufferedImage awtImg) {
        WritableImage fxImg = new WritableImage(awtImg.getWidth(), awtImg.getHeight());
        PixelWriter writer = fxImg.getPixelWriter();
        for (int y = 0; y < awtImg.getHeight(); y++) {
            for (int x = 0; x < awtImg.getWidth(); x++) {
                writer.setArgb(x, y, awtImg.getRGB(x, y));
            }
        }
        return fxImg;
    }

    private void saveBufferedImageAsPdf(BufferedImage img, Path targetPdf) throws IOException {
        int imgW = img.getWidth();
        int imgH = img.getHeight();
        byte[] rawRgb = new byte[imgW * imgH * 3];
        int ptr = 0;
        for (int y = 0; y < imgH; y++) {
            for (int x = 0; x < imgW; x++) {
                int rgb = img.getRGB(x, y);
                rawRgb[ptr++] = (byte) ((rgb >>> 16) & 0xFF);
                rawRgb[ptr++] = (byte) ((rgb >>> 8) & 0xFF);
                rawRgb[ptr++] = (byte) (rgb & 0xFF);
            }
        }

        byte[] compressedRgb = deflateBytes(rawRgb);

        double pageW = 595.0;
        double pageH = 842.0;
        double margin = 20.0;
        double scale = Math.min((pageW - 2 * margin) / imgW, (pageH - 2 * margin) / imgH);
        double drawW = imgW * scale;
        double drawH = imgH * scale;
        double drawX = (pageW - drawW) / 2.0;
        double drawY = pageH - margin - drawH;

        String contentStream = String.format(Locale.US,
                "q %.2f 0 0 %.2f %.2f %.2f cm /Im0 Do Q\n",
                drawW, drawH, drawX, drawY);
        byte[] contentBytes = contentStream.getBytes(StandardCharsets.US_ASCII);

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);

        writeAscii(pdf, "%PDF-1.4\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, String.format(Locale.US,
                "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 %.2f %.2f] /Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>\nendobj\n",
                pageW, pageH));

        offsets.add(pdf.size());
        writeAscii(pdf, String.format(Locale.US,
                "4 0 obj\n<< /Type /XObject /Subtype /Image /Width %d /Height %d /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /FlateDecode /Length %d >>\nstream\n",
                imgW, imgH, compressedRgb.length));
        pdf.write(compressedRgb);
        writeAscii(pdf, "\nendstream\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, String.format(Locale.US,
                "5 0 obj\n<< /Length %d >>\nstream\n", contentBytes.length));
        pdf.write(contentBytes);
        writeAscii(pdf, "endstream\nendobj\n");

        int xrefStart = pdf.size();
        writeAscii(pdf, "xref\n0 " + offsets.size() + "\n");
        writeAscii(pdf, "0000000000 65535 f \n");
        for (int i = 1; i < offsets.size(); i++) {
            writeAscii(pdf, String.format(Locale.US, "%010d 00000 n \n", offsets.get(i)));
        }
        writeAscii(pdf, String.format(Locale.US,
                "trailer\n<< /Size %d /Root 1 0 R >>\nstartxref\n%d\n%%%%EOF\n",
                offsets.size(), xrefStart));

        Path parent = targetPdf.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(targetPdf, pdf.toByteArray());
    }

    private byte[] deflateBytes(byte[] input) {
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        deflater.setInput(input);
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(input.length);
        byte[] buffer = new byte[4096];
        while (!deflater.finished()) {
            int count = deflater.deflate(buffer);
            out.write(buffer, 0, count);
        }
        deflater.end();
        return out.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.US_ASCII));
    }

    private double calculateWorkerWages(List<DailyAttendance> attendanceList, Map<Integer, Worker> workersMap) {
        double totalWages = 0.0;
        for (DailyAttendance att : attendanceList) {
            String st = att.getStatus() != null ? att.getStatus().trim().toUpperCase(Locale.ROOT) : "";
            if (!"PRESENT".equals(st) && !"LATE".equals(st)) {
                continue;
            }
            Worker worker = workersMap.get(att.getWorkerId());
            if (worker == null) {
                continue;
            }
            double dailyWage = Math.max(0.0, worker.getDailyWage());
            double overtimeHours = Math.max(0.0, att.getOvertimeHours());
            double hourlyWage = dailyWage / STANDARD_SHIFT_HOURS;
            totalWages += dailyWage + (overtimeHours * hourlyWage);
        }
        return totalWages;
    }

    private double calculateActualTransportCost(List<DailyAttendance> attendanceList,
                                                Map<Integer, Worker> workersMap,
                                                Map<Integer, Double> routeCostPerPassenger) {
        double total = 0.0;
        for (DailyAttendance att : attendanceList) {
            if (!att.isUsedTransport()) {
                continue;
            }
            String st = att.getStatus() != null ? att.getStatus().trim().toUpperCase(Locale.ROOT) : "";
            if (!"PRESENT".equals(st) && !"LATE".equals(st)) {
                continue;
            }
            int routeId = att.getTransportRouteId();
            if (routeId <= 0) {
                Worker worker = workersMap.get(att.getWorkerId());
                routeId = worker != null ? worker.getTransportRouteId() : 0;
            }
            total += routeCostPerPassenger.getOrDefault(routeId, 0.0);
        }
        return total;
    }

    private void calculateBillingReport() {
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();

        if (start == null || end == null) {
            setStatus("يرجى تحديد تاريخ البداية والنهاية.", true);
            return;
        }
        if (end.isBefore(start)) {
            setStatus("تاريخ النهاية يجب أن يكون بعد أو مساوياً لتاريخ البداية.", true);
            return;
        }

        try {
            List<Factory> allFactories = factoryDAO.getAll();
            Factory selectedFactory = factoryFilterComboBox.getValue();

            double totalRevenue = 0.0;
            billingRows.clear();
            currentSummaries.clear();

            for (Factory f : allFactories) {
                if (selectedFactory != null && f.getId() != selectedFactory.getId()) {
                    continue;
                }
                FactoryInvoiceSummary summary = billingService.generateFactoryInvoiceSummary(f.getId(), start, end);
                currentSummaries.add(summary);
                totalRevenue += summary.getTotalBilling();

                String shiftsSummary = summary.getTotalShiftsOrDays() + " وردية";
                if (summary.getTotalOvertimeHours() > 0) {
                    shiftsSummary += " + " + summary.getTotalOvertimeHours() + "س إضافي";
                }

                String namesFormatted = summary.getWorkerDetails().isEmpty()
                        ? "لا يوجد عمال"
                        : summary.getWorkerDetails().stream()
                                .map(d -> d.getWorkerName() + " (" + d.getShiftsCount() + " وردية)")
                                .collect(Collectors.joining("، "));

                billingRows.add(new BillingRow(
                        summary.getFactoryId(),
                        summary.getFactoryName(),
                        summary.getWorkersCount(),
                        shiftsSummary,
                        namesFormatted,
                        numberFormat.format(summary.getDailyRate()) + " ج.م",
                        numberFormat.format(Math.round(summary.getTotalBilling())) + " ج.م"
                ));
            }

            Map<Integer, Worker> workersMap = new HashMap<>();
            for (Worker w : workerDAO.getAll()) {
                workersMap.put(w.getId(), w);
            }

            Map<Integer, Double> routeCostPerPassenger = new HashMap<>();
            for (TransportRoute r : routeDAO.getAll()) {
                routeCostPerPassenger.put(r.getId(), r.getCostPerPassenger());
            }

            Integer factoryIdFilter = selectedFactory != null ? selectedFactory.getId() : null;
            List<DailyAttendance> attendanceList = attendanceDAO.getByPeriod(start, end, factoryIdFilter);

            double totalWorkerWages = calculateWorkerWages(attendanceList, workersMap);
            double transportCost = calculateActualTransportCost(attendanceList, workersMap, routeCostPerPassenger);

            double advancesInPeriod = 0.0;
            List<AdvanceAndPayroll> entries = payrollDAO.getAll();
            for (AdvanceAndPayroll entry : entries) {
                LocalDate d = entry.getEntryDate();
                if (d != null && !d.isBefore(start) && !d.isAfter(end)) {
                    if ("ADVANCE".equalsIgnoreCase(entry.getEntryType())) {
                        advancesInPeriod += entry.getAmount();
                    }
                }
            }

            double netProfit = totalRevenue - totalWorkerWages - transportCost - advancesInPeriod;

            totalRevenueLabel.setText(numberFormat.format(Math.round(totalRevenue)) + " ج.م");
            if (totalWagesLabel != null) {
                totalWagesLabel.setText(numberFormat.format(Math.round(totalWorkerWages)) + " ج.م");
            }
            totalTransportCostLabel.setText(numberFormat.format(Math.round(transportCost)) + " ج.م");
            totalAdvancesLabel.setText(numberFormat.format(Math.round(advancesInPeriod)) + " ج.م");
            netProfitLabel.setText(numberFormat.format(Math.round(netProfit)) + " ج.م");

            setStatus(
                    "تم احتساب الفواتير للفترة من " + start + " إلى " + end +
                    " | مستحقات العمال: " + numberFormat.format(Math.round(totalWorkerWages)) + " ج.م" +
                    " | النقل: " + numberFormat.format(Math.round(transportCost)) + " ج.م",
                    false
            );
        } catch (SQLException | IllegalArgumentException e) {
            showError("خطأ أثناء احتساب الفواتير", e.getMessage());
        }
    }

    private void setStatus(String message, boolean isError) {
        statusMessageLabel.setText(message);
        statusMessageLabel.getStyleClass().removeAll("alert-success", "alert-error", "page-subtitle");
        if (message == null || message.isBlank()) {
            statusMessageLabel.getStyleClass().add("page-subtitle");
        } else {
            statusMessageLabel.getStyleClass().add(isError ? "alert-error" : "alert-success");
        }
    }

    private void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    public static class BillingRow {
        private final int factoryId;
        private final String factoryName;
        private final int workersCount;
        private final String shiftsSummary;
        private final String workerNamesFormatted;
        private final String dailyRateFormatted;
        private final String totalBillingFormatted;

        public BillingRow(int factoryId,
                          String factoryName,
                          int workersCount,
                          String shiftsSummary,
                          String workerNamesFormatted,
                          String dailyRateFormatted,
                          String totalBillingFormatted) {
            this.factoryId = factoryId;
            this.factoryName = factoryName;
            this.workersCount = workersCount;
            this.shiftsSummary = shiftsSummary;
            this.workerNamesFormatted = workerNamesFormatted;
            this.dailyRateFormatted = dailyRateFormatted;
            this.totalBillingFormatted = totalBillingFormatted;
        }
    }
}