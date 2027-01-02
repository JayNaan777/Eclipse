-- For the owner, who looks at the scores in the dashboard: each score has the name of the player, and one changed by hand stays as it is.
alter table arcade.scores add column name text, add column locked boolean not null default false;
update arcade.scores s set name = p.name from arcade.players p where p.id = s.player;
alter table arcade.scores alter column name set not null;

-- The name follows the one in players by itself.
alter table arcade.players add constraint players_id_name unique (id, name);
alter table arcade.scores drop constraint scores_player_fkey;
alter table arcade.scores add constraint scores_player_fkey foreign key (player, name) references arcade.players (id, name) on update cascade on delete cascade;

-- The mod always changes the time along with the score, a hand does not.
create function arcade.hold() returns trigger language plpgsql set search_path = '' as $$
begin
    new.locked := true;
    return new;
end $$;
revoke all on function arcade.hold() from public, anon, authenticated;
create trigger hold before update on arcade.scores for each row when (new.score <> old.score and new.at = old.at) execute function arcade.hold();

comment on column arcade.scores.locked is 'The mod leaves this score alone. Set by itself when you change the score by hand.';
comment on column arcade.players.hidden is 'Takes the player off every board.';

-- As before, but with the name, and not for locked scores.
create or replace function public.arcade(player uuid default null, secret text default null, scores jsonb default '{}')
returns jsonb language plpgsql security definer set search_path = '' as $$
#variable_conflict use_column
declare
    me uuid;
    called text;
begin
    select p.id, p.name into me, called from arcade.players p where p.id = arcade.player and p.secret = sha256(convert_to(arcade.secret, 'UTF8'));
    if me is not null and jsonb_typeof(scores) = 'object' then
        insert into arcade.scores as old (board, player, name, score)
        select b.id, me, called, (sent.value #>> '{}')::double precision
        from jsonb_each(scores) sent join arcade.boards b on b.id = sent.key
        where case when jsonb_typeof(sent.value) = 'number' then (sent.value #>> '{}')::numeric > 0.000001 and (sent.value #>> '{}')::numeric <= b.most::numeric else false end
        on conflict (board, player) do update set score = excluded.score, at = now() where excluded.score > old.score and not old.locked;
    end if;
    return jsonb_build_object('known', me is not null, 'boards', (
        select coalesce(jsonb_object_agg(b.id, jsonb_build_object(
            'top', (select jsonb_agg(jsonb_build_array(best.name, best.score) order by best.score desc, best.at)
                    from (select p.name, s.score, s.at from arcade.scores s join arcade.players p on p.id = s.player
                          where s.board = b.id and not p.hidden order by s.score desc, s.at limit 10) best),
            'players', (select count(*) from arcade.scores s join arcade.players p on p.id = s.player where s.board = b.id and not p.hidden),
            'rank', (select 1 + (select count(*) from arcade.scores s join arcade.players p on p.id = s.player
                                 where s.board = b.id and not p.hidden and (s.score > mine.score or s.score = mine.score and s.at < mine.at))
                     from arcade.scores mine where mine.board = b.id and mine.player = me)
        )), '{}')
        from arcade.boards b where exists (select from arcade.scores s where s.board = b.id)));
end $$;
