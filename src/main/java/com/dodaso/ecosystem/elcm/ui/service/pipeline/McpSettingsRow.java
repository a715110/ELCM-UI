package com.dodaso.ecosystem.elcm.ui.service.pipeline;

import com.dodaso.ecosystem.elcm.ui.service.ShownTime;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** ADDED 2026-12-10 - what elcm-service sends for the Connect an assistant page. */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class McpSettingsRow implements Serializable {

  private boolean enabled;
  private String address;
  private int rateLimitPerMinute;
  private List<Tool> tools = new ArrayList<>();
  private List<Call> calls = new ArrayList<>();

  /** One document tool an assistant can use. */
  @Getter
  @Setter
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Tool implements Serializable {

    private String name;
    private String description;
  }

  /** One call an assistant made for the user. */
  @Getter
  @Setter
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Call implements Serializable {

    private String calledAt;
    private String tool;
    private int status;
    private int durationMs;

    public String getCalledAtText() {
      return ShownTime.text(calledAt);
    }

    public String getCalledAtUtc() {
      return ShownTime.utc(calledAt);
    }

    /** OK, Refused (401 or 403) or Failed. */
    public String getResultText() {
      if (status >= 200 && status < 300) {
        return "OK";
      }
      return status == 401 || status == 403 ? "Refused" : "Failed";
    }

    public String getResultSeverity() {
      if (status >= 200 && status < 300) {
        return "success";
      }
      return status == 401 || status == 403 ? "warning" : "danger";
    }
  }
}
