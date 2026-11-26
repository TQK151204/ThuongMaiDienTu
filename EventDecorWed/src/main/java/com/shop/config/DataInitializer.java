package com.shop.config;

import com.shop.entity.*;
import com.shop.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

/** Dữ liệu mẫu: admin@shop.com / admin123 ; provider@shop.com / provider123 */
@Component @RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final UserRepo users; private final ShopRepo shops; private final StyleRepo styles;
    private final CategoryRepo cats; private final ServiceRepo services; private final PasswordEncoder encoder;

    @Override
    public void run(String... args) {
        if (!users.existsByEmail("admin@shop.com")) users.save(user("admin@shop.com", "admin123", "Quản trị viên", Role.ADMIN));
        if (styles.count() == 0) for (String n : new String[]{"Sang trọng", "Truyền thống", "Hiện đại", "Sân vườn / Ngoài trời", "Rustic / Vintage"}) {
            Style s = new Style(); s.setName(n); styles.save(s);
        }
        if (cats.count() == 0) for (String n : new String[]{"Nhà hàng & Trung tâm tiệc cưới", "Trang trí & Hoa", "Chụp ảnh & Quay phim",
                "Trang điểm & Váy cưới", "MC - Ban nhạc - Ca sĩ", "Âm thanh & Ánh sáng", "Bánh cưới & Catering",
                "Xe cưới", "Thiệp & Quà tặng", "Wedding Planner trọn gói"}) {
            Category c = new Category(); c.setName(n); cats.save(c);
        }
        if (!users.existsByEmail("provider@shop.com")) {
            User p = users.save(user("provider@shop.com", "provider123", "Nhà cung cấp mẫu", Role.SELLER));
            Shop shop = new Shop(); shop.setName("Rose Wedding Center"); shop.setOwner(p); shop.setDescription("Đơn vị tổ chức tiệc cưới trọn gói");
            shops.save(shop);
            var c = cats.findAll(); var st = styles.findAll();
            demo(shop, "Sảnh tiệc Hoa Hồng (tối đa 500 khách)", "Trung tâm tiệc cưới sang trọng, sân khấu LED, sức chứa 500 khách.",
                 "650000", PricingType.PER_GUEST, EventType.WEDDING, "TP. Hồ Chí Minh", 500, 2, c.get(0), st.get(0));
            demo(shop, "Gói trang trí cổng hoa & sân khấu", "Trang trí cổng hoa tươi, backdrop, bàn gallery theo chủ đề.",
                 "18000000", PricingType.FIXED, EventType.WEDDING, "TP. Hồ Chí Minh", 0, 1, c.get(1), st.get(1));
            demo(shop, "Chụp ảnh phóng sự cưới (2 nhiếp ảnh gia)", "Chụp trọn ngày cưới, giao 300 ảnh chỉnh sửa trong 14 ngày.",
                 "9500000", PricingType.FIXED, EventType.WEDDING, "Toàn quốc", 0, 1, c.get(2), st.get(2));
            demo(shop, "Tiệc sinh nhật / Thôi nôi trọn gói", "Bàn tiệc, trang trí bóng, MC hoạt náo cho bé.",
                 "2500000", PricingType.PER_TABLE, EventType.BIRTHDAY, "Đà Lạt", 200, 2, c.get(9), st.get(3));
        }
    }

    private User user(String email, String pw, String name, Role r) {
        User u = new User(); u.setEmail(email); u.setPassword(encoder.encode(pw)); u.setFullName(name); u.setRole(r); return u;
    }

    private void demo(Shop shop, String name, String desc, String price, PricingType pt, EventType et, String city,
                      int capacity, int perDay, Category cat, Style style) {
        EventService s = new EventService();
        s.setShop(shop); s.setName(name); s.setDescription(desc); s.setPrice(new BigDecimal(price));
        s.setPricingType(pt); s.setEventType(et); s.setCity(city); s.setCapacity(capacity); s.setMaxPerDay(perDay);
        s.setCategory(cat); s.setStyle(style);
        s.setImageUrl("https://placehold.co/600x400/f8d7e0/7a1f3d?text=" + name.split(" ")[0] + "+" + (name.split(" ").length > 1 ? name.split(" ")[1] : ""));
        services.save(s);
    }
}
