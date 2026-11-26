package com.shop.controller;

import com.shop.config.CurrentUser;
import com.shop.entity.User;
import com.shop.repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller @RequiredArgsConstructor
public class ProfileController {
    private final CurrentUser cu; private final UserRepo users; private final PasswordEncoder encoder;

    @GetMapping("/profile")
    String view(Model m) { m.addAttribute("user", cu.get()); return "profile"; }

    @PostMapping("/profile")
    String save(@RequestParam String fullName, @RequestParam(required = false) String phone,
                @RequestParam(required = false) String address, @RequestParam(required = false) String newPassword,
                RedirectAttributes ra) {
        User u = cu.get();
        u.setFullName(fullName); u.setPhone(phone); u.setAddress(address);
        if (newPassword != null && !newPassword.isBlank()) {
            if (!"LOCAL".equals(u.getProvider()) || newPassword.length() < 6) {
                ra.addFlashAttribute("err", "Không thể đổi mật khẩu (tài khoản Google hoặc mật khẩu < 6 ký tự)");
                return "redirect:/profile";
            }
            u.setPassword(encoder.encode(newPassword));
        }
        users.save(u);
        ra.addFlashAttribute("msg", "Đã cập nhật thông tin");
        return "redirect:/profile";
    }
}
