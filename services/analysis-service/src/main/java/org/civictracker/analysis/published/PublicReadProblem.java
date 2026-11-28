package org.civictracker.analysis.published;

/**
 * A public read that cannot be answered. {@code code} is the stable public problem code; the
 * message is for logs only and never reaches the response.
 */
public final class PublicReadProblem extends Exception {
  private final int status;
  private final String code;

  PublicReadProblem(int status, String code, String message, Throwable cause) {
    super(message, cause);
    this.status = status;
    this.code = code;
  }

  public int status() {
    return status;
  }

  public String code() {
    return code;
  }

  /** Nothing has been published yet. */
  static PublicReadProblem noPublication() {
    return new PublicReadProblem(503, "NO_PUBLICATION", "No publication exists yet", null);
  }

  /** The requested publication ID does not exist. */
  static PublicReadProblem unknownPublication() {
    return new PublicReadProblem(404, "PUBLICATION_NOT_FOUND", "Unknown publication", null);
  }

  /** The object is not part of the pinned publication, or does not exist. */
  static PublicReadProblem notPublished() {
    return new PublicReadProblem(404, "NOT_PUBLISHED", "Not in this publication", null);
  }

  /** An owner was unreachable or answered inconsistently; the request can be retried later. */
  static PublicReadProblem unavailable(String message, Throwable cause) {
    return new PublicReadProblem(503, "PUBLIC_READ_UNAVAILABLE", message, cause);
  }

  /** Owner data contradicts the manifest. */
  static PublicReadProblem mismatch(String message) {
    return new PublicReadProblem(503, "PUBLICATION_MISMATCH", message, null);
  }

  /** The public routes are not configured with owner identities. */
  static PublicReadProblem unconfigured() {
    return new PublicReadProblem(
        503, "PUBLIC_READS_UNCONFIGURED", "Public read owners are not configured", null);
  }
}
