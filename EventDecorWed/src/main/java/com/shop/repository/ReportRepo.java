package com.shop.repository;

import com.shop.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReportRepo extends JpaRepository<Report, Long> {
    List<Report> findAllByOrderByCreatedAtDesc();
}
