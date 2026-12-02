package com.dodaso.ecosystem.elcm.ui.service.pipeline;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** ADDED 2026-11-30 - the choices of the filter drop-downs. */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DocumentLibraryFiltersRow implements Serializable {

  private List<Option> types = new ArrayList<>();
  private List<Option> workspaces = new ArrayList<>();
  private List<Option> roles = new ArrayList<>();
  private List<Option> packageStatuses = new ArrayList<>();
  private List<FieldOption> fields = new ArrayList<>();

  @Getter
  @Setter
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class FieldOption implements Serializable {

    private String key;
    private String label;
    /** STRING, NUMBER, DATE or BOOLEAN. */
    private String dataType;
    private boolean critical;
  }

  @Getter
  @Setter
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Option implements Serializable {

    private String code;
    private String label;
  }
}
