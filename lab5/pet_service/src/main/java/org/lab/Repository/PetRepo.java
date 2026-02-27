package org.lab.Repository;

import org.lab.models.Color;
import org.lab.models.Pet;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PetRepo extends JpaRepository<Pet, Long> {

    @Query("SELECT p FROM Pet p WHERE p.ownerId = :ownerId")
    List<Pet> findByOwnerId(@Param("ownerId") Long ownerId);

    List<Pet> findByColor(Color color);

    @Query("""
        SELECT p FROM Pet p
        WHERE (:name = '' OR p.name LIKE %:name%)
          AND (:breed = '' OR p.breed = :breed)
          AND (:color = '' OR p.color = :color)
          AND (:age = -1 OR FUNCTION('YEAR', CURRENT_DATE) - FUNCTION('YEAR', p.birthDate) = :age)
        """)
    Page<Pet> findByFilters(
            @Param("name") String name,
            @Param("breed") String breed,
            @Param("color") String color,
            @Param("age") Integer age,
            Pageable pageable
    );

    @Query("""
        SELECT DISTINCT p FROM Pet p
        LEFT JOIN FETCH p.friends
        WHERE (:name = '' OR p.name LIKE %:name%)
          AND (:breed = '' OR p.breed = :breed)
          AND (:color = '' OR p.color = :color)
          AND (:age = -1 OR FUNCTION('YEAR', CURRENT_DATE) - FUNCTION('YEAR', p.birthDate) = :age)
        """)
    List<Pet> findWithFriendsByFilters(
            @Param("name") String name,
            @Param("breed") String breed,
            @Param("color") String color,
            @Param("age") Integer age,
            Pageable pageable
    );
}
