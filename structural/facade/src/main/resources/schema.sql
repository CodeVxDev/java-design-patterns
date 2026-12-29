create table stock (item varchar(64) primary key, available int not null);
create table invoices (cart_id varchar(64) primary key, amount bigint not null);
insert into stock (item, available) values ('book', 3);
