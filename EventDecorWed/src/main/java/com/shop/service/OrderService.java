package com.shop.service;

import com.shop.entity.*;
import com.shop.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class OrderService {
    private final CartItemRepo cart;
    private final OrderRepo orders;
    private final OrderItemRepo orderItems;

    /** Kiểm tra dịch vụ có nhận được ngày/số khách này không */
    public void checkAvailable(EventService s, LocalDate date, int guests) {
        if (!s.isActive() || !s.getShop().isActive())
            throw new IllegalStateException("Dịch vụ \"" + s.getName() + "\" hiện không còn hoạt động");
        if (date == null || !date.isAfter(LocalDate.now()))
            throw new IllegalStateException("Vui lòng chọn ngày tổ chức trong tương lai");
        if (s.getPricingType() != PricingType.FIXED && guests < 1)
            throw new IllegalStateException("Vui lòng nhập số lượng khách");
        if (s.getCapacity() > 0 && guests > s.getCapacity())
            throw new IllegalStateException("\"" + s.getName() + "\" chỉ phục vụ tối đa " + s.getCapacity() + " khách");
        if (orderItems.countBooked(s, date) >= s.getMaxPerDay())
            throw new IllegalStateException("\"" + s.getName() + "\" đã kín lịch ngày "
                    + date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
    }

    /** Tạo đơn từ giỏ: mỗi nhà cung cấp một đơn, tính cọc 30% */
    @Transactional
    public List<Order> place(User u, String contactName, String phone, String venue, String note, String method) {
        List<CartItem> items = cart.findByUser(u);
        if (items.isEmpty()) throw new IllegalStateException("Giỏ dịch vụ trống");
        Map<Long, List<CartItem>> byShop = items.stream().collect(Collectors.groupingBy(
                ci -> ci.getService().getShop().getId(), LinkedHashMap::new, Collectors.toList()));
        List<Order> result = new ArrayList<>();
        for (List<CartItem> group : byShop.values()) {
            Order o = new Order();
            o.setCustomer(u); o.setShop(group.get(0).getService().getShop());
            o.setContactName(contactName); o.setPhone(phone); o.setVenue(venue); o.setNote(note);
            o.setPaymentMethod("CASH".equals(method) ? "CASH" : "ONLINE");
            BigDecimal total = BigDecimal.ZERO;
            LocalDate first = null;
            for (CartItem ci : group) {
                checkAvailable(ci.getService(), ci.getEventDate(), ci.getGuests());
                OrderItem oi = new OrderItem();
                oi.setBooking(o); oi.setService(ci.getService());
                oi.setEventDate(ci.getEventDate()); oi.setGuests(ci.getGuests()); oi.setAmount(ci.getSubtotal());
                o.getItems().add(oi);
                total = total.add(oi.getAmount());
                if (first == null || ci.getEventDate().isBefore(first)) first = ci.getEventDate();
            }
            o.setTotal(total); o.setEventDate(first);
            o.setDepositAmount(total.multiply(new BigDecimal("0.3")).setScale(0, RoundingMode.HALF_UP));
            result.add(orders.save(o));
        }
        cart.deleteAll(items);
        return result;
    }

    @Transactional
    public void updateStatus(Long id, OrderStatus st) {
        Order o = orders.findById(id).orElseThrow();
        if (o.getStatus() == st) return;
        if (o.getStatus() == OrderStatus.DONE || o.getStatus() == OrderStatus.CANCELLED)
            throw new IllegalStateException("Đơn đã kết thúc, không thể đổi trạng thái");
        if (st == OrderStatus.DONE && "CASH".equals(o.getPaymentMethod())) o.setPaymentStatus("PAID");
        o.setStatus(st);   // hủy đơn -> ngày được trả lại lịch trống tự động
    }

    /** Thanh toán online (giả lập): lần 1 = đặt cọc, lần 2 = phần còn lại. Thay bằng VNPay/MoMo callback khi triển khai thật. */
    @Transactional
    public void pay(Long id) {
        Order o = orders.findById(id).orElseThrow();
        if (o.getStatus() == OrderStatus.CANCELLED) throw new IllegalStateException("Đơn đã hủy");
        switch (o.getPaymentStatus()) {
            case "UNPAID" -> o.setPaymentStatus("DEPOSIT_PAID");
            case "DEPOSIT_PAID" -> o.setPaymentStatus("PAID");
            default -> throw new IllegalStateException("Đơn đã thanh toán đủ");
        }
    }
}
