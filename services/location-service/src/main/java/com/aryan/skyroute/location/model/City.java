package com.aryan.skyroute.location.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cities", indexes = @Index(name = "idx_cities_country_code", columnList = "country_code"))
@Getter
@Setter
@NoArgsConstructor
public class City {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /** e.g. DEL. Codes are always stored in upper case. */
    @Column(nullable = false, unique = true, length = 10)
    private String cityCode;

    /** ISO 3166-1 alpha-2, e.g. IN. */
    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    @Column(nullable = false, length = 100)
    private String countryName;

    @Column(length = 10)
    private String regionCode;
}
