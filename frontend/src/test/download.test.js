import { describe, it, expect } from 'vitest';
import { extractSafeFilename, formatBytes } from '../utils/download';

describe('download utilities', () => {
  it('extracts safe filenames and strips path traversal characters', () => {
    expect(
      extractSafeFilename('attachment; filename="educloud-students.csv"', 'fallback.csv')
    ).toBe('educloud-students.csv');
    expect(
      extractSafeFilename("attachment; filename*=UTF-8''report%202026.csv", 'fallback.csv')
    ).toBe('report 2026.csv');
    expect(
      extractSafeFilename('attachment; filename="../../etc/passwd"', 'fallback.csv')
    ).toBe('passwd');
    expect(
      extractSafeFilename('attachment; filename="%E0%A4%A"', 'fallback.csv')
    ).toBe('%E0%A4%A');
    expect(extractSafeFilename('', 'fallback.csv')).toBe('fallback.csv');
  });

  it('formats byte sizes cleanly', () => {
    expect(formatBytes(512)).toBe('512 B');
    expect(formatBytes(2048)).toBe('2.0 KB');
    expect(formatBytes(5 * 1024 * 1024)).toBe('5.00 MB');
  });
});
