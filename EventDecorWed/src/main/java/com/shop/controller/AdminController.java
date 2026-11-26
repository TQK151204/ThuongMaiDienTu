package com.shop.controller;

import com.shop.config.CurrentUser;
import com.shop.entity.*;
import com.shop.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;


@Controller @RequestMapping("/admin") @RequiredArgsConstructor
public class AdminController {
    private final org.springframework.security.crypto.password.PasswordEncoder encoder;
    private final CurrentUser cu; private final UserRepo users; private final ShopRepo shops;
    private final ReportRepo reports; private final StyleRepo styles; private final CategoryRepo cats;


    // ----- Người dùng -----
    @GetMapping("/users")
    String users(Model m) { m.addAttribute("users", users.findAll()); m.addAttribute("roles", Role.values()); m.addAttribute("me", cu.get().getId()); return "admin/users"; }

    @PostMapping("/users/{id}/toggle")
    String toggle(@PathVariable Long id, RedirectAttributes ra) {
        if (id.equals(cu.get().getId())) { ra.addFlashAttribute("err", "Không thể khóa chính mình"); return "redirect:/admin/users"; }
        User u = users.findById(id).orElseThrow(); u.setEnabled(!u.isEnabled()); users.save(u);
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/role")
    String role(@PathVariable Long id, @RequestParam Role role, RedirectAttributes ra) {
        if (id.equals(cu.get().getId())) { ra.addFlashAttribute("err", "Không thể đổi quyền của chính mình"); return "redirect:/admin/users"; }
        User u = users.findById(id).orElseThrow(); u.setRole(role); users.save(u);
        return "redirect:/admin/users";
    }

   // ----- Kiểm duyệt & Quản lý nhà cung cấp -----
    @GetMapping("/shops")
    String shops(@RequestParam(defaultValue = "") String q,
                 @RequestParam(required = false) String status,
                 Model m) {
        String kw = q.trim().toLowerCase();
        var list = shops.findAll().stream()
                .filter(s -> kw.isEmpty()
                        || (s.getName() != null && s.getName().toLowerCase().contains(kw))
                        || (s.getOwner() != null && s.getOwner().getEmail().toLowerCase().contains(kw)))
                .filter(s -> status == null || status.isBlank()
                        || status.equals(s.getStatus() != null ? s.getStatus() : (s.isActive() ? "APPROVED" : "REJECTED")))
                .sorted((a, b) -> {
                    boolean pA = "PENDING".equals(a.getStatus());
                    boolean pB = "PENDING".equals(b.getStatus());
                    return Boolean.compare(pB, pA); // Đưa tài khoản Chờ duyệt lên đầu
                })
                .toList();
        m.addAttribute("shops", list);
        m.addAttribute("q", q);
        m.addAttribute("status", status);
        return "admin/shops";
    }

    @PostMapping("/shops/{id}/approve")
    String approveShop(@PathVariable Long id, RedirectAttributes ra) {
        Shop s = shops.findById(id).orElseThrow();
        s.setStatus("APPROVED");
        s.setActive(true);
        User owner = s.getOwner();
        owner.setEnabled(true);
        users.save(owner);
        shops.save(s);
        ra.addFlashAttribute("msg", "Đã chấp nhận tài khoản nhà cung cấp: " + s.getName());
        return "redirect:/admin/shops";
    }

    @PostMapping("/shops/{id}/reject")
    String rejectShop(@PathVariable Long id, RedirectAttributes ra) {
        Shop s = shops.findById(id).orElseThrow();
        s.setStatus("REJECTED");
        s.setActive(false);
        User owner = s.getOwner();
        owner.setEnabled(false);
        users.save(owner);
        shops.save(s);
        ra.addFlashAttribute("msg", "Đã từ chối / khóa nhà cung cấp: " + s.getName());
        return "redirect:/admin/shops";
    }

    @PostMapping("/shops/{id}/toggle")
    String shopToggle(@PathVariable Long id) {
        Shop s = shops.findById(id).orElseThrow(); s.setActive(!s.isActive()); shops.save(s);
        return "redirect:/admin/shops";
    }

    // ----- Báo cáo -----
    @GetMapping("/reports")
    String reports(Model m) { m.addAttribute("reports", reports.findAllByOrderByCreatedAtDesc()); return "admin/reports"; }

    @PostMapping("/reports/{id}/handle")
    String handle(@PathVariable Long id, @RequestParam(required = false) String note) {
        Report r = reports.findById(id).orElseThrow(); r.setStatus("RESOLVED"); r.setAdminNote(note); reports.save(r);
        return "redirect:/admin/reports";
    }

    // ----- Phong cách / Danh mục (dùng chung 1 template) -----
    @GetMapping("/styles")
    String styles(Model m) { m.addAttribute("items", styles.findAll()); m.addAttribute("title", "Phong cách"); m.addAttribute("base", "styles"); return "admin/catalog"; }

    @PostMapping("/styles/add")
    String addStyle(@RequestParam String name) { Style s = new Style(); s.setName(name.trim()); styles.save(s); return "redirect:/admin/styles"; }

    @PostMapping("/styles/{id}/delete")
    String delStyle(@PathVariable Long id, RedirectAttributes ra) {
        try { styles.deleteById(id); } catch (DataIntegrityViolationException e) { ra.addFlashAttribute("err", "Phong cách đang được sử dụng"); }
        return "redirect:/admin/styles";
    }

    @GetMapping("/categories")
    String categories(Model m) { m.addAttribute("items", cats.findAll()); m.addAttribute("title", "Danh mục"); m.addAttribute("base", "categories"); return "admin/catalog"; }

    @PostMapping("/categories/add")
    String addCat(@RequestParam String name) { Category c = new Category(); c.setName(name.trim()); cats.save(c); return "redirect:/admin/categories"; }

    @PostMapping("/categories/{id}/delete")
    String delCat(@PathVariable Long id, RedirectAttributes ra) {
        try { cats.deleteById(id); } catch (DataIntegrityViolationException e) { ra.addFlashAttribute("err", "Danh mục đang được sử dụng"); }
        return "redirect:/admin/categories";
    }
     

    @PostMapping("/users/create")
    String createUser(@RequestParam String fullName,
                   @RequestParam String email,
                   @RequestParam(required = false) String phone,
                   @RequestParam String password,
                   @RequestParam Role role,
                   @RequestParam(required = false) String shopName,
                   RedirectAttributes ra) {
     email = email.trim().toLowerCase();
     if (users.existsByEmail(email)) {
         ra.addFlashAttribute("err", "Email đã tồn tại trong hệ thống");
         return "redirect:/admin/users";
     }
     if (password.length() < 6) {
         ra.addFlashAttribute("err", "Mật khẩu tối thiểu 6 ký tự");
         return "redirect:/admin/users";
     }
     User u = new User();
     u.setFullName(fullName.trim());
     u.setEmail(email);
     u.setPhone(phone);
     u.setPassword(encoder.encode(password));
     u.setRole(role);
     u.setEnabled(true);
     users.save(u);

     if (role == Role.SELLER) {
         Shop s = new Shop();
         s.setName(shopName == null || shopName.isBlank() ? "Gian hàng của " + fullName : shopName.trim());
         s.setStatus("APPROVED");
         s.setActive(true);
         s.setOwner(u);
         shops.save(s);
     }
     ra.addFlashAttribute("msg", "Đã tạo tài khoản " + email);
     return "redirect:/admin/users";
 }

 @PostMapping("/users/{id}/delete")
 String deleteUser(@PathVariable Long id, RedirectAttributes ra) {
     if (id.equals(cu.get().getId())) {
         ra.addFlashAttribute("err", "Không thể xóa chính mình");
         return "redirect:/admin/users";
     }
     try {
         users.deleteById(id);
         ra.addFlashAttribute("msg", "Đã xóa tài khoản");
     } catch (DataIntegrityViolationException e) {
         ra.addFlashAttribute("err", "Tài khoản đã có dữ liệu liên quan (shop, đơn hàng, báo cáo...), vui lòng dùng nút Khóa thay vì Xóa.");
     }
     return "redirect:/admin/users";
 }
}
