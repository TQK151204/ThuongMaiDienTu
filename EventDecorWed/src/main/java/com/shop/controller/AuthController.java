package com.shop.controller;

import com.shop.entity.*;
import com.shop.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.time.LocalDateTime;
import java.util.UUID;

@Controller @RequiredArgsConstructor @Slf4j
public class AuthController {
    private final UserRepo users; private final ShopRepo shops; private final TokenRepo tokens;
    private final PasswordEncoder encoder; 
    private final ObjectProvider<JavaMailSender> mail;

    @GetMapping("/login") String login() { return "login"; }
    @GetMapping("/register") String registerForm() { return "register"; }

    @PostMapping("/register")
    @Transactional
    String register(@RequestParam String email,
                    @RequestParam String password,
                    @RequestParam String fullName,
                    @RequestParam(required = false) String phone,
                    @RequestParam(defaultValue = "CUSTOMER") String type,
                    @RequestParam(required = false) String shopName,
                    @RequestParam(required = false) String address,
                    @RequestParam(required = false) String capacity,
                    @RequestParam(required = false) String taxCode,
                    @RequestParam(required = false) String description,
                    @RequestParam(required = false) String bankName,
                    @RequestParam(required = false) String bankAccount,
                    @RequestParam(required = false) String bankAccountHolder,
                    Model m) {
        email = email.trim().toLowerCase();
        if (users.existsByEmail(email)) { m.addAttribute("err", "Email đã được sử dụng"); return "register"; }
        if (password.length() < 6) { m.addAttribute("err", "Mật khẩu tối thiểu 6 ký tự"); return "register"; }

        User u = new User();
        u.setEmail(email);
        u.setFullName(fullName);
        u.setPhone(phone);
        u.setPassword(encoder.encode(password));
        boolean seller = "SELLER".equals(type);
        u.setRole(seller ? Role.SELLER : Role.CUSTOMER);
        u.setEnabled(!seller); // Khách hàng dùng ngay; Nhà cung cấp chờ Admin duyệt
        if (seller && address != null && !address.isBlank()) {
            u.setAddress(address);
        }
        users.save(u);

        if (seller) {
            Shop s = new Shop();
            s.setName(shopName == null || shopName.isBlank() ? "Gian hàng của " + fullName : shopName);
            s.setAddress(address);
            s.setCapacity(capacity);
            s.setTaxCode(taxCode);
            s.setDescription(description);
            s.setBankName(bankName);
            s.setBankAccount(bankAccount);
            s.setBankAccountHolder(bankAccountHolder);
            s.setActive(false);
            s.setStatus("PENDING");
            s.setOwner(u);
            shops.save(s);
            return "redirect:/login?pending";
        }
        return "redirect:/login?registered";
    }

    @GetMapping("/forgot") String forgotForm() { return "forgot"; }

    @PostMapping("/forgot")
    String forgot(@RequestParam String email, Model m) {
        users.findByEmail(email.trim().toLowerCase()).ifPresent(u -> {
            PasswordResetToken t = new PasswordResetToken();
            t.setToken(UUID.randomUUID().toString()); t.setUser(u); t.setExpiry(LocalDateTime.now().plusMinutes(30));
            tokens.save(t);
            String link = ServletUriComponentsBuilder.fromCurrentContextPath().path("/reset")
                    .queryParam("token", t.getToken()).build().toUriString();
            log.info("Link đặt lại mật khẩu cho {}: {}", u.getEmail(), link);
            JavaMailSender ms = mail.getIfAvailable();
            if (ms != null) {
                try {
                    SimpleMailMessage msg = new SimpleMailMessage();
                    msg.setTo(u.getEmail()); msg.setSubject("Đặt lại mật khẩu EventDecor");
                    msg.setText("Nhấn vào link (hết hạn sau 30 phút): " + link);
                    ms.send(msg);
                } catch (Exception e) { log.warn("Không gửi được mail: {}", e.getMessage()); }
            }
        });
        m.addAttribute("msg", "Nếu email tồn tại, chúng tôi đã gửi hướng dẫn đặt lại mật khẩu.");
        return "forgot";
    }

    @GetMapping("/reset")
    String resetForm(@RequestParam String token, Model m) {
        boolean ok = tokens.findByToken(token).filter(t -> t.getExpiry().isAfter(LocalDateTime.now())).isPresent();
        m.addAttribute("token", token); m.addAttribute("valid", ok);
        return "reset";
    }

    @PostMapping("/reset")
    @Transactional
    String reset(@RequestParam String token, @RequestParam String password, Model m) {
        var t = tokens.findByToken(token).filter(x -> x.getExpiry().isAfter(LocalDateTime.now()));
        if (t.isEmpty() || password.length() < 6) {
            m.addAttribute("token", token); m.addAttribute("valid", t.isPresent());
            m.addAttribute("err", t.isEmpty() ? "Link không hợp lệ hoặc đã hết hạn" : "Mật khẩu tối thiểu 6 ký tự");
            return "reset";
        }
        User u = t.get().getUser();
        u.setPassword(encoder.encode(password));
        tokens.delete(t.get());
        return "redirect:/login?reset";
    }
}