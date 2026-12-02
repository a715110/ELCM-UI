package com.dodaso.ecosystem.elcm.ui.service.pipeline;

import com.dodaso.ecosystem.baseline.common.constant.ServiceDiscoveryEnum;
import com.dodaso.ecosystem.baseline.common.proxy.RESTServiceClient;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

/**
 * ADDED 2026-11-30. elcm-ui side of the Documents library. Reads only, from elcm-service
 * (/api/v1/pipeline/documents). A failed read gives null, never an exception, so the screen shows
 * a message instead of failing.
 */
@Service
@Slf4j
public class DocumentLibraryUiService {

  private static final String SERVICE = ServiceDiscoveryEnum.elcm_service.getServiceDiscoveryName();
  private static final String BASE = "/api/v1/pipeline/documents";
  private static final Duration TIMEOUT = Duration.ofSeconds(20);

  @Autowired private RESTServiceClient restServiceClient;

  /** What the user chose; blank values are not sent. */
  public record Filter(String q, String type, String workspace, String role, String packageStatus,
      LocalDate from, LocalDate to, boolean mine, String view, List<String> fieldFilters) {
  }

  public DocumentLibraryPageRow list(final Filter f, final int offset) {
    final StringBuilder url = new StringBuilder(BASE).append("?mine=").append(f.mine())
        .append("&offset=").append(offset);
    add(url, "view", f.view());
    if (f.fieldFilters() != null) {
      for (final String fv : f.fieldFilters()) {
        add(url, "fv", fv);
      }
    }
    add(url, "q", f.q());
    add(url, "type", f.type());
    add(url, "workspace", f.workspace());
    add(url, "role", f.role());
    add(url, "packageStatus", f.packageStatus());
    add(url, "from", f.from() == null ? null : f.from().toString());
    add(url, "to", f.to() == null ? null : f.to().toString());
    try {
      return restServiceClient.callRESTService(SERVICE, url.toString(), null,
          new ParameterizedTypeReference<DocumentLibraryPageRow>() {
          }, HttpMethod.GET, null, TIMEOUT);
    } catch (final Exception e) {
      log.warn("Failed to load the documents library: {}", e.toString());
      return null;
    }
  }

  public DocumentLibraryDetailRow detail(final Long id) {
    try {
      return restServiceClient.callRESTService(SERVICE, BASE + "/" + id, null,
          new ParameterizedTypeReference<DocumentLibraryDetailRow>() {
          }, HttpMethod.GET, null, TIMEOUT);
    } catch (final Exception e) {
      log.warn("Failed to load document {}: {}", id, e.toString());
      return null;
    }
  }

  /** AI search: the documents an AI question finds, best first; null when the search failed or is down. */
  public DocumentLibraryPageRow ask(final String question, final boolean mine) {
    try {
      return restServiceClient.callRESTService(SERVICE,
          BASE + "/ai?mine=" + mine + "&q=" + URLEncoder.encode(question.trim(), StandardCharsets.UTF_8),
          null, new ParameterizedTypeReference<DocumentLibraryPageRow>() {
          }, HttpMethod.GET, null, Duration.ofSeconds(40));
    } catch (final Exception e) {
      log.warn("AI search of documents failed: {}", e.toString());
      return null;
    }
  }

  /** How many documents each saved view holds; null when the read failed. */
  public Map<String, Integer> views(final boolean mine) {
    try {
      return restServiceClient.callRESTService(SERVICE, BASE + "/views?mine=" + mine, null,
          new ParameterizedTypeReference<Map<String, Integer>>() {
          }, HttpMethod.GET, null, TIMEOUT);
    } catch (final Exception e) {
      log.warn("Failed to load the document view counts: {}", e.toString());
      return null;
    }
  }

  /** The compare view of one record; null when there is nothing to compare or the read failed. */
  public DocumentCompareRow compare(final Long recordId) {
    try {
      return restServiceClient.callRESTService(SERVICE, BASE + "/compare?recordId=" + recordId, null,
          new ParameterizedTypeReference<DocumentCompareRow>() {
          }, HttpMethod.GET, null, TIMEOUT);
    } catch (final Exception e) {
      log.warn("Failed to load the compare view of record {}: {}", recordId, e.toString());
      return null;
    }
  }

  public DocumentLibraryFiltersRow filters() {
    try {
      return restServiceClient.callRESTService(SERVICE, BASE + "/filters", null,
          new ParameterizedTypeReference<DocumentLibraryFiltersRow>() {
          }, HttpMethod.GET, null, TIMEOUT);
    } catch (final Exception e) {
      log.warn("Failed to load the document filters: {}", e.toString());
      return null;
    }
  }

  private static void add(final StringBuilder url, final String name, final String value) {
    if (value != null && !value.isBlank()) {
      url.append('&').append(name).append('=').append(URLEncoder.encode(value.trim(), StandardCharsets.UTF_8));
    }
  }
}
