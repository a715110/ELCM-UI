package com.dodaso.ecosystem.elcm.ui.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dodaso.ecosystem.baseline.common.security.AccessTokenProvider;

/**
 * Local test harness for MCP: returns the signed-in user's current SSO access token, so the
 * Connect an assistant page can put it in the Claude Code setup command until the SSO has the MCP
 * OAuth client. Exists only with {@code dodaso.dev.access-token-page=true}, and refuses to start
 * outside a local instance. The token is the UI's own and expires like it (about 30 minutes).
 */
@RestController
@ConditionalOnProperty(name = "dodaso.dev.access-token-page", havingValue = "true")
public class DevAccessTokenController {

  private final AccessTokenProvider accessTokenProvider;

  public DevAccessTokenController(AccessTokenProvider accessTokenProvider,
      @Value("${dodaso.instance.environment}") String environment) {
    if (!"local".equals(environment)) {
      throw new IllegalStateException(
          "dodaso.dev.access-token-page is for local instances only (environment=" + environment + ")");
    }
    this.accessTokenProvider = accessTokenProvider;
  }

  @GetMapping(value = "/dev/accessToken", produces = MediaType.TEXT_PLAIN_VALUE)
  public ResponseEntity<String> accessToken() {
    return accessTokenProvider.currentAccessToken()
        .map(token -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(token))
        .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("No access token"));
  }
}
