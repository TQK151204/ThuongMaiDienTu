package com.shop.controller;

import com.shop.config.CurrentUser;
import com.shop.entity.*;
import com.shop.repository.*;
import com.shop.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Phía khách hàng: đặt dịch vụ, thanh toán (cọc 30%), lịch sử */
@Controller @RequiredArgsConstructor
public class OrderController {
    private final CurrentUser cu; private final CartItemRepo cart; private final OrderRepo orders;
    private final OrderService service;
    private final CustomPackageRepo customPackages;

    @GetMapping("/checkout")
    String checkout(Model m) {
        User u = cu.get();
        List<CartItem> items = cart.findByUser(u);
        if (items.isEmpty()) return "redirect:/cart";
        BigDecimal total = items.stream().map(CartItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        m.addAttribute("items", items); m.addAttribute("user", u); m.addAttribute("total", total);
        m.addAttribute("deposit", total.multiply(new BigDecimal("0.3")).setScale(0, RoundingMode.HALF_UP));
        return "checkout";
    }

    @PostMapping("/checkout")
    String place(@RequestParam String contactName, @RequestParam String phone, @RequestParam String venue,
                 @RequestParam(required = false) String note, @RequestParam String paymentMethod,
                 RedirectAttributes ra) {
        try {
            service.place(cu.get(), contactName, phone, venue, note, paymentMethod);
            ra.addFlashAttribute("msg", "Đặt dịch vụ thành công! Nhà cung cấp sẽ sớm xác nhận với bạn.");
            return "redirect:/orders";
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("err", e.getMessage());
            return "redirect:/cart";
        }
    }

   @GetMapping("/orders")
     String history(Model m) {
     User u = cu.get();
     m.addAttribute("orders", orders.findByCustomerOrderByCreatedAtDesc(u));
     m.addAttribute("quotes", customPackages.findByCustomerOrCustomerEmailIgnoreCaseOrderByCreatedAtDesc(u, u.getEmail()));
     return "orders";
    }

    @GetMapping("/orders/{id}")
    String detail(@PathVariable Long id, Model m) { m.addAttribute("o", mine(id)); return "order-detail"; }

    @PostMapping("/orders/{id}/cancel")
    String cancel(@PathVariable Long id, RedirectAttributes ra) {
        Order o = mine(id);
        if (o.getStatus() != OrderStatus.PENDING) ra.addFlashAttribute("err", "Chỉ hủy được đơn đang chờ xác nhận");
        else { service.updateStatus(id, OrderStatus.CANCELLED); ra.addFlashAttribute("msg", "Đã hủy đơn"); }
        return "redirect:/orders/" + id;
    }

    @PostMapping("/orders/{id}/pay")
    String pay(@PathVariable Long id, RedirectAttributes ra) {
        Order o = mine(id);
        if (!"ONLINE".equals(o.getPaymentMethod())) ra.addFlashAttribute("err", "Đơn này thanh toán trực tiếp với nhà cung cấp");
        else if (o.getStatus() == OrderStatus.PENDING && "DEPOSIT_PAID".equals(o.getPaymentStatus()))
            ra.addFlashAttribute("err", "Vui lòng chờ nhà cung cấp xác nhận trước khi thanh toán phần còn lại");
        else {
            try { service.pay(id); ra.addFlashAttribute("msg", "Thanh toán thành công"); }
            catch (IllegalStateException e) { ra.addFlashAttribute("err", e.getMessage()); }
        }
        return "redirect:/orders/" + id;
    }

    private Order mine(Long id) {
        Order o = orders.findById(id).orElseThrow();
        if (!o.getCustomer().getId().equals(cu.get().getId())) throw new AccessDeniedException("Không có quyền");
        return o;
    }
    
   @PostMapping("/orders/quotes/{id}/pay")
 String payQuote(@PathVariable Long id, RedirectAttributes ra) {
     User u = cu.get();
     CustomPackageRequest req = customPackages.findById(id).orElseThrow();
     boolean isMine = (req.getCustomer() != null && req.getCustomer().getId().equals(u.getId()))
             || u.getEmail().equalsIgnoreCase(req.getCustomerEmail());
     if (!isMine) {
         throw new AccessDeniedException("Không có quyền");
     }
     if (!"QUOTED".equals(req.getStatus()) || req.getQuotedPrice() == null) {
         ra.addFlashAttribute("err", "Yêu cầu này chưa có báo giá hợp lệ để thanh toán");
     } else {
         req.setCustomer(u);
         req.setStatus("PAID");
         customPackages.save(req);
         ra.addFlashAttribute("msg", "Thanh toán gói dịch vụ theo yêu cầu thành công!");
     }
     return "redirect:/orders";
 }
}
