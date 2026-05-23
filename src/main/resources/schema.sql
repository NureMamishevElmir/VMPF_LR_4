-- =====================================================================
--  Лабораторна робота №4. Рівень 1, варіант 3 (№11 у журналі)
--  Складна база даних для СИСТЕМИ БРОНЮВАННЯ ГОТЕЛІВ
--
--  П'ять основних таблиць:
--      Hotels   (Готелі)
--      Rooms    (Кімнати)
--      Clients  (Клієнти)
--      Bookings (Бронювання)
--      Services (Послуги)
--  + допоміжна таблиця BookingServices для зв'язку "багато-до-багатьох".
--
--  Зв'язки:
--      Hotels   1 ── ∞ Rooms      (один готель має багато кімнат)
--      Clients  1 ── ∞ Bookings   (один клієнт має багато бронювань)
--      Rooms    1 ── ∞ Bookings   (одна кімната має багато бронювань у часі)
--      Bookings ∞ ── ∞ Services   (бронювання може містити багато послуг,
--                                   а послуга — використовуватись у багатьох
--                                   бронюваннях) — через BookingServices.
-- =====================================================================

PRAGMA foreign_keys = ON;

DROP TABLE IF EXISTS BookingServices;
DROP TABLE IF EXISTS Bookings;
DROP TABLE IF EXISTS Rooms;
DROP TABLE IF EXISTS Services;
DROP TABLE IF EXISTS Clients;
DROP TABLE IF EXISTS Hotels;

-- ---------------------------------------------------------------------
--  Готелі
-- ---------------------------------------------------------------------
CREATE TABLE Hotels (
    hotel_id     INTEGER PRIMARY KEY AUTOINCREMENT,
    name         TEXT    NOT NULL,
    country      TEXT    NOT NULL,
    city         TEXT    NOT NULL,
    address      TEXT    NOT NULL,
    star_rating  INTEGER NOT NULL DEFAULT 3
                         CHECK (star_rating BETWEEN 1 AND 5),
    phone        TEXT,
    email        TEXT    UNIQUE,
    description  TEXT,
    -- у одному місті не може бути двох готелів з однаковою назвою
    UNIQUE (name, city)
);

-- ---------------------------------------------------------------------
--  Кімнати  (належать готелю — зв'язок 1:∞)
-- ---------------------------------------------------------------------
CREATE TABLE Rooms (
    room_id         INTEGER PRIMARY KEY AUTOINCREMENT,
    hotel_id        INTEGER NOT NULL,
    room_number     TEXT    NOT NULL,
    room_type       TEXT    NOT NULL DEFAULT 'Standard'
                            CHECK (room_type IN
                                   ('Standard','Deluxe','Suite','Family','Presidential')),
    capacity        INTEGER NOT NULL CHECK (capacity > 0),
    price_per_night REAL    NOT NULL CHECK (price_per_night > 0),
    is_available    INTEGER NOT NULL DEFAULT 1 CHECK (is_available IN (0,1)),
    -- видалення готелю прибирає його кімнати
    FOREIGN KEY (hotel_id) REFERENCES Hotels (hotel_id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    -- номер кімнати унікальний у межах конкретного готелю
    UNIQUE (hotel_id, room_number)
);

-- ---------------------------------------------------------------------
--  Клієнти
-- ---------------------------------------------------------------------
CREATE TABLE Clients (
    client_id       INTEGER PRIMARY KEY AUTOINCREMENT,
    first_name      TEXT    NOT NULL,
    last_name       TEXT    NOT NULL,
    email           TEXT    NOT NULL UNIQUE,
    phone           TEXT,
    passport_number TEXT    NOT NULL UNIQUE,
    date_of_birth   DATE,
    created_at      TEXT    NOT NULL DEFAULT (datetime('now'))
);

-- ---------------------------------------------------------------------
--  Бронювання  (клієнт бронює конкретну кімнату — два зв'язки 1:∞)
-- ---------------------------------------------------------------------
CREATE TABLE Bookings (
    booking_id      INTEGER PRIMARY KEY AUTOINCREMENT,
    client_id       INTEGER NOT NULL,
    room_id         INTEGER NOT NULL,
    check_in_date   DATE    NOT NULL,
    check_out_date  DATE    NOT NULL,
    status          TEXT    NOT NULL DEFAULT 'Pending'
                            CHECK (status IN
                                   ('Pending','Confirmed','CheckedIn','Completed','Cancelled')),
    total_price     REAL    NOT NULL DEFAULT 0 CHECK (total_price >= 0),
    created_at      TEXT    NOT NULL DEFAULT (datetime('now')),
    -- видалення клієнта прибирає його бронювання
    FOREIGN KEY (client_id) REFERENCES Clients (client_id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    -- кімнату не можна видалити, поки на неї є бронювання
    FOREIGN KEY (room_id) REFERENCES Rooms (room_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    -- дата виїзду має бути пізнішою за дату заїзду
    CHECK (check_out_date > check_in_date)
);

-- ---------------------------------------------------------------------
--  Послуги (довідник: сніданок, трансфер, SPA тощо)
-- ---------------------------------------------------------------------
CREATE TABLE Services (
    service_id  INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT    NOT NULL UNIQUE,
    description TEXT,
    price       REAL    NOT NULL CHECK (price >= 0),
    is_active   INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1))
);

-- ---------------------------------------------------------------------
--  Зв'язок "багато-до-багатьох" між Bookings та Services
-- ---------------------------------------------------------------------
CREATE TABLE BookingServices (
    booking_id   INTEGER NOT NULL,
    service_id   INTEGER NOT NULL,
    quantity     INTEGER NOT NULL DEFAULT 1 CHECK (quantity > 0),
    service_date DATE,
    PRIMARY KEY (booking_id, service_id),
    FOREIGN KEY (booking_id) REFERENCES Bookings (booking_id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    FOREIGN KEY (service_id) REFERENCES Services (service_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
);

-- ---------------------------------------------------------------------
--  Індекси за зовнішніми ключами (пришвидшують з'єднання таблиць)
-- ---------------------------------------------------------------------
CREATE INDEX idx_rooms_hotel        ON Rooms (hotel_id);
CREATE INDEX idx_bookings_client    ON Bookings (client_id);
CREATE INDEX idx_bookings_room      ON Bookings (room_id);
CREATE INDEX idx_bookings_dates     ON Bookings (check_in_date, check_out_date);
CREATE INDEX idx_bs_service         ON BookingServices (service_id);
