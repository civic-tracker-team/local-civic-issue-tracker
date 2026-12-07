import { afterEach, describe, expect, it, vi } from 'vitest';
import * as live from './live';

/** Answers each URL from a table; unpinned reads take their publication from `current`. */
function owners(current: () => string) {
  const calls: string[] = [];
  vi.stubGlobal('fetch', async (url: string) => {
    calls.push(url);
    const publicationId = new URL(url, 'http://local').searchParams.get('publication') ?? current();
    const body = url.startsWith('/api/v1/search')
      ? { collection: { publicationId, indexedAt: '2026-01-16T00:00:00Z', coverage: [], recordTypes: [], meetingCount: 1, recordsSearchedByTitleOnly: 0 }, query: { q: 'lease', types: ['meetings'], limit: 50, offset: 0 }, totals: { meetings: 0 }, meetings: [] }
      : url.startsWith('/api/v1/issues') ? { publicationId, issues: [] }
      : url.startsWith('/api/v1/collection')
      ? { publicationId, coverage: [{ from: '2026-01-01', to: '2026-01-31' }], recordTypes: ['Minutes'], meetingCount: 1, dispositions: { ANALYZED: 1 }, recordCount: 1, issueCount: 0 }
      : { publicationId, meetings: [{ id: `m-${publicationId}`, officialId: null, date: '2026-01-15', title: 'City Council', committeeId: null, disposition: 'ANALYZED', developmentCount: 0, recordCount: 1, videoUrl: null }] };
    return new Response(JSON.stringify(body), { status: 200, headers: { 'Content-Type': 'application/json' } });
  });
  return calls;
}

afterEach(() => { vi.unstubAllGlobals(); live.unpin(); });

describe('live publication pinning', () => {
  it('reads again under the pin when concurrent first reads span a new publication', async () => {
    const answers = ['p1', 'p2'];
    const calls = owners(() => answers.shift() ?? 'p2');
    const coverage = await live.getCoverage();
    expect(live.pinnedPublication()).toBe('p1');
    expect(calls).toEqual(['/api/v1/collection', '/api/v1/meetings', '/api/v1/meetings?publication=p1']);
    expect(coverage.scheduled).toBe(1);
    const listing = await live.listMeetings();
    expect(listing.months[0]?.items[0]?.id).toBe('m-p1');
  });

  it('reads search companions under the publication the search index answered from', async () => {
    let current = 'p1';
    const calls = owners(() => current);
    await live.listMeetings();
    expect(live.pinnedPublication()).toBe('p1');
    current = 'p2';
    calls.length = 0;
    const page = await live.searchPage({ q: 'lease', in: ['meetings'], year: undefined });
    expect(live.pinnedPublication()).toBe('p2');
    expect(calls.slice(1).sort()).toEqual(['/api/v1/collection?publication=p2', '/api/v1/issues?publication=p2', '/api/v1/meetings?publication=p2']);
    expect(page.coverage.scheduled).toBe(1);
  });
});
