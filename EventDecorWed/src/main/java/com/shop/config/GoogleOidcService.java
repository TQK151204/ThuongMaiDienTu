package com.shop.config;

import com.shop.entity.*;
import com.shop.repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.*;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.*;
import org.springframework.stereotype.Service;
import java.util.List;

/** Đăng nhập Google: tự tạo tài khoản CUSTOMER nếu chưa có */
@Service @RequiredArgsConstructor
public class GoogleOidcService extends OidcUserService {
    private final UserRepo users;

    @Override
    public OidcUser loadUser(OidcUserRequest request) throws OAuth2AuthenticationException {
        OidcUser g = super.loadUser(request);
        User u = users.findByEmail(g.getEmail()).orElseGet(() -> {
            User n = new User();
            n.setEmail(g.getEmail());
            n.setFullName(g.getFullName());
            n.setProvider("GOOGLE");
            n.setRole(Role.CUSTOMER);
            return users.save(n);
        });
        if (!u.isEnabled()) throw new OAuth2AuthenticationException(new OAuth2Error("disabled"), "Tài khoản bị khóa");
        return new DefaultOidcUser(List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole())),
                g.getIdToken(), g.getUserInfo());
    }
}
