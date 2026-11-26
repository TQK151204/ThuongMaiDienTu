package com.shop.controller;

import com.shop.config.CurrentUser;
import com.shop.entity.*;
import com.shop.repository.*;
import com.shop.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Controller @RequiredArgsConstructor
public class CartController {
    private final CurrentUser cu; private final CartItemRepo cart; private final ServiceRepo services;
    private final OrderService orderService;

    @GetMapping("/cart")
    String view(Model m) {
        List<CartItem> items = cart.findByUser(cu.get());
        m.addAttribute("items", items);
        m.addAttribute("total", items.stream().map(CartItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add));
        return "cart";
    }

    /** Thêm dịch vụ vào giỏ kèm ngày tổ chức + số khách; kiểm tra lịch trống ngay */
    @PostMapping("/cart/add")
    String add(@RequestParam Long serviceId,
               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate eventDate,
               @RequestParam(defaultValue = "0") int guests, RedirectAttributes ra) {
        User u = cu.get();
        EventService s = services.findById(serviceId).orElseThrow();
        try {
            orderService.checkAvailable(s, eventDate, guests);
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("err", e.getMessage());
            return "redirect:/service/" + serviceId;
        }
        CartItem ci = cart.findByUserAndServiceAndEventDate(u, s, eventDate).orElseGet(() -> {
            CartItem c = new CartItem(); c.setUser(u); c.setService(s); c.setEventDate(eventDate); return c;
        });
        ci.setGuests(guests);
        cart.save(ci);
        ra.addFlashAttribute("msg", "Đã thêm vào giỏ dịch vụ");
        return "redirect:/cart";
    }

    @PostMapping("/cart/update")
    String update(@RequestParam Long id, @RequestParam int guests, RedirectAttributes ra) {
        User u = cu.get();
        cart.findById(id).filter(ci -> ci.getUser().getId().equals(u.getId())).ifPresent(ci -> {
            try {
                orderService.checkAvailable(ci.getService(), ci.getEventDate(), guests);
                ci.setGuests(guests); cart.save(ci);
            } catch (IllegalStateException e) { ra.addFlashAttribute("err", e.getMessage()); }
        });
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove")
    String remove(@RequestParam Long id) {
        User u = cu.get();
        cart.findById(id).filter(ci -> ci.getUser().getId().equals(u.getId())).ifPresent(cart::delete);
        return "redirect:/cart";
    }
}
