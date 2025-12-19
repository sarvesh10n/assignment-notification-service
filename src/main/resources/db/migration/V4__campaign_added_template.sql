-- V__add_template_key_to_campaign_recurring_schedules.sql
ALTER TABLE campaign_recurring_schedules
  ADD COLUMN template_key VARCHAR(200) NULL;

CREATE INDEX IF NOT EXISTS idx_campaign_recurring_schedules_template_key
  ON campaign_recurring_schedules(template_key);

  update campaign_recurring_schedules set template_key='WELCOME';


-- V__add_user_attributes.sql
CREATE TABLE IF NOT EXISTS user_attributes (
  user_id UUID NOT NULL,
  attr_key VARCHAR(200) NOT NULL,
  attr_value TEXT NULL,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (user_id, attr_key)
);

CREATE INDEX IF NOT EXISTS idx_user_attributes_user_id
  ON user_attributes(user_id);

ALTER TABLE campaign_recurring_schedules
   ADD COLUMN variables_json JSONB NULL;

 ALTER TABLE batch_jobs
   ADD COLUMN variables_json JSONB NULL;

ALTER TABLE batch_jobs
  DROP COLUMN IF EXISTS channels;

ALTER TABLE batch_jobs
  DROP COLUMN IF EXISTS variables;
