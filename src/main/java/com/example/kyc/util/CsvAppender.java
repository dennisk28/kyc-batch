package com.example.kyc.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

public class CsvAppender {
  private final Path path;
  private final String header;

  public CsvAppender(Path path, String header) {
    this.path = path;
    this.header = header;
  }

  public synchronized void initIfNeeded() throws IOException {
    if (Files.notExists(path)) {
      Files.createDirectories(path.getParent());
      Files.writeString(path, header + System.lineSeparator(), StandardCharsets.UTF_8,
          StandardOpenOption.CREATE, StandardOpenOption.WRITE);
    }
  }

  public synchronized void writeLines(List<String> lines) throws IOException {
    if (lines == null || lines.isEmpty()) return;
    initIfNeeded();
    String content = String.join(System.lineSeparator(), lines) + System.lineSeparator();
    Files.writeString(path, content, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
  }
}
