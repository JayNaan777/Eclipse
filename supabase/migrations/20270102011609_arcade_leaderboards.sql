-- The leaderboards of the arcade. The tables are out of reach for the web; the mod only calls public.arcade and public.arcade_leave.
create schema if not exists arcade;
revoke all on schema arcade from public, anon, authenticated;

-- What can be sent, and the most that can be true. A new board only needs a new row.
create table arcade.boards (
    id text primary key,
    most double precision not null
);

create table arcade.players (
    id uuid primary key,
    name text not null check (name ~ '^\w{1,16}$'),
    secret bytea not null,
    -- Set this to true by hand to take a cheater off every board.
    hidden boolean not null default false
);

create table arcade.scores (
    board text not null references arcade.boards on delete cascade,
    player uuid not null references arcade.players on delete cascade,
    score double precision not null check (score > 0),
    at timestamptz not null default now(),
    primary key (board, player)
);
create index scores_best on arcade.scores (board, score desc, at);
create index scores_player on arcade.scores (player);

alter table arcade.boards enable row level security;
alter table arcade.players enable row level security;
alter table arcade.scores enable row level security;

insert into arcade.boards (id, most) values
    ('miner.all', 1e200), ('miner.done', 100), ('miner.rebirths', 100), ('miner.guards', 1e7),
    ('dungeon.deepest', 1e6), ('dungeon.level', 1e6), ('dungeon.done', 100),
    ('rock.longest', 1e11), ('phantom.best', 1e6), ('snake.best', 280), ('merge.best', 4e6), ('blocks.best', 1e9), ('chips.most', 1e15),
    ('win.slots', 1e15), ('win.blackjack', 1e15), ('win.poker', 1e15), ('win.roulette', 1e15), ('win.higher', 1e15), ('win.mines', 1e15), ('win.rocket', 1e15);

-- Everything in one request: takes your scores, if they are yours, and gives back all boards with your place on each.
create function public.arcade(player uuid default null, secret text default null, scores jsonb default '{}')
returns jsonb language plpgsql security definer set search_path = '' as $$
#variable_conflict use_column
declare
    me uuid;
begin
    select p.id into me from arcade.players p where p.id = arcade.player and p.secret = sha256(convert_to(arcade.secret, 'UTF8'));
    if me is not null and jsonb_typeof(scores) = 'object' then
        insert into arcade.scores as old (board, player, score)
        select b.id, me, (sent.value #>> '{}')::double precision
        from jsonb_each(scores) sent join arcade.boards b on b.id = sent.key
        where case when jsonb_typeof(sent.value) = 'number' then (sent.value #>> '{}')::numeric > 0.000001 and (sent.value #>> '{}')::numeric <= b.most::numeric else false end
        on conflict (board, player) do update set score = excluded.score, at = now() where excluded.score > old.score;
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

-- Takes everything about a player away again.
create function public.arcade_leave(player uuid, secret text)
returns void language sql security definer set search_path = '' as $$
    delete from arcade.players p where p.id = arcade_leave.player and p.secret = sha256(convert_to(arcade_leave.secret, 'UTF8'));
$$;

-- Only for the function arcade-join, which asked Mojang who it is.
create function public.arcade_join(player uuid, name text, secret text)
returns void language sql security definer set search_path = '' as $$
    insert into arcade.players as old (id, name, secret) values (arcade_join.player, arcade_join.name, sha256(convert_to(arcade_join.secret, 'UTF8')))
    on conflict (id) do update set name = excluded.name, secret = excluded.secret;
$$;

revoke all on function public.arcade(uuid, text, jsonb), public.arcade_leave(uuid, text), public.arcade_join(uuid, text, text) from public, anon, authenticated;
grant execute on function public.arcade(uuid, text, jsonb), public.arcade_leave(uuid, text) to anon, authenticated;
grant execute on function public.arcade_join(uuid, text, text) to service_role;
