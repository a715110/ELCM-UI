package com.dodaso.ecosystem.elcm.ui.service.pipeline;

import com.dodaso.ecosystem.elcm.ui.service.ShownTime;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** ADDED 2026-12-01 - the compare view of one record (mirror of the service's DocumentCompare). */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DocumentCompareRow implements Serializable {

  private Long recordId;
  private String recordCode;
  private String counterparty;
  private List<Column> columns = new ArrayList<>();
  private List<Row> rows = new ArrayList<>();
  private int notApplied;
  private List<String> notAppliedLabels = new ArrayList<>();

  public boolean isHasNotApplied() {
    return notApplied > 0;
  }

  public String getBanner() {
    return notApplied == 1 ? "1 value is not in the record yet." : notApplied + " values are not in the record yet.";
  }

  public String getBannerDetail() {
    return "Differs from the terms applied to " + recordCode + ": " + String.join(", ", notAppliedLabels) + ".";
  }

  /** CSV rows: header, then one line per field. */
  public List<List<String>> toCsv() {
    final List<List<String>> out = new ArrayList<>();
    final List<String> head = new ArrayList<>();
    head.add("Field");
    for (final Column c : columns) {
      head.add(c.getFileName());
    }
    out.add(head);
    for (final Row r : rows) {
      final List<String> line = new ArrayList<>();
      line.add(r.getLabel());
      for (final Cell c : r.getCells()) {
        line.add(c.getValue() == null ? "" : c.getValue());
      }
      out.add(line);
    }
    return out;
  }

  @Getter
  @Setter
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Column implements Serializable {

    private String kind;
    private Long documentId;
    private Long fileUploadId;
    private String fileName;
    private String roleLabel;
    private String packageCode;
    private String packageStatus;
    private String when;

    public boolean isCurrent() {
      return "CURRENT".equals(kind);
    }

    public boolean isViewable() {
      return fileUploadId != null;
    }

    public String getWhenText() {
      if (when == null || when.isBlank()) {
        return "";
      }
      return (isCurrent() ? "Last applied " : "Uploaded ") + ShownTime.text(when);
    }
  }

  @Getter
  @Setter
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Row implements Serializable {

    private String fieldKey;
    private String label;
    private List<Cell> cells = new ArrayList<>();
  }

  @Getter
  @Setter
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Cell implements Serializable {

    private String state;
    private String value;
    private String previous;

    public String getValueText() {
      return value == null || value.isBlank() ? "Not found" : value;
    }

    /** CSS class of the cell: changed from the document before, not applied, matching the record. */
    public String getStyleClass() {
      if (state == null) {
        return "";
      }
      return switch (state) {
        case "CHANGED" -> "dc-changed";
        case "NOT_APPLIED" -> "dc-open";
        case "MATCH" -> "dc-match";
        case "EMPTY" -> "dc-empty";
        default -> "";
      };
    }

    public String getNote() {
      if (previous == null) {
        return "";
      }
      return "NOT_APPLIED".equals(state) ? "was " + previous + ", not applied" : "was " + previous;
    }

    public boolean isHasNote() {
      return previous != null;
    }
  }
}
