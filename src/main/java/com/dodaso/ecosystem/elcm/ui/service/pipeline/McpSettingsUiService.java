package com.dodaso.ecosystem.elcm.ui.service.pipeline;

import com.dodaso.ecosystem.baseline.common.constant.ServiceDiscoveryEnum;
import com.dodaso.ecosystem.baseline.common.proxy.RESTServiceClient;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

/**
 * ADDED 2026-12-10. elcm-ui side of the Connect an assistant page. Reads only, from elcm-service
 * (/api/v1/pipeline/mcp/settings). A failed read gives null, never an exception, so the screen
 * shows a message instead of failing.
 */
@Service
@Slf4j
public class McpSettingsUiService {

  private static final String SERVICE = ServiceDiscoveryEnum.elcm_service.getServiceDiscoveryName();
  private static final String URL = "/api/v1/pipeline/mcp/settings";
  private static final Duration TIMEOUT = Duration.ofSeconds(20);

  @Autowired private RESTServiceClient restServiceClient;

  public McpSettingsRow load() {
    try {
      return restServiceClient.callRESTService(SERVICE, URL, null,
          new ParameterizedTypeReference<McpSettingsRow>() {
          }, HttpMethod.GET, null, TIMEOUT);
    } catch (final Exception e) {
      log.warn("Failed to load the assistant settings: {}", e.toString());
      return null;
    }
  }
}
