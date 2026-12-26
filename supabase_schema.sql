-- Run this SQL in your Supabase project's SQL Editor to back Vora with live Postgres & RLS.

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null,
  username text unique not null,
  email text,
  bio_description text default '',
  bio_details text default '',
  website text default '',
  location text default '',
  status_text text default '',
  is_verified boolean default false,
  following_count integer default 0,
  followers_count integer default 0,
  likes_count integer default 0,
  balance numeric(12,3) default 0.000,
  earned_total numeric(12,3) default 0.000,
  sales_total numeric(12,3) default 0.000,
  updated_at timestamptz default now()
);

create table if not exists public.posts (
  id uuid primary key default gen_random_uuid(),
  author_id uuid references auth.users(id) on delete cascade,
  author_name text not null,
  author_username text not null,
  author_verified boolean default false,
  description text not null,
  audio_label text default 'Original audio',
  media_url text,
  kind text not null default 'post' check (kind in ('post','short')),
  privacy text not null default 'anyone' check (privacy in ('anyone','friends','followed','subscribed')),
  category text default 'Category 1',
  collab_tags text[] default '{}',
  likes_count integer default 0,
  comments_count integer default 0,
  bookmarks_count integer default 0,
  shares_count integer default 0,
  reposts_count integer default 0,
  created_at timestamptz default now()
);

create table if not exists public.comments (
  id uuid primary key default gen_random_uuid(),
  post_id uuid references public.posts(id) on delete cascade,
  author_id uuid references auth.users(id) on delete cascade,
  author_name text not null,
  author_username text not null,
  body text not null,
  created_at timestamptz default now()
);

create table if not exists public.collab_invites (
  id uuid primary key default gen_random_uuid(),
  post_id uuid references public.posts(id) on delete cascade,
  from_user_id uuid references auth.users(id) on delete cascade,
  from_username text not null,
  to_username text not null,
  status text not null default 'pending' check (status in ('pending','accepted','declined')),
  created_at timestamptz default now()
);

create table if not exists public.blocked_users (
  blocker_id uuid references auth.users(id) on delete cascade,
  blocked_user_id text not null,
  created_at timestamptz default now(),
  primary key (blocker_id, blocked_user_id)
);

create table if not exists public.transactions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid references auth.users(id) on delete cascade,
  type text not null check (type in ('add_funds','redeem','withdraw','earned','sale')),
  title text not null,
  amount numeric(12,3) not null,
  created_at timestamptz default now()
);

alter table public.profiles enable row level security;
alter table public.posts enable row level security;
alter table public.comments enable row level security;
alter table public.collab_invites enable row level security;
alter table public.blocked_users enable row level security;
alter table public.transactions enable row level security;

create policy "Public profiles readable" on public.profiles for select using (true);
create policy "Users manage own profile" on public.profiles for all using (auth.uid() = id);

create policy "Public posts readable" on public.posts for select using (
  privacy = 'anyone' or auth.uid() = author_id
);
create policy "Authenticated insert own posts" on public.posts for insert with check (auth.uid() = author_id);
create policy "Users update own posts" on public.posts for update using (auth.uid() = author_id);

create policy "Comments readable" on public.comments for select using (true);
create policy "Authenticated comment" on public.comments for insert with check (auth.uid() = author_id);

create policy "Collab invites readable by sender or target" on public.collab_invites for select using (auth.uid() = from_user_id);
create policy "Blocked users private" on public.blocked_users for all using (auth.uid() = blocker_id);
create policy "Transactions private" on public.transactions for all using (auth.uid() = user_id);
