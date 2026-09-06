import { z } from 'zod';

export const AUDIENCES = ['passenger', 'staff', 'admin', 'all'] as const;

export const kbIngestSchema = z.object({
  docType: z.string().trim().min(1, 'Document type is required'),
  audience: z.enum(AUDIENCES),
  version: z.string().min(1, 'Version is required'),
});
export type KbIngestValues = z.infer<typeof kbIngestSchema>;
