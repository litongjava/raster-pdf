package com.litongjava.rasterpdf;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.LinkedHashSet;
import java.util.Set;

import javax.imageio.ImageIO;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

import javafx.concurrent.Task;

@SuppressWarnings("restriction")
public class PdfToImageService {

  public Task<Void> createTask(final ConversionOptions options) {
    return new Task<Void>() {
      @Override
      protected Void call() throws Exception {
        validateOptions(options);

        updateMessage("正在加载 PDF...");

        try (PDDocument document = PDDocument.load(options.getPdfFile())) {
          int totalPages = document.getNumberOfPages();
          Set<Integer> pages = parsePageRange(options.getPageRange(), totalPages);

          PDFRenderer renderer = new PDFRenderer(document);

          int current = 0;
          for (Integer pageIndex : pages) {
            if (isCancelled()) {
              updateMessage("任务已取消");
              break;
            }

            current++;
            updateMessage("正在转换第 " + (pageIndex + 1) + " 页，共 " + totalPages + " 页");

            BufferedImage image = renderer.renderImageWithDPI(pageIndex, options.getDpi(), ImageType.RGB);

            String outputName = buildOutputFileName(options.getPdfFile(), pageIndex, options.getImageFormat());
            File outputFile = new File(options.getOutputDir(), outputName);

            ImageIO.write(image, normalizeFormat(options.getImageFormat()), outputFile);

            updateProgress(current, pages.size());
          }

          if (!isCancelled()) {
            updateMessage("转换完成，共输出 " + pages.size() + " 张图片");
          }
        }

        return null;
      }
    };
  }

  private void validateOptions(ConversionOptions options) {
    if (options.getPdfFile() == null || !options.getPdfFile().isFile()) {
      throw new IllegalArgumentException("请选择有效的 PDF 文件");
    }
    if (options.getOutputDir() == null) {
      throw new IllegalArgumentException("请选择输出目录");
    }
    if (!options.getOutputDir().exists() && !options.getOutputDir().mkdirs()) {
      throw new IllegalArgumentException("无法创建输出目录: " + options.getOutputDir().getAbsolutePath());
    }
    if (options.getDpi() <= 0) {
      throw new IllegalArgumentException("DPI 必须大于 0");
    }

    String format = options.getImageFormat();
    if (!"png".equalsIgnoreCase(format) && !"jpg".equalsIgnoreCase(format) && !"jpeg".equalsIgnoreCase(format)) {
      throw new IllegalArgumentException("仅支持 png / jpg / jpeg");
    }
  }

  private String buildOutputFileName(File pdfFile, int pageIndex, String format) {
    String name = pdfFile.getName();
    int dot = name.lastIndexOf('.');
    String baseName = dot > 0 ? name.substring(0, dot) : name;
    return baseName + "_page_" + String.format("%03d", pageIndex + 1) + "." + normalizeFormat(format);
  }

  private String normalizeFormat(String format) {
    if ("jpeg".equalsIgnoreCase(format)) {
      return "jpg";
    }
    return format.toLowerCase();
  }

  private Set<Integer> parsePageRange(String range, int totalPages) {
    Set<Integer> pages = new LinkedHashSet<Integer>();

    if (range == null || range.trim().isEmpty() || "all".equalsIgnoreCase(range.trim())) {
      for (int i = 0; i < totalPages; i++) {
        pages.add(i);
      }
      return pages;
    }

    String[] parts = range.split(",");
    for (String part : parts) {
      String token = part.trim();
      if (token.isEmpty()) {
        continue;
      }

      if (token.contains("-")) {
        String[] bounds = token.split("-");
        if (bounds.length != 2) {
          throw new IllegalArgumentException("页码范围格式错误: " + token);
        }

        int start = Integer.parseInt(bounds[0].trim());
        int end = Integer.parseInt(bounds[1].trim());

        if (start > end) {
          throw new IllegalArgumentException("页码范围起始页不能大于结束页: " + token);
        }

        validatePageNumber(start, totalPages);
        validatePageNumber(end, totalPages);

        for (int i = start; i <= end; i++) {
          pages.add(i - 1);
        }
      } else {
        int page = Integer.parseInt(token);
        validatePageNumber(page, totalPages);
        pages.add(page - 1);
      }
    }

    if (pages.isEmpty()) {
      throw new IllegalArgumentException("没有可转换的页码");
    }

    return pages;
  }

  private void validatePageNumber(int page, int totalPages) {
    if (page < 1 || page > totalPages) {
      throw new IllegalArgumentException("页码超出范围: " + page + "，总页数为 " + totalPages);
    }
  }
}