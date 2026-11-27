package org.example.minsubooking.controller;

import org.example.minsubooking.entity.Homestay;
import org.example.minsubooking.entity.Order;
import org.example.minsubooking.entity.Room;
import org.example.minsubooking.entity.RoomType;
import org.example.minsubooking.entity.User;
import org.example.minsubooking.security.JwtAuthenticationFilter;
import org.example.minsubooking.service.HomestayService;
import org.example.minsubooking.service.OrderService;
import org.example.minsubooking.service.RoomService;
import org.example.minsubooking.service.RoomTypeService;
import org.example.minsubooking.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserService userService;
    private final HomestayService homestayService;
    private final OrderService orderService;
    private final RoomService roomService;
    private final RoomTypeService roomTypeService;

    public AdminController(UserService userService,
                           HomestayService homestayService,
                           OrderService orderService,
                           RoomService roomService,
                           RoomTypeService roomTypeService) {
        this.userService = userService;
        this.homestayService = homestayService;
        this.orderService = orderService;
        this.roomService = roomService;
        this.roomTypeService = roomTypeService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<?> dashboard() {
        if (!isAdmin()) {
            return ResponseEntity.status(403).body("无管理员权限");
        }

        List<User> users = userService.list();
        List<Homestay> homestays = homestayService.list();
        List<Order> orders = orderService.list();

        long pending = orders.stream()
                .filter(o -> "PENDING".equals(o.getStatus()))
                .count();

        long completed = orders.stream()
                .filter(o -> "COMPLETED".equals(o.getStatus()))
                .count();

        long cancelled = orders.stream()
                .filter(o -> "CANCELLED".equals(o.getStatus()))
                .count();

        BigDecimal revenue = orders.stream()
                .filter(o -> "COMPLETED".equals(o.getStatus()))
                .map(Order::getTotalPrice)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> result = new HashMap<>();
        result.put("userCount", users.size());
        result.put("homestayCount", homestays.size());
        result.put("orderCount", orders.size());
        result.put("pendingOrderCount", pending);
        result.put("completedOrderCount", completed);
        result.put("cancelledOrderCount", cancelled);
        result.put("revenue", revenue);

        return ResponseEntity.ok(result);
    }

    @GetMapping("/users")
    public ResponseEntity<?> users() {
        if (!isAdmin()) {
            return ResponseEntity.status(403).body("无管理员权限");
        }
        return ResponseEntity.ok(userService.list());
    }

    @GetMapping("/homestays")
    public ResponseEntity<?> homestays() {
        if (!isAdmin()) {
            return ResponseEntity.status(403).body("无管理员权限");
        }
        return ResponseEntity.ok(homestayService.list());
    }

    @GetMapping("/orders")
    public ResponseEntity<?> orders() {
        if (!isAdmin()) {
            return ResponseEntity.status(403).body("无管理员权限");
        }

        return ResponseEntity.ok(orderService.lambdaQuery()
                .orderByDesc(Order::getCreateTime)
                .list()
                .stream()
                .map(this::toOrderView)
                .toList());
    }

    @PutMapping("/order/{id}/status")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable Long id,
            @RequestParam String status) {

        if (!isAdmin()) {
            return ResponseEntity.status(403).body("无管理员权限");
        }

        Order order = orderService.getById(id);
        if (order == null) {
            return ResponseEntity.notFound().build();
        }

        if (!isAllowedStatusTransition(order.getStatus(), status)) {
            return ResponseEntity.badRequest().body("订单状态无效");
        }

        if ("CANCELLED".equals(status)) {
            if (!orderService.cancelOrder(order)) {
                return ResponseEntity.internalServerError().body("取消订单失败");
            }
        } else {
            order.setStatus(status);
            orderService.updateById(order);
        }

        return ResponseEntity.ok("操作成功");
    }

    @PutMapping("/homestay/{id}")
    public ResponseEntity<?> updateHomestay(
            @PathVariable Long id,
            @RequestBody Homestay update) {

        if (!isAdmin()) {
            return ResponseEntity.status(403).body("无管理员权限");
        }

        Homestay homestay = homestayService.getById(id);
        if (homestay == null) {
            return ResponseEntity.notFound().build();
        }

        homestay.setName(update.getName());
        homestay.setDescription(update.getDescription());
        homestay.setAddress(update.getAddress());
        homestay.setCoverImage(update.getCoverImage());
        homestay.setPrice(update.getPrice());

        homestayService.updateById(homestay);

        return ResponseEntity.ok("修改成功");
    }

    @PutMapping("/homestay/{id}/status")
    public ResponseEntity<?> updateHomestayStatus(
            @PathVariable Long id,
            @RequestParam Integer status) {

        if (!isAdmin()) {
            return ResponseEntity.status(403).body("无管理员权限");
        }

        Homestay homestay = homestayService.getById(id);
        if (homestay == null) {
            return ResponseEntity.notFound().build();
        }

        homestay.setStatus(status);
        homestayService.updateById(homestay);

        return ResponseEntity.ok("操作成功");
    }

    private boolean isAdmin() {
        var authentication =
                org.springframework.security.core.context.SecurityContextHolder
                        .getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof JwtAuthenticationFilter.JwtUserPrincipal jwtUserPrincipal) {
            return "ADMIN".equalsIgnoreCase(jwtUserPrincipal.role());
        }

        return false;
    }

    private boolean isAllowedStatusTransition(String currentStatus, String targetStatus) {
        return ("PENDING".equals(currentStatus)
                && ("CONFIRMED".equals(targetStatus) || "CANCELLED".equals(targetStatus)))
                || ("CONFIRMED".equals(currentStatus)
                && ("COMPLETED".equals(targetStatus) || "CANCELLED".equals(targetStatus)));
    }

    private Map<String, Object> toOrderView(Order order) {
        Map<String, Object> view = new HashMap<>();
        view.put("id", order.getId());
        view.put("orderNo", order.getOrderNo());
        view.put("userId", order.getUserId());
        view.put("homestayId", order.getHomestayId());
        view.put("roomId", order.getRoomId());
        view.put("roomTypeId", order.getRoomTypeId());
        view.put("checkInDate", order.getCheckInDate());
        view.put("checkOutDate", order.getCheckOutDate());
        view.put("guestCount", order.getGuestCount());
        view.put("totalPrice", order.getTotalPrice());
        view.put("status", order.getStatus());
        view.put("remark", order.getRemark());
        view.put("createTime", order.getCreateTime());

        User user = order.getUserId() == null ? null : userService.getById(order.getUserId());
        Homestay homestay = order.getHomestayId() == null
                ? null : homestayService.getById(order.getHomestayId());
        Room room = order.getRoomId() == null ? null : roomService.getById(order.getRoomId());
        RoomType roomType = order.getRoomTypeId() == null
                ? null : roomTypeService.getById(order.getRoomTypeId());

        view.put("username", user == null ? null : user.getUsername());
        view.put("homestayName", homestay == null ? null : homestay.getName());
        view.put("roomNumber", room == null ? null : room.getRoomNumber());
        view.put("roomTypeName", roomType == null ? null : roomType.getName());
        return view;
    }
}
