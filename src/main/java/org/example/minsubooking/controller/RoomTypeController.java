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
@RequestMapping("/api/room-type")
public class RoomTypeController {

    private final RoomTypeService roomTypeService;
    private final RoomService roomService;
    private final OrderService orderService;

    public RoomTypeController(RoomTypeService roomTypeService,
                              RoomService roomService,
                              OrderService orderService) {
        this.roomTypeService = roomTypeService;
        this.roomService = roomService;
        this.orderService = orderService;
    }

    @GetMapping("/list")
    public List<RoomType> list(@RequestParam(required = false) Long homestayId,
                               @RequestParam(required = false) LocalDate checkInDate,
                               @RequestParam(required = false) LocalDate checkOutDate) {
        if ((checkInDate == null) != (checkOutDate == null)) {
            throw new IllegalArgumentException("请同时填写入住和退房日期");
        }
        if (checkInDate != null && !checkInDate.isBefore(checkOutDate)) {
            throw new IllegalArgumentException("入住日期必须早于退房日期");
        }

        List<RoomType> roomTypes = roomTypeService.lambdaQuery()
                .eq(RoomType::getStatus, 1)
                .eq(homestayId != null, RoomType::getHomestayId, homestayId)
                .list();

        if (checkInDate != null) {
            roomTypes.forEach(roomType -> {
                int count = (int) roomService.lambdaQuery()
                        .eq(Room::getRoomTypeId, roomType.getId())
                        .eq(Room::getStatus, 1)
                        .list()
                        .stream()
                        .filter(room -> orderService.isRoomAvailable(room.getId(), checkInDate, checkOutDate))
                        .count();
                roomType.setAvailableRoomCount(count);
            });
        }
        return roomTypes;
    }

    @PostMapping("/add")
    public String add(@RequestBody RoomType roomType) {
        if (roomType.getStatus() == null) {
            roomType.setStatus(1);
        }

        roomTypeService.save(roomType);

        return "添加成功";
    }

    @GetMapping("/{id}")
    public RoomType getById(@PathVariable Long id) {
        return roomTypeService.getById(id);
    }
}
