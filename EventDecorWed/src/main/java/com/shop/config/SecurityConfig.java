package com.shop.config;

import com.shop.entity.User;
import com.shop.repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.stereotype.Service;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    SecurityFilterChain chain(HttpSecurity http, GoogleOidcService oidc, FacebookOAuth2Service fb) throws Exception {
        http.authorizeHttpRequests(a -> a
                .requestMatchers("/", "/login", "/register", "/forgot", "/reset", "/service/**","/shop/**", "/error", "/image/**").permitAll()                
                .requestMatchers("/cart/**", "/checkout", "/orders/**").hasRole("CUSTOMER")
                .requestMatchers("/seller/**").hasAnyRole("SELLER", "ADMIN")
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .formLogin(f -> f.loginPage("/login").usernameParameter("email")
                    .defaultSuccessUrl("/", true).permitAll())
            .oauth2Login(o -> o.loginPage("/login")
                    .userInfoEndpoint(u -> u.oidcUserService(oidc).userService(fb))
                    .defaultSuccessUrl("/", true))
            .logout(l -> l.logoutSuccessUrl("/"));
        return http.build();
    }

    /** Đăng nhập bằng email + mật khẩu */
    @Service @RequiredArgsConstructor
    public static class AppUserDetailsService implements UserDetailsService {
        private final UserRepo users;
        @Override
        public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
            User u = users.findByEmail(email).orElseThrow(() -> new UsernameNotFoundException(email));
            return org.springframework.security.core.userdetails.User.withUsername(u.getEmail())
                    .password(u.getPassword() == null ? "" : u.getPassword())
                    .roles(u.getRole().name())
                    .disabled(!u.isEnabled()).build();
        }
    }
}
