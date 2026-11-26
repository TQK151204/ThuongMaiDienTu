package com.shop.controller;

import com.shop.config.CurrentUser;
import com.shop.entity.*;
import com.shop.repository.*;
import lombok.RequiredArgsConstructor;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;

@Controller @RequiredArgsConstructor
public class HomeController {
    private final ServiceRepo services; private final StyleRepo styles; private final CategoryRepo cats;
    private final ShopRepo shops; private final ReportRepo reports; private final OrderItemRepo orderItems;
    private final CurrentUser cu;
    private final CustomPackageRepo customPackages;

    /** Xem dịch vụ + tìm kiếm / lọc (loại sự kiện, danh mục, phong cách, thành phố, số khách, giá) */
    @GetMapping("/")
    String home(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String city,
                @RequestParam(required = false) EventType type, @RequestParam(required = false) Long cat,
                @RequestParam(required = false) Long style, @RequestParam(required = false) Integer guests,
                @RequestParam(required = false) BigDecimal min, @RequestParam(required = false) BigDecimal max,
                @RequestParam(defaultValue = "0") int page, Model m) {
        Page<EventService> p = services.search(q.trim(), city.trim(), type, cat, style, guests, min, max,
                PageRequest.of(Math.max(page, 0), 12, Sort.by("id").descending()));
        m.addAttribute("services", p);
        m.addAttribute("categories", cats.findAll()); m.addAttribute("styles", styles.findAll());
        m.addAttribute("eventTypes", EventType.values());
        m.addAttribute("q", q); m.addAttribute("city", city); m.addAttribute("type", type); m.addAttribute("cat", cat);
        m.addAttribute("style", style); m.addAttribute("guests", guests); m.addAttribute("min", min); m.addAttribute("max", max);
        m.addAttribute("min", min); m.addAttribute("max", max); m.addAttribute("page", page);
       List<EventService> bestSellers = orderItems.findBestSellers(PageRequest.of(0, 4));
        if (bestSellers.isEmpty()) {
        bestSellers = p.getContent().stream().limit(4).toList();
        }
        m.addAttribute("bestSellers", bestSellers);
        return "index";
    }

    @GetMapping("/service/{id}")
    String detail(@PathVariable Long id, Model m) {
        EventService s = services.findById(id).orElseThrow();
        m.addAttribute("s", s);
        m.addAttribute("tomorrow", LocalDate.now().plusDays(1));
        m.addAttribute("fullDates", orderItems.fullDates(s, LocalDate.now(), s.getMaxPerDay()));
        return "service";
    }

    /** Báo cáo vi phạm -> Admin xử lý */
    @PostMapping("/report")
    String report(@RequestParam String targetType, @RequestParam Long targetId,
                  @RequestParam String reason, RedirectAttributes ra) {
        Report r = new Report();
        r.setReporter(cu.get()); r.setReason(reason); r.setTargetId(targetId);
        if ("SHOP".equals(targetType)) {
            r.setTargetType("SHOP"); r.setTargetName(shops.findById(targetId).orElseThrow().getName());
        } else {
            r.setTargetType("SERVICE"); r.setTargetName(services.findById(targetId).orElseThrow().getName());
        }
        reports.save(r);
        ra.addFlashAttribute("msg", "Đã gửi báo cáo, quản trị viên sẽ xem xét.");
        return "redirect:/" + ("SERVICE".equals(r.getTargetType()) ? "service/" + targetId : "");
    }
    /** Trang đối tác: xem dịch vụ của đối tác + gửi yêu cầu tạo gói riêng */
 @GetMapping("/shop/{id}")
 String shopPage(@PathVariable Long id, Authentication auth, Model m) {
     Shop shop = shops.findById(id).orElseThrow();
     m.addAttribute("shop", shop);
     m.addAttribute("services", services.findByShopAndActiveTrue(shop));
     m.addAttribute("tomorrow", LocalDate.now().plusDays(1));
     if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
         try { m.addAttribute("me", cu.get()); } catch (Exception ignored) {}
     }
     return "shop";
 }

 @PostMapping("/shop/{id}/custom-request")
 String createCustomPackage(@PathVariable Long id,
                            @RequestParam String customerName,
                            @RequestParam String customerEmail,
                            @RequestParam String customerPhone,
                            @RequestParam(required = false) List<String> selectedServices,
                            @RequestParam(required = false) LocalDate eventDate,
                            @RequestParam(required = false) Integer guests,
                            @RequestParam String description,
                            Authentication auth,
                            RedirectAttributes ra) {
     Shop shop = shops.findById(id).orElseThrow();
     CustomPackageRequest req = new CustomPackageRequest();
     req.setShop(shop);
     req.setCustomerName(customerName.trim());
     req.setCustomerEmail(customerEmail.trim());
     req.setCustomerPhone(customerPhone.trim());
     req.setSelectedServices(selectedServices != null ? String.join(", ", selectedServices) : "Tư vấn trọn gói");
     req.setEventDate(eventDate);
     req.setGuests(guests);
     req.setDescription(description.trim());
     if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
         try { req.setCustomer(cu.get()); } catch (Exception ignored) {}
     }
     customPackages.save(req);
     ra.addFlashAttribute("msg", "Đã gửi yêu cầu tạo gói dịch vụ! Đối tác sẽ gọi điện tư vấn và báo giá cho bạn.");
     return "redirect:/shop/" + id;
 }
}
