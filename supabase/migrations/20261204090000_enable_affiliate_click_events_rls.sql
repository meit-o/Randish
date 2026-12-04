-- 予約アフィリエイトのタップ計測は、サーバー（Spring Boot）だけが書き込む。
--
-- このテーブルは schema.sql 側で後から足されたため、他のテーブルに一括でかけた
-- RLS の対象から漏れていた。RLS が無いままだと、公開されている anon キーで
-- PostgREST 越しに読み書きできてしまう。
alter table if exists public.affiliate_click_events enable row level security;

do $$
declare
  target_role text;
begin
  if to_regclass('public.affiliate_click_events') is null then
    return;
  end if;
  foreach target_role in array array['anon', 'authenticated']
  loop
    if to_regrole(target_role) is not null then
      execute format('revoke all on table public.affiliate_click_events from %I', target_role);
    end if;
  end loop;
end $$;
