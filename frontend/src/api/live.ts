/**
 * Live client over the public routes (ADR-0053) and search (ADR-0052), with the same signatures
 * as the sample client. The first response's publication ID is pinned and sent with every later
 * page read, so related pages come from one publication. Published manifests are immutable, so
 * responses for a pinned publication are kept for the session.
 */
import * as map from './map';
import type { CivicRecord, Coverage, HomeData, Issue, IssueListing, Meeting, MeetingListing, SearchPage, SearchParameters, SearchResults, Version } from './types';
import type { WireCollection, WireIssueList, WireIssuePage, WireMeetingList, WireMeetingPage, WireRecordPage, WireSearch } from './wire';

/** A public read failed; `code` is the service's stable problem code when it sent one. */
export class ApiError extends Error {
  constructor(readonly status: number, readonly code: string | null) { super(`Public read failed: ${status} ${code ?? ''}`.trim()); }
}

let pinned: string | null = null;
const responses = new Map<string, Promise<unknown>>();

/** Forgets the pinned publication, so the next read follows the current one. */
export function unpin() { pinned = null; responses.clear(); }
export const pinnedPublication = () => pinned;

async function fetchJson(url: string): Promise<unknown> {
  const response = await fetch(url, { headers: { Accept: 'application/json' }, credentials: 'omit' });
  if (!response.ok) {
    let code: string | null = null;
    try { const body: unknown = await response.json(); if (body && typeof body === 'object' && 'code' in body && typeof body.code === 'string') code = body.code; } catch { /* not JSON */ }
    throw new ApiError(response.status, code);
  }
  return response.json();
}

const segment = (id: string) => encodeURIComponent(id);

/** A page read pinned to one publication. A missing object is null rather than an error. */
async function page<T extends { publicationId: string }>(path: string, params: Record<string, string | undefined> = {}, retried = false): Promise<T | null> {
  const query = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) if (value !== undefined) query.set(key, value);
  const publication = pinned;
  if (publication) query.set('publication', publication);
  const url = `${path}${query.size ? `?${query}` : ''}`;
  try {
    let pending = publication ? responses.get(url) : undefined;
    if (!pending) {
      pending = fetchJson(url);
      if (publication) { responses.set(url, pending); pending.catch(() => responses.delete(url)); }
    }
    const body = await pending as T;
    pinned ??= body.publicationId;
    // Concurrent first reads go out unpinned; one answered by another publication is read again
    // under the pin, so a page never mixes two publications.
    if (!publication && body.publicationId !== pinned) return page(path, params, retried);
    return body;
  } catch (error) {
    if (error instanceof ApiError && error.code === 'PUBLICATION_NOT_FOUND' && !retried) { unpin(); return page(path, params, true); }
    if (error instanceof ApiError && (error.status === 404 || error.status === 400)) return null;
    throw error;
  }
}

async function required<T extends { publicationId: string }>(path: string): Promise<T> {
  const body = await page<T>(path);
  if (!body) throw new ApiError(404, null);
  return body;
}

export async function getCoverage(): Promise<Coverage> {
  const [collection, meetings] = await Promise.all([required<WireCollection>('/api/v1/collection'), required<WireMeetingList>('/api/v1/meetings')]);
  return map.coverage(collection, meetings);
}

export async function getHome(): Promise<HomeData> {
  const list = await required<WireMeetingList>('/api/v1/meetings');
  const latest = list.meetings.filter(m => m.disposition === 'ANALYZED').slice(0, 3);
  const pages = await Promise.all(latest.map(m => page<WireMeetingPage>(`/api/v1/meetings/${segment(m.id)}`)));
  return map.home(pages.filter((p): p is WireMeetingPage => p !== null));
}

export async function listIssues(): Promise<IssueListing> {
  const list = await required<WireIssueList>('/api/v1/issues');
  const groups: IssueListing['groups'] = [];
  for (const issue of list.issues.map(map.issueSummary)) {
    const last = groups.at(-1);
    if (last?.label === issue.group) last.items.push(issue); else groups.push({ label: issue.group, items: [issue] });
  }
  return { groups, total: list.issues.length, sampleSubset: false };
}

export async function getIssue(issueId: string): Promise<Issue | null> {
  const body = await page<WireIssuePage>(`/api/v1/issues/${segment(issueId)}`);
  return body && map.issuePage(body);
}

export async function listIssueRecords(issueId: string): Promise<CivicRecord[]> {
  const body = await page<WireIssuePage>(`/api/v1/issues/${segment(issueId)}`);
  return body ? body.records.map(map.recordRef) : [];
}

export async function listMeetings(): Promise<MeetingListing> {
  return map.meetingListing(await required<WireMeetingList>('/api/v1/meetings'));
}

export async function getMeeting(meetingId: string): Promise<Meeting | null> {
  const body = await page<WireMeetingPage>(`/api/v1/meetings/${segment(meetingId)}`);
  return body && map.meetingPage(body);
}

export async function getRecord(recordId: string): Promise<CivicRecord | null> {
  const body = await page<WireRecordPage>(`/api/v1/records/${segment(recordId)}`);
  return body && map.recordPage(body, body.version.versionId).record;
}

export async function getRecordVersion(recordId: string, version?: string): Promise<Version | null> {
  const path = `/api/v1/records/${segment(recordId)}`;
  const [current, selected] = await Promise.all([page<WireRecordPage>(path), version === undefined ? null : page<WireRecordPage>(path, { version })]);
  const body = selected ?? (version === undefined ? current : null);
  return body && map.recordPage(body, current?.version.versionId ?? null).version;
}

/** Search reads its own index of the current publication; at most 50 hits per type. */
export async function search(query: SearchParameters): Promise<SearchResults> {
  const q = query.q.trim();
  if (!q || !query.in.length) return { query, issues: [], records: [], meetings: [], totals: { issues: 0, records: 0, meetings: 0 }, sampleSubset: false };
  const params = new URLSearchParams({ q: q.slice(0, 200), types: query.in.join(','), limit: '50' });
  const wire = await fetchJson(`/api/v1/search?${params}`) as WireSearch;
  // Hits name objects of the index's publication; follow it so the pages they open match.
  if (pinned !== wire.collection.publicationId) { unpin(); pinned = wire.collection.publicationId; }
  return map.searchResults(query, wire);
}

/**
 * Searches first, then reads coverage and issue names. Search can move the pin to its index's
 * publication, so the companion reads must start after it to come from the same publication.
 */
export async function searchPage(query: SearchParameters): Promise<SearchPage> {
  const results = await search(query);
  const [coverage, issues] = await Promise.all([getCoverage(), listIssues()]);
  return { results, coverage, issues };
}
