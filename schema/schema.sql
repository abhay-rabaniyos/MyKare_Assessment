create database if not exists mycare_assessment;
use mycare_assessment;

create table if not exists users (
    id bigint primary key auto_increment,
    full_name varchar(255) not null,
    email varchar(255) not null unique,
    password_hash varchar(255) not null,
    role varchar(40) not null,
    created_at timestamp not null
);

create table if not exists appointments (
    id bigint primary key auto_increment,
    user_id bigint not null,
    doctor_id bigint not null,
    slot_start datetime(6) not null,
    slot_end datetime(6) not null,
    status varchar(40) not null,
    processing_status varchar(40) not null,
    created_at timestamp not null,
    updated_at timestamp not null,
    constraint fk_appointments_user foreign key (user_id) references users (id),
    constraint uk_doctor_slot_status unique (doctor_id, slot_start, slot_end, status)
);

create index idx_appointments_user_slot on appointments (user_id, slot_start);
create index idx_appointments_doctor_slot on appointments (doctor_id, slot_start);

create table if not exists appointment_logs (
    id bigint primary key auto_increment,
    appointment_id bigint not null,
    action varchar(80) not null,
    message varchar(500) not null,
    created_at timestamp not null,
    constraint fk_logs_appointment foreign key (appointment_id) references appointments (id)
);
