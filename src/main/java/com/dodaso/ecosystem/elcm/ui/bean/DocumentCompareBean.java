package com.dodaso.ecosystem.elcm.ui.bean;

import com.dodaso.ecosystem.elcm.ui.helper.CsvBuilder;
import com.dodaso.ecosystem.elcm.ui.service.pipeline.DocumentCompareRow;
import com.dodaso.ecosystem.elcm.ui.service.pipeline.DocumentLibraryUiService;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.ByteArrayInputStream;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;

/**
 * ADDED 2026-12-01 - backing bean of the Compare page: the documents of one record side by side.
 * The record is named by the record request parameter.
 */
@Named
@ViewScoped
@Getter
@RequiredArgsConstructor
public class DocumentCompareBean implements Serializable {

  private final DocumentLibraryUiService uiService;

  private Long recordId;
  private DocumentCompareRow compare;
  private boolean failed;
  @Setter private boolean changesOnly;

  @PostConstruct
  void init() {
    final String raw = FacesContext.getCurrentInstance().getExternalContext()
        .getRequestParameterMap().get("record");
    try {
      recordId = raw == null || raw.isBlank() ? null : Long.valueOf(raw.trim());
    } catch (final NumberFormatException e) {
      recordId = null;
    }
    if (recordId == null) {
      failed = true;
      return;
    }
    compare = uiService.compare(recordId);
    failed = compare == null;
  }

  /** The rows shown: all, or only those where a document differs from the one before it. */
  public List<DocumentCompareRow.Row> getRows() {
    if (compare == null) {
      return new ArrayList<>();
    }
    if (!changesOnly) {
      return compare.getRows();
    }
    final List<DocumentCompareRow.Row> out = new ArrayList<>();
    for (final DocumentCompareRow.Row row : compare.getRows()) {
      for (final DocumentCompareRow.Cell c : row.getCells()) {
        if ("CHANGED".equals(c.getState()) || "NOT_APPLIED".equals(c.getState())) {
          out.add(row);
          break;
        }
      }
    }
    return out;
  }

  public StreamedContent getCsv() {
    final CsvBuilder csv = new CsvBuilder();
    if (compare != null) {
      for (final List<String> line : compare.toCsv()) {
        csv.row(line);
      }
    }
    final byte[] bytes = csv.toBytes();
    final String code = compare == null || compare.getRecordCode() == null ? "record"
        : compare.getRecordCode().replaceAll("[^A-Za-z0-9._-]", "_");
    return DefaultStreamedContent.builder()
        .name("compare-" + code + "-" + LocalDate.now(ZoneOffset.UTC) + ".csv")
        .contentType("text/csv; charset=UTF-8")
        .stream(() -> new ByteArrayInputStream(bytes))
        .build();
  }
}
