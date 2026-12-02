package com.dodaso.ecosystem.elcm.ui.service.pipeline;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** ADDED 2026-11-30 - one document with all its key data, and the other documents on its record. */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DocumentLibraryDetailRow implements Serializable {

  private DocumentLibraryRow document;
  private List<DocumentLibraryRow> related = new ArrayList<>();
  private List<DocumentLibraryRow> duplicates = new ArrayList<>();
}
