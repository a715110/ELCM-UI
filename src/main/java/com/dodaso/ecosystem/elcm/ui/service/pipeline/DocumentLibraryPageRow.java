package com.dodaso.ecosystem.elcm.ui.service.pipeline;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** ADDED 2026-11-30 - one page of documents from elcm-service. */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DocumentLibraryPageRow implements Serializable {

  private List<DocumentLibraryRow> items = new ArrayList<>();
  private Integer total;
  private Integer nextOffset;
  private boolean canSeeAll;
}
