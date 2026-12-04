create table if not exists saga_outbox (
    id uuid primary key,
    seq bigint generated always as identity,
    order_id bigint not null,
    payload text not null,
    sent_at timestamptz
);
create index if not exists saga_outbox_pending_idx on saga_outbox (order_id, seq) where sent_at is null;
create table if not exists saga_inbox (
    id uuid primary key,
    handled_at timestamptz not null default now()
);
