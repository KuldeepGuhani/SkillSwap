package com.skillswap.user.dto;

import java.math.BigDecimal;

public interface MemberResult {
    Long getId();
    String getDisplayName();
    String getProfileImageUrl();
    String getLocation();
    String getLanguages();
    String getBio();
    BigDecimal getAverageRating();
    long getReviewCount();
    String getTeaches();
    String getLearns();
}
