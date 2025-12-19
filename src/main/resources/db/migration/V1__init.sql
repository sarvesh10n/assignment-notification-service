-- Templates are per (template_key, channel) to support channel-specific variables/content
create table notification_templates (
  id bigserial primary key,
  template_key varchar(200) not null,
  channel varchar(50) not null,
  is_active boolean not null default true,

  subject_template text null,
  title_template text null,
  body_template text not null,

  required_variables jsonb null,

  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),

  constraint uq_template_key_channel unique (template_key)
);

create table user_endpoints (
  id bigserial primary key,
  user_id uuid not null,
  channel varchar(50) not null,
  destination varchar(500) not null,
  is_enabled boolean not null default true,

  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),

  constraint uq_user_channel unique (user_id, channel)
);

create table notifications (
  id uuid primary key,
  user_id uuid not null,
  template_key varchar(200) not null,
  variables jsonb null,
  priority varchar(30) not null,
  scheduled_at timestamptz null,
  created_at timestamptz not null default now()
);

create table notification_deliveries (
  id uuid primary key,
  notification_id uuid not null references notifications(id),
  channel varchar(50) not null,
  destination varchar(500) not null,

  status varchar(30) not null,
  attempt_count int not null default 0,
  next_attempt_at timestamptz not null default now(),
  locked_until timestamptz null,

  last_error text null,
  sent_at timestamptz null,

  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),

  constraint uq_notification_channel unique (notification_id, channel)
);

create index idx_deliveries_pickup
  on notification_deliveries (status, next_attempt_at);

create index idx_deliveries_lock
  on notification_deliveries (locked_until);
