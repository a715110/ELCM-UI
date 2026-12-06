package com.dodaso.ecosystem.elcm.ui.service.pipeline;

import com.dodaso.ecosystem.elcm.ui.service.ShownTime;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** ADDED 2026-11-30 - one document of the Documents library (mirror of the service's item). */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DocumentLibraryRow implements Serializable {

  private Long id;
  private Long fileUploadId;
  private String fileName;
  private String contentType;
  private String contractType;
  private String workspace;
  private Long recordId;
  private String recordCode;
  private String counterparty;
  private String uploadedByLoginId;
  private String uploadedBy;
  private String uploadedAt;
  private String contentHash;
  private String extractionState;
  private String extractionLabel;
  private int needsReview;
  private BigDecimal ocrPct;
  private String templateName;
  private String readAt;
  private List<PackageRef> packages = new ArrayList<>();
  private List<KeyValue> keyData = new ArrayList<>();
  private int moreKeyData;
  private int duplicateCount;
  /** Only for AI search results: the passage that matched. */
  private String aiSnippet;
  private Double aiScore;

  public String getUploadedAtText() {
    return ShownTime.text(uploadedAt);
  }

  public String getUploadedAtUtc() {
    return ShownTime.utc(uploadedAt);
  }

  public String getReadAtText() {
    return ShownTime.text(readAt);
  }

  public String getRecordText() {
    if (recordCode == null || recordCode.isBlank()) {
      return "Not linked to a record";
    }
    return counterparty == null || counterparty.isBlank() ? recordCode : recordCode + ", " + counterparty;
  }

  public boolean isAiHit() {
    return aiSnippet != null && !aiSnippet.isBlank();
  }

  public boolean isDuplicate() {
    return duplicateCount > 0;
  }

  public String getDuplicateText() {
    return duplicateCount == 1 ? "1 possible duplicate" : duplicateCount + " possible duplicates";
  }

  public boolean isInPackage() {
    return !packages.isEmpty();
  }

  public String getPackagesTitle() {
    return packages.isEmpty() ? "Not in a package" : packages.size() + (packages.size() == 1 ? " package" : " packages");
  }

  public String getExtractionSeverity() {
    if (extractionState == null) {
      return "secondary";
    }
    return switch (extractionState) {
      case "READ" -> needsReview > 0 ? "warn" : "success";
      case "FAILED" -> "danger";
      case "READING" -> "info";
      default -> "secondary";
    };
  }

  public boolean isReadable() {
    return "READ".equals(extractionState);
  }

  public String getOcrText() {
    return ocrPct == null ? "" : ocrPct.setScale(0, java.math.RoundingMode.HALF_UP) + "%";
  }

  /** Links to a document inside the viewer only when the file is known. */
  public boolean isViewable() {
    return fileUploadId != null;
  }

  @Getter
  @Setter
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class PackageRef implements Serializable {

    private Long packageId;
    private String packageCode;
    private String statusCode;
    private String statusLabel;
    private String roleLabel;
    private String assigneeLoginId;
    private String assignee;
    private String addedAt;
    private String recordCode;

    public String getSeverity() {
      if (statusCode == null) {
        return "info";
      }
      return switch (statusCode) {
        case "COMPLETED" -> "success";
        case "VALIDATED" -> "info";
        default -> "warn";
      };
    }

    public String getAddedAtText() {
      return ShownTime.text(addedAt);
    }
  }

  @Getter
  @Setter
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class KeyValue implements Serializable {

    private Long resultId;
    private String key;
    private String label;
    private String value;
    private boolean critical;
    private boolean verified;
    private boolean needsReview;
    private boolean corrected;
    private boolean applied;
    private String fieldStatus;
    private String quote;
    private Integer page;
    private BigDecimal confidence;

    public String getValueText() {
      return value == null || value.isBlank() ? "Not found" : value;
    }

    public boolean isFound() {
      return value != null && !value.isBlank();
    }

    /** One word for the state of the value: Applied, Confirmed, To review or Read. */
    public String getStateText() {
      if (applied) {
        return "Applied";
      }
      if (verified) {
        return "Confirmed";
      }
      if (needsReview) {
        return "To review";
      }
      return found() ? "Extracted" : "";
    }

    public String getStateSeverity() {
      if (applied || verified) {
        return "success";
      }
      return needsReview ? "warn" : "secondary";
    }

    public String getConfidenceText() {
      return confidence == null ? "" : confidence.setScale(0, java.math.RoundingMode.HALF_UP) + "%";
    }

    public String getPageText() {
      return page == null ? "" : "p. " + page;
    }

    private boolean found() {
      return isFound();
    }
  }
}
