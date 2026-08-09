package com.orbone.server.auth.repository;

import com.orbone.server.auth.entity.RefreshToken;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Profile("db")
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

  Optional<RefreshToken> findByTokenHash(String tokenHash);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select rt from RefreshToken rt where rt.tokenHash = :tokenHash")
  Optional<RefreshToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

  @Modifying
  @Query(
      """
      update RefreshToken refreshToken
      set refreshToken.revokedAt = :revokedAt,
          refreshToken.updatedAt = :revokedAt
      where refreshToken.user.id = :userId
        and refreshToken.revokedAt is null
      """)
  int revokeActiveByUserId(
      @Param("userId") String userId, @Param("revokedAt") LocalDateTime revokedAt);

  @Modifying
  @Query(
      """
      update RefreshToken refreshToken
      set refreshToken.revokedAt = :revokedAt,
          refreshToken.updatedAt = :revokedAt
      where refreshToken.tokenFamilyId = :tokenFamilyId
        and refreshToken.revokedAt is null
      """)
  int revokeActiveByTokenFamilyId(
      @Param("tokenFamilyId") String tokenFamilyId, @Param("revokedAt") LocalDateTime revokedAt);
}
