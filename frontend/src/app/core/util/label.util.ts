/** Display labels for backend enum codes. Every screen formats codes through here. */

export const SERVICE_TYPE_LABELS: Record<string, string> = {
  STUDY_PERMIT: 'Study Permit',
  VISITOR_VISA: 'Visitor Visa',
  SPOUSAL_SPONSORSHIP: 'Spousal Sponsorship',
  EXPRESS_ENTRY: 'Express Entry',
  WORK_PERMIT: 'Work Permit',
  LMIA: 'LMIA',
  CITIZENSHIP: 'Citizenship',
  PGWP: 'Post-Graduation Work Permit',
  SUPER_VISA: 'Super Visa',
  PR_CARD_PRTD: 'PR Card / PRTD',
  PNP: 'Provincial Nominee Program',
  OTHER: 'Other'
};

export const SERVICE_TYPE_OPTIONS = Object.entries(SERVICE_TYPE_LABELS)
  .map(([value, label]) => ({ value, label }));

/** Words that keep their own casing instead of being lower-cased. */
const FIXED_CASE_WORDS: Record<string, string> = {
  ECA: 'ECA', LMIA: 'LMIA', PR: 'PR', SMS: 'SMS', WHATSAPP: 'WhatsApp', CERT: 'certificate'
};

/** 'CONSULTANT_ACTION_NEEDED' -> 'Consultant action needed'. */
export function formatEnum(value?: string | null): string {
  if (!value) return '';
  const text = value.split('_')
    .map(word => FIXED_CASE_WORDS[word] ?? word.toLowerCase())
    .join(' ');
  return text.charAt(0).toUpperCase() + text.slice(1);
}

export function formatServiceType(type?: string | null): string {
  if (!type) return '';
  return SERVICE_TYPE_LABELS[type] ?? formatEnum(type);
}

/** Wording for a document's days-until-expiry count, which is negative once it has expired. */
export function formatDaysUntilExpiry(days: number): string {
  if (days === 0) return 'Expires today';
  const count = Math.abs(days);
  const unit = count === 1 ? 'day' : 'days';
  return days < 0 ? `Expired ${count} ${unit} ago` : `${count} ${unit} left`;
}
