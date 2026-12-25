package com.aryan.skyroute.airline.model;

import com.aryan.skyroute.common.enums.AirlineStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/** One airline per owner. It starts as PENDING and can only sell flights once an admin approved it. */
@Entity
@Table(name = "airlines")
@Getter
@Setter
@NoArgsConstructor
public class Airline {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** From the login, never from the request body. */
    @Column(nullable = false, unique = true, updatable = false)
    private Long ownerId;

    @Column(nullable = false, unique = true, length = 2)
    private String iataCode;

    @Column(nullable = false, unique = true, length = 3)
    private String icaoCode;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 100)
    private String alias;

    @Column(nullable = false, length = 100)
    private String country;

    private String logoUrl;

    private String website;

    @Column(length = 50)
    private String alliance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AirlineStatus status = AirlineStatus.PENDING;

    /** A city in location-service: another database, so there is no foreign key. */
    private Long headquartersCityId;

    private String supportEmail;

    @Column(length = 20)
    private String supportPhone;

    @Column(length = 100)
    private String supportHours;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
