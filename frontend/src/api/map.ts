/**
 * Maps the public wire contracts onto the browser view types the screens already use (ADR-0044).
 * Pure functions with no I/O. Dates keep the precision the source supplied (FR-29 to FR-32),
 * and inferred links keep their basis so screens can show that they may be wrong (FR-45).
 */
import type { Basis, CivicRecord, Coverage, CoverageMonth, Development, DevelopmentStatus, Evidence, HomeData, Issue, Meeting, MeetingResource, RecordPassage, SearchParameters, SearchResults, TemporalDate, Version } from './types';
import type { WireBasis, WireCollection, WireDate, WireDevelopment, WireFragment, WireIssuePage, WireIssueSummary, WireKind, WireMeetingList, WireMeetingPage, WireMeetingSummary, WirePassage, WireRecordPage, WireRecordRef, WireRecordVersion, WireSearch, WireStatus } from './wire';

export const AUTHORITY = 'San Bernardino City Council';
const SHORT_MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
const LONG_MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];

const parts = (value: string) => value.split('-').map(Number);

/** "Oct 15, 2026" for a day. Pure string work: no time zone can shift the date. */
export function dayLabel(iso: string): string {
  const [year, month, day] = parts(iso);
  return `${SHORT_MONTHS[(month ?? 1) - 1]} ${day}, ${year}`;
}

const monthLabel = (value: string) => { const [year, month] = parts(value); return `${LONG_MONTHS[(month ?? 1) - 1]} ${year}`; };
const shortMonth = (value: string) => { const [year, month] = parts(value); return `${SHORT_MONTHS[(month ?? 1) - 1]} ${year}`; };

/** One endpoint at the precision its text carries: "2026", "2026-06" or "2026-06-03". */
function endpoint(value: string): string {
  const length = value.split('-').length;
  return length === 1 ? value : length === 2 ? monthLabel(value) : dayLabel(value);
}

/** A date at the precision the source supplied; approximate dates say so (FR-31). */
export function dateLabel(date: WireDate): string {
  let label: string;
  switch (date.precision) {
    case 'DAY': label = date.start ? dayLabel(date.start) : 'Date unknown'; break;
    case 'MONTH': label = date.start ? monthLabel(date.start) : 'Date unknown'; break;
    case 'YEAR': label = date.start ?? 'Date unknown'; break;
    case 'RANGE': label = date.start && date.end ? `${endpoint(date.start)} – ${endpoint(date.end)}` : 'Date unknown'; break;
    case 'UNKNOWN': label = 'Date unknown'; break;
  }
  return date.approximate && label !== 'Date unknown' ? `About ${label}` : label;
}

const PRECISION: Record<WireDate['precision'], TemporalDate['precision']> = { DAY: 'day', MONTH: 'month', YEAR: 'year', RANGE: 'range', UNKNOWN: 'unknown' };
const ROLE: Record<WireDate['role'], TemporalDate['role']> = { OCCURRENCE: 'occurrence', MEETING: 'reported', PLANNED: 'expected', PUBLICATION: 'publication' };

/**
 * The timeline date of a development. Without an occurrence date the meeting date is shown as
 * the date it was reported or discussed (FR-30). Planned dates are named as expected, never as
 * having happened (FR-32).
 */
export function temporal(display: WireDate, all: WireDate[] = []): TemporalDate {
  const notes: string[] = [];
  if (display.role === 'MEETING') notes.push('Reported or discussed at this meeting; when it happened isn’t stated');
  if (display.approximate) notes.push('Approximate date');
  if (display.precision === 'RANGE') notes.push('Date range');
  const planned = all.filter(d => d.role === 'PLANNED').map(dateLabel).filter(l => l !== 'Date unknown');
  if (planned.length) notes.push(`Expected ${planned.join(', ')}; not yet confirmed`);
  return { label: dateLabel(display), precision: display.approximate ? 'approximate' : PRECISION[display.precision], role: ROLE[display.role], note: notes.join('. ') };
}

export const basis = (value: WireBasis): Basis => value === 'INFERRED' ? 'inferred' : 'stated';

const KIND_STATUS: Record<WireKind, DevelopmentStatus> = { PROPOSAL: 'proposed', ACTION: 'documented', EARLIER_ACTION: 'documented', UNCLEAR: 'unknown' };
const STATUS: Record<WireStatus, DevelopmentStatus> = { PROPOSED: 'proposed', RECORDED: 'documented', UNCERTAIN: 'unknown' };
const TAG: Record<DevelopmentStatus, string> = { proposed: 'Proposed', documented: 'Recorded', planned: 'Expected', unknown: 'Unclear', conflict: 'Sources disagree' };

/** "Minutes, page 3 · Jan 15, 2026 meeting" */
export const sourceLabel = (passage: WirePassage) => `${passage.label} · ${dayLabel(passage.meeting.date)} meeting`;

function evidence(passage: WirePassage, id: string, linkBasis: Basis): Evidence {
  return { id, recordId: passage.record.documentId, versionId: passage.record.versionId, source: sourceLabel(passage), passage: passage.text, basis: linkBasis,
    explanation: linkBasis === 'inferred' ? 'The system connected this passage to the issue. The connection may be incorrect.' : null, videoTime: null };
}

/**
 * The development's own passages, then the passages tying it to the issue. A link passage that
 * repeats a source passage is shown once, carrying the link's basis and caution.
 */
function passages(d: WireDevelopment, linkPassages: WirePassage[], linkBasis: Basis): Evidence[] {
  const same = (a: WirePassage, b: WirePassage) => a.record.versionId === b.record.versionId && a.label === b.label && a.text === b.text;
  const shown = d.passages.map((p, i) => evidence(p, `${d.id}-source-${i}`, linkPassages.some(l => same(l, p)) ? linkBasis : 'stated'));
  linkPassages.forEach((p, i) => { if (!d.passages.some(s => same(s, p))) shown.push(evidence(p, `${d.id}-link-${i}`, linkBasis)); });
  return shown;
}

function development(d: WireDevelopment, issueId: string, linkBasis: Basis, linkPassages: WirePassage[], display: WireDate): Development {
  const status = KIND_STATUS[d.kind];
  return {
    id: d.id, issueId, text: d.description, date: temporal(display, d.dates),
    sourceMeetingDate: { label: dayLabel(d.meeting.date), precision: 'day', role: 'discussed', note: '' },
    publicationDate: null, status, basis: linkBasis, tag: TAG[status],
    evidence: passages(d, linkPassages, linkBasis),
    conflicts: [], initiallyOpen: false,
  };
}

const span = (summary: WireIssueSummary) => {
  const first = summary.firstDate.start, latest = summary.latestDate.start;
  const label = (value: string | null) => value === null ? '' : value.length === 4 ? value : shortMonth(value);
  const a = label(first), b = label(latest);
  return a === b ? a : `${a} – ${b}`;
};

/** Issues group by the month of their latest activity, as the browse board does. */
const group = (summary: WireIssueSummary) => summary.latestDate.start && summary.latestDate.start.length >= 7 ? `Active in ${monthLabel(summary.latestDate.start)}` : 'Other issues';

export function issueSummary(summary: WireIssueSummary): Issue {
  const status = STATUS[summary.latestStatus];
  return { id: summary.id, name: summary.name, summary: summary.latestDescription, previewSummary: summary.latestDescription, latest: summary.latestDescription,
    meetingCount: summary.meetingCount, recordCount: summary.recordCount, span: span(summary), group: group(summary),
    basis: summary.inferredOnly ? 'inferred' : 'stated', status, tag: TAG[status], developments: [] };
}

export function issuePage(page: WireIssuePage): Issue {
  return { ...issueSummary(page.issue), summary: page.summary.join(' '),
    developments: page.timeline.map(e => development(e.development, page.issue.id, basis(e.basis), e.linkPassages, e.displayDate)) };
}

export function recordRef(ref: WireRecordRef): CivicRecord {
  return { id: ref.documentId, title: ref.title, kind: ref.recordType, meetingIds: [], sourceMeetingDate: '', currentVersionId: ref.versionId, pageCount: null, versions: [], issueId: null, basis: null, excerpt: { before: '', highlight: '', after: '' } };
}

function listingSummary(m: WireMeetingSummary): string {
  switch (m.disposition) {
    case 'ANALYZED': return m.developmentCount === 1 ? '1 development found in the records' : `${m.developmentCount} developments found in the records`;
    case 'CANCELLED': return 'Cancelled';
    case 'SKIPPED': return 'Skipped; its records were not analyzed';
    case 'NO_RETAINED_ORIGINALS': return 'No records were retained for it';
  }
}

export function meetingSummary(m: WireMeetingSummary): Meeting {
  return { matchingAgendaItems: null, id: m.id, date: m.date, dateLabel: dayLabel(m.date), title: m.title ?? 'Meeting', status: m.disposition === 'CANCELLED' ? 'cancelled' : 'held',
    summary: '', listingSummary: listingSummary(m), recordsLabel: m.recordCount === 1 ? '1 record' : `${m.recordCount} records`, resources: [], items: [],
    previous: null, next: null, time: null, cancellationEvidence: null, videoUrl: m.videoUrl };
}

/**
 * FR-38 at meeting level: when the published records establish no outcome, say so, and say
 * whether minutes are in the collection, so a gap never reads as "no action was taken".
 */
export function outcomeStatement(page: WireMeetingPage): string {
  const { status, minutesInCollection } = page.outcomes;
  if (status === 'CANCELLED') return 'This meeting was cancelled.';
  if (page.meeting.disposition === 'SKIPPED') return 'This meeting’s records were not analyzed, so its outcomes are unavailable here.';
  if (page.meeting.disposition === 'NO_RETAINED_ORIGINALS') return 'No records were retained for this meeting, so its outcomes are unavailable here.';
  if (status === 'RECORDED') return '';
  return minutesInCollection
    ? 'The records in this collection don’t establish what was decided at this meeting.'
    : 'Outcomes are unavailable in these sources: no minutes for this meeting are in this collection. This doesn’t mean no action was taken.';
}

export function meetingPage(page: WireMeetingPage): Meeting {
  const resources: MeetingResource[] = page.records.map(r => ({ label: r.title, note: r.analyzed ? r.recordType : `${r.recordType} · not analyzed`, recordId: r.documentId, url: null }));
  if (page.meeting.videoUrl) resources.push({ label: 'Meeting video', note: 'Official video', recordId: null, url: page.meeting.videoUrl });
  const outcomes = new Set(page.outcomes.developmentIds);
  return { ...meetingSummary(page.meeting), summary: outcomeStatement(page), resources, cancellationEvidence: page.cancellationEvidence,
    previous: page.previous && { id: page.previous.id, date: page.previous.date }, next: page.next && { id: page.next.id, date: page.next.date },
    agenda: page.agendaItems.map(item => ({ id: item.id, label: item.label ?? item.officialItemId ?? 'Agenda item', records: item.records.map(r => ({ id: r.documentId, title: r.title, analyzed: r.analyzed })) })),
    developments: page.developments.map(d => ({ id: d.id, text: d.description, outcome: outcomes.has(d.id), status: KIND_STATUS[d.kind], tag: TAG[KIND_STATUS[d.kind]], date: temporal(d.displayDate, d.dates),
      evidence: d.passages.map((p, i) => evidence(p, `${d.id}-source-${i}`, 'stated')),
      issues: d.issues.map(l => ({ id: l.issueId, name: l.issueName, basis: basis(l.basis) })) })) };
}

export function meetingListing(list: WireMeetingList) {
  const months: { label: string; items: Meeting[] }[] = [];
  for (const m of list.meetings) {
    const label = monthLabel(m.date);
    const last = months.at(-1);
    if (last?.label === label) last.items.push(meetingSummary(m)); else months.push({ label, items: [meetingSummary(m)] });
  }
  return { months };
}

/**
 * Coverage from the collection and its meetings. Counts come from published meetings only.
 * Skipped listings are counted apart: they were not analyzed and may duplicate a held meeting.
 */
export function coverage(collection: WireCollection, meetings: WireMeetingList): Coverage {
  const sorted = [...collection.coverage].sort((a, b) => a.from.localeCompare(b.from));
  const first = sorted[0]?.from, last = sorted.at(-1)?.to;
  const months: CoverageMonth[] = [];
  if (first && last) {
    let [year = 0, month = 1] = parts(first);
    const [endYear = 0, endMonth = 1] = parts(last);
    while (year < endYear || (year === endYear && month <= endMonth)) {
      const key = `${year}-${String(month).padStart(2, '0')}`;
      const inMonth = meetings.meetings.filter(m => m.date.startsWith(key));
      months.push({ year, month, held: inMonth.filter(m => m.disposition !== 'CANCELLED' && m.disposition !== 'SKIPPED').length, cancelled: inMonth.filter(m => m.disposition === 'CANCELLED').length, upcoming: 0, notYet: false });
      month++; if (month > 12) { month = 1; year++; }
    }
  }
  const cancelled = collection.dispositions.CANCELLED ?? 0, skipped = collection.dispositions.SKIPPED ?? 0;
  return { authority: AUTHORITY, range: first && last ? `${shortMonth(first)} – ${shortMonth(last)}` : 'No published range', recordTypes: collection.recordTypes,
    scheduled: collection.meetingCount - skipped, held: collection.meetingCount - skipped - cancelled, cancelled, skipped, upcoming: 0, months };
}

/** Skipped meeting listings, stated apart from the scheduled count; empty when there are none. */
export function skippedNote(coverage: Coverage): string {
  if (!coverage.skipped) return '';
  return coverage.skipped === 1 ? ' 1 more meeting listing was skipped and not analyzed.' : ` ${coverage.skipped} more meeting listings were skipped and not analyzed.`;
}

function passageHeading(p: WirePassage) {
  return p.location.kind === 'pdf' ? `Page ${p.location.pageLabel ?? p.location.page}` : p.location.itemLabel ?? 'Agenda section';
}

function version(v: WireRecordVersion, index: number, developments: WireDevelopment[], documentId: string): Version {
  const passages: RecordPassage[] = [];
  for (const d of developments) for (const p of d.passages) {
    if (p.record.documentId !== documentId || p.record.versionId !== v.versionId) continue;
    const link = d.issues[0];
    passages.push({ heading: passageHeading(p), before: '', highlight: p.text, after: '', marker: String(passages.length + 1), issueId: link?.issueId ?? null, issueName: link?.issueName ?? null,
      supports: d.description, basis: link ? basis(link.basis) : null, page: p.location.kind === 'pdf' ? p.location.page ?? 0 : 0 });
  }
  return { id: v.versionId, number: index + 1, publicationDate: v.publicationDate, correctedDate: null, retrievedDate: v.firstObservedAt ? dayLabel(v.firstObservedAt.slice(0, 10)) : 'Unknown', correction: null, originalUrl: v.originalUrl, passages };
}

/** The record and its selected version. The version shown without a request is the "current" one. */
export function recordPage(page: WireRecordPage, defaultVersionId: string | null): { record: CivicRecord; version: Version } {
  const selected = page.versions.findIndex(v => v.versionId === page.version.versionId);
  const versions = page.versions.map((v, i) => i === selected ? version(v, i, page.developments, page.documentId) : version(v, i, [], page.documentId));
  const link = page.developments.flatMap(d => d.issues)[0];
  const meetings = page.version.meetings;
  const record: CivicRecord = { id: page.documentId, title: page.version.title, kind: page.version.recordType, analyzed: page.version.analyzed, meetingIds: meetings.map(m => m.id),
    sourceMeetingDate: meetings[0] ? dayLabel(meetings[0].date) : '', currentVersionId: defaultVersionId ?? page.version.versionId, pageCount: null, versions,
    issueId: link?.issueId ?? null, basis: link ? basis(link.basis) : null, excerpt: { before: '', highlight: '', after: '' } };
  return { record, version: versions[selected] ?? versions[0]! };
}

/** Splits plain-text snippet fragments around the first match; nothing here is markup. */
export function excerpt(snippet: WireFragment[]) {
  const at = snippet.findIndex(f => f.match);
  if (at < 0) return { before: snippet.map(f => f.text).join(''), highlight: '', after: '' };
  return { before: snippet.slice(0, at).map(f => f.text).join(''), highlight: snippet[at]!.text, after: snippet.slice(at + 1).map(f => f.text).join('') };
}

const inYear = (date: string | null | undefined, year: number | undefined) => year === undefined || (date ?? '').startsWith(String(year));

/**
 * Search results. T09 has no year filter, so a year is applied to the returned page and the
 * totals then count only that page; `sampleSubset` reports that case.
 */
export function searchResults(query: SearchParameters, wire: WireSearch): SearchResults {
  const issues = (wire.issues ?? []).filter(h => inYear(h.details.latestDate, query.year)).map(h => {
    const text = h.snippet.map(f => f.text).join('');
    const status: DevelopmentStatus = 'documented';
    const first = h.details.firstDate ? shortMonth(h.details.firstDate) : '', latest = h.details.latestDate ? shortMonth(h.details.latestDate) : '';
    return { id: h.id, name: h.label, summary: text, previewSummary: text, latest: text, meetingCount: h.details.meetingCount, recordCount: null,
      span: first === latest ? first : `${first} – ${latest}`, group: '', basis: h.details.inferredOnly ? 'inferred' as const : null, status, tag: '', developments: [] };
  });
  const records = (wire.records ?? []).filter(h => inYear(h.details.meetingDate, query.year)).map(h => {
    const link = h.details.issues[0];
    return { id: h.details.documentId, title: h.label, matchTitle: h.location ? `${h.label} · ${h.location}` : h.label, matchVersionId: h.versionId, kind: h.details.recordType, meetingIds: h.details.meetingIds,
      sourceMeetingDate: dayLabel(h.details.meetingDate), currentVersionId: h.versionId, pageCount: null, versions: [], issueId: link?.id ?? null,
      basis: link ? (link.inferred ? 'inferred' as const : 'stated' as const) : null, excerpt: excerpt(h.snippet) };
  });
  const meetings = (wire.meetings ?? []).filter(h => inYear(h.date, query.year)).map(h => ({ ...meetingSummary({ id: h.id, officialId: h.details.officialId, date: h.date ?? '', title: h.label,
    committeeId: h.details.committeeId, disposition: h.details.disposition, developmentCount: 0, recordCount: h.details.recordCount, videoUrl: null }), summary: h.snippet.map(f => f.text).join('') }));
  const filtered = query.year !== undefined;
  const total = (kind: 'issues' | 'records' | 'meetings', shown: number) => !query.in.includes(kind) ? 0 : filtered ? shown : wire.totals[kind] ?? 0;
  return { query, issues, records, meetings, totals: { issues: total('issues', issues.length), records: total('records', records.length), meetings: total('meetings', meetings.length) }, sampleSubset: filtered };
}

/** The home page's latest developments: up to three analyzed meetings, newest first. */
export function home(pages: WireMeetingPage[]): HomeData {
  return { tries: [], days: pages.map(page => ({ date: dayLabel(page.meeting.date), meetingId: page.meeting.id, meeting: page.meeting.title ?? 'Meeting',
    // One line per issue: its first development at that meeting.
    items: page.developments.flatMap(d => d.issues.map(l => {
      const status = KIND_STATUS[d.kind];
      return { issueId: l.issueId, issue: l.issueName, text: d.description, tag: TAG[status], basis: l.basis === 'INFERRED' ? 'inferred' as const : null, status };
    })).filter((item, i, all) => all.findIndex(other => other.issueId === item.issueId) === i) })).filter(day => day.items.length > 0) };
}
