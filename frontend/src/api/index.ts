import * as live from './live';
import * as sample from './client';
export * from './types';
export { skippedNote } from './map';

/**
 * `VITE_DATA_MODE=live` reads the public routes; anything else keeps the typed sample data
 * (ADR-0044). Screens import these functions and never know which source answers.
 */
export const dataMode: 'live' | 'sample' = import.meta.env.VITE_DATA_MODE === 'live' ? 'live' : 'sample';
export const isSample = dataMode === 'sample';
const source = isSample ? sample : live;

export const getCoverage = source.getCoverage;
export const getHome = source.getHome;
export const listIssues = source.listIssues;
export const getIssue = source.getIssue;
export const listIssueRecords = source.listIssueRecords;
export const listMeetings = source.listMeetings;
export const getMeeting = source.getMeeting;
export const getRecord = source.getRecord;
export const getRecordVersion = source.getRecordVersion;
export const search = source.search;
export const searchPage = source.searchPage;
