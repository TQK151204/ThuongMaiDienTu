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
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

/** Nhà cung cấp chỉ thao tác trên dữ liệu của mình; Admin thao tác trên tất cả */
@Controller @RequestMapping("/seller") @RequiredArgsConstructor
public class SellerController {
    private final CurrentUser cu; private final ShopRepo shops; private final ServiceRepo services;
    private final StyleRepo styles; private final CategoryRepo cats; private final OrderRepo orders;
    private final OrderService orderService;
    private final CustomPackageRepo customPackages;

    private boolean admin(User u) { return u.getRole() == Role.ADMIN; }
    private Shop myShop(User u) { return shops.findByOwner(u).orElse(null); }
    private void check(User u, Shop s) {
        if (admin(u)) return;
        Shop mine = myShop(u);
        if (mine == null || s == null || !mine.getId().equals(s.getId()))
            throw new AccessDeniedException("Không phải dữ liệu của bạn");
    }
    private void lookups(Model m) {
        m.addAttribute("styles", styles.findAll()); m.addAttribute("categories", cats.findAll());
        m.addAttribute("pricingTypes", PricingType.values()); m.addAttribute("eventTypes", EventType.values());
    }
    private List<Order> myOrders(User u) {
        return admin(u) ? orders.findAllByOrderByCreatedAtDesc() : orders.findByShopOrderByCreatedAtDesc(myShop(u));
    }

    // ----- Quản lý dịch vụ -----
    @GetMapping("/services")
    String list(Model m) {
        User u = cu.get();
        m.addAttribute("services", admin(u) ? services.findByActiveTrue() : services.findByShopAndActiveTrue(myShop(u)));
        return "seller/services";
    }

    @GetMapping("/services/new")
    String newForm(Model m) { m.addAttribute("s", new EventService()); lookups(m); return "seller/service-form"; }

    @GetMapping("/services/{id}/edit")
    String editForm(@PathVariable Long id, Model m) {
        EventService s = services.findById(id).orElseThrow();
        check(cu.get(), s.getShop());
        m.addAttribute("s", s); lookups(m);
        return "seller/service-form";
    }

    @PostMapping("/services/save")
    String save(@RequestParam(required = false) Long id, @RequestParam String name, @RequestParam BigDecimal price,
                @RequestParam PricingType pricingType, @RequestParam EventType eventType,
                @RequestParam(required = false) String city, @RequestParam(defaultValue = "0") int capacity,
                @RequestParam(defaultValue = "1") int maxPerDay, @RequestParam(required = false) String description,
                @RequestParam(required = false) String imageUrl, @RequestParam(required = false) Long styleId,
                @RequestParam(required = false) Long categoryId, RedirectAttributes ra) {
        User u = cu.get();
        EventService s;
        if (id != null) {
            s = services.findById(id).orElseThrow();
            check(u, s.getShop());
        } else {
            Shop shop = myShop(u);
            if (shop == null) { ra.addFlashAttribute("err", "Bạn chưa có hồ sơ nhà cung cấp"); return "redirect:/seller/services"; }
            s = new EventService(); s.setShop(shop);
        }
        s.setName(name); s.setPrice(price); s.setPricingType(pricingType); s.setEventType(eventType);
        s.setCity(city); s.setCapacity(Math.max(capacity, 0)); s.setMaxPerDay(Math.max(maxPerDay, 1));
        s.setDescription(description); s.setImageUrl(imageUrl == null || imageUrl.isBlank() ? null : imageUrl);
        s.setStyle(styleId == null ? null : styles.findById(styleId).orElse(null));
        s.setCategory(categoryId == null ? null : cats.findById(categoryId).orElse(null));
        services.save(s);
        ra.addFlashAttribute("msg", "Đã lưu dịch vụ");
        return "redirect:/seller/services";
    }

    @PostMapping("/services/{id}/delete")
    String delete(@PathVariable Long id, RedirectAttributes ra) {
        EventService s = services.findById(id).orElseThrow();
        check(cu.get(), s.getShop());
        s.setActive(false);   // ẩn mềm để giữ lịch sử đơn
        services.save(s);
        ra.addFlashAttribute("msg", "Đã ẩn dịch vụ");
        return "redirect:/seller/services";
    }

    // ----- Quản lý đơn + cập nhật trạng thái -----
    @GetMapping("/orders")
    String orderList(Model m) {
        List<Order> list = new ArrayList<>(myOrders(cu.get()));
        list.sort(Comparator.comparing(Order::getEventDate, Comparator.nullsLast(Comparator.naturalOrder())));
        m.addAttribute("orders", list);
        m.addAttribute("statuses", OrderStatus.values());
        return "seller/orders";
    }

    @PostMapping("/orders/{id}/status")
    String status(@PathVariable Long id, @RequestParam OrderStatus status, RedirectAttributes ra) {
        check(cu.get(), orders.findById(id).orElseThrow().getShop());
        try { orderService.updateStatus(id, status); ra.addFlashAttribute("msg", "Đã cập nhật trạng thái"); }
        catch (IllegalStateException e) { ra.addFlashAttribute("err", e.getMessage()); }
        return "redirect:/seller/orders";
    }

    // ----- Doanh thu + thống kê biểu đồ -----
    @GetMapping("/revenue")
    String revenue(Model m) {
        List<Order> all = myOrders(cu.get());
        List<Order> done = all.stream().filter(o -> o.getStatus() == OrderStatus.DONE).toList();
        Map<String, BigDecimal> byMonth = new TreeMap<>();
        done.forEach(o -> byMonth.merge(YearMonth.from(o.getEventDate()).toString(), o.getTotal(), BigDecimal::add));
        Map<String, Long> byStatus = all.stream().collect(Collectors.groupingBy(
                o -> o.getStatus().getLabel(), TreeMap::new, Collectors.counting()));
        Map<String, BigDecimal> byService = new LinkedHashMap<>();
        done.forEach(o -> o.getItems().forEach(i -> byService.merge(i.getService().getName(), i.getAmount(), BigDecimal::add)));
        var top = byService.entrySet().stream().sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed()).limit(5).toList();

        m.addAttribute("done", done);
        m.addAttribute("total", done.stream().map(Order::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.addAttribute("orderCount", all.size());
        m.addAttribute("months", byMonth.keySet()); m.addAttribute("monthValues", byMonth.values());
        m.addAttribute("statusLabels", byStatus.keySet()); m.addAttribute("statusValues", byStatus.values());
        m.addAttribute("topLabels", top.stream().map(Map.Entry::getKey).toList());
        m.addAttribute("topValues", top.stream().map(Map.Entry::getValue).toList());
        return "seller/revenue";
    }
    // ----- Quản lý yêu cầu gói dịch vụ (tư vấn & báo giá) -----
 // ----- Quản lý yêu cầu gói dịch vụ (Tư vấn & Gửi báo giá) -----
    @GetMapping("/quotes")
    String quotes(Model m) {
        User u = cu.get();
        List<CustomPackageRequest> list = admin(u)
                ? customPackages.findAllByOrderByCreatedAtDesc()
                : customPackages.findByShopOrderByCreatedAtDesc(myShop(u));
        m.addAttribute("quotes", list);
        return "seller/quotes";
    }

    @PostMapping("/quotes/{id}/consult")
    String markConsulted(@PathVariable Long id, RedirectAttributes ra) {
        CustomPackageRequest req = customPackages.findById(id).orElseThrow();
        check(cu.get(), req.getShop());
        req.setStatus("CONSULTED");
        customPackages.save(req);
        ra.addFlashAttribute("msg", "Đã đánh dấu đã gọi điện tư vấn cho " + req.getCustomerName());
        return "redirect:/seller/quotes";
    }

    @PostMapping("/quotes/{id}/send-quote")
    String sendQuote(@PathVariable Long id,
                     @RequestParam BigDecimal quotedPrice,
                     @RequestParam(required = false) String sellerNote,
                     RedirectAttributes ra) {
        CustomPackageRequest req = customPackages.findById(id).orElseThrow();
        check(cu.get(), req.getShop());
        if (quotedPrice == null || quotedPrice.compareTo(BigDecimal.ZERO) <= 0) {
            ra.addFlashAttribute("err", "Vui lòng nhập số tiền báo giá lớn hơn 0");
            return "redirect:/seller/quotes";
        }
        req.setQuotedPrice(quotedPrice);
        req.setSellerNote(sellerNote);
        req.setStatus("QUOTED");
        customPackages.save(req);
        ra.addFlashAttribute("msg", "Đã gửi báo giá cho khách hàng " + req.getCustomerName() + "!");
        return "redirect:/seller/quotes";
    }

    @PostMapping("/quotes/{id}/cancel")
    String cancelQuote(@PathVariable Long id, RedirectAttributes ra) {
        CustomPackageRequest req = customPackages.findById(id).orElseThrow();
        check(cu.get(), req.getShop());
        req.setStatus("CANCELLED");
        customPackages.save(req);
        ra.addFlashAttribute("msg", "Đã hủy yêu cầu báo giá");
        return "redirect:/seller/quotes";
    }
}
