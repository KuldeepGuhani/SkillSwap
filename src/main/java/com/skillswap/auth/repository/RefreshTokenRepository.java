package com.skillswap.auth.repository;

import com.skillswap.auth.entity.RefreshToken;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    @org.springframework.data.jpa.repository.Query("select t.user.id from RefreshToken t where t.digest=:digest")
    Optional<Long> owner(String digest);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("delete from RefreshToken t where t.user.id=:id")
    void revokeAll(long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RefreshToken> findByDigest(String digest);
}
