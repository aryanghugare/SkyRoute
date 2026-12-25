package com.aryan.skyroute.flightops.event;

import com.aryan.skyroute.common.event.FlightInstanceCreatedEvent;

import java.util.List;

/** Published inside the transaction, sent to Kafka once it is committed. */
public record DeparturesCreated(List<FlightInstanceCreatedEvent> events) {
}
