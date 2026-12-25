-- X-DROP: status views, status reactions, audio status uploads and cleanup RPC permissions.
-- Applied to the connected Supabase project on 2026-12-25.

create table if not exists public.xdrop_status_views (
  status_id uuid not null references public.xdrop_statuses(id) on delete cascade,
  viewer_id uuid not null references auth.users(id) on delete cascade,
  viewed_at timestamptz not null default now(),
  primary key (status_id, viewer_id)
);
create index if not exists xdrop_status_views_viewer_idx
  on public.xdrop_status_views(viewer_id, viewed_at desc);
alter table public.xdrop_status_views enable row level security;

drop policy if exists "Status owners can view viewers" on public.xdrop_status_views;
create policy "Status owners can view viewers"
  on public.xdrop_status_views for select to authenticated
  using (exists (
    select 1 from public.xdrop_statuses s
    where s.id = status_id and s.user_id = auth.uid()
  ));

drop policy if exists "Users can record own status views" on public.xdrop_status_views;
create policy "Users can record own status views"
  on public.xdrop_status_views for insert to authenticated
  with check (
    viewer_id = auth.uid()
    and exists (
      select 1 from public.xdrop_statuses s
      where s.id = status_id and s.user_id <> auth.uid() and s.expires_at > now()
    )
  );

drop policy if exists "Users can update own status views" on public.xdrop_status_views;
create policy "Users can update own status views"
  on public.xdrop_status_views for update to authenticated
  using (viewer_id = auth.uid())
  with check (viewer_id = auth.uid());

create table if not exists public.xdrop_status_reactions (
  id uuid primary key default gen_random_uuid(),
  status_id uuid not null references public.xdrop_statuses(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  emoji text not null check (char_length(emoji) between 1 and 16),
  created_at timestamptz not null default now(),
  unique (status_id, user_id)
);
create index if not exists xdrop_status_reactions_status_idx
  on public.xdrop_status_reactions(status_id, created_at desc);
alter table public.xdrop_status_reactions enable row level security;

drop policy if exists "Status viewers can read reactions" on public.xdrop_status_reactions;
create policy "Status viewers can read reactions"
  on public.xdrop_status_reactions for select to authenticated
  using (exists (
    select 1 from public.xdrop_statuses s
    where s.id = status_id and s.expires_at > now()
  ));

drop policy if exists "Users can react to active statuses" on public.xdrop_status_reactions;
create policy "Users can react to active statuses"
  on public.xdrop_status_reactions for insert to authenticated
  with check (
    user_id = auth.uid()
    and exists (
      select 1 from public.xdrop_statuses s
      where s.id = status_id and s.user_id <> auth.uid() and s.expires_at > now()
    )
  );

drop policy if exists "Users can remove own status reactions" on public.xdrop_status_reactions;
create policy "Users can remove own status reactions"
  on public.xdrop_status_reactions for delete to authenticated
  using (user_id = auth.uid());

revoke execute on function public.xdrop_cleanup_expired_messages(uuid) from anon;
grant execute on function public.xdrop_cleanup_expired_messages(uuid) to authenticated;

update storage.buckets
set allowed_mime_types = array(
  select distinct x
  from unnest(coalesce(allowed_mime_types, array[]::text[]) || array[
    'audio/webm','audio/ogg','audio/mpeg','audio/mp4','audio/wav'
  ]) as x
)
where id='xdrop-status';
