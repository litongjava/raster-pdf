	package com.litongjava.rasterpdf;

import java.io.File;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

@SuppressWarnings("restriction")
public class MainApp extends Application {

  private final TextField pdfField = new TextField();
  private final TextField outputField = new TextField();
  private final ComboBox<String> formatBox = new ComboBox<String>();
  private final TextField dpiField = new TextField("150");
  private final TextField rangeField = new TextField("all");
  private final TextArea logArea = new TextArea();
  private final ProgressBar progressBar = new ProgressBar(0);
  private final Button startButton = new Button("开始转换");
  private final Button exitButton = new Button("退出");

  private File selectedPdf;
  private File selectedOutputDir;

  @Override
  public void start(Stage stage) {
    stage.setTitle("RasterPDF - PDF转图片助手");

    pdfField.setEditable(false);
    outputField.setEditable(false);

    formatBox.getItems().addAll("png", "jpg");
    formatBox.setValue("png");

    dpiField.setPromptText("例如 72 / 150 / 300");
    rangeField.setPromptText("all 或 1-3,5,8");

    logArea.setEditable(false);
    logArea.setWrapText(true);
    logArea.setPrefRowCount(12);

    progressBar.setMaxWidth(Double.MAX_VALUE);

    GridPane form = createForm(stage);
    HBox actions = createActions();

    VBox root = new VBox(12, form, actions, progressBar, new Label("运行日志"), logArea);
    root.setPadding(new Insets(16));

    Scene scene = new Scene(root, 760, 520);
    stage.setScene(scene);
    stage.show();
  }

  private GridPane createForm(Stage stage) {
    GridPane grid = new GridPane();
    grid.setHgap(10);
    grid.setVgap(12);

    ColumnConstraints c1 = new ColumnConstraints();
    c1.setMinWidth(100);

    ColumnConstraints c2 = new ColumnConstraints();
    c2.setHgrow(Priority.ALWAYS);

    ColumnConstraints c3 = new ColumnConstraints();
    c3.setMinWidth(120);

    grid.getColumnConstraints().addAll(c1, c2, c3);

    Button choosePdfButton = new Button("选择PDF");
    choosePdfButton.setMaxWidth(Double.MAX_VALUE);
    choosePdfButton.setOnAction(e -> choosePdf(stage));

    Button chooseOutputButton = new Button("选择目录");
    chooseOutputButton.setMaxWidth(Double.MAX_VALUE);
    chooseOutputButton.setOnAction(e -> chooseOutputDir(stage));

    grid.add(new Label("PDF文件"), 0, 0);
    grid.add(pdfField, 1, 0);
    grid.add(choosePdfButton, 2, 0);

    grid.add(new Label("输出目录"), 0, 1);
    grid.add(outputField, 1, 1);
    grid.add(chooseOutputButton, 2, 1);

    grid.add(new Label("图片格式"), 0, 2);
    grid.add(formatBox, 1, 2);

    grid.add(new Label("DPI"), 0, 3);
    grid.add(dpiField, 1, 3);

    grid.add(new Label("页码范围"), 0, 4);
    grid.add(rangeField, 1, 4);

    return grid;
  }

  private HBox createActions() {
    startButton.setOnAction(e -> startConversion());
    exitButton.setOnAction(e -> Platform.exit());

    HBox box = new HBox(10, startButton, exitButton);
    box.setAlignment(Pos.CENTER_RIGHT);
    return box;
  }

  private void choosePdf(Stage stage) {
    FileChooser chooser = new FileChooser();
    chooser.setTitle("选择 PDF 文件");
    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));

    File file = chooser.showOpenDialog(stage);
    if (file != null) {
      selectedPdf = file;
      pdfField.setText(file.getAbsolutePath());

      if (selectedOutputDir == null) {
        selectedOutputDir = file.getParentFile();
        if (selectedOutputDir != null) {
          outputField.setText(selectedOutputDir.getAbsolutePath());
        }
      }

      appendLog("已选择 PDF: " + file.getAbsolutePath());
    }
  }

  private void chooseOutputDir(Stage stage) {
    DirectoryChooser chooser = new DirectoryChooser();
    chooser.setTitle("选择输出目录");

    if (selectedOutputDir != null && selectedOutputDir.exists()) {
      chooser.setInitialDirectory(selectedOutputDir);
    }

    File dir = chooser.showDialog(stage);
    if (dir != null) {
      selectedOutputDir = dir;
      outputField.setText(dir.getAbsolutePath());
      appendLog("已选择输出目录: " + dir.getAbsolutePath());
    }
  }

  private void startConversion() {
    try {
      float dpi = Float.parseFloat(dpiField.getText().trim());

      ConversionOptions options = new ConversionOptions(
          selectedPdf,
          selectedOutputDir,
          formatBox.getValue(),
          dpi,
          rangeField.getText().trim()
      );

      PdfToImageService service = new PdfToImageService();
      final Task<Void> task = service.createTask(options);

      startButton.setDisable(true);
      progressBar.progressProperty().unbind();
      progressBar.progressProperty().bind(task.progressProperty());

      task.messageProperty().addListener((obs, oldMsg, newMsg) -> {
        if (newMsg != null && !newMsg.trim().isEmpty()) {
          appendLog(newMsg);
        }
      });

      task.setOnSucceeded(e -> {
        startButton.setDisable(false);
        appendLog("任务结束");
        showInfo("成功", "PDF 转图片完成");
      });

      task.setOnFailed(e -> {
        startButton.setDisable(false);
        Throwable ex = task.getException();
        String message = ex == null ? "未知错误" : ex.getMessage();
        appendLog("转换失败: " + message);
        showError("转换失败", message);
      });

      task.setOnCancelled(e -> {
        startButton.setDisable(false);
        appendLog("任务已取消");
      });

      appendLog("开始转换...");
      Thread thread = new Thread(task, "pdf-to-image-worker");
      thread.setDaemon(true);
      thread.start();

    } catch (NumberFormatException ex) {
      showError("参数错误", "DPI 必须是数字");
    }
  }

  private void appendLog(String text) {
    logArea.appendText(text + System.lineSeparator());
  }

  private void showInfo(String title, String content) {
    Alert alert = new Alert(Alert.AlertType.INFORMATION);
    alert.setTitle(title);
    alert.setHeaderText(null);
    alert.setContentText(content);
    alert.showAndWait();
  }

  private void showError(String title, String content) {
    Alert alert = new Alert(Alert.AlertType.ERROR);
    alert.setTitle(title);
    alert.setHeaderText(null);
    alert.setContentText(content);
    alert.showAndWait();
  }

  public static void main(String[] args) {
    launch(args);
  }
}