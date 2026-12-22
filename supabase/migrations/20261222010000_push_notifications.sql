-- Envoi des notifications : quand un programme (setlist) est publié, la base appelle la fonction
-- send-push (supabase/functions/send-push). La fonction ne fait pas confiance à l'appel : elle relit
-- elle-même le dernier programme, et l'annonce une seule fois grâce à push_sent.

create table public.push_sent (
    setlist_id   uuid        not null references public.setlists (id) on delete cascade,
    published_at timestamptz not null,
    sent_at      timestamptz not null default now(),
    primary key (setlist_id, published_at)
);
alter table public.push_sent enable row level security;
revoke all on table public.push_sent from anon, authenticated;

create or replace function public.announce_setlist() returns trigger
    language plpgsql volatile security definer
    set search_path = ''
as $$
begin
    -- pg_net est fourni par Supabase ; sur une base ordinaire (tests) il n'y a rien à appeler.
    if to_regnamespace('net') is not null then
        perform net.http_post(
            url := 'https://vecikpsgnkrwyxyapvfo.supabase.co/functions/v1/send-push',
            headers := '{"Content-Type": "application/json"}'::jsonb,
            body := '{}'::jsonb
        );
    end if;
    return null;
end
$$;
revoke all on function public.announce_setlist() from public;

create trigger setlists_announce
    after insert or update of published_at on public.setlists
    for each row execute function public.announce_setlist();
