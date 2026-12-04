-- Keep-alive: Supabase's free plan pauses a project after about a week without activity. A scheduled
-- job (.github/workflows/supabase-keepalive.yml) calls this function with the publishable key so the
-- database answers a real query even when nobody opens the app (holidays). It reads no table and
-- reveals nothing: it is the only thing a visitor who is not signed in can call.

create function public.keepalive() returns timestamptz
    language sql stable
    set search_path = ''
as $$ select now() $$;

revoke all on function public.keepalive() from public;
grant execute on function public.keepalive() to anon, authenticated;
