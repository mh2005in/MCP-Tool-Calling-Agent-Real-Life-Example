import { ChecklistItem } from './checklist.model';

export type PortalLinkStatus = 'NONE' | 'ACTIVE' | 'EXPIRED' | 'REVOKED';

/** Returned only when a link is created or replaced; the token can't be read again. */
export interface PortalLink {
  token: string;
  expiresAt: string;
}

export type PartyPortalItem = Omit<ChecklistItem, 'id' | 'caseId' | 'linkedDocumentId'> & { id: string };

/** What an outside party sees through their link. */
export interface PartyPortal {
  partyType: 'HOST' | 'SPONSOR' | 'EMPLOYER';
  fullName: string;
  organization?: string;
  linkExpiresAt: string;
  items: PartyPortalItem[];
}

export interface PartyProfile {
  id: string;
  caseId: string;
  partyType: 'HOST' | 'SPONSOR' | 'EMPLOYER';
  fullName: string;
  email?: string;
  phone?: string;
  relationship?: string;
  organization?: string;
  portalEnabled: boolean;
  linkStatus?: PortalLinkStatus;
  linkExpiresAt?: string;
  notes?: string;
}
