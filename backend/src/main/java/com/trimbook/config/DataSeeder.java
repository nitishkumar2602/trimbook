package com.trimbook.config;

import com.trimbook.entity.*;
import com.trimbook.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BarberRepository barberRepository;
    private final SalonServiceItemRepository serviceRepository;
    private final BarberAvailabilityRepository availabilityRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        // Admin
        userRepository.save(User.builder()
                .name("Admin Owner")
                .email("admin@trimbook.com")
                .passwordHash(passwordEncoder.encode("admin123"))
                .phone("9999900001")
                .role(Role.ADMIN)
                .build());

        // Demo Customer
        userRepository.save(User.builder()
                .name("Rohan Sharma")
                .email("customer@trimbook.com")
                .passwordHash(passwordEncoder.encode("customer123"))
                .phone("9876543210")
                .role(Role.CUSTOMER)
                .build());

        // Barbers
        seedBarber("Aarav Mehta", "barber1@trimbook.com", "barber123", "9876500001",
                "Skin Fades & Classic Cuts", "8 years crafting crisp fades, scissor work, and tailored looks.",
                8, new BigDecimal("4.92"), DayOfWeek.MONDAY);

        seedBarber("Kabir Verma", "barber2@trimbook.com", "barber123", "9876500002",
                "Beard Sculpting & Hot Towel Shaves", "Precision beard styling and traditional straight-razor care.",
                6, new BigDecimal("4.85"), DayOfWeek.TUESDAY);

        seedBarber("Zoya Khan", "barber3@trimbook.com", "barber123", "9876500003",
                "Modern Styling & Hair Spa", "Contemporary layered cuts, texture styling, and scalp treatments.",
                5, new BigDecimal("4.90"), DayOfWeek.WEDNESDAY);

        // Services
        List<SalonServiceItem> services = List.of(
                SalonServiceItem.builder().name("Signature Haircut").category("Haircut")
                        .description("Precision scissor & clipper cut with wash and blow-dry finish.")
                        .durationMinutes(30).price(new BigDecimal("399.00")).active(true).build(),
                SalonServiceItem.builder().name("Skin Fade").category("Haircut")
                        .description("Seamless zero/skin fade blended to perfection with razor line-up.")
                        .durationMinutes(45).price(new BigDecimal("499.00")).active(true).build(),
                SalonServiceItem.builder().name("Beard Sculpt & Trim").category("Beard")
                        .description("Tailored beard shaping, cheek/neck razor clean-up, and beard oil.")
                        .durationMinutes(20).price(new BigDecimal("249.00")).active(true).build(),
                SalonServiceItem.builder().name("Haircut + Beard Combo").category("Combo")
                        .description("Complete grooming session: signature haircut plus full beard sculpt.")
                        .durationMinutes(60).price(new BigDecimal("599.00")).active(true).build(),
                SalonServiceItem.builder().name("Hot Towel Royal Shave").category("Beard")
                        .description("Steam towels, rich lather straight-razor shave, and soothing balm.")
                        .durationMinutes(30).price(new BigDecimal("349.00")).active(true).build(),
                SalonServiceItem.builder().name("Detox Hair Spa").category("Treatment")
                        .description("Deep conditioning scalp massage and restorative keratin steam therapy.")
                        .durationMinutes(45).price(new BigDecimal("699.00")).active(true).build()
        );
        serviceRepository.saveAll(services);

        log.info("TrimBook sample data seeded (admin@trimbook.com, barber1@trimbook.com, customer@trimbook.com)");
    }

    private void seedBarber(String name, String email, String rawPassword, String phone,
                            String specialization, String bio, int exp, BigDecimal rating, DayOfWeek dayOff) {
        User user = userRepository.save(User.builder()
                .name(name)
                .email(email)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .phone(phone)
                .role(Role.BARBER)
                .build());

        Barber barber = barberRepository.save(Barber.builder()
                .user(user)
                .specialization(specialization)
                .bio(bio)
                .experienceYears(exp)
                .rating(rating)
                .active(true)
                .build());

        for (DayOfWeek day : DayOfWeek.values()) {
            availabilityRepository.save(BarberAvailability.builder()
                    .barber(barber)
                    .dayOfWeek(day)
                    .startTime(LocalTime.of(9, 0))
                    .endTime(LocalTime.of(20, 0))
                    .dayOff(day == dayOff)
                    .build());
        }
    }
}
