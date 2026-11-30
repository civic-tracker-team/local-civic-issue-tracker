package org.civictracker.records.portal.primegov;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.civictracker.records.domain.AcquisitionData.Target;
import org.civictracker.records.domain.DocumentSelection;

/** Selects positions from one acquisition's ordinal-ordered targets. */
public final class PrimeGovSelection {
  private PrimeGovSelection() {}

  static final String AGENDA = "Agenda";
  static final String MINUTES = "Minutes";

  public record Choice(List<Integer> selected, List<String> notes) {
    public Choice {
      selected = List.copyOf(selected);
      notes = List.copyOf(notes);
    }
  }

  public static Choice select(DocumentSelection rule, List<Target> targetsInOrdinalOrder) {
    var selected = new ArrayList<Integer>();
    var notes = new ArrayList<String>();
    var items = new HashSet<String>();
    int agenda = 0, minutes = 0, itemDocuments = 0;
    for (int index = 0; index < targetsInOrdinalOrder.size(); index++) {
      var target = targetsInOrdinalOrder.get(index);
      if (rule == null) {
        selected.add(index);
        continue;
      }
      if (PrimeGovParser.DOCUMENT_LIST.equals(target.family())
          && AGENDA.equalsIgnoreCase(target.title())) {
        selected.add(index);
        agenda++;
      } else if (PrimeGovParser.DOCUMENT_LIST.equals(target.family())
          && MINUTES.equalsIgnoreCase(target.title())) {
        selected.add(index);
        minutes++;
      } else if (rule == DocumentSelection.AGENDA_MINUTES_ITEM_FIRST_DOCUMENTS
          && PrimeGovParser.ATTACHMENT_HISTORY.equals(target.family())
          && target.itemId() != null
          && items.add(target.itemId())) {
        selected.add(index);
        itemDocuments++;
      }
    }
    if (rule != null) {
      if (agenda == 0) {
        notes.add("SELECTION_WITHOUT_AGENDA");
      }
      if (minutes == 0) {
        notes.add("SELECTION_WITHOUT_MINUTES");
      }
      notes.add(
          "SELECTION_COUNTS:agenda="
              + agenda
              + ",minutes="
              + minutes
              + ",itemDocuments="
              + itemDocuments
              + ",excluded="
              + (targetsInOrdinalOrder.size() - selected.size()));
    }
    return new Choice(selected, notes);
  }
}
