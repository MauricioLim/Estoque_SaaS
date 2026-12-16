create table empresa (
                         id         bigint generated always as identity primary key,
                         nome       varchar(150) not null,
                         criado_em  timestamptz  not null default now()
);

create table usuario (
                         id          bigint generated always as identity primary key,
                         empresa_id  bigint       not null references empresa (id),
                         nome        varchar(150) not null,
                         email       varchar(254) not null unique,
                         senha_hash  varchar(100) not null,
                         criado_em   timestamptz  not null default now()
);

create index idx_usuario_empresa on usuario (empresa_id);