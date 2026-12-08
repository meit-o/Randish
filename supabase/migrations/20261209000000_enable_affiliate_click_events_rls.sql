-- affiliate_click_events に RLS を有効化する。
--
-- 2026-12-08 の Supabase セキュリティ警告（Randish-dev、06 Dec 2026 時点）で
-- RLS 未有効のテーブルが Critical として指摘された。
-- リポジトリ全体を確認したところ、RLS の設定がどこにも書かれていないテーブルは
-- affiliate_click_events だけだった（12/1 マージの予約アフィリエイト PR #16 で追加）。
--
-- 書き込みは Spring Boot サーバー経由（JDBC・信頼できる DB ロール）のみで、
-- アプリから Supabase の anon / authenticated キーで直接読むことはない。
-- そのため他のバックエンド専用テーブルと同じく、RLS 有効＋ anon / authenticated
-- への権限剥奪でサーバー専用にする。既存データには触れない。
-- このテーブルに user_id やメールアドレスなどの個人情報はない。
--
-- 適用方法: Supabase ダッシュボード → SQL Editor にこのファイルの内容を貼って実行する。
-- （supabase db push が使える環境なら、そちらでもよい）

ALTER TABLE IF EXISTS public.affiliate_click_events ENABLE ROW LEVEL SECURITY;

DO $$
BEGIN
  IF to_regclass('public.affiliate_click_events') IS NULL THEN
    RAISE NOTICE 'public.affiliate_click_events does not exist, skipping.';
    RETURN;
  END IF;

  IF to_regrole('anon') IS NOT NULL THEN
    EXECUTE 'REVOKE ALL ON TABLE public.affiliate_click_events FROM anon';
  END IF;

  IF to_regrole('authenticated') IS NOT NULL THEN
    EXECUTE 'REVOKE ALL ON TABLE public.affiliate_click_events FROM authenticated';
  END IF;
END $$;
