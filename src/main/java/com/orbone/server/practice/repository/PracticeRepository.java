package com.orbone.server.practice.repository;

import com.orbone.server.practice.entity.Practice;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PracticeRepository extends JpaRepository<Practice, UUID> {

  List<Practice> findAllByGroupId(UUID groupId);

  List<Practice> findAllByGroupIdOrderByStartDateDesc(UUID groupId);
}
