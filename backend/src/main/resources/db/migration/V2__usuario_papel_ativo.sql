alter table usuario
    add column papel varchar(20) not null default 'DONO'
        constraint ck_usuario_papel check (papel in ('DONO', 'FUNCIONARIO')),
    add column ativo boolean not null default true;
