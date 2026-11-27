package org.example.minsubooking.controller;

import org.example.minsubooking.entity.Room;
import org.example.minsubooking.entity.RoomType;
import org.example.minsubooking.service.OrderService;
import org.example.minsubooking.service.RoomService;
import org.example.minsubooking.service.RoomTypeService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/room")
public class RoomController {

    private final RoomService roomService;
    private final RoomTypeService roomTypeService;
    private final OrderService orderService;

    public RoomController(RoomService roomService, RoomTypeService roomTypeService, OrderService orderService) {
        this.roomService = roomService;
        this.roomTypeService = roomTypeService;
        this.orderService = orderService;
    }

    @GetMapping("/list")
    public List<Room> list(@RequestParam(required = false) Long roomTypeId,
                           @RequestParam(required = false) LocalDate checkInDate,
                           @RequestParam(required = false) LocalDate checkOutDate) {
        if ((checkInDate == null) != (checkOutDate == null)) {
            throw new IllegalArgumentException("请同时填写入住和退房日期");
        }
        if (checkInDate != null && !checkInDate.isBefore(checkOutDate)) {
            throw new IllegalArgumentException("入住日期必须早于退房日期");
        }

        var query = roomService.lambdaQuery()
                .eq(roomTypeId != null, Room::getRoomTypeId, roomTypeId);

        // 用户端始终按房型查询，只返回可预订房间；后台无房型参数时查看全部房间。
        if (roomTypeId != null) {
            query.eq(Room::getStatus, 1);
        }
        List<Room> rooms = query.list();
        if (checkInDate == null) {
            return rooms;
        }

        return rooms.stream()
                .filter(room -> orderService.isRoomAvailable(room.getId(), checkInDate, checkOutDate))
                .toList();
    }

    @PostMapping("/add")
    public String add(@RequestBody Room room) {
        if (room.getRoomTypeId() == null || room.getRoomNumber() == null || room.getRoomNumber().isBlank()) {
            return "房型和房间号不能为空";
        }

        RoomType roomType = roomTypeService.getById(room.getRoomTypeId());
        if (roomType == null) {
            return "房型不存在";
        }

        // 兼容旧调用：旧数据仅通过 RoomType 关联民宿，新调用显式传 homestayId。
        if (room.getHomestayId() == null) {
            room.setHomestayId(roomType.getHomestayId());
        } else if (roomType.getHomestayId() != null
                && !room.getHomestayId().equals(roomType.getHomestayId())) {
            return "房型不属于所选民宿";
        }

        if (room.getStatus() == null) {
            room.setStatus(1);
        }
        roomService.save(room);
        return "添加成功";
    }

    @GetMapping("/{id}")
    public Room getById(@PathVariable Long id) {
        return roomService.getById(id);
    }

    @PutMapping("/{id}/status")
    public String updateStatus(
            @PathVariable Long id,
            @RequestParam Integer status) {

        Room room = roomService.getById(id);
        if (room == null) {
            return "房间不存在";
        }

        room.setStatus(status);
        roomService.updateById(room);
        return "操作成功";
    }
}
