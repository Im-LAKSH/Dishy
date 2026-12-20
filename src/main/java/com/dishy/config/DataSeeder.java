package com.dishy.config;

import com.dishy.entity.MenuItem;
import com.dishy.entity.Restaurant;
import com.dishy.entity.User;
import com.dishy.repository.MenuItemRepository;
import com.dishy.repository.RestaurantRepository;
import com.dishy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@Profile({"h2", "dev"})
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0 || restaurantRepository.count() > 0) {
            return;
        }

        User customer = userRepository.save(User.builder()
                .name("Alex Johnson")
                .email("alex@example.com")
                .password(passwordEncoder.encode("customer123"))
                .role("CUSTOMER")
                .address("742 Evergreen Terrace, Apt 4B")
                .phone("555-0199")
                .build());

        User marco = userRepository.save(User.builder()
                .name("Chef Marco")
                .email("marco@bellaitalia.com")
                .password(passwordEncoder.encode("owner123"))
                .role("RESTAURANT_OWNER")
                .address("101 Main Street, Foodville")
                .phone("555-0288")
                .build());

        User yuki = userRepository.save(User.builder()
                .name("Chef Yuki")
                .email("yuki@sakurasushi.com")
                .password(passwordEncoder.encode("owner123"))
                .role("RESTAURANT_OWNER")
                .address("204 Cherry Blossom Way")
                .phone("555-0344")
                .build());

        userRepository.save(User.builder()
                .name("System Admin")
                .email("admin@dishy.com")
                .password(passwordEncoder.encode("admin123"))
                .role("ADMIN")
                .address("Dishy HQ, Tech Park")
                .phone("555-0999")
                .build());

        Restaurant bella = restaurantRepository.save(Restaurant.builder()
                .name("Bella Italia Bistro")
                .cuisine("Italian")
                .description("Wood-fired Neapolitan pies, bronze-cut pastas, and espresso-soaked classics made to order.")
                .address("101 Main Street, Foodville")
                .imageUrl("https://images.unsplash.com/photo-1555396273-367ea4eb4db5?auto=format&fit=crop&w=1000&q=85")
                .owner(marco)
                .build());

        Restaurant sakura = restaurantRepository.save(Restaurant.builder()
                .name("Sakura Sushi Bar")
                .cuisine("Japanese")
                .description("Line-caught nigiri, charred edamame, crispy tempura rolls, and slow-simmered broths.")
                .address("204 Cherry Blossom Way")
                .imageUrl("https://images.unsplash.com/photo-1579871494447-9811cf80d66c?auto=format&fit=crop&w=1000&q=85")
                .owner(yuki)
                .build());

        Restaurant spice = restaurantRepository.save(Restaurant.builder()
                .name("Saffron & Ember")
                .cuisine("Indian")
                .description("Tandoor-charred skewers, velvety heirloom curries, and blistered garlic naan straight from clay ovens.")
                .address("58 Market Lane, Midtown")
                .imageUrl("https://images.unsplash.com/photo-1585937421612-70a008356fbe?auto=format&fit=crop&w=1000&q=85")
                .owner(yuki)
                .build());

        menuItemRepository.saveAll(List.of(
                // Bella Italia Bistro
                MenuItem.builder()
                        .restaurant(bella)
                        .name("Bruschetta al Pomodoro")
                        .description("Charred sourdough rubbed with roasted garlic, heirloom tomatoes, torn basil, and cold-pressed olive oil.")
                        .price(new BigDecimal("8.99"))
                        .category("Appetizers")
                        .isVegetarian(true)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1572695157366-5e585ab2b69f?auto=format&fit=crop&w=600&q=80")
                        .build(),
                MenuItem.builder()
                        .restaurant(bella)
                        .name("Margherita DOP")
                        .description("Blistered 72-hour dough with San Marzano tomatoes, fior di latte mozzarella, and sweet basil.")
                        .price(new BigDecimal("14.99"))
                        .category("Mains")
                        .isVegetarian(true)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1604382354936-07c5d9983bd3?auto=format&fit=crop&w=600&q=80")
                        .build(),
                MenuItem.builder()
                        .restaurant(bella)
                        .name("Truffle Fettuccine")
                        .description("Silky handmade egg ribbons tossed with aged Parmigiano-Reggiano, black pepper, and black truffle butter.")
                        .price(new BigDecimal("17.50"))
                        .category("Mains")
                        .isVegetarian(true)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1645112411341-6c4fd023714a?auto=format&fit=crop&w=600&q=80")
                        .build(),
                MenuItem.builder()
                        .restaurant(bella)
                        .name("Spicy Vodka Rigatoni")
                        .description("Calabrian chili tomato cream sauce finished with crispy pancetta and basil breadcrumbs.")
                        .price(new BigDecimal("18.25"))
                        .category("Mains")
                        .isVegetarian(false)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1621996346565-e3dbc646d9a9?auto=format&fit=crop&w=600&q=80")
                        .build(),
                MenuItem.builder()
                        .restaurant(bella)
                        .name("Blood Orange Spritz")
                        .description("Chilled Sicilian blood orange soda over crushed ice with a twist of rosemary (non-alcoholic).")
                        .price(new BigDecimal("4.75"))
                        .category("Beverages")
                        .isVegetarian(true)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?auto=format&fit=crop&w=600&q=80")
                        .build(),
                MenuItem.builder()
                        .restaurant(bella)
                        .name("Classic Tiramisu")
                        .description("Savoiardi biscuits steeped in dark roast espresso, layered with whipped mascarpone and cocoa.")
                        .price(new BigDecimal("7.50"))
                        .category("Desserts")
                        .isVegetarian(true)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1571877227200-a0d98ea607e9?auto=format&fit=crop&w=600&q=80")
                        .build(),

                // Sakura Sushi Bar
                MenuItem.builder()
                        .restaurant(sakura)
                        .name("Charred Chili Edamame")
                        .description("Steamed soybeans blistered with toasted sesame oil, flaky sea salt, and shichimi pepper.")
                        .price(new BigDecimal("5.99"))
                        .category("Appetizers")
                        .isVegetarian(true)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=600&q=80")
                        .build(),
                MenuItem.builder()
                        .restaurant(sakura)
                        .name("Dragon Roll")
                        .description("BBQ freshwater eel, crisp cucumber, and avocado ribbon topped with sweet unagi glaze.")
                        .price(new BigDecimal("18.00"))
                        .category("Mains")
                        .isVegetarian(false)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1611143669185-af224c5e3252?auto=format&fit=crop&w=600&q=80")
                        .build(),
                MenuItem.builder()
                        .restaurant(sakura)
                        .name("Tonkotsu Ramen")
                        .description("Twelve-hour rich pork broth, chashu slices, soft-boiled ajitama egg, scallions, and black garlic oil.")
                        .price(new BigDecimal("16.50"))
                        .category("Mains")
                        .isVegetarian(false)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1569718212165-3a8278d5f624?auto=format&fit=crop&w=600&q=80")
                        .build(),
                MenuItem.builder()
                        .restaurant(sakura)
                        .name("Yuzu Sparkling Tea")
                        .description("Crisp sencha green tea bright with Japanese yuzu citrus and a hint of honey.")
                        .price(new BigDecimal("4.50"))
                        .category("Beverages")
                        .isVegetarian(true)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1556679343-c7306c1976bc?auto=format&fit=crop&w=600&q=80")
                        .build(),
                MenuItem.builder()
                        .restaurant(sakura)
                        .name("Matcha Mochi Trio")
                        .description("Chewy sweet rice dumplings filled with Kyoto ceremonial green tea ice cream.")
                        .price(new BigDecimal("6.50"))
                        .category("Desserts")
                        .isVegetarian(true)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1563805042-7684c019e1cb?auto=format&fit=crop&w=600&q=80")
                        .build(),

                // Saffron & Ember
                MenuItem.builder()
                        .restaurant(spice)
                        .name("Crispy Samosa Chaat")
                        .description("Flaky spiced potato pastries crushed under whipped yogurt, tamarind chutney, and mint.")
                        .price(new BigDecimal("7.99"))
                        .category("Appetizers")
                        .isVegetarian(true)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1601050690597-df0568f70950?auto=format&fit=crop&w=600&q=80")
                        .build(),
                MenuItem.builder()
                        .restaurant(spice)
                        .name("Smoked Butter Chicken")
                        .description("Charred tandoori chicken simmered in velvety fenugreek tomato makhani sauce with garlic naan.")
                        .price(new BigDecimal("17.25"))
                        .category("Mains")
                        .isVegetarian(false)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1603894584373-5ac82b2ae398?auto=format&fit=crop&w=600&q=80")
                        .build(),
                MenuItem.builder()
                        .restaurant(spice)
                        .name("Paneer Tikka Masala")
                        .description("Roasted cottage cheese cubes folded into gently spiced heirloom tomato-cashew gravy.")
                        .price(new BigDecimal("15.50"))
                        .category("Mains")
                        .isVegetarian(true)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1631452180519-c014fe946bc7?auto=format&fit=crop&w=600&q=80")
                        .build(),
                MenuItem.builder()
                        .restaurant(spice)
                        .name("Alphonso Mango Lassi")
                        .description("Thick chilled yogurt smoothie blended with sweet ripe mango and green cardamom.")
                        .price(new BigDecimal("5.25"))
                        .category("Beverages")
                        .isVegetarian(true)
                        .available(true)
                        .imageUrl("https://images.unsplash.com/photo-1571006682851-3b7e0e18a0f0?auto=format&fit=crop&w=600&q=80")
                        .build()
        ));

        log.info("Seeded Dishy demo accounts ({}, {}, {}, admin@dishy.com) and 3 restaurants.",
                customer.getEmail(), marco.getEmail(), yuki.getEmail());
    }
}
