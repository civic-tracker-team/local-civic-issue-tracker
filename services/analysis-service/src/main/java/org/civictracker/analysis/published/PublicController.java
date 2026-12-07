package org.civictracker.analysis.published;

import java.util.UUID;
import org.civictracker.analysis.published.PublicViews.*;
import org.civictracker.analysis.web.ReadProblems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.CacheControl;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Public page reads for the browser (ADR-0053). No identity is needed. Each route takes an
 * optional {@code publication} ID so related reads stay on one publication; without it, the
 * coordinator's current publication is read. Anything outside that publication is 404.
 */
@RestController
@RequestMapping(value = "/api/v1", produces = "application/json")
public class PublicController {
  private final PublicReads reads;

  public PublicController(PublicReads reads) {
    this.reads = reads;
  }

  @GetMapping("/collection")
  public ResponseEntity<CollectionView> collection(@RequestParam(required = false) UUID publication)
      throws PublicReadProblem, InterruptedException {
    return ok(reads.read(publication).collection());
  }

  @GetMapping("/issues")
  public ResponseEntity<IssueList> issues(@RequestParam(required = false) UUID publication)
      throws PublicReadProblem, InterruptedException {
    return ok(reads.read(publication).issues());
  }

  @GetMapping("/issues/{id}")
  public ResponseEntity<IssuePage> issue(
      @PathVariable UUID id, @RequestParam(required = false) UUID publication)
      throws PublicReadProblem, InterruptedException {
    return ok(reads.read(publication).issue(id).orElseThrow(PublicReadProblem::notPublished));
  }

  @GetMapping("/meetings")
  public ResponseEntity<MeetingList> meetings(@RequestParam(required = false) UUID publication)
      throws PublicReadProblem, InterruptedException {
    return ok(reads.read(publication).meetings());
  }

  @GetMapping("/meetings/{id}")
  public ResponseEntity<MeetingPage> meeting(
      @PathVariable UUID id, @RequestParam(required = false) UUID publication)
      throws PublicReadProblem, InterruptedException {
    return ok(reads.read(publication).meeting(id).orElseThrow(PublicReadProblem::notPublished));
  }

  @GetMapping("/records/{id}")
  public ResponseEntity<RecordPage> record(
      @PathVariable UUID id,
      @RequestParam(required = false) UUID version,
      @RequestParam(required = false) UUID publication)
      throws PublicReadProblem, InterruptedException {
    return ok(
        reads.read(publication).record(id, version).orElseThrow(PublicReadProblem::notPublished));
  }

  private static <T> ResponseEntity<T> ok(T body) {
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
  }

  /** Maps public read failures to stable problem codes; details stay in the log. */
  @RestControllerAdvice(assignableTypes = PublicController.class)
  @Order(Ordered.HIGHEST_PRECEDENCE)
  static class Problems {
    private static final Logger LOG = LoggerFactory.getLogger(PublicController.class);

    @ExceptionHandler(PublicReadProblem.class)
    ResponseEntity<ProblemDetail> problem(PublicReadProblem problem) {
      var detail = ReadProblems.detail(problem.status(), problem.code());
      // Before the first publication, 503 is the expected answer rather than a fault.
      if (problem.status() >= 500 && !problem.code().equals("NO_PUBLICATION"))
        LOG.warn(
            "Public read failed [{}] {}: {}",
            detail.getProperties().get("correlationId"),
            problem.code(),
            problem.getMessage(),
            problem.getCause());
      return ResponseEntity.status(problem.status())
          .cacheControl(CacheControl.noStore())
          .body(detail);
    }

    @ExceptionHandler(InterruptedException.class)
    ResponseEntity<ProblemDetail> interrupted(InterruptedException error) {
      Thread.currentThread().interrupt();
      return ResponseEntity.status(503)
          .body(ReadProblems.detail(503, "PUBLIC_READ_UNAVAILABLE"));
    }
  }
}
