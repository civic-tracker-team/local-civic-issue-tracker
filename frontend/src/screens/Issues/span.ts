const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

/**
 * The first or latest month of an issue's display span, as `year * 12 + monthIndex`. A span is
 * "Jan 2026 – Mar 2026", or a single label when both ends fall in the same month. A year-only end
 * counts as January when it starts the span and December when it ends it. NaN when unreadable.
 */
export function spanMonth(span: string, end: boolean): number {
  const pieces = span.split(' – ');
  const part = (end ? pieces.at(-1) : pieces[0]) ?? '';
  const [first = '', second] = part.trim().split(' ');
  if (second === undefined) return /^\d{4}$/.test(first) ? Number(first) * 12 + (end ? 11 : 0) : NaN;
  const month = months.indexOf(first);
  return month < 0 || !/^\d{4}$/.test(second) ? NaN : Number(second) * 12 + month;
}
