package com.skillswap.auth.repository;

import com.skillswap.auth.entity.AccountLink;
import com.skillswap.auth.entity.AccountLink.Purpose;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;

public interface AccountLinkRepository extends JpaRepository<AccountLink,Long> {
    Optional<AccountLink> findByUserIdAndPurpose(long userId, Purpose purpose);
    Optional<AccountLink> findByDigestAndPurpose(String digest, Purpose purpose);
    @Query("select l.userId from AccountLink l where l.digest=:digest and l.purpose=:purpose")
    Optional<Long> owner(String digest, Purpose purpose);
}
