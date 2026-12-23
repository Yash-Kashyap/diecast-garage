export interface Env {
  SUPABASE_URL: string;
  SUPABASE_SECRET_KEY: string;
  GEMINI_API_KEY: string;
  OPENROUTER_API_KEY?: string;
  GEMINI_MODEL?: string;
  GEMINI_MODEL_FALLBACK?: string;
  GEMINI_THINKING_LEVEL?: string;
  OPENROUTER_MODEL?: string;
  SCAN_DAILY_LIMIT?: string;
  VISION_DAILY_LIMIT?: string;
  VISION_GLOBAL_DAILY_CAP?: string;
  ALLOWED_ORIGINS?: string;
}

/** A catalogue row returned by the barcode / toy number lookups. */
export interface VariantRow {
  casting_id: string;
  variant_id: string | null;
  slug: string;
  name: string;
  first_year: number | null;
  variant_year: number | null;
  toy_number: string | null;
  colour_name: string | null;
  series_name: string | null;
}

export interface TextCandidateRow {
  casting_id: string;
  slug: string;
  name: string;
  first_year: number | null;
  score: number;
}

export interface CastingNameRow {
  casting_id: string;
  slug: string;
  name: string;
  first_year: number | null;
}

export type ScanSource = 'barcode' | 'text' | 'vision';

export interface MatchOut {
  casting_id: string;
  variant_id: string | null;
  slug: string;
  name: string;
  year: number | null;
  toy_number: string | null;
  series: string | null;
  confidence: number;
}

export interface AlternativeOut {
  casting_id: string;
  slug: string;
  name: string;
  year: number | null;
  confidence: number;
}

export interface ScanResponse {
  scan_id: string | null;
  match: MatchOut | null;
  alternatives: AlternativeOut[];
  source: ScanSource;
  needs_confirmation: boolean;
  /** Set when the vision step was skipped or failed, so the app can explain it. */
  notice?: 'vision_limit' | 'vision_unavailable' | 'no_image';
  /** Open-mode guess shown when the catalogue has nothing to choose from. */
  guess?: string;
}
