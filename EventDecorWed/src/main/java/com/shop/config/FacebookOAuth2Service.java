package com.shop.config;

import com.shop.entity.*;
import com.shop.repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.core.user.*;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
@RequiredArgsConstructor
public class FacebookOAuth2Service extends DefaultOAuth2UserService {
    private final UserRepo users;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest request) throws OAuth2AuthenticationException {
        OAuth2User fb = super.loadUser(request);
        String fbId = fb.getAttribute("id");
        String rawEmail = fb.getAttribute("email");
        String email = (rawEmail != null && !rawEmail.isBlank()) ? rawEmail.toLowerCase() : "fb_" + fbId + "@facebook.local";
        String name = fb.getAttribute("name");

        User u = users.findByEmail(email).orElseGet(() -> {
            User n = new User();
            n.setEmail(email);
            n.setFullName(name != null ? name : "Người dùng Facebook");
            n.setProvider("FACEBOOK");
            n.setRole(Role.CUSTOMER);
            return users.save(n);
        });
        if (!u.isEnabled()) {
            throw new OAuth2AuthenticationException(new OAuth2Error("disabled"), "Tài khoản bị khóa");
        }

        Map<String, Object> attrs = new HashMap<>(fb.getAttributes());
        attrs.put("email", email);
        return new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole())),
                attrs, "email");
    }
}