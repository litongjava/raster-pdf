package com.litongjava.rasterpdf;

import java.io.File;

public class ConversionOptions {
  private final File pdfFile;
  private final File outputDir;
  private final String imageFormat;
  private final float dpi;
  private final String pageRange;

  public ConversionOptions(File pdfFile, File outputDir, String imageFormat, float dpi, String pageRange) {
    this.pdfFile = pdfFile;
    this.outputDir = outputDir;
    this.imageFormat = imageFormat;
    this.dpi = dpi;
    this.pageRange = pageRange;
  }

  public File getPdfFile() {
    return pdfFile;
  }

  public File getOutputDir() {
    return outputDir;
  }

  public String getImageFormat() {
    return imageFormat;
  }

  public float getDpi() {
    return dpi;
  }

  public String getPageRange() {
    return pageRange;
  }
}