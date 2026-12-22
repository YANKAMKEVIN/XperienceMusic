-- Behaviour checks for the schema. Run after supabase_stubs.sql and the migrations.
\set ON_ERROR_STOP on

-- Fixtures (as the database owner, like the dashboard would).
insert into public.invitations (email, role) values
    ('admin@band.test', 'SUPER_ADMIN'), ('content@band.test', 'CONTENT_ADMIN'), ('member@band.test', 'MEMBER');
insert into auth.users (id, email) values
    ('00000000-0000-0000-0000-00000000000a', 'Admin@band.test'),
    ('00000000-0000-0000-0000-00000000000c', 'content@band.test'),
    ('00000000-0000-0000-0000-00000000000d', 'member@band.test'),
    ('00000000-0000-0000-0000-00000000000e', 'stranger@else.test'),
    ('00000000-0000-0000-0000-00000000000f', 'uninvited@else.test');
update public.profiles set display_name = 'Admin', instrument = 'SINGER', level = 'PRO';
insert into public.songs (id, title, key_tonic) values ('10000000-0000-0000-0000-000000000001', 'À toi la gloire', 2);

do $$ begin
    assert (select count(*) from public.profiles) = 3, 'only invited accounts get a profile';
    assert (select role from public.profiles where email = 'admin@band.test') = 'SUPER_ADMIN', 'email match ignores case';
end $$;

create function pg_temp.act_as(p_user text) returns void language sql as $$
    select set_config('request.jwt.claim.sub', p_user, false)
$$;

set role authenticated;

-- A stranger signs in but sees nothing.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000e');
do $$ begin
    assert (select count(*) from public.songs) = 0, 'stranger cannot read songs';
    assert (select count(*) from public.profiles) = 0, 'stranger cannot read profiles';
end $$;

-- A member reads but cannot write.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    assert (select count(*) from public.songs) = 1, 'member reads songs';
    begin
        perform public.add_recording(gen_random_uuid(), '10000000-0000-0000-0000-000000000001', 'x', current_date, 10, 'p', false);
        assert false, 'member must not add recordings';
    exception when insufficient_privilege then null;
    end;
    begin
        update public.profiles set role = 'SUPER_ADMIN' where id = auth.uid();
        assert false, 'member must not promote themself';
    exception when insufficient_privilege then null;
    end;
    update public.songs set title = 'hacked';
    assert (select title from public.songs) = 'À toi la gloire', 'member updates are filtered out by RLS';
    assert (select themes from public.songs) = '{}', 'song themes start empty';
    update public.songs set themes = array['hacked'];
    assert (select themes from public.songs) = '{}', 'members cannot set song themes';
    insert into public.exercise_progress (exercise_id, status) values ('b-breath', 'SUBMITTED');
    begin
        insert into public.exercise_progress (exercise_id, status) values ('b-scale', 'TO_REWORK');
        assert false, 'only reviewers set TO_REWORK';
    exception when insufficient_privilege then null;
    end;
end $$;

-- A content admin manages recordings within the 3-version rule.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000c');
do $$
declare
    song constant uuid := '10000000-0000-0000-0000-000000000001';
begin
    perform public.add_recording('20000000-0000-0000-0000-000000000001', song, 'A', '2026-01-01', 200, 'a.m4a', false);
    perform public.add_recording('20000000-0000-0000-0000-000000000002', song, 'B', '2026-02-01', 200, 'b.m4a', false);
    perform public.add_recording('20000000-0000-0000-0000-000000000003', song, 'C', '2026-03-01', 200, 'c.m4a', false);
    assert (select id from public.recordings where is_reference) = '20000000-0000-0000-0000-000000000001',
        'first recording becomes the reference';
    begin
        perform public.add_recording(gen_random_uuid(), song, 'D', '2026-04-01', 200, 'd.m4a', false);
        assert false, 'a 4th recording must be refused';
    exception when raise_exception then
        assert sqlerrm = 'RECORDING_LIMIT_REACHED';
    end;

    -- Replacing the reference hands the reference to the new recording.
    perform public.add_recording('20000000-0000-0000-0000-000000000004', song, 'D', '2026-04-01', 200, 'd.m4a', false,
        '20000000-0000-0000-0000-000000000001');
    assert (select count(*) from public.recordings) = 3, 'replace keeps 3 recordings';
    assert (select id from public.recordings where is_reference) = '20000000-0000-0000-0000-000000000004',
        'the replacement becomes the reference';

    perform public.set_reference_recording('20000000-0000-0000-0000-000000000002');
    assert (select id from public.recordings where is_reference) = '20000000-0000-0000-0000-000000000002';

    assert public.delete_recording('20000000-0000-0000-0000-000000000002') = 'b.m4a', 'delete returns the file path';
    assert (select id from public.recordings where is_reference) = '20000000-0000-0000-0000-000000000004',
        'deleting the reference promotes the most recent recording';

    perform public.publish_setlist('2026-10-13', '2026-10-18', '  ', array[song]);
    assert (select count(*) from public.setlist_songs) = 1;
    assert (select message from public.setlists) is null, 'blank messages are stored as null';

    -- Weeks ahead are kept side by side; publishing a Sunday again replaces it.
    perform public.publish_setlist('2026-10-20', '2026-10-25', 'Semaine suivante', array[song]);
    perform public.publish_setlist('2026-10-13', '2026-10-18', 'Corrigée', array[song, song]);
    assert (select count(*) from public.setlists) = 2, 'one setlist per service date';
    assert (select message from public.setlists where service_date = '2026-10-18') = 'Corrigée';
    assert (select count(*) from public.setlist_songs s join public.setlists l on l.id = s.setlist_id
            where l.service_date = '2026-10-18') = 2, 'republishing replaces the songs';
    perform public.delete_setlist('2026-10-25');
    assert (select count(*) from public.setlists) = 1, 'a week can be removed';

    begin
        insert into public.invitations (email) values ('new@band.test');
        assert false, 'content admins cannot invite';
    exception when insufficient_privilege then null;
    end;
end $$;

-- Members cannot remove a week.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    begin
        perform public.delete_setlist('2026-10-18');
        assert false, 'members must not delete setlists';
    exception when insufficient_privilege then null;
    end;
    assert (select count(*) from public.setlists) = 1;
end $$;

-- Members record their own practice days only.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    insert into public.practice_days (day) values ('2026-10-12');
    insert into public.practice_days (day) values ('2026-10-12') on conflict do nothing;
    assert (select count(*) from public.practice_days) = 1, 'one row per day';
    begin
        insert into public.practice_days (member_id, day) values ('00000000-0000-0000-0000-00000000000c', '2026-10-12');
        assert false, 'members cannot record practice for someone else';
    exception when insufficient_privilege then null;
    end;
end $$;

-- Voice submissions: singers send and resend, only the super admin judges.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    insert into public.voice_submissions (song_id, audio_path, duration_seconds)
    values ('10000000-0000-0000-0000-000000000001', 'submissions/00000000-0000-0000-0000-00000000000d/a.wav', 42);
    begin
        update public.voice_submissions set status = 'VALIDATED';
        assert false, 'singers cannot validate themselves';
    exception when insufficient_privilege or check_violation then null;
    end;
    assert (select status from public.voice_submissions) = 'SUBMITTED';
    insert into storage.objects (bucket_id, name) values ('audio', 'submissions/00000000-0000-0000-0000-00000000000d/a.wav');
    begin
        insert into storage.objects (bucket_id, name) values ('audio', 'submissions/00000000-0000-0000-0000-00000000000c/b.wav');
        assert false, 'singers write only their own folder';
    exception when insufficient_privilege then null;
    end;
end $$;

select pg_temp.act_as('00000000-0000-0000-0000-00000000000c');
do $$ begin
    assert (select count(*) from public.voice_submissions) = 0, 'content admins do not see submissions';
    assert (select count(*) from storage.objects where name like 'submissions/%') = 0, 'nor hear them';
end $$;

select pg_temp.act_as('00000000-0000-0000-0000-00000000000a');
do $$ begin
    assert (select count(*) from storage.objects where name like 'submissions/%') = 1, 'the reviewer hears them';
    update public.voice_submissions set status = 'TO_REWORK', feedback = 'Attention au refrain', reviewed_at = now();
    assert (select status from public.voice_submissions) = 'TO_REWORK';
end $$;

-- Planning: members answer for themselves while a month is open; admins open, adjust and validate.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    begin
        insert into public.service_months (month) values ('2026-11-01');
        assert false, 'members cannot open a month';
    exception when insufficient_privilege then null;
    end;
    begin
        insert into public.service_signups (service_date, serves) values ('2026-11-01', true);
        assert false, 'no answers before the month is open';
    exception when insufficient_privilege then null;
    end;
end $$;

select pg_temp.act_as('00000000-0000-0000-0000-00000000000c');
insert into public.service_months (month, answer_by) values ('2026-11-01', '2026-10-25');

select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    insert into public.service_signups (service_date, serves) values ('2026-11-01', true), ('2026-11-06', false);
    update public.service_signups set serves = true where service_date = '2026-11-06';
    begin
        insert into public.service_signups (service_date, serves) values ('2026-11-03', true);
        assert false, 'only Fridays and Sundays are services';
    exception when check_violation then null;
    end;
    begin
        insert into public.service_signups (service_date, member_id, serves)
        values ('2026-11-08', '00000000-0000-0000-0000-00000000000a', true);
        assert false, 'members answer only for themselves';
    exception when insufficient_privilege then null;
    end;
end $$;

select pg_temp.act_as('00000000-0000-0000-0000-00000000000c');
do $$ begin
    insert into public.service_signups (service_date, member_id, serves)
    values ('2026-11-08', '00000000-0000-0000-0000-00000000000a', true);
    update public.service_months set validated_at = now() where month = '2026-11-01';
end $$;

select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    assert (select count(*) from public.service_signups) = 3, 'everyone sees the planning';
    update public.service_signups set serves = false where member_id = auth.uid();
    assert (select count(*) from public.service_signups where member_id = auth.uid() and serves) = 2,
        'a validated month is frozen for members';
end $$;

-- Growth path: members ask to move up and tick objectives; only the super admin answers, and a
-- confirmed request moves the member up.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000a');
update public.profiles set display_name = 'Membre', instrument = 'PIANO', level = 'BEGINNER' where email = 'member@band.test';

select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    begin
        update public.profiles set level = 'PRO' where id = auth.uid();
        assert false, 'members cannot raise their own level';
    exception when insufficient_privilege then null;
    end;
    insert into public.level_requests (target_level) values ('CONFIRMED');
    insert into public.objective_checks (objective_id) values ('piano-c1');
    begin
        update public.level_requests set status = 'VALIDATED';
        assert false, 'members cannot confirm themselves';
    exception when insufficient_privilege or check_violation then null;
    end;
    begin
        update public.objective_checks set status = 'VALIDATED';
        assert false, 'members cannot validate their objectives';
    exception when insufficient_privilege or check_violation then null;
    end;
end $$;

select pg_temp.act_as('00000000-0000-0000-0000-00000000000c');
do $$ begin
    assert (select count(*) from public.level_requests) = 0, 'content admins do not see level requests';
end $$;

select pg_temp.act_as('00000000-0000-0000-0000-00000000000a');
do $$ begin
    update public.objective_checks set status = 'VALIDATED', reviewed_at = now();
    update public.level_requests set status = 'VALIDATED', reviewed_at = now();
    assert (select level from public.profiles where email = 'member@band.test') = 'CONFIRMED', 'a confirmed request moves the member up';
    update public.profiles set level = 'PRO' where email = 'member@band.test';
    update public.profiles set level = 'CONFIRMED' where email = 'member@band.test';
end $$;

-- The super admin invites and changes roles.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000a');
do $$ begin
    insert into public.invitations (email, role) values ('stranger@else.test', 'MEMBER');
    update public.profiles set role = 'CONTENT_ADMIN' where email = 'member@band.test';
    assert (select count(*) from public.profiles) = 4, 'inviting an existing account creates its profile';
    assert (select role from public.profiles where email = 'member@band.test') = 'CONTENT_ADMIN';
    assert (select count(*) from public.exercise_progress) = 1, 'reviewers see every member''s progress';
end $$;

-- Direct table writes must preserve exactly one reference, even outside the RPCs.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000c');
do $$
begin
    begin
        update public.recordings set is_reference = false where is_reference;
        set constraints check_recording_reference immediate;
        assert false, 'direct writes cannot leave a song without a reference';
    exception when check_violation then null;
    end;
    begin
        update public.recordings set song_id = gen_random_uuid();
        assert false, 'recordings cannot be moved to bypass the limit';
    exception when check_violation then null;
    end;
    begin
        insert into storage.objects (bucket_id, name)
        values ('audio', 'submissions/00000000-0000-0000-0000-00000000000d/injected.wav');
        assert false, 'content admins cannot inject personal submissions';
    exception when insufficient_privilege then null;
    end;
    insert into storage.objects (bucket_id, name) values ('audio', 'repertoire-test.wav');
    begin
        update storage.objects
        set name = 'submissions/00000000-0000-0000-0000-00000000000d/renamed.wav'
        where name = 'repertoire-test.wav';
        assert false, 'content admins cannot rename repertoire files into private submissions';
    exception when insufficient_privilege then null;
    end;
end $$;

-- Learning attempts are private, append-only practice records and never validate a skill.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    insert into public.learning_attempts(id, activity_id, version, passed, day)
    values ('30000000-0000-0000-0000-000000000001', 'piano-chords-major', 1, true, current_date);
    insert into public.learning_attempts(id, activity_id, version, passed, day)
    values ('30000000-0000-0000-0000-000000000001', 'piano-chords-major', 1, true, current_date)
    on conflict do nothing;
    assert (select count(*) from public.learning_attempts) = 1, 'sync retries are idempotent';
    begin
        insert into public.learning_attempts(id, member_id, activity_id, version, passed, day)
        values (gen_random_uuid(), '00000000-0000-0000-0000-00000000000a', 'piano-chords-major', 1, true, current_date);
        assert false, 'cannot record another member learning';
    exception when insufficient_privilege then null;
    end;
    begin
        update public.learning_attempts set passed = false;
        assert false, 'learning history is immutable';
    exception when insufficient_privilege then null;
    end;
end $$;
select pg_temp.act_as('00000000-0000-0000-0000-00000000000c');
do $$ begin
    assert (select count(*) from public.learning_attempts) = 0, 'other members cannot read learning history';
end $$;
select pg_temp.act_as('00000000-0000-0000-0000-00000000000f');
do $$ begin
    begin
        insert into public.learning_attempts(id, activity_id, version, passed, day)
        values (gen_random_uuid(), 'piano-chords-major', 1, true, current_date);
        assert false, 'uninvited accounts cannot write learning history';
    exception when insufficient_privilege or foreign_key_violation then null;
    end;
end $$;

-- Objective recordings share the privacy boundary of personal voice submissions.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    insert into public.objective_recordings(objective_id,audio_path,duration_seconds)
    values('piano-c3','submissions/00000000-0000-0000-0000-00000000000d/objectives/test.wav',12);
    assert (select count(*) from public.objective_recording_history)=1, 'submitted take is archived';
    update public.objective_recordings set audio_path='submissions/00000000-0000-0000-0000-00000000000d/objectives/test2.wav' where objective_id='piano-c3';
    assert (select count(*) from public.objective_recording_history)=2, 'replacement keeps earlier take';
    update public.objective_recordings set duration_seconds=13 where objective_id='piano-c3';
    assert (select count(*) from public.objective_recording_history)=2, 'resending the same file is not a new take';
    begin
        insert into public.objective_recordings(objective_id,audio_path,duration_seconds)
        values('bass-p7','submissions/00000000-0000-0000-0000-00000000000d/objectives/bass.wav',20);
        raise exception 'undo' using errcode = 'P0001';
    exception when raise_exception then null; -- accepted, then rolled back
    end;
    begin
        insert into public.objective_recordings(objective_id,audio_path,duration_seconds)
        values('piano-c8','submissions/00000000-0000-0000-0000-00000000000d/objectives/bad.wav',20);
        assert false, 'only programme objectives take recordings';
    exception when check_violation then null;
    end;
    begin
        delete from public.objective_recording_history;
        assert false, 'history is immutable for members';
    exception when insufficient_privilege then null;
    end;
    insert into public.objective_checks(objective_id,status) values('piano-c3','SUBMITTED');
    insert into storage.objects(bucket_id,name) values('audio','submissions/00000000-0000-0000-0000-00000000000d/objectives/test.wav');
    begin
        insert into public.objective_recordings(objective_id,audio_path,duration_seconds)
        values('piano-c4','submissions/00000000-0000-0000-0000-00000000000c/objectives/other.wav',12);
        assert false, 'recording must belong to its member folder';
    exception when check_violation then null;
    end;
end $$;
select pg_temp.act_as('00000000-0000-0000-0000-00000000000c');
do $$ begin
    assert (select count(*) from public.objective_recordings)=0, 'content admins do not read personal evaluations';
    assert (select count(*) from public.objective_recording_history)=0, 'content admins do not read take history';
    begin
        insert into public.objective_recordings(member_id,objective_id,audio_path,duration_seconds)
        values('00000000-0000-0000-0000-00000000000d','piano-c5','submissions/00000000-0000-0000-0000-00000000000d/objectives/injected.wav',12);
        assert false, 'cannot inject another member evaluation';
    exception when insufficient_privilege then null;
    end;
end $$;
select pg_temp.act_as('00000000-0000-0000-0000-00000000000a');
do $$ begin
    assert (select count(*) from public.objective_recordings)=1, 'reviewer can listen';
    update public.objective_checks set status='VALIDATED' where objective_id='piano-c3';
end $$;
select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    begin
        update public.objective_recordings set audio_path='submissions/00000000-0000-0000-0000-00000000000d/objectives/replaced.wav';
        assert false, 'validated evidence cannot be replaced';
    exception when insufficient_privilege then null;
    end;
    delete from storage.objects where name='submissions/00000000-0000-0000-0000-00000000000d/objectives/test.wav';
    assert exists(select 1 from storage.objects where name='submissions/00000000-0000-0000-0000-00000000000d/objectives/test.wav'), 'validated files cannot be deleted by their owner';
end $$;

-- Avatars: each member writes their own, in their own folder; the band sees them all.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    update public.profiles set avatar = 'photo:00000000-0000-0000-0000-00000000000d/me.jpg'
    where id = '00000000-0000-0000-0000-00000000000d';
    assert (select avatar from public.profiles where id = '00000000-0000-0000-0000-00000000000d')
        = 'photo:00000000-0000-0000-0000-00000000000d/me.jpg', 'a member sets their avatar';
    begin
        update public.profiles set avatar = 'selfie.jpg' where id = '00000000-0000-0000-0000-00000000000d';
        assert false, 'an avatar is a preset or a photo';
    exception when check_violation then null;
    end;
    update public.profiles set avatar = 'preset:PIANO_BOY_1' where id = '00000000-0000-0000-0000-00000000000c';
    assert (select avatar from public.profiles where id = '00000000-0000-0000-0000-00000000000c') is null,
        'nor anyone else''s';
    insert into storage.objects (bucket_id, name) values ('avatars', '00000000-0000-0000-0000-00000000000d/me.jpg');
    begin
        insert into storage.objects (bucket_id, name) values ('avatars', '00000000-0000-0000-0000-00000000000c/me.jpg');
        assert false, 'members upload only into their own folder';
    exception when insufficient_privilege then null;
    end;
end $$;
select pg_temp.act_as('00000000-0000-0000-0000-00000000000c');
do $$ begin
    assert (select count(*) from storage.objects where bucket_id = 'avatars') = 1, 'the band sees the photos';
    delete from storage.objects where bucket_id = 'avatars';
    assert (select count(*) from storage.objects where bucket_id = 'avatars') = 1, 'nobody deletes another''s photo';
end $$;
select pg_temp.act_as('00000000-0000-0000-0000-00000000000f');
do $$ begin
    assert (select count(*) from storage.objects where bucket_id = 'avatars') = 0, 'uninvited accounts see no photo';
end $$;

-- Song themes (members cannot set them: see the member checks), written by content admins.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000c');
do $$ begin
    update public.songs set themes = array['adoration', 'louange'] where title = 'À toi la gloire';
    assert (select themes from public.songs where title = 'À toi la gloire') = array['adoration', 'louange'],
        'content admins set themes';
    begin
        update public.songs set themes = array[null] where title = 'À toi la gloire';
        assert false, 'a theme cannot be null';
    exception when check_violation then null;
    end;
end $$;

reset role;

-- Deleting one's own account.
insert into storage.objects (bucket_id, name) values
    ('audio', 'submissions/00000000-0000-0000-0000-00000000000d/objectives/kept.m4a');
insert into public.objective_recording_history (audio_path, member_id, objective_id, duration_seconds, submitted_at)
values ('submissions/00000000-0000-0000-0000-00000000000d/objectives/kept.m4a',
        '00000000-0000-0000-0000-00000000000d', 'b-breath', 10, now());
set role authenticated;

select pg_temp.act_as('00000000-0000-0000-0000-00000000000a');
do $$ begin
    begin
        perform public.request_account_deletion();
        assert false, 'the last super admin cannot leave';
    exception when insufficient_privilege then
        assert sqlerrm = 'LAST_SUPER_ADMIN', 'the refusal says why';
    end;
end $$;

select pg_temp.act_as('00000000-0000-0000-0000-00000000000d');
do $$ begin
    begin
        perform public.delete_my_account();
        assert false, 'an account is only deleted once asked for';
    exception when no_data_found then null;
    end;
    delete from storage.objects where name like 'submissions/00000000-0000-0000-0000-00000000000d/%';
    assert exists (select 1 from storage.objects where name like 'submissions/00000000-0000-0000-0000-00000000000d/objectives/kept.m4a'),
        'a kept take stays frozen while the member stays';

    perform public.request_account_deletion();
    perform public.request_account_deletion();
    assert public.is_leaving(), 'the request is recorded, twice is fine';
    delete from storage.objects where name like 'submissions/00000000-0000-0000-0000-00000000000d/%';
    assert (select count(*) from storage.objects where name like 'submissions/00000000-0000-0000-0000-00000000000d/%') = 0,
        'a leaving member deletes all their takes';
    perform public.delete_my_account();
end $$;

reset role;
do $$ begin
    assert not exists (select 1 from auth.users where id = '00000000-0000-0000-0000-00000000000d'), 'the sign-in account is gone';
    assert not exists (select 1 from public.profiles where id = '00000000-0000-0000-0000-00000000000d'), 'the profile follows';
    assert not exists (select 1 from public.invitations where email = 'member@band.test'), 'so does the invitation';
    assert not exists (select 1 from public.objective_recording_history
        where member_id = '00000000-0000-0000-0000-00000000000d'), 'and the take history';
    assert not exists (select 1 from public.account_deletions), 'nothing of the request is left';
    assert exists (select 1 from public.profiles where id = '00000000-0000-0000-0000-00000000000a'), 'others stay';
end $$;

-- Keep-alive: a visitor who is not signed in can call it, and still reads nothing.
set role anon;
do $$ begin
    assert public.keepalive() is not null, 'the keep-alive answers without a session';
    begin
        perform 1 from public.songs limit 1;
        assert false, 'a visitor who is not signed in reads no song';
    exception when insufficient_privilege then null;
    end;
end $$;
reset role;
-- Push tokens: a member registers a phone, nobody reads the table, and a token follows its latest owner.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000a');
set role authenticated;
do $$ begin
    perform public.register_push_token('token-of-the-admin-phone-0000000001', 'android');
    begin
        perform 1 from public.push_tokens limit 1;
        assert false, 'a member cannot read the token table';
    exception when insufficient_privilege then null;
    end;
    begin
        perform public.register_push_token('x', 'android');
        assert false, 'a token that is too short is refused';
    exception when check_violation then null;
    end;
    begin
        perform public.register_push_token('token-of-the-admin-phone-0000000001', 'windows');
        assert false, 'an unknown platform is refused';
    exception when check_violation then null;
    end;
end $$;
reset role;
do $$ begin
    assert (select member_id from public.push_tokens where token = 'token-of-the-admin-phone-0000000001')
        = '00000000-0000-0000-0000-00000000000a', 'the token belongs to the admin';
end $$;

select pg_temp.act_as('00000000-0000-0000-0000-00000000000c');
set role authenticated;
do $$ begin
    -- Forgetting someone else's token does nothing.
    perform public.forget_push_token('token-of-the-admin-phone-0000000001');
end $$;
reset role;
do $$ begin
    assert (select member_id from public.push_tokens where token = 'token-of-the-admin-phone-0000000001')
        = '00000000-0000-0000-0000-00000000000a', 'another member cannot forget the admin''s token';
end $$;
set role authenticated;
do $$ begin
    -- Same phone, another member signs in: the token moves.
    perform public.register_push_token('token-of-the-admin-phone-0000000001', 'android');
end $$;
reset role;
do $$ begin
    assert (select member_id from public.push_tokens where token = 'token-of-the-admin-phone-0000000001')
        = '00000000-0000-0000-0000-00000000000c', 'the token follows the member who signed in last';
end $$;

select pg_temp.act_as('00000000-0000-0000-0000-00000000000a');
set role authenticated;
do $$ begin
    perform public.forget_push_token('token-of-the-admin-phone-0000000001');
end $$;
reset role;
do $$ begin
    assert exists (select 1 from public.push_tokens), 'the admin cannot delete the other member''s token';
end $$;

select pg_temp.act_as('00000000-0000-0000-0000-00000000000c');
set role authenticated;
do $$ begin
    perform public.forget_push_token('token-of-the-admin-phone-0000000001');
end $$;
reset role;
do $$ begin
    assert not exists (select 1 from public.push_tokens), 'a member forgets their own token';
end $$;

-- An account that was never invited has no profile and cannot register a phone.
select pg_temp.act_as('00000000-0000-0000-0000-00000000000f');
set role authenticated;
do $$ begin
    begin
        perform public.register_push_token('token-of-an-uninvited-phone-0000001', 'android');
        assert false, 'an uninvited account cannot register a token';
    exception when insufficient_privilege then null;
    end;
end $$;
reset role;

-- The log of announced setlists is the server's alone.
select pg_temp.act_as('00000000-0000-0000-0000-000000000001');
set role authenticated;
do $$ begin
    begin
        perform 1 from public.push_sent;
        assert false, 'a member cannot read the announcement log';
    exception when insufficient_privilege then null;
    end;
end $$;
reset role;

\echo 'ALL RLS CHECKS PASSED'
