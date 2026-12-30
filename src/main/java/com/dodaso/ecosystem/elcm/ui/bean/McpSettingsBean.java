package com.dodaso.ecosystem.elcm.ui.bean;

import com.dodaso.ecosystem.elcm.ui.service.pipeline.McpSettingsRow;
import com.dodaso.ecosystem.elcm.ui.service.pipeline.McpSettingsUiService;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;

/**
 * ADDED 2026-12-10 - backing bean of the Connect an assistant page: where an assistant connects,
 * the tools it gets and the calls it recently made for the user.
 */
@Named
@ViewScoped
@Getter
@RequiredArgsConstructor
public class McpSettingsBean implements Serializable {

  private final McpSettingsUiService uiService;

  private McpSettingsRow settings;
  private boolean failed;

  /** Local instances only: the page may copy the setup command with the user's own token in it. */
  @Value("${dodaso.dev.access-token-page:false}")
  private boolean accessTokenPage;

  @PostConstruct
  void init() {
    reload();
  }

  public void reload() {
    settings = uiService.load();
    failed = settings == null;
  }

  /** The command that adds the server to Claude Code; the token is the person's own and is not shown here. */
  public String getSetupCommand() {
    if (settings == null) {
      return "";
    }
    return "claude mcp add --transport http dodaso " + settings.getAddress()
        + " --header \"Authorization: Bearer <your token>\"";
  }
}
