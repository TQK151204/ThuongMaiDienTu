package com.shop.config;

import com.shop.entity.User;
import com.shop.repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

@Component @RequiredArgsConstructor
public class CurrentUser {
    private final UserRepo users;

   public User get() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        String email;
        if (a.getPrincipal() instanceof OidcUser o) {
            email = o.getEmail();
        } else if (a.getPrincipal() instanceof org.springframework.security.oauth2.core.user.OAuth2User ou) {
            email = ou.getAttribute("email");
        } else {
            email = a.getName();
        }
        return users.findByEmail(email).orElseThrow();
    }
}
