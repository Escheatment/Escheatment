package com.escheatment.repository;

import com.escheatment.model.StateConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StateConfigRepository extends JpaRepository<StateConfig, String> {

    List<StateConfig> findByActiveTrue();
}
