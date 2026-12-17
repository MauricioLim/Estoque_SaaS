create table fornecedor (
    id                  bigint generated always as identity primary key,
    empresa_id          bigint       not null references empresa (id),
    nome                varchar(150) not null,
    telefone            varchar(20),
    prazo_entrega_dias  integer      check (prazo_entrega_dias between 0 and 365),
    ativo               boolean      not null default true,
    criado_em           timestamptz  not null default now(),
    -- Permite FKs compostas (id, empresa_id): o banco impede referência entre empresas.
    constraint uq_fornecedor_id_empresa unique (id, empresa_id)
);

create index idx_fornecedor_empresa on fornecedor (empresa_id);

create table produto (
    id                       bigint generated always as identity primary key,
    empresa_id               bigint       not null references empresa (id),
    nome                     varchar(150) not null,
    codigo_barras            varchar(50),
    unidade                  varchar(5)   not null default 'UN'
        constraint ck_produto_unidade check (unidade in ('UN', 'KG', 'L')),
    fornecedor_principal_id  bigint,
    ativo                    boolean      not null default true,
    criado_em                timestamptz  not null default now(),
    constraint uq_produto_id_empresa unique (id, empresa_id),
    -- Fornecedor principal precisa ser da mesma empresa do produto.
    constraint fk_produto_fornecedor foreign key (fornecedor_principal_id, empresa_id)
        references fornecedor (id, empresa_id)
);

create index idx_produto_empresa_nome on produto (empresa_id, nome);

-- Código de barras único por empresa entre produtos ativos (inativar libera o código).
create unique index uq_produto_empresa_codigo_ativo
    on produto (empresa_id, codigo_barras)
    where ativo and codigo_barras is not null;
