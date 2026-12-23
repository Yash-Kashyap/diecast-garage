// Usage: node tools/audit.mjs  (read-only security snapshot of the live database)
import { connect } from './db.mjs';
const { client } = await connect();
const q = async (s) => (await client.query(s)).rows;
console.log('tables WITHOUT rls:', JSON.stringify(await q(`select schemaname||'.'||tablename t from pg_tables where schemaname in ('public','app_private') and not rowsecurity`)));
console.log('table count public/app_private:', JSON.stringify(await q(`select schemaname, count(*)::int n from pg_tables where schemaname in ('public','app_private') group by 1`)));
console.log('anon/authenticated grants on app_private tables:', JSON.stringify(await q(`select grantee, table_name, privilege_type from information_schema.role_table_grants where table_schema='app_private' and grantee in ('anon','authenticated','PUBLIC')`)));
console.log('anon table grants (public):', JSON.stringify(await q(`select table_name, string_agg(privilege_type, ',' order by privilege_type) p from information_schema.role_table_grants where table_schema='public' and grantee='anon' group by 1 order by 1`)));
console.log('leftover test rows:', JSON.stringify(await q(`select (select count(*)::int from public.castings where slug like 'zz-%') castings, (select count(*)::int from auth.users where email like '%@example.test') users`)));
console.log('views security_invoker:', JSON.stringify(await q(`select c.relname, c.reloptions from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind='v'`)));
console.log('public functions executable by anon:', JSON.stringify(await q(`select p.proname from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and has_function_privilege('anon', p.oid, 'execute') order by 1`)));
console.log('postgres major:', JSON.stringify(await q(`show server_version`)));
await client.end();
