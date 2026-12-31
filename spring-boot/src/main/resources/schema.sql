create table orders (id bigint primary key, status varchar(16) not null);
insert into orders (id, status) values (1, 'PAID');
insert into orders (id, status) values (7, 'LOST'); -- a status the Status enum doesn't have
