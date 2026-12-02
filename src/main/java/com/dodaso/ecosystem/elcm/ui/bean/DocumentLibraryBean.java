package com.dodaso.ecosystem.elcm.ui.bean;

import com.dodaso.ecosystem.elcm.ui.helper.CsvBuilder;
import com.dodaso.ecosystem.elcm.ui.service.pipeline.ContractPackageRow;
import com.dodaso.ecosystem.elcm.ui.service.pipeline.ContractPackageService;
import com.dodaso.ecosystem.elcm.ui.service.pipeline.DocumentLibraryDetailRow;
import com.dodaso.ecosystem.elcm.ui.service.pipeline.DocumentLibraryFiltersRow;
import com.dodaso.ecosystem.elcm.ui.service.pipeline.DocumentLibraryPageRow;
import com.dodaso.ecosystem.elcm.ui.service.pipeline.DocumentLibraryRow;
import com.dodaso.ecosystem.elcm.ui.service.pipeline.DocumentLibraryUiService;
import com.dodaso.ecosystem.elcm.ui.service.pipeline.PackageOutcome;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.ByteArrayInputStream;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;

/**
 * ADDED 2026-11-30 - backing bean of the Documents library: one row per document with the packages
 * it belongs to and the key data read from it. Search and filters run in elcm-service; the "filter
 * loaded" box only narrows the rows already on the screen (it is the way to find a file name,
 * because file names are kept by common-service, not in the ELCM tables).
 *
 * <p>ADDED 2026-12-01 (phase 2): saved views with counts, possible duplicates, bulk actions on the
 * ticked rows (add to a draft package, export CSV) and the link to the compare page.
 */
@Named
@ViewScoped
@Getter
@RequiredArgsConstructor
public class DocumentLibraryBean implements Serializable {

  private static final int MAX_FIELD_FILTERS = 3;

  private final DocumentLibraryUiService uiService;
  private final ContractPackageService packageService;

  @Setter private String query = "";
  @Setter private String type = "";
  @Setter private String workspace = "";
  @Setter private String role = "";
  @Setter private String packageStatus = "";
  @Setter private LocalDate from;
  @Setter private LocalDate to;
  /** Narrows the rows already loaded; includes the file name. */
  @Setter private String loadedFilter = "";

  /** ALL, NEEDS_REVIEW, NOT_IN_PACKAGE, DUPLICATES or RECENT. */
  @Setter private String view = "ALL";
  private Map<String, Integer> viewCounts = Map.of();

  /** The rows ticked in the table. */
  @Setter private List<DocumentLibraryRow> selected = new ArrayList<>();
  private List<ContractPackageRow> draftPackages = new ArrayList<>();
  @Setter private Long targetPackageId;

  /** Up to three tests on a value read from documents, for example term end before a date. */
  private List<FieldFilter> fieldFilters = new ArrayList<>();
  /** The question of the AI search; the list shows its hits while aiMode is on. */
  @Setter private String aiQuestion = "";
  private boolean aiMode;
  private boolean aiFailed;

  private boolean mineOnly = true;
  private boolean canSeeAll;

  private DocumentLibraryFiltersRow filters = new DocumentLibraryFiltersRow();
  private List<DocumentLibraryRow> items = new ArrayList<>();
  private int total;
  private Integer next;
  private boolean failed;

  /** The document open in the detail dialog, with the other documents on its record. */
  private DocumentLibraryRow detail;
  private List<DocumentLibraryRow> related = new ArrayList<>();
  private List<DocumentLibraryRow> duplicates = new ArrayList<>();
  private boolean detailFailed;

  @PostConstruct
  void init() {
    final DocumentLibraryFiltersRow loaded = uiService.filters();
    if (loaded != null) {
      filters = loaded;
    }
    search();
  }

  public String getScope() {
    return mineOnly ? "MINE" : "ALL";
  }

  public void setScope(final String scope) {
    mineOnly = !"ALL".equals(scope);
  }

  public void search() {
    aiMode = false;
    aiFailed = false;
    final DocumentLibraryPageRow page = uiService.list(filter(), 0);
    if (page == null) {
      failed = true;
      return;
    }
    failed = false;
    items = new ArrayList<>(page.getItems());
    selected = new ArrayList<>();
    next = page.getNextOffset();
    total = page.getTotal() == null ? items.size() : page.getTotal();
    canSeeAll = page.isCanSeeAll();
    if (!canSeeAll && !mineOnly) {
      // The user may not use All: show Mine and read again.
      mineOnly = true;
      search();
      return;
    }
    final Map<String, Integer> counts = uiService.views(mineOnly);
    viewCounts = counts == null ? Map.of() : counts;
  }

  /** Label of a saved view with its count, for example "Needs review (3)". */
  public String viewTitle(final String code) {
    final String name = switch (code) {
      case "NEEDS_REVIEW" -> "Needs review";
      case "NOT_IN_PACKAGE" -> "Not in a package";
      case "DUPLICATES" -> "Possible duplicates";
      case "RECENT" -> "Added this week";
      default -> "All documents";
    };
    final Integer count = viewCounts.get(code);
    return count == null ? name : name + " (" + count + ")";
  }

  public void viewChanged() {
    search();
  }

  public void clear() {
    query = "";
    type = "";
    workspace = "";
    role = "";
    packageStatus = "";
    from = null;
    to = null;
    loadedFilter = "";
    view = "ALL";
    fieldFilters = new ArrayList<>();
    aiQuestion = "";
    search();
  }

  public void loadMore() {
    if (aiMode || next == null) {
      return;
    }
    final DocumentLibraryPageRow page = uiService.list(filter(), items.size());
    if (page == null) {
      failed = true;
      return;
    }
    failed = false;
    items.addAll(page.getItems());
    next = page.getNextOffset();
    total = page.getTotal() == null ? items.size() : page.getTotal();
  }

  public void select(final DocumentLibraryRow row) {
    related = new ArrayList<>();
    duplicates = new ArrayList<>();
    final DocumentLibraryDetailRow loaded = uiService.detail(row.getId());
    detailFailed = loaded == null || loaded.getDocument() == null;
    if (detailFailed) {
      detail = row;
      return;
    }
    detail = loaded.getDocument();
    related = loaded.getRelated();
    duplicates = loaded.getDuplicates();
  }

  /** Opens the add-to-package dialog when rows are ticked; otherwise tells the user what to do. */
  public void prepareAddToPackage() {
    draftPackages = new ArrayList<>();
    targetPackageId = null;
    if (selected == null || selected.isEmpty()) {
      message(FacesMessage.SEVERITY_INFO, "Nothing selected", "Tick the documents first.");
      return;
    }
    for (final ContractPackageRow p : packageService.findPackages()) {
      if ("ASSEMBLY".equals(p.getStatusCode())) {
        draftPackages.add(p);
      }
    }
    if (draftPackages.isEmpty()) {
      message(FacesMessage.SEVERITY_INFO, "No draft package",
          "There is no draft package to add to. Create one on the Dashboard first.");
      return;
    }
    org.primefaces.PrimeFaces.current().executeScript("PF('addToPackageDlg').show()");
  }

  /** Adds the ticked documents to the chosen draft package, with no role (set later in the package). */
  public void addToPackage() {
    if (targetPackageId == null || selected == null || selected.isEmpty()) {
      message(FacesMessage.SEVERITY_WARN, "Choose a package", "Pick the draft package to add to.");
      return;
    }
    final List<Long> ids = selected.stream().map(DocumentLibraryRow::getId).collect(Collectors.toList());
    final PackageOutcome outcome = packageService.addDocuments(targetPackageId, ids, null);
    switch (outcome) {
      case OK -> {
        message(FacesMessage.SEVERITY_INFO, "Added", ids.size() + " document(s) added to the package.");
        org.primefaces.PrimeFaces.current().executeScript("PF('addToPackageDlg').hide()");
        search();
      }
      case WORKSPACE_MISMATCH -> message(FacesMessage.SEVERITY_WARN, "Different workspace",
          "A package holds documents of one workspace. Pick documents of the package's workspace.");
      case CONFLICT -> message(FacesMessage.SEVERITY_WARN, "Cannot add",
          "The package is no longer a draft, or a document is already in another package.");
      case FORBIDDEN -> message(FacesMessage.SEVERITY_WARN, "Not allowed",
          "You may not add documents to packages.");
      case NOT_FOUND -> message(FacesMessage.SEVERITY_WARN, "Not available",
          "The package or a document no longer exists. Search again.");
      default -> message(FacesMessage.SEVERITY_ERROR, "Could not add",
          "The documents could not be added. Try again in a moment.");
    }
  }

  /** CSV of the ticked rows, or of every row listed when none is ticked. Times are UTC. */
  public StreamedContent getCsv() {
    final List<DocumentLibraryRow> source =
        selected == null || selected.isEmpty() ? getRows() : selected;
    final CsvBuilder csv = new CsvBuilder().row("File", "Contract type", "Workspace", "Record",
        "Counterparty", "Packages", "Key data", "Extraction", "Possible duplicates", "Uploaded by",
        "Uploaded (UTC)");
    for (final DocumentLibraryRow r : source) {
      final String packages = r.getPackages().stream()
          .map(p -> p.getPackageCode() + (p.getRoleLabel() == null ? "" : " (" + p.getRoleLabel() + ")"))
          .collect(Collectors.joining("; "));
      final String keys = r.getKeyData().stream().map(k -> k.getLabel() + ": " + k.getValue())
          .collect(Collectors.joining("; "));
      csv.row(r.getFileName(), r.getContractType(), r.getWorkspace(), r.getRecordCode(),
          r.getCounterparty(), packages, keys, r.getExtractionLabel(),
          String.valueOf(r.getDuplicateCount()), r.getUploadedBy(), r.getUploadedAtUtc());
    }
    final byte[] bytes = csv.toBytes();
    return DefaultStreamedContent.builder()
        .name("documents-" + LocalDate.now(ZoneOffset.UTC) + ".csv")
        .contentType("text/csv; charset=UTF-8")
        .stream(() -> new ByteArrayInputStream(bytes))
        .build();
  }

  private static void message(final FacesMessage.Severity severity, final String summary,
      final String detail) {
    FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severity, summary, detail));
  }

  /** One test on a field, written field|op|value for the service. */
  @Getter
  @Setter
  public static class FieldFilter implements Serializable {

    private String key = "";
    private String op = "";
    private String value = "";

    String asText() {
      if (key == null || key.isBlank() || op == null || op.isBlank()) {
        return null;
      }
      if (!"HAS".equals(op) && (value == null || value.isBlank())) {
        return null;
      }
      return key + "|" + op + "|" + (value == null ? "" : value.trim());
    }
  }

  public void addFieldFilter() {
    if (fieldFilters.size() < MAX_FIELD_FILTERS) {
      fieldFilters.add(new FieldFilter());
    }
  }

  public void removeFieldFilter(final FieldFilter f) {
    fieldFilters.remove(f);
    search();
  }

  public boolean isCanAddFieldFilter() {
    return fieldFilters.size() < MAX_FIELD_FILTERS && !filters.getFields().isEmpty();
  }

  /** The tests that fit the type of the chosen field. */
  public List<SelectItem> opChoices(final String key) {
    final List<SelectItem> out = new ArrayList<>();
    out.add(new SelectItem("HAS", "has a value"));
    final String type = typeOf(key);
    if ("DATE".equals(type)) {
      out.add(new SelectItem("LT", "is before"));
      out.add(new SelectItem("GT", "is after"));
      out.add(new SelectItem("EQ", "is on"));
    } else if ("NUMBER".equals(type)) {
      out.add(new SelectItem("GT", "is above"));
      out.add(new SelectItem("LT", "is below"));
      out.add(new SelectItem("EQ", "equals"));
    } else if (type != null) {
      out.add(new SelectItem("CONTAINS", "contains"));
      out.add(new SelectItem("EQ", "equals"));
    }
    return out;
  }

  public String hint(final String key) {
    final String type = typeOf(key);
    if ("DATE".equals(type)) {
      return "yyyy-mm-dd";
    }
    if ("NUMBER".equals(type)) {
      return "amount, for example 15000";
    }
    return "text";
  }

  /** Ask AI: replaces the list with the documents the AI index finds for the question. */
  public void askAi() {
    if (aiQuestion == null || aiQuestion.isBlank()) {
      return;
    }
    final DocumentLibraryPageRow page = uiService.ask(aiQuestion, mineOnly);
    aiFailed = page == null;
    aiMode = true;
    selected = new ArrayList<>();
    items = page == null ? new ArrayList<>() : new ArrayList<>(page.getItems());
    next = null;
    total = items.size();
  }

  private String typeOf(final String key) {
    if (key == null || key.isBlank()) {
      return null;
    }
    for (final DocumentLibraryFiltersRow.FieldOption f : filters.getFields()) {
      if (key.equals(f.getKey())) {
        return f.getDataType() == null ? "STRING" : f.getDataType();
      }
    }
    return null;
  }

  public boolean isHasMore() {
    return next != null;
  }

  public List<DocumentLibraryRow> getRows() {
    final String needle = loadedFilter == null ? "" : loadedFilter.trim().toLowerCase(Locale.ROOT);
    if (needle.isEmpty()) {
      return items;
    }
    final List<DocumentLibraryRow> out = new ArrayList<>();
    for (final DocumentLibraryRow row : items) {
      if (contains(row.getFileName(), needle) || contains(row.getRecordText(), needle)
          || contains(row.getContractType(), needle) || packageMatches(row, needle)) {
        out.add(row);
      }
    }
    return out;
  }

  public String getCountText() {
    return "Showing " + items.size() + " of " + total;
  }

  private DocumentLibraryUiService.Filter filter() {
    final List<String> tests = new ArrayList<>();
    for (final FieldFilter f : fieldFilters) {
      final String text = f.asText();
      if (text != null) {
        tests.add(text);
      }
    }
    return new DocumentLibraryUiService.Filter(query, type, workspace, role, packageStatus, from, to,
        mineOnly, view, tests);
  }

  private static boolean packageMatches(final DocumentLibraryRow row, final String needle) {
    for (final DocumentLibraryRow.PackageRef p : row.getPackages()) {
      if (contains(p.getPackageCode(), needle)) {
        return true;
      }
    }
    return false;
  }

  private static boolean contains(final String text, final String needle) {
    return text != null && text.toLowerCase(Locale.ROOT).contains(needle);
  }
}
