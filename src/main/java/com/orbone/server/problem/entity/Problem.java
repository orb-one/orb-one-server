package com.orbone.server.problem.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "problem")
public class Problem {

  @EmbeddedId private ProblemId id;

  @Column(name = "name", nullable = false, length = 100)
  private String name;

  @Column(name = "url", length = 500)
  private String url;

  @CreationTimestamp
  @Column(name = "created_at", updatable = false)
  private LocalDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private LocalDateTime updatedAt;

  protected Problem() {}

  public Problem(ProblemId id, String name, String url) {
    this.id = id;
    this.name = name;
    this.url = url;
  }

  public void updateDetails(String name, String url) {
    this.name = name;
    this.url = url;
  }

  public ProblemId getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getUrl() {
    return url;
  }
}
