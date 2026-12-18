package com.manasvi.project_management_backend.repository;

import com.manasvi.project_management_backend.entity.DailyWorkUpdate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface DailyWorkUpdateRepository extends JpaRepository<DailyWorkUpdate, Long> {
    @Query("""
            select d from DailyWorkUpdate d
            where (:userId is null or d.user.id = :userId)
              and (:taskId is null or d.task.id = :taskId)
              and (:projectId is null or d.task.project.id = :projectId)
              and (:fromDate is null or d.workDate >= :fromDate)
              and (:toDate is null or d.workDate <= :toDate)
            order by d.workDate desc, d.createdAt desc
            """)
    List<DailyWorkUpdate> search(
            @Param("userId") Long userId,
            @Param("taskId") Long taskId,
            @Param("projectId") Long projectId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );
}
