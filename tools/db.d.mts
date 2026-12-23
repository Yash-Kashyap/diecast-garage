export interface DbClient {
  query(sql: string, params?: unknown[]): Promise<{ rows: any[]; rowCount: number | null }>;
  end(): Promise<void>;
}
export function readKeys(): Record<string, string>;
export function connect(): Promise<{ client: DbClient; host: string; ref: string }>;
