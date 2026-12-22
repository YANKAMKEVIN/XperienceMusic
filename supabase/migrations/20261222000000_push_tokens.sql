-- Notifications push : l'identifiant que Firebase donne à chaque téléphone, rattaché au membre connecté.
-- L'app l'enregistre par register_push_token et l'oublie à la déconnexion par forget_push_token ;
-- seul le serveur (rôle service_role, fonction d'envoi) lit la table. Un identifiant n'appartient qu'à un
-- membre à la fois : si un autre membre se connecte sur le même téléphone, il passe à lui.

create table public.push_tokens (
    token      text primary key check (length(token) between 20 and 4096),
    member_id  uuid not null references auth.users (id) on delete cascade,
    platform   text not null check (platform in ('android', 'ios')),
    updated_at timestamptz not null default now()
);
create index push_tokens_member on public.push_tokens (member_id);

alter table public.push_tokens enable row level security;
revoke all on table public.push_tokens from anon, authenticated;

create or replace function public.register_push_token(p_token text, p_platform text) returns void
    language plpgsql volatile security definer
    set search_path = ''
as $$
begin
    if auth.uid() is null or not exists (select 1 from public.profiles where id = auth.uid()) then
        raise exception 'FORBIDDEN' using errcode = '42501';
    end if;
    insert into public.push_tokens as t (token, member_id, platform)
    values (p_token, auth.uid(), p_platform)
    on conflict (token) do update
        set member_id = auth.uid(), platform = excluded.platform, updated_at = now();
end
$$;

create or replace function public.forget_push_token(p_token text) returns void
    language sql volatile security definer
    set search_path = ''
as $$
    delete from public.push_tokens where token = p_token and member_id = auth.uid();
$$;

revoke all on function public.register_push_token(text, text) from public;
revoke all on function public.forget_push_token(text) from public;
grant execute on function public.register_push_token(text, text) to authenticated;
grant execute on function public.forget_push_token(text) to authenticated;
