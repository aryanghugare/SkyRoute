package com.aryan.skyroute.ancillary.model;

import com.aryan.skyroute.common.enums.AncillaryType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

/** An extra in the catalogue of an airline, e.g. "Extra 10 kg". Which flights offer it, and the price, is separate. */
@Entity
@Table(name = "ancillaries", uniqueConstraints = @UniqueConstraint(columnNames = {"airline_id", "name"}))
@Getter
@Setter
@NoArgsConstructor
public class Ancillary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "airline_id", nullable = false, updatable = false)
    private Long airlineId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AncillaryType type;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 1000)
    private String description;

    /** Free details to show, e.g. weight: 10 kg. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private Map<String, String> details = Map.of();

    @Column(nullable = false)
    private int displayOrder;
}
