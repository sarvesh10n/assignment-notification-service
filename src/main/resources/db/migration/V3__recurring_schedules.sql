alter table user_endpoints
    add column if not exists timezone varchar(64);


update user_endpoints
set timezone = 'UTC'
where timezone is null;

create table if not exists segments (
    id bigserial primary key,
    segment_key varchar(200) not null,
    user_id uuid not null,
    created_at timestamptz not null default now(),
    constraint uq_segment_user unique (segment_key, user_id)
);

create index if not exists ix_segments_segment_key_user_id
    on segments(segment_key, user_id);


 create table if not exists campaign_recurring_schedules (
     id bigserial primary key,

     name varchar(200),
     enabled boolean not null default true,

     segment_key varchar(200) not null,

     timezone_mode varchar(32) not null, -- SCHEDULE_TIMEZONE | USER_TIMEZONE
     schedule_timezone varchar(64) not null, -- default/fallback timezone (IANA ID)

     schedule_type varchar(16) not null, -- DAILY | WEEKLY
     time_of_day time not null,
     days_of_week jsonb, -- e.g. ["MONDAY","WEDNESDAY"] for WEEKLY; null for DAILY

     next_run_at timestamptz not null,
     created_at timestamptz not null default now(),
     updated_at timestamptz not null default now()
 );

 create index if not exists ix_campaign_recurring_schedules_due
     on campaign_recurring_schedules(enabled, next_run_at);

 create index if not exists ix_campaign_recurring_schedules_segment_key
     on campaign_recurring_schedules(segment_key);


create table if not exists batch_jobs (
    id bigserial primary key,

    name varchar(200),

    status varchar(32) not null, -- PENDING | RUNNING | COMPLETED | FAILED | CANCELLED

    segment_key varchar(200) not null,
    cap int,

    template_key varchar(200) not null,
    channels jsonb not null, -- ["EMAIL","SMS"]
    priority varchar(30) not null, -- HIGH | NORMAL | LOW
    variables jsonb,

    scheduled_at timestamptz,
    started_at timestamptz,
    completed_at timestamptz,

    last_error text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists ix_batch_jobs_due
    on batch_jobs(status, scheduled_at);

create index if not exists ix_batch_jobs_segment_key
    on batch_jobs(segment_key);