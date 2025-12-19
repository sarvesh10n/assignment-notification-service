insert into notification_templates
(template_key, channel, is_active, subject_template, title_template, body_template, required_variables)
values
('WELCOME_EMAIL', 'EMAIL', true, 'Welcome, {{name}}', null, 'Hi {{name}}, thanks for joining! ', '["name"]'),
('WELCOME_SMS', 'SMS',   true, null, null, 'Hi {{name}}! Thanks for joining', '["name"]'),
('WELCOME_PUSH', 'PUSH',  true, null, null,'Welcome {{name}}', '["name"]');

insert into user_endpoints (user_id, channel, destination, is_enabled)
values
('00000000-0000-0000-0000-000000000001', 'EMAIL', 'dummy@gmail.com', true),
('00000000-0000-0000-0000-000000000001', 'SMS',   '+919878098990', true),
('00000000-0000-0000-0000-000000000001', 'PUSH',  'abcd-dfdf-gvcfg-fgfgf', true);

insert into user_endpoints (user_id, channel, destination, is_enabled)
values
('00000000-0000-0000-0000-000000000002', 'EMAIL', 'dummy2@gmail.com', true),
('00000000-0000-0000-0000-000000000002', 'SMS',   '+919878098992', true),
('00000000-0000-0000-0000-000000000002', 'PUSH',  '2bcd-dfdf-gvcfg-fgfgf', true);


WITH users(user_id) AS (
  VALUES
    ('00000000-0000-0000-0000-000000000001'::uuid),
    ('00000000-0000-0000-0000-000000000002'::uuid)
)
INSERT INTO segments (segment_key, user_id, created_at)
SELECT 'segment_demo', u.user_id, now()
FROM users u
ON CONFLICT (segment_key, user_id) DO NOTHING;

INSERT INTO user_attributes (user_id, attr_key, attr_value, updated_at)
VALUES
  ('00000000-0000-0000-0000-000000000001'::uuid, 'name', 'Alice', now()),
  ('00000000-0000-0000-0000-000000000002'::uuid, 'name',  'Smith', now());


INSERT INTO batch_jobs (
  name,
  status,
  segment_key,
  cap,
  template_key,
  priority,
  variables_json,
  scheduled_at,
  started_at,
  completed_at,
  last_error,
  created_at,
  updated_at
)
VALUES (
  'Demo Batch Job (no cap)',
  'PENDING',
  'segment_demo',
  NULL,
  'WELCOME_SMS',
  'NORMAL',
  '["name"]'::jsonb,
  now(),
  NULL,
  NULL,
  NULL,
  now(),
  now()
);
INSERT INTO campaign_recurring_schedules (
  name,
  enabled,
  segment_key,
  template_key,
  timezone_mode,
  schedule_timezone,
  schedule_type,
  time_of_day,
  days_of_week,
  next_run_at,
  created_at,
  updated_at
)
VALUES (
  'Demo Weekly',
  true,
  'segment_demo',
  'WELCOME_EMAIL',
  'SCHEDULE_TIMEZONE',
  'UTC',
  'WEEKLY',
  '10:30:00'::time,
  '["MONDAY","WEDNESDAY"]'::jsonb,
  now(),
  now(),
  now()
);



