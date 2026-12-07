-- A member deletes their own account from the app (required by Google Play and the App Store).
--
-- Two steps, because files can only be removed through the Storage API, not from SQL:
-- 1. request_account_deletion() records the request; from then on the member may delete every file
--    of their own folder, even the takes kept as evidence for their growth path.
-- 2. The app deletes those files, then delete_my_account() removes the sign-in account. Everything
--    the member owns follows (profile, answers, progress, takes), and their invitation goes too, so
--    signing in again with the same address no longer gets them in.
-- The last super admin cannot leave: the band would be left without anyone able to invite.

create table public.account_deletions (
    member_id    uuid primary key references public.profiles (id) on delete cascade,
    requested_at timestamptz not null default now()
);
alter table public.account_deletions enable row level security;
revoke all on public.account_deletions from anon, authenticated;

create function public.is_leaving() returns boolean
    language sql stable security definer set search_path = ''
as $$
    select exists (select 1 from public.account_deletions where member_id = auth.uid())
$$;

create function public.request_account_deletion() returns void
    language plpgsql security definer set search_path = ''
as $$
begin
    if not public.is_member() then
        raise exception 'NOT_SIGNED_IN' using errcode = '42501';
    end if;
    if public.is_super_admin()
        and not exists (select 1 from public.profiles where role = 'SUPER_ADMIN' and id <> auth.uid()) then
        raise exception 'LAST_SUPER_ADMIN' using errcode = '42501';
    end if;
    insert into public.account_deletions (member_id) values (auth.uid()) on conflict do nothing;
end;
$$;

create function public.delete_my_account() returns void
    language plpgsql security definer set search_path = ''
as $$
declare
    v_email text;
begin
    if not public.is_leaving() then
        raise exception 'NOT_FOUND' using errcode = 'P0002';
    end if;
    select email into v_email from public.profiles where id = auth.uid();
    delete from public.invitations where email = v_email;
    delete from auth.users where id = auth.uid();
end;
$$;

revoke all on function public.is_leaving() from public;
revoke all on function public.request_account_deletion() from public;
revoke all on function public.delete_my_account() from public;
grant execute on function public.is_leaving() to authenticated;
grant execute on function public.request_account_deletion() to authenticated;
grant execute on function public.delete_my_account() to authenticated;

-- Submitted takes stay frozen, except for a member who is deleting their account.
drop policy "singers delete their voice" on storage.objects;
create policy "singers delete their voice" on storage.objects for delete to authenticated
using (bucket_id = 'audio' and name like 'submissions/' || auth.uid()::text || '/%'
    and (public.is_leaving()
        or not exists (select 1 from public.objective_recording_history h where h.audio_path = storage.objects.name)));
