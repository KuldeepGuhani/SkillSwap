package com.skillswap.common;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@Profile({"render", "local"})
public class FrontendController {
    @GetMapping({"/", "/login", "/forgot-password", "/reset-password", "/verify-email",
            "/feed", "/skills", "/matches", "/requests", "/sessions", "/discover", "/notifications",
            "/profile", "/messages", "/messages/{id}", "/reviews", "/reviews/{id}"})
    public String page() {
        return "forward:/index.html";
    }
}

