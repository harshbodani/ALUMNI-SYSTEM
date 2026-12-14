-- accounts that already exist are treated as confirmed
alter table users add column email_verified boolean default true not null;
alter table users alter column email_verified set default false;
alter table users add column session_version integer default 0 not null;

create table account_tokens (
  token_hash varchar(64) primary key,
  user_id bigint not null references users(id) on delete cascade,
  purpose varchar(20) not null,
  expires_at timestamp not null
);
