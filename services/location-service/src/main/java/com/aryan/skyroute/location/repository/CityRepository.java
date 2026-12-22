package com.aryan.skyroute.location.repository;

import com.aryan.skyroute.location.model.City;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CityRepository extends JpaRepository<City, Long> {

    boolean existsByCityCode(String cityCode);

    boolean existsByCityCodeAndIdNot(String cityCode, Long id);

    Page<City> findByCountryCode(String countryCode, Pageable pageable);

    /** LOCATE instead of LIKE, so % and _ typed by a user are not wildcards. */
    @Query("""
            SELECT c FROM City c
            WHERE LOCATE(LOWER(:keyword), LOWER(c.name)) > 0
               OR LOCATE(LOWER(:keyword), LOWER(c.countryName)) > 0
               OR LOWER(c.cityCode) = LOWER(:keyword)
            """)
    Page<City> search(String keyword, Pageable pageable);
}
