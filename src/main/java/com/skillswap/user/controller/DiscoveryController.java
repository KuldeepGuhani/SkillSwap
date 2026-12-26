package com.skillswap.user.controller;

import com.skillswap.user.dto.MemberResult;
import com.skillswap.user.repository.DiscoveryRepository;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/users/discover")
public class DiscoveryController {
    public enum Sort { NAME, RATING }
    public record Results(List<MemberResult> members, long total, int pages) {}
    private final DiscoveryRepository members;

    public DiscoveryController(DiscoveryRepository members) {
        this.members = members;
    }

    @GetMapping
    public Results search(@AuthenticationPrincipal Jwt jwt,
                          @RequestParam(defaultValue="") @Size(max=100) String q,
                          @RequestParam(defaultValue="") @Size(max=100) String location,
                          @RequestParam(defaultValue="") @Size(max=30) String language,
                          @RequestParam(defaultValue="0") @Min(0) long teach,
                          @RequestParam(defaultValue="0") @Min(0) long learn,
                          @RequestParam(defaultValue="0") @DecimalMin("0") @DecimalMax("5") double rating,
                          @RequestParam(defaultValue="NAME") Sort sort,
                          @RequestParam(defaultValue="0") @Min(0) @Max(1000000) int page,
                          @RequestParam(defaultValue="9") @Min(1) @Max(48) int size) {
        var result = members.search(Long.parseLong(jwt.getSubject()), q.strip(), location.strip(), language,
                teach, learn, rating, sort == Sort.RATING, PageRequest.of(page, size));
        return new Results(result.getContent(), result.getTotalElements(), result.getTotalPages());
    }
}
