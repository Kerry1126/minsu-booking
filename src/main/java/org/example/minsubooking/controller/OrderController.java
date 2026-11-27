package org.example.minsubooking.controller;

import org.example.minsubooking.entity.Order;
import org.example.minsubooking.entity.Room;
import org.example.minsubooking.entity.RoomType;
import org.example.minsubooking.entity.User;
import org.example.minsubooking.security.JwtAuthenticationFilter;
import org.example.minsubooking.service.OrderService;
import org.example.minsubooking.service.RoomService;
import org.example.minsubooking.service.RoomTypeService;
import org.example.minsubooking.service.UserBehaviorService;
import org.example.minsubooking.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/order")
public class OrderController {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final OrderService orderService;
    private final RoomService roomService;
    private final RoomTypeService roomTypeService;
    private final UserBehaviorService userBehaviorService;
    private final UserService userService;

    public OrderController(OrderService orderService,
                           RoomService roomService,
                           RoomTypeService roomTypeService,
                           UserBehaviorService userBehaviorService,
                           UserService userService) {
        this.orderService = orderService;
        this.roomService = roomService;
        this.roomTypeService = roomTypeService;
        this.userBehaviorService = userBehaviorService;
        this.userService = userService;
    }

    @PostMapping("/add")
    public ResponseEntity<?> add(@RequestBody Order order) {
        Long currentUserId = getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.status(401).body("未认证");
        }

        order.setUserId(currentUserId);
        order.setOrderNo(generateOrderNo());

        if (order.getGuestCount() == null) {
            order.setGuestCount(1);
        }

        order.setStatus("PENDING");

        if (order.getCheckInDate() == null) {
            return ResponseEntity.badRequest().body("入住日期不能为空");
        }
        if (order.getCheckOutDate() == null) {
            return ResponseEntity.badRequest().body("退房日期不能为空");
        }
        if (!order.getCheckInDate().isBefore(order.getCheckOutDate())) {
            return ResponseEntity.badRequest().body("入住日期必须早于退房日期");
        }
        if (order.getGuestCount() < 1) {
            return ResponseEntity.badRequest().body("入住人数必须大于等于1");
        }
        if (order.getHomestayId() == null) {
            return ResponseEntity.badRequest().body("民宿不能为空");
        }
        if (order.getRoomTypeId() == null) {
            return ResponseEntity.badRequest().body("房型不能为空");
        }

        RoomType roomType = roomTypeService.getById(order.getRoomTypeId());
        if (roomType == null) {
            return ResponseEntity.badRequest().body("房型不存在");
        }
        if (!Integer.valueOf(1).equals(roomType.getStatus())) {
            return ResponseEntity.badRequest().body("房型当前不可预订");
        }
        if (roomType.getHomestayId() != null
                && !order.getHomestayId().equals(roomType.getHomestayId())) {
            return ResponseEntity.badRequest().body("房型不属于所选民宿");
        }
        if (roomType.getMaxGuests() != null && order.getGuestCount() > roomType.getMaxGuests()) {
            return ResponseEntity.badRequest().body("入住人数超过该房型最大入住人数");
        }

        if (roomType.getPrice() == null) {
            return ResponseEntity.badRequest().body("房型价格不能为空");
        }
        long nights = ChronoUnit.DAYS.between(order.getCheckInDate(), order.getCheckOutDate());
        if (nights <= 0) {
            return ResponseEntity.badRequest().body("入住晚数必须大于0");
        }
        BigDecimal totalPrice = roomType.getPrice().multiply(BigDecimal.valueOf(nights));
        order.setTotalPrice(totalPrice);

        List<Room> candidates;
        if (order.getRoomId() == null) {
            candidates = roomService.lambdaQuery()
                    .eq(Room::getRoomTypeId, order.getRoomTypeId())
                    .eq(Room::getStatus, 1)
                    .list();
        } else {
            Room requestedRoom = roomService.getById(order.getRoomId());
            if (requestedRoom == null) {
                return ResponseEntity.badRequest().body("房间不存在");
            }
            candidates = List.of(requestedRoom);
        }

        for (Room candidate : candidates) {
            if (candidate == null || !belongsToBooking(candidate, order, roomType)) {
                continue;
            }
            order.setRoomId(candidate.getId());
            if (orderService.createOrder(order)) {
                userBehaviorService.record(currentUserId, order.getHomestayId(), "ORDER");
                syncUserContact(currentUserId, order);
                return ResponseEntity.ok(order);
            }
        }
        return ResponseEntity.badRequest().body("该房型在所选日期已订完，请更换房型或日期");
    }

    @GetMapping("/list")
    public ResponseEntity<?> list() {
        Long currentUserId = getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.status(401).body("未认证");
        }

        List<Order> orders = orderService.lambdaQuery()
                .eq(Order::getUserId, currentUserId)
                .orderByDesc(Order::getCreateTime)
                .list();
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        Long currentUserId = getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.status(401).body("未认证");
        }

        Order order = orderService.getById(id);
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        if (!currentUserId.equals(order.getUserId())) {
            return ResponseEntity.status(403).body("无权访问该订单");
        }
        return ResponseEntity.ok(order);
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<?> cancel(@PathVariable Long id) {
        Long currentUserId = getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.status(401).body("未认证");
        }

        Order order = orderService.getById(id);
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        if (!currentUserId.equals(order.getUserId())) {
            return ResponseEntity.status(403).body("无权取消该订单");
        }
        if (!"PENDING".equals(order.getStatus())) {
            return ResponseEntity.badRequest().body("当前订单状态不允许取消");
        }

        LocalDateTime checkInTime = order.getCheckInDate().atStartOfDay();
        Duration durationUntilCheckIn = Duration.between(LocalDateTime.now(), checkInTime);
        int refundRate = durationUntilCheckIn.compareTo(Duration.ofHours(72)) > 0 ? 100 : 0;
        BigDecimal refundAmount = order.getTotalPrice() == null
                ? BigDecimal.ZERO.setScale(2)
                : order.getTotalPrice()
                .multiply(BigDecimal.valueOf(refundRate))
                .divide(BigDecimal.valueOf(100))
                .setScale(2);

        if (!orderService.cancelOrder(order)) {
            return ResponseEntity.internalServerError().body("取消失败");
        }

        return ResponseEntity.ok(Map.of(
                "message", "取消成功",
                "refundRate", refundRate,
                "refundAmount", refundAmount));
    }

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof JwtAuthenticationFilter.JwtUserPrincipal jwtUserPrincipal) {
            return jwtUserPrincipal.userId();
        }
        return null;
    }

    private boolean belongsToBooking(Room room, Order order, RoomType roomType) {
        if (!order.getRoomTypeId().equals(room.getRoomTypeId())) {
            return false;
        }
        if (room.getHomestayId() != null) {
            return order.getHomestayId().equals(room.getHomestayId());
        }
        return roomType.getHomestayId() == null || order.getHomestayId().equals(roomType.getHomestayId());
    }

    private String generateOrderNo() {
        String orderNo;
        do {
            orderNo = "ORD" + System.currentTimeMillis() + String.format("%06d", RANDOM.nextInt(1_000_000));
        } while (orderService.lambdaQuery()
                .eq(Order::getOrderNo, orderNo)
                .exists());
        return orderNo;
    }

    private void syncUserContact(Long userId, Order order) {
        User user = userService.getById(userId);
        if (user == null) {
            return;
        }
        user.setNickname(order.getContactName());
        user.setPhone(order.getContactPhone());
        userService.updateById(user);
    }
}
