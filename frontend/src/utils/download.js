/**
 * Triggers a safe browser download from an authenticated Axios blob response.
 */
export function extractSafeFilename(disposition = '', fallbackFilename = 'download') {
  const match = String(disposition).match(/filename\*?=(?:UTF-8''|")?([^";\n]+)"?/i);
  if (!match) return fallbackFilename;
  let raw = match[1].trim();
  try {
    raw = decodeURIComponent(raw);
  } catch {
    // Keep raw token if percent-encoding is malformed
  }
  const base = raw.replace(/\\/g, '/').split('/').pop() || fallbackFilename;
  const sanitized = base.replace(/[\r\n"]/g, '').trim();
  return sanitized || fallbackFilename;
}

export function triggerBlobDownload(blobResponse, fallbackFilename) {
  const disposition = blobResponse?.headers?.['content-disposition'] || '';
  const filename = extractSafeFilename(disposition, fallbackFilename);

  const blob =
    blobResponse?.data instanceof Blob
      ? blobResponse.data
      : new Blob([blobResponse?.data || ''], { type: 'application/octet-stream' });

  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  link.style.display = 'none';
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function formatBytes(bytes) {
  const value = Number(bytes || 0);
  if (value < 1024) return `${value} B`;
  if (value < 1024 * 1024) return `${(value / 1024).toFixed(1)} KB`;
  return `${(value / (1024 * 1024)).toFixed(2)} MB`;
}

export function formatDate(dateString) {
  if (!dateString) return '—';
  const date = new Date(dateString);
  if (Number.isNaN(date.getTime())) return String(dateString);
  return date.toLocaleDateString('en-US', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  });
}

export function formatDateTime(isoString) {
  if (!isoString) return '—';
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return String(isoString);
  return date.toLocaleString('en-US', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function todayIsoDate() {
  const now = new Date();
  const offsetMs = now.getTimezoneOffset() * 60000;
  return new Date(now.getTime() - offsetMs).toISOString().slice(0, 10);
}
