package com.example.demo.repository;

import com.example.demo.model.ApplicationStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ApplicationStatusHistoryRepository extends JpaRepository<ApplicationStatusHistory, Long> {

    List<ApplicationStatusHistory> findByApplicationIdInOrderByEnteredAtAscIdAsc(Collection<Long> applicationIds);

    Optional<ApplicationStatusHistory> findFirstByApplicationIdAndExitedAtIsNullOrderByEnteredAtDescIdDesc(
            Long applicationId);
}
