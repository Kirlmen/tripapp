create table public.authorities
(
    id        integer     not null
        primary key,
    role_name varchar(50) not null
        unique
);

alter table public.authorities
    owner to tripapp;

create table public.city_images
(
    id                  serial
        primary key,
    city_name           varchar(255)                                       not null,
    country_code        varchar(2)                                         not null,
    is_capital          boolean                  default false             not null,
    is_top_destination  boolean                  default false             not null,
    image_thumbnail_url varchar(512),
    priority            integer                  default 0                 not null,
    created_at          timestamp with time zone default CURRENT_TIMESTAMP not null,
    updated_at          timestamp with time zone,
    constraint unique_city_country
        unique (city_name, country_code)
);

comment on table public.city_images is 'Stores city thumbnail images for trip destinations. Includes capitals and top tourist cities.';

comment on column public.city_images.image_thumbnail_url is 'Compressed thumbnail URL (~1MB) for mobile apps';

comment on column public.city_images.priority is 'Higher priority = more specific image. Used for fallback ordering.';

alter table public.city_images
    owner to tripapp;

create index idx_city_images_top_destinations
    on public.city_images (is_top_destination)
    where (is_top_destination = true);

create index idx_city_images_city_country
    on public.city_images (city_name, country_code);

create index idx_city_images_country_capital
    on public.city_images (country_code, is_capital)
    where (is_capital = true);

create table public.city_search_analytics
(
    id            serial
        primary key,
    city_name     varchar(255)                                       not null,
    country_code  varchar(2)                                         not null,
    search_count  integer                  default 1                 not null,
    last_searched timestamp with time zone default CURRENT_TIMESTAMP not null,
    has_image     boolean                  default false             not null,
    constraint unique_analytics_city_country
        unique (city_name, country_code)
);

comment on table public.city_search_analytics is 'Tracks city search frequency to identify popular cities without images';

alter table public.city_search_analytics
    owner to tripapp;

create index idx_city_analytics_no_image
    on public.city_search_analytics (search_count desc)
    where (has_image = false);

create index idx_city_analytics_search_count
    on public.city_search_analytics (search_count desc);

create table public.interests
(
    id                   serial
        constraint interests_pk
            primary key,
    interest_name        varchar(255) not null
        unique,
    interest_description varchar(255) not null
);

alter table public.interests
    owner to tripapp;

create index interests_interest_name_index
    on public.interests (interest_name);

create table public.traveler_styles
(
    id           serial,
    name         varchar(50)  not null
        unique,
    display_name varchar(100) not null,
    description  text
);

alter table public.traveler_styles
    owner to tripapp;

create unique index traveler_styles_pkey
    on public.traveler_styles ();

alter table public.traveler_styles
    add primary key (trip_id);

create table public.trip_styles
(
    id           serial
        primary key,
    name         varchar(50)  not null
        unique,
    display_name varchar(100) not null,
    description  text
);

alter table public.trip_styles
    owner to tripapp;

create table public.users
(
    provider           varchar(255)                                       not null,
    provider_id        varchar(255)                                       not null
        primary key,
    email              varchar(255)                                       not null,
    name               varchar(50)                                        not null,
    username           varchar(30)
        unique,
    country            varchar(2),
    gender             varchar(10),
    date_of_birth      date,
    created_at         timestamp with time zone default CURRENT_TIMESTAMP not null,
    updated_at         timestamp with time zone,
    last_login         timestamp with time zone,
    user_role_id       integer                  default 10                not null
        references public.authorities,
    avatar_url         varchar(512),
    instagram_username varchar(30),
    tiktok_username    varchar(24),
    about_me           varchar(160)
);

alter table public.users
    owner to tripapp;

create table public.refresh_tokens
(
    id           uuid                     default gen_random_uuid() not null
        primary key,
    token_hash   bytea                                              not null,
    provider_id  varchar(255)                                       not null
        constraint refresh_tokens_users_provider_id_fk
            references public.users
            on delete cascade,
    issued_at    timestamp with time zone default now()             not null,
    last_used_at timestamp with time zone,
    expires_at   timestamp with time zone                           not null,
    revoked      boolean                  default false             not null,
    replaced_by  uuid
                                                                    references public.refresh_tokens
                                                                        on delete set null,
    ip_address   varchar(255),
    user_agent   varchar(255),
    metadata     jsonb,
    is_current   boolean                  default false
);

alter table public.refresh_tokens
    owner to tripapp;

create index idx_refresh_expires_at
    on public.refresh_tokens (expires_at);

create index idx_refresh_provider_id
    on public.refresh_tokens (provider_id);

create index refresh_tokens_is_current_provider_id_index
    on public.refresh_tokens (is_current, provider_id);

comment on index public.refresh_tokens_is_current_provider_id_index is 'find user''s current refresh token';

create unique index ux_refresh_token_hash
    on public.refresh_tokens (token_hash);

create table public.trips
(
    id           serial
        primary key,
    provider_id  varchar(255)                                       not null
        constraint fk_trips_user
            references public.users
            on delete cascade,
    country_code varchar(2)                                         not null,
    start_date   date                                               not null,
    end_date     date                                               not null,
    status       varchar(20)              default 'PLANNED'::character varying
        constraint trips_status_check
            check ((status)::text = ANY
                   (ARRAY [('PLANNED'::character varying)::text, ('ACTIVE'::character varying)::text, ('COMPLETED'::character varying)::text, ('CANCELLED'::character varying)::text])),
    created_at   timestamp with time zone default CURRENT_TIMESTAMP not null,
    updated_at   timestamp with time zone,
    city         varchar(255)                                       not null,
    constraint no_overlapping_trips
        exclude using gist (provider_id with =, city with =, country_code with =, daterange(start_date, end_date, '[]'::text) with &&)
);

alter table public.trips
    owner to tripapp;

create table public.trip_style_assignments
(
    trip_id       bigint  not null
        constraint fk_trip_style_assignments_trip
            references public.trips
            on delete cascade,
    trip_style_id integer not null
        constraint fk_trip_style_assignments_style
            references public.trip_styles
            on delete cascade,
    created_at    timestamp with time zone default CURRENT_TIMESTAMP,
    primary key (trip_id, trip_style_id)
);

alter table public.trip_style_assignments
    owner to tripapp;

create unique index trip_styles_name_key
    on public.trip_style_assignments (trip_id);

create index idx_trip_style_assignments_style_id
    on public.trip_style_assignments (trip_style_id);

create index idx_trip_style_assignments_trip_id
    on public.trip_style_assignments (trip_id);

alter table public.trip_style_assignments
    add constraint trip_styles_name_key
        unique (trip_style_id);

create index idx_provider_dates
    on public.trips (provider_id, start_date, end_date);

create index idx_trips_provider_id
    on public.trips (provider_id);

create index idx_trips_status
    on public.trips (status);

create index idx_trips_country_dates
    on public.trips (country_code, start_date, end_date);

create table public.user_interest_assignments
(
    user_provider_id varchar(255) not null
        constraint user_interest_assignments_users_provider_id_fk
            references public.users
            on delete cascade,
    interest_id      integer      not null
        constraint user_interest_assignments_interests_id_fk
            references public.interests,
    created_at       timestamp with time zone default CURRENT_TIMESTAMP,
    constraint user_interest_assignments_pk
        primary key (user_provider_id, interest_id)
);

alter table public.user_interest_assignments
    owner to tripapp;

create index user_known_languages_user_provider_id_index
    on public.user_interest_assignments (user_provider_id);

create unique index user_known_languages_user_provider_id_languages_uindex
    on public.user_interest_assignments (interest_id);

create table public.user_known_languages
(
    user_provider_id varchar(255)
        constraint user_known_languages_users_provider_id_fk
            references public.users
            on delete cascade,
    id               serial,
    languages        varchar(30) not null,
    constraint user_traveler_styles_pkey
        primary key (user_provider_id, id)
);

alter table public.user_known_languages
    owner to tripapp;

create unique index user_known_languages_pk
    on public.user_known_languages ();

create index idx_user_traveler_styles_style_id
    on public.user_known_languages (user_provider_id);

create index user_known_languages_user_provider_id_index
    on public.user_known_languages (user_provider_id);

create unique index user_known_languages_user_provider_id_languages_uindex
    on public.user_known_languages (user_provider_id, languages);

alter table public.user_known_languages
    add constraint user_known_languages_pk
        primary key (traveler_style_id);

create table public.user_traveler_styles
(
    user_provider_id  varchar(255) not null
        constraint fk_user_traveler_styles_user
            references public.users
            on delete cascade,
    traveler_style_id integer      not null
        constraint fk_user_traveler_styles_style
            references public.traveler_styles ()
            on delete cascade,
    created_at        timestamp with time zone default CURRENT_TIMESTAMP
        unique,
    primary key (user_provider_id, traveler_style_id)
);

alter table public.user_traveler_styles
    owner to tripapp;

create unique index users_email_key
    on public.user_traveler_styles (traveler_style_id);

create index idx_user_traveler_styles_style_id
    on public.user_traveler_styles (traveler_style_id);

create index idx_user_traveler_styles_user_id
    on public.user_traveler_styles (user_provider_id);

alter table public.user_traveler_styles
    add constraint users_email_key
        unique (created_at);

create unique index users_email_key
    on public.users ();

alter table public.users
    add unique (created_at);

create table public.visited_countries
(
    id           serial
        primary key,
    provider_id  varchar(255)                                       not null
        constraint fk_visited_countries_user
            references public.users
            on delete cascade,
    country_code varchar(2)                                         not null,
    marked_at    timestamp with time zone default CURRENT_TIMESTAMP not null,
    constraint unique_provider_country
        unique (provider_id, country_code)
);

comment on column public.visited_countries.country_code is 'iso 2-letter country code';

alter table public.visited_countries
    owner to tripapp;

create index idx_visited_countries_provider_id
    on public.visited_countries ();

create table public.friendship
(
    sent_user     varchar(255)                           not null
        constraint friendship_users_provider_id_fk
            references public.users
            on delete cascade,
    received_user varchar(255)                           not null
        constraint friendship_users_provider_id_fk_2
            references public.users
            on delete cascade,
    status        varchar(50)                            not null,
    updated_at    timestamp with time zone default now() not null,
    constraint friendship_pk
        primary key (sent_user, received_user)
);

alter table public.friendship
    owner to tripapp;

create unique index friendship_received_user_sent_user_uindex
    on public.friendship (received_user, sent_user);

create index idx_friendship_updated_at
    on public.friendship (updated_at desc);

create unique index friendship_sent_user_received_user_status_uindex
    on public.friendship (sent_user, received_user, status);

comment on index public.friendship_sent_user_received_user_status_uindex is 'sender, receiver and any status can only have 1 record.';

create index idx_friendship_status
    on public.friendship (sent_user, received_user, status);

create index idx_friendship_sent_user_status
    on public.friendship (sent_user, status);

create index idx_friendship_received_user_status
    on public.friendship (received_user, status);

create table public.chatroom
(
    id         uuid         not null
        primary key,
    user1_id   varchar(255) not null
        references public.users
            on delete cascade,
    user2_id   varchar(255) not null
        references public.users
            on delete cascade,
    created_at timestamp default now(),
    updated_at timestamp default now(),
    unique (user1_id, user2_id)
);

alter table public.chatroom
    owner to tripapp;

create table public.chat_message
(
    id          bigserial
        primary key,
    chatroom_id uuid                                   not null
        references public.chatroom
            on delete cascade,
    sender_id   varchar(255)                           not null
        references public.users
            on delete cascade,
    content     text                                   not null,
    created_at  timestamp with time zone default now() not null
);

alter table public.chat_message
    owner to tripapp;

create index idx_chat_message_chatroom
    on public.chat_message (chatroom_id, created_at);

create table public.spatial_ref_sys
(
    srid      integer not null
        primary key
        constraint spatial_ref_sys_srid_check
            check ((srid > 0) AND (srid <= 998999)),
    auth_name varchar(256),
    auth_srid integer,
    srtext    varchar(2048),
    proj4text varchar(2048)
);

alter table public.spatial_ref_sys
    owner to tripapp;

grant select on public.spatial_ref_sys to public;

create table public.user_location
(
    provider_id varchar(255)                           not null
        primary key
        references public.users
            on delete cascade,
    location    geography(Point, 4326)                 not null,
    updated_at  timestamp with time zone default now() not null
);

alter table public.user_location
    owner to tripapp;

create index idx_user_location_geo
    on public.user_location using gist (location);

create table public.chatroom_user_metadata
(
    id           bigserial
        primary key,
    chatroom_id  uuid
        references public.chatroom
            on delete cascade,
    user_id      varchar(255)
        references public.users
            on delete cascade,
    last_read_at timestamp,
    is_visible   boolean default true not null,
    visible_from timestamp with time zone,
    unique (chatroom_id, user_id)
);

alter table public.chatroom_user_metadata
    owner to tripapp;

create index idx_chatroom_user_metadata_user
    on public.chatroom_user_metadata (user_id);

create index idx_chatroom_user_metadata_chatroom
    on public.chatroom_user_metadata (chatroom_id);

