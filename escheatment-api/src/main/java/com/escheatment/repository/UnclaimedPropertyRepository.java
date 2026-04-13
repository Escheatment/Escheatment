package com.escheatment.repository;

import com.escheatment.model.UnclaimedProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UnclaimedPropertyRepository extends JpaRepository<UnclaimedProperty, Long> {

    // --- Exact matching ---

    List<UnclaimedProperty> findByLastNameIgnoreCaseAndFirstNameIgnoreCase(
            String lastName, String firstName);

    List<UnclaimedProperty> findByLastNameIgnoreCase(String lastName);

    Page<UnclaimedProperty> findByLastNameIgnoreCase(String lastName, Pageable pageable);

    // --- Exact match with state filter ---

    List<UnclaimedProperty> findByLastNameIgnoreCaseAndSourceState(
            String lastName, String sourceState);

    List<UnclaimedProperty> findByLastNameIgnoreCaseAndFirstNameIgnoreCaseAndSourceState(
            String lastName, String firstName, String sourceState);

    // --- LIKE-based fuzzy (fast, SQL-level pre-filter) ---

    @Query("SELECT p FROM UnclaimedProperty p WHERE LOWER(p.lastName) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<UnclaimedProperty> findByLastNameContaining(@Param("name") String name);

    @Query("SELECT p FROM UnclaimedProperty p WHERE LOWER(p.lastName) LIKE LOWER(CONCAT('%', :name, '%')) AND p.sourceState = :state")
    List<UnclaimedProperty> findByLastNameContainingAndState(
            @Param("name") String name, @Param("state") String state);

    // --- Full name search (for single-field name input) ---

    @Query("SELECT p FROM UnclaimedProperty p WHERE " +
           "LOWER(p.lastName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(p.firstName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(p.fullNameRaw) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<UnclaimedProperty> searchByName(@Param("query") String query, Pageable pageable);

    // --- Dedup check ---

    Optional<UnclaimedProperty> findByDedupHash(String dedupHash);

    boolean existsByDedupHash(String dedupHash);

    // --- Stats ---

    long countBySourceState(String sourceState);

    @Query("SELECT p.sourceState, COUNT(p) FROM UnclaimedProperty p GROUP BY p.sourceState")
    List<Object[]> countByState();

    @Query("SELECT p.propertyType, COUNT(p) FROM UnclaimedProperty p GROUP BY p.propertyType")
    List<Object[]> countByPropertyType();

    @Query("SELECT SUM(p.reportedAmount) FROM UnclaimedProperty p WHERE p.reportedAmount IS NOT NULL")
    java.math.BigDecimal totalReportedAmount();
}
