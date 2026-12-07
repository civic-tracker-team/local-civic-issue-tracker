import { describe, expect, it } from 'vitest';
import * as map from './map';
import { spanMonth } from '../screens/Issues/span';
import type { WireCollection, WireDate, WireDevelopment, WireIssuePage, WireMeetingList, WireMeetingPage, WireMeetingSummary, WirePassage, WireRecordPage, WireSearch } from './wire';

const day = (role: WireDate['role'], start: string): WireDate => ({ role, precision: 'DAY', start, end: null, approximate: false });
const jan = { id: 'm-jan', date: '2026-01-15', title: 'City Council' };
const passage = (versionId = 'v1', text = 'Council approved the lease.\n'): WirePassage => ({
  record: { documentId: 'minutes', versionId, title: 'Minutes', recordType: 'Minutes', originalUrl: 'https://portal.example/minutes', analyzed: true },
  meeting: jan, location: { kind: 'pdf', page: 3, pageLabel: '3', itemId: null, itemLabel: null }, label: 'Minutes, page 3', text,
});
const development = (overrides: Partial<WireDevelopment> = {}): WireDevelopment => ({
  id: 'd1', description: 'Council approved the lease.', kind: 'ACTION', status: 'RECORDED', displayDate: day('OCCURRENCE', '2026-01-15'),
  dates: [day('OCCURRENCE', '2026-01-15'), day('MEETING', '2026-01-15')], meeting: jan, passages: [passage()],
  issues: [{ issueId: 'nav', issueName: 'Navigation Center', basis: 'SOURCE_STATED', passages: [passage()] }], ...overrides,
});
const summary = (overrides: Partial<WireMeetingSummary> = {}): WireMeetingSummary => ({
  id: 'm-jan', officialId: 'J-1', date: '2026-01-15', title: 'City Council', committeeId: 'council', disposition: 'ANALYZED', developmentCount: 1, recordCount: 2, videoUrl: null, ...overrides,
});
const meetingPage = (overrides: Partial<WireMeetingPage> = {}): WireMeetingPage => ({
  publicationId: 'p', meeting: summary(), cancellationEvidence: null, agendaItems: [], records: [], developments: [development()],
  outcomes: { status: 'RECORDED', developmentIds: ['d1'], minutesInCollection: true }, previous: null, next: null, ...overrides,
});

describe('dates keep the precision the source supplied (FR-29 to FR-32)', () => {
  it('labels each precision without inventing a day', () => {
    expect(map.dateLabel(day('OCCURRENCE', '2026-01-05'))).toBe('Jan 5, 2026');
    expect(map.dateLabel({ role: 'OCCURRENCE', precision: 'MONTH', start: '2025-12', end: null, approximate: false })).toBe('December 2025');
    expect(map.dateLabel({ role: 'OCCURRENCE', precision: 'YEAR', start: '2024', end: null, approximate: true })).toBe('About 2024');
    expect(map.dateLabel({ role: 'OCCURRENCE', precision: 'RANGE', start: '2024-11-01', end: '2025-01-31', approximate: false })).toBe('Nov 1, 2024 – Jan 31, 2025');
    expect(map.dateLabel({ role: 'OCCURRENCE', precision: 'UNKNOWN', start: null, end: null, approximate: true })).toBe('Date unknown');
  });

  it('shows a meeting date as reported or discussed when the event date is unknown', () => {
    const date = map.temporal(day('MEETING', '2026-01-15'));
    expect(date.role).toBe('reported');
    expect(date.note).toMatch(/reported or discussed/i);
  });

  it('names planned dates as expected, not as having happened', () => {
    const date = map.temporal(day('MEETING', '2026-01-15'), [day('MEETING', '2026-01-15'), { role: 'PLANNED', precision: 'MONTH', start: '2026-06', end: null, approximate: false }]);
    expect(date.label).toBe('Jan 15, 2026');
    expect(date.note).toContain('Expected June 2026');
    expect(map.temporal({ role: 'OCCURRENCE', precision: 'YEAR', start: '2024', end: null, approximate: true }).precision).toBe('approximate');
  });
});

describe('issues', () => {
  const page = (basis: 'SOURCE_STATED' | 'INFERRED'): WireIssuePage => ({
    publicationId: 'p',
    issue: { id: 'nav', name: 'Navigation Center', developmentCount: 1, meetingCount: 1, recordCount: 1, firstDate: day('OCCURRENCE', '2026-01-15'), latestDate: day('OCCURRENCE', '2026-01-15'), latestDescription: 'Council approved the lease.', latestStatus: 'RECORDED', inferredOnly: basis === 'INFERRED' },
    summary: ['Council approved the lease.'], records: [passage().record],
    timeline: [{ development: development(), displayDate: day('OCCURRENCE', '2026-01-15'), basis, linkPassages: [passage()] }],
  });

  it('keeps an inferred link marked and explained on its passages (FR-22, FR-45)', () => {
    const issue = map.issuePage(page('INFERRED'));
    const [d] = issue.developments;
    expect(issue.basis).toBe('inferred');
    expect(d?.basis).toBe('inferred');
    expect(d?.evidence.map(e => e.basis)).toEqual(['inferred']); // a link citing the same passage is shown once
    expect(d?.evidence[0]?.explanation).toMatch(/may be incorrect/);
    expect(d?.evidence[0]?.source).toBe('Minutes, page 3 · Jan 15, 2026 meeting');
  });

  it('adds link passages that differ from the development’s own', () => {
    const base = page('INFERRED');
    const entry = base.timeline[0]!;
    const other = passage('v1', 'The lease concerns the Navigation Center.\n');
    const issue = map.issuePage({ ...base, timeline: [{ ...entry, linkPassages: [other] }] });
    expect(issue.developments[0]?.evidence.map(e => [e.basis, e.passage])).toEqual([['stated', 'Council approved the lease.\n'], ['inferred', other.text]]);
  });

  it('groups by latest activity and spans months', () => {
    const issue = map.issueSummary(page('SOURCE_STATED').issue);
    expect(issue.group).toBe('Active in January 2026');
    expect(issue.span).toBe('Jan 2026');
    expect(issue.basis).toBe('stated');
    expect(issue.status).toBe('documented');
  });

  it('reads the latest month of a one-month span for the activity filters', () => {
    const span = map.issueSummary(page('SOURCE_STATED').issue).span;
    expect([spanMonth(span, false), spanMonth(span, true)]).toEqual([2026 * 12, 2026 * 12]);
    expect([spanMonth('Nov 2025 – Feb 2026', false), spanMonth('Nov 2025 – Feb 2026', true)]).toEqual([2025 * 12 + 10, 2026 * 12 + 1]);
    expect([spanMonth('2025 – Feb 2026', false), spanMonth('2025', true)]).toEqual([2025 * 12, 2025 * 12 + 11]);
    expect(spanMonth('', true)).toBeNaN();
  });
});

describe('meeting outcomes at meeting level (FR-38)', () => {
  it('says outcomes are unavailable, and that missing minutes are not "no action"', () => {
    const statement = map.outcomeStatement(meetingPage({ developments: [], outcomes: { status: 'UNAVAILABLE', developmentIds: [], minutesInCollection: false } }));
    expect(statement).toMatch(/unavailable in these sources/);
    expect(statement).toMatch(/doesn’t mean no action was taken/);
  });

  it('does not claim missing minutes when minutes are published', () => {
    const statement = map.outcomeStatement(meetingPage({ outcomes: { status: 'UNAVAILABLE', developmentIds: [], minutesInCollection: true } }));
    expect(statement).toMatch(/don’t establish/);
    expect(statement).not.toMatch(/no minutes/);
  });

  it('marks recorded actions as outcomes and links video only when an official URL exists (FR-08)', () => {
    const meeting = map.meetingPage(meetingPage({ meeting: summary({ videoUrl: 'https://video.example/jan' }), developments: [development(), development({ id: 'd2', kind: 'EARLIER_ACTION' })] }));
    expect(meeting.summary).toBe('');
    expect(meeting.developments?.map(d => d.outcome)).toEqual([true, false]);
    expect(meeting.resources.at(-1)).toEqual({ label: 'Meeting video', note: 'Official video', recordId: null, url: 'https://video.example/jan' });
    expect(map.meetingPage(meetingPage()).resources.some(r => r.url)).toBe(false);
  });

  it('states a cancelled or unanalyzed meeting plainly', () => {
    expect(map.outcomeStatement(meetingPage({ outcomes: { status: 'CANCELLED', developmentIds: [], minutesInCollection: false } }))).toBe('This meeting was cancelled.');
    expect(map.outcomeStatement(meetingPage({ meeting: summary({ disposition: 'SKIPPED' }), outcomes: { status: 'UNAVAILABLE', developmentIds: [], minutesInCollection: false } })))
      .toBe('This meeting’s records were not analyzed, so its outcomes are unavailable here.');
    expect(map.meetingSummary(summary({ disposition: 'SKIPPED' })).listingSummary).toBe('Skipped; its records were not analyzed');
  });

  it('labels neighbouring meetings by date and routes to them by ID', () => {
    const meeting = map.meetingPage(meetingPage({ previous: { id: 'b6f1c2d4-0000-4000-8000-000000000001', date: '2026-01-06', title: 'City Council' }, next: null }));
    expect(meeting.previous).toEqual({ id: 'b6f1c2d4-0000-4000-8000-000000000001', date: '2026-01-06' });
    expect(meeting.next).toBeNull();
  });

  it('marks retained-only originals that analysis did not read', () => {
    const slides = { documentId: 'slides', versionId: 's1', title: 'Presentation', recordType: 'Attachment', originalUrl: null, analyzed: false };
    const meeting = map.meetingPage(meetingPage({ records: [passage().record, slides], agendaItems: [{ id: 'i2', officialItemId: 'item-2', label: '2. Repaving', records: [slides] }] }));
    expect(meeting.resources.map(r => r.note)).toEqual(['Minutes', 'Attachment · not analyzed']);
    expect(meeting.agenda?.[0]?.records).toEqual([{ id: 'slides', title: 'Presentation', analyzed: false }]);
  });
});

describe('coverage (FR-44)', () => {
  it('counts published meetings by month across the covered range', () => {
    const collection: WireCollection = { publicationId: 'p', coverage: [{ from: '2026-01-01', to: '2026-03-31' }], recordTypes: ['Agenda', 'Minutes'], meetingCount: 3, dispositions: { ANALYZED: 2, CANCELLED: 1 }, recordCount: 4, issueCount: 2 };
    const meetings: WireMeetingList = { publicationId: 'p', meetings: [summary({ id: 'mar', date: '2026-03-05', disposition: 'CANCELLED' }), summary({ id: 'feb', date: '2026-02-03' }), summary()] };
    const coverage = map.coverage(collection, meetings);
    expect(coverage.range).toBe('Jan 2026 – Mar 2026');
    expect([coverage.scheduled, coverage.held, coverage.cancelled, coverage.upcoming]).toEqual([3, 2, 1, 0]);
    expect(coverage.months.map(m => [m.month, m.held, m.cancelled])).toEqual([[1, 1, 0], [2, 1, 0], [3, 0, 1]]);
    expect(map.meetingListing(meetings).months.map(m => m.label)).toEqual(['March 2026', 'February 2026', 'January 2026']);
  });

  it('counts skipped listings apart from scheduled and held meetings', () => {
    const collection: WireCollection = { publicationId: 'p', coverage: [{ from: '2026-01-01', to: '2026-02-28' }], recordTypes: ['Minutes'], meetingCount: 4, dispositions: { ANALYZED: 2, SKIPPED: 2 }, recordCount: 4, issueCount: 1 };
    const meetings: WireMeetingList = { publicationId: 'p', meetings: [summary({ id: 'feb', date: '2026-02-03' }), summary({ id: 'feb-dup', date: '2026-02-03', disposition: 'SKIPPED' }), summary(), summary({ id: 'jan-dup', disposition: 'SKIPPED' })] };
    const coverage = map.coverage(collection, meetings);
    expect([coverage.scheduled, coverage.held, coverage.cancelled, coverage.skipped]).toEqual([2, 2, 0, 2]);
    expect(coverage.months.map(m => [m.month, m.held])).toEqual([[1, 1], [2, 1]]);
    expect(map.skippedNote(coverage)).toBe(' 2 more meeting listings were skipped and not analyzed.');
    expect(map.skippedNote({ ...coverage, skipped: 1 })).toBe(' 1 more meeting listing was skipped and not analyzed.');
    expect(map.skippedNote({ ...coverage, skipped: 0 })).toBe('');
  });
});

describe('records', () => {
  it('shows only the selected version’s passages and remembers the default version', () => {
    const page: WireRecordPage = {
      publicationId: 'p', documentId: 'minutes',
      version: { versionId: 'v1', title: 'Minutes', recordType: 'Minutes', originalUrl: 'https://portal.example/minutes', publicationDate: '2026-01-20', firstObservedAt: '2026-01-21T08:00:00Z', analyzed: true, meetings: [jan] },
      versions: [{ versionId: 'v1', title: 'Minutes', recordType: 'Minutes', originalUrl: null, publicationDate: null, firstObservedAt: null, analyzed: true, meetings: [jan] }, { versionId: 'v2', title: 'Minutes', recordType: 'Minutes', originalUrl: null, publicationDate: null, firstObservedAt: null, analyzed: true, meetings: [jan] }],
      developments: [development({ passages: [passage('v1'), passage('v2', 'Other text')] })],
    };
    const { record, version } = map.recordPage(page, 'v2');
    expect(record.currentVersionId).toBe('v2');
    expect(version.id).toBe('v1');
    expect(version.passages.map(p => p.highlight)).toEqual(['Council approved the lease.\n']);
    expect(version.passages[0]).toMatchObject({ heading: 'Page 3', marker: '1', issueId: 'nav', basis: 'stated', page: 3 });
    expect(record.versions[1]?.passages).toEqual([]);
    expect(record.analyzed).toBe(true);
    expect(map.recordPage({ ...page, version: { ...page.version, analyzed: false }, developments: [] }, null).record.analyzed).toBe(false);
  });
});

describe('search (FR-36, FR-43)', () => {
  const wire: WireSearch = {
    collection: { publicationId: 'p', indexedAt: '2026-11-25T08:00:00Z', coverage: [], recordTypes: [], meetingCount: 0, recordsSearchedByTitleOnly: 0 },
    query: { q: 'lease', types: ['records'], limit: 50, offset: 0 }, totals: { records: 7 },
    records: [{ id: 'minutes', versionId: 'v1', label: 'Minutes', date: '2026-01-15', location: 'Page 3', snippet: [{ text: 'Council approved the ', match: false }, { text: 'lease', match: true }, { text: '.', match: false }],
      details: { documentId: 'minutes', meetingId: 'm-jan', meetingIds: ['m-jan'], meetingDate: '2026-01-15', meetingTitle: 'City Council', recordType: 'Minutes', itemLabel: null, textSearched: true, issues: [{ id: 'nav', inferred: true }] } }],
  };

  it('returns only the selected types and the service totals', () => {
    const results = map.searchResults({ q: 'lease', in: ['records'], year: undefined }, wire);
    expect(results.totals).toEqual({ issues: 0, records: 7, meetings: 0 });
    expect(results.sampleSubset).toBe(false);
    const [record] = results.records;
    expect(record?.excerpt).toEqual({ before: 'Council approved the ', highlight: 'lease', after: '.' });
    expect(record?.basis).toBe('inferred');
    expect(record?.matchTitle).toBe('Minutes · Page 3');
    expect(record?.matchVersionId).toBe('v1');
  });

  it('applies a year to the returned page only and says so', () => {
    const results = map.searchResults({ q: 'lease', in: ['records'], year: 2025 }, wire);
    expect(results.records).toEqual([]);
    expect(results.totals.records).toBe(0);
    expect(results.sampleSubset).toBe(true);
  });
});

describe('home', () => {
  it('lists each issue once per meeting', () => {
    const home = map.home([meetingPage({ developments: [development(), development({ id: 'd2', description: 'Second' })] })]);
    expect(home.days[0]?.items.map(i => i.text)).toEqual(['Council approved the lease.']);
  });
});
