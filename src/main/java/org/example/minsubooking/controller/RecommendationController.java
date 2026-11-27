package org.example.minsubooking.controller;

import org.example.minsubooking.dto.RecommendationItem;
import org.example.minsubooking.entity.Favorite;
import org.example.minsubooking.entity.Homestay;
import org.example.minsubooking.entity.Order;
import org.example.minsubooking.entity.Room;
import org.example.minsubooking.entity.UserBehavior;
import org.example.minsubooking.security.JwtAuthenticationFilter;
import org.example.minsubooking.service.FavoriteService;
import org.example.minsubooking.service.HomestayService;
import org.example.minsubooking.service.OrderService;
import org.example.minsubooking.service.RoomService;
import org.example.minsubooking.service.UserBehaviorService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/recommendation")
public class RecommendationController {

    private static final Set<String> CLIENT_BEHAVIORS = Set.of("VIEW");

    private final UserBehaviorService userBehaviorService;
    private final FavoriteService favoriteService;
    private final OrderService orderService;
    private final HomestayService homestayService;
    private final RoomService roomService;

    public RecommendationController(UserBehaviorService userBehaviorService,
                                    FavoriteService favoriteService,
                                    OrderService orderService,
                                    HomestayService homestayService,
                                    RoomService roomService) {
        this.userBehaviorService = userBehaviorService;
        this.favoriteService = favoriteService;
        this.orderService = orderService;
        this.homestayService = homestayService;
        this.roomService = roomService;
    }

    @PostMapping("/behavior")
    public ResponseEntity<String> recordBehavior(@RequestBody Map<String, Object> payload) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return ResponseEntity.status(401).body("未认证");
        }
        Object rawHomestayId = payload.get("homestayId");
        String behaviorType = String.valueOf(payload.getOrDefault("behaviorType", ""));
        if (!(rawHomestayId instanceof Number number) || !CLIENT_BEHAVIORS.contains(behaviorType)) {
            return ResponseEntity.badRequest().body("行为参数不正确");
        }
        long homestayId = number.longValue();
        if (!homestayService.lambdaQuery().eq(Homestay::getId, homestayId).exists()) {
            return ResponseEntity.badRequest().body("民宿不存在");
        }
        userBehaviorService.record(userId, homestayId, behaviorType);
        return ResponseEntity.ok("已记录");
    }

    @GetMapping("/list")
    public ResponseEntity<?> list(@RequestParam(defaultValue = "6") int limit) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return ResponseEntity.status(401).body("未认证");
        }
        int safeLimit = Math.max(1, Math.min(limit, 12));
        List<Homestay> homestays = homestayService.lambdaQuery()
                .eq(Homestay::getStatus, 1)
                .list();
        if (homestays.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }

        Map<Long, Integer> preferenceWeights = preferenceWeights(userId);
        Map<Long, Homestay> homestayById = homestays.stream()
                .collect(java.util.stream.Collectors.toMap(Homestay::getId, item -> item));
        List<Homestay> preferred = preferenceWeights.keySet().stream()
                .map(homestayById::get)
                .filter(java.util.Objects::nonNull)
                .toList();
        BigDecimal preferredPrice = preferred.isEmpty() ? null : preferred.stream()
                .map(Homestay::getPrice)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(preferred.size()), 2, java.math.RoundingMode.HALF_UP);
        Set<String> preferredCities = preferred.stream()
                .map(Homestay::getAddress)
                .filter(java.util.Objects::nonNull)
                .map(this::cityPrefix)
                .collect(java.util.stream.Collectors.toSet());
        Map<Long, Long> popularity = popularityScores();

        List<RecommendationItem> items = homestays.stream()
                .map(homestay -> score(homestay, preferenceWeights, preferredPrice, preferredCities, popularity))
                .sorted(Comparator.comparingDouble(RecommendationItem::getScore).reversed())
                .limit(safeLimit)
                .toList();
        return ResponseEntity.ok(items);
    }

    private Map<Long, Integer> preferenceWeights(Long userId) {
        Map<Long, Integer> weights = new HashMap<>();
        userBehaviorService.lambdaQuery().eq(UserBehavior::getUserId, userId).list()
                .forEach(item -> weights.merge(item.getHomestayId(), behaviorWeight(item.getBehaviorType()), Integer::sum));
        favoriteService.listByUserId(userId)
                .forEach(item -> weights.merge(item.getHomestayId(), 4, Integer::sum));
        orderService.lambdaQuery().eq(Order::getUserId, userId)
                .ne(Order::getStatus, "CANCELLED")
                .list()
                .forEach(item -> weights.merge(item.getHomestayId(), 6, Integer::sum));
        return weights;
    }

    private Map<Long, Long> popularityScores() {
        Map<Long, Long> popularity = new HashMap<>();
        userBehaviorService.list().forEach(item -> popularity.merge(item.getHomestayId(),
                (long) behaviorWeight(item.getBehaviorType()), Long::sum));
        favoriteService.list().forEach(item -> popularity.merge(item.getHomestayId(), 4L, Long::sum));
        orderService.lambdaQuery().ne(Order::getStatus, "CANCELLED").list()
                .forEach(item -> popularity.merge(item.getHomestayId(), 6L, Long::sum));
        return popularity;
    }

    private RecommendationItem score(Homestay homestay,
                                     Map<Long, Integer> preferences,
                                     BigDecimal preferredPrice,
                                     Set<String> preferredCities,
                                     Map<Long, Long> popularity) {
        double result = homestay.getScore() == null ? 0 : homestay.getScore().doubleValue() * 12;
        result += Math.min(popularity.getOrDefault(homestay.getId(), 0L), 20L) * 2;
        boolean hasAvailableRoom = roomService.lambdaQuery()
                .eq(Room::getHomestayId, homestay.getId())
                .eq(Room::getStatus, 1)
                .exists();
        if (hasAvailableRoom) {
            result += 10;
        }
        int preference = preferences.getOrDefault(homestay.getId(), 0);
        if (preference > 0) {
            result += preference * 5;
            return new RecommendationItem(homestay, "根据你的浏览、收藏与预订偏好推荐", result);
        }
        if (preferredPrice != null && homestay.getPrice() != null) {
            result += Math.max(0, 20 - homestay.getPrice().subtract(preferredPrice).abs().doubleValue() / 20);
        }
        if (preferredCities.contains(cityPrefix(homestay.getAddress()))) {
            result += 18;
            return new RecommendationItem(homestay, "为你推荐相近目的地的特色民宿", result);
        }
        return new RecommendationItem(homestay, hasAvailableRoom ? "高评分热门民宿，当前有房可订" : "高评分热门民宿", result);
    }

    private int behaviorWeight(String behaviorType) {
        return switch (behaviorType) {
            case "ORDER" -> 6;
            case "FAVORITE" -> 4;
            default -> 1;
        };
    }

    private String cityPrefix(String address) {
        return address == null ? "" : address.substring(0, Math.min(3, address.length()));
    }

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        return principal instanceof JwtAuthenticationFilter.JwtUserPrincipal user ? user.userId() : null;
    }
}
