package com.escheatment.repository;

import com.escheatment.model.IngestionJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IngestionJobRepository extends JpaRepository<IngestionJob, Long> {

    List<IngestionJob> findByStateCodeOrderByStartedAtDesc(String stateCode);

    List<IngestionJob> findTop20ByOrderByStartedAtDesc();

    List<IngestionJob> findByStatus(IngestionJob.Status status);
}
