package org.civictracker.analysis.records;

import java.io.IOException;

/** The pinned selection disagrees with frozen Records receipts or content. */
public final class InputMismatch extends IOException {
  public InputMismatch(String message) {
    super(message);
  }
}
