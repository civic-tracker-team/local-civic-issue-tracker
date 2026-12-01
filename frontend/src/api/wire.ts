/**
 * Public wire contracts: analysis-service `/api/v1` page routes (ADR-0053) and search-service
 * `GET /api/v1/search` (ADR-0052). Every text field is untrusted official text; render it as
 * text, never as markup.
 */
export type Uuid = string;
export type IsoDate = string;

export interface WireRange { from: IsoDate; to: IsoDate }
export interface WireDate { role: 'OCCURRENCE' | 'MEETING' | 'PUBLICATION' | 'PLANNED'; precision: 'DAY' | 'MONTH' | 'YEAR' | 'RANGE' | 'UNKNOWN'; start: string | null; end: string | null; approximate: boolean }
export interface WireRecordRef { documentId: Uuid; versionId: Uuid; title: string; recordType: string; originalUrl: string | null; analyzed: boolean }
export interface WireMeetingRef { id: Uuid; date: IsoDate; title: string | null }
export interface WireLocation { kind: 'pdf' | 'html'; page: number | null; pageLabel: string | null; itemId: string | null; itemLabel: string | null }
export interface WirePassage { record: WireRecordRef; meeting: WireMeetingRef; location: WireLocation; label: string; text: string }
export type WireBasis = 'SOURCE_STATED' | 'INFERRED';
export interface WireIssueLink { issueId: Uuid; issueName: string; basis: WireBasis; passages: WirePassage[] }
export type WireKind = 'PROPOSAL' | 'ACTION' | 'EARLIER_ACTION' | 'UNCLEAR';
export type WireStatus = 'PROPOSED' | 'RECORDED' | 'UNCERTAIN';
export interface WireDevelopment { id: Uuid; description: string; kind: WireKind; status: WireStatus; displayDate: WireDate; dates: WireDate[]; meeting: WireMeetingRef; passages: WirePassage[]; issues: WireIssueLink[] }
export type WireDisposition = 'ANALYZED' | 'CANCELLED' | 'SKIPPED' | 'NO_RETAINED_ORIGINALS';
export interface WireCollection { publicationId: Uuid; coverage: WireRange[]; recordTypes: string[]; meetingCount: number; dispositions: Partial<Record<WireDisposition, number>>; recordCount: number; issueCount: number }
export interface WireIssueSummary { id: Uuid; name: string; developmentCount: number; meetingCount: number; recordCount: number; firstDate: WireDate; latestDate: WireDate; latestDescription: string; latestStatus: WireStatus; inferredOnly: boolean }
export interface WireIssueList { publicationId: Uuid; issues: WireIssueSummary[] }
export interface WireTimelineEntry { development: WireDevelopment; displayDate: WireDate; basis: WireBasis; linkPassages: WirePassage[] }
export interface WireIssuePage { publicationId: Uuid; issue: WireIssueSummary; summary: string[]; timeline: WireTimelineEntry[]; records: WireRecordRef[] }
export interface WireMeetingSummary { id: Uuid; officialId: string | null; date: IsoDate; title: string | null; committeeId: string | null; disposition: WireDisposition; skipReason: string | null; developmentCount: number; recordCount: number; videoUrl: string | null }
export interface WireMeetingList { publicationId: Uuid; meetings: WireMeetingSummary[] }
export interface WireAgendaItem { id: Uuid; officialItemId: string | null; label: string | null; records: WireRecordRef[] }
export interface WireOutcome { status: 'RECORDED' | 'UNAVAILABLE' | 'CANCELLED'; developmentIds: Uuid[]; minutesInCollection: boolean }
export interface WireMeetingPage { publicationId: Uuid; meeting: WireMeetingSummary; cancellationEvidence: string | null; agendaItems: WireAgendaItem[]; records: WireRecordRef[]; developments: WireDevelopment[]; outcomes: WireOutcome; previous: WireMeetingRef | null; next: WireMeetingRef | null }
export interface WireRecordVersion { versionId: Uuid; title: string; recordType: string; originalUrl: string | null; publicationDate: string | null; firstObservedAt: string | null; analyzed: boolean; meetings: WireMeetingRef[] }
export interface WireRecordPage { publicationId: Uuid; documentId: Uuid; version: WireRecordVersion; versions: WireRecordVersion[]; developments: WireDevelopment[] }

export interface WireFragment { text: string; match: boolean }
interface WireHitBase { id: Uuid; label: string; date: IsoDate | null; location: string | null; snippet: WireFragment[] }
export interface WireIssueHit extends WireHitBase { details: { firstDate: string | null; latestDate: string | null; meetingCount: number; developmentCount: number; inferredOnly: boolean } }
export interface WireRecordHit extends WireHitBase { versionId: Uuid; details: { documentId: Uuid; meetingId: Uuid; meetingIds: Uuid[]; meetingDate: IsoDate; meetingTitle: string | null; recordType: string; itemLabel: string | null; textSearched: boolean; issues: { id: Uuid; inferred: boolean }[] } }
export interface WireMeetingHit extends WireHitBase { details: { officialId: string | null; committeeId: string | null; disposition: WireDisposition; recordCount: number } }
export interface WireSearch {
  collection: { publicationId: Uuid; indexedAt: string; coverage: WireRange[]; recordTypes: string[]; meetingCount: number; recordsSearchedByTitleOnly: number };
  query: { q: string; types: ('issues' | 'records' | 'meetings')[]; limit: number; offset: number };
  totals: Partial<Record<'issues' | 'records' | 'meetings', number>>;
  issues?: WireIssueHit[]; records?: WireRecordHit[]; meetings?: WireMeetingHit[];
}
