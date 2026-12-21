-- Runs once, the first time the Postgres container starts (empty data volume).
-- One database per service: each service owns its data and no service reads another's tables.
CREATE DATABASE skyroute_user;
CREATE DATABASE skyroute_location;
CREATE DATABASE skyroute_airline_core;
CREATE DATABASE skyroute_flight_ops;
CREATE DATABASE skyroute_seat;
CREATE DATABASE skyroute_pricing;
CREATE DATABASE skyroute_ancillary;
CREATE DATABASE skyroute_booking;
CREATE DATABASE skyroute_payment;
