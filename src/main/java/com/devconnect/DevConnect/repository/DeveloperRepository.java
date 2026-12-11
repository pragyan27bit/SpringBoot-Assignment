package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    // ─── Methods Inherited from JpaRepository ────────────────────
    // These are automatically available — no implementation needed:
    //
    // Developer save(Developer developer)        → INSERT or UPDATE
    // Optional<Developer> getReferenceById(Long id)      → SELECT WHERE id = ?
    // List<Developer> findAll()                  → SELECT * FROM developers
    // Page<Developer> findAll(Pageable pageable) → paginated SELECT
    // void deleteById(Long id)                   → DELETE WHERE id = ?
    // boolean existsById(Long id)                → SELECT COUNT WHERE id = ?
    // long count()                               → SELECT COUNT(*)
    // void deleteAll()                           → DELETE all rows


    // ─── Derived Query Methods ────────────────────────────────────
    // Spring reads the method NAME and generates SQL automatically.
    // This is called "Query Method Derivation".

    /**
     * Derived query: SELECT * FROM developers WHERE email = ?
     * Spring parses: findBy → WHERE, Email → email column
     */
    Optional<Developer> findByEmail(String email);

    /**
    * SELECT COUNT(*) FROM developers WHERE email = ? OR phone_number = ?
     */
    boolean existsByEmailOrPhoneNumber(String email, String phoneNumber);

    boolean existsByEmailAndDeveloperIdNot(String email, Long developerId);

    boolean existsByPhoneNumberAndDeveloperIdNot(String phoneNumber, Long developerId);


    /**
     * Custom JPQL query for skill-based search.
     * JPQL (Java Persistence Query Language) uses entity class names and field names,
     * not table/column names.
     *
     * This query:
     *   - Selects distinct Developer objects
     *   - Joins on the skills collection
     *   - Filters where skill name matches (case insensitive)
     */
    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s WHERE LOWER(s.name) = LOWER(:skillName)")
    List<Developer> getDeveloperBySkill(@Param("skillName") String skill);

    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s " +
            "WHERE LOWER(s.name) = LOWER(:skillName) " +
            "AND LOWER(d.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Developer> getDeveloperBySkillAndName(@Param("skillName") String skill, @Param("name") String name);

    Optional<Developer> findByEmailAndPhoneNumber(String email, String phoneNumber);

}
