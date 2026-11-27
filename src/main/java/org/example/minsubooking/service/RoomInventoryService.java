package org.example.minsubooking.service;

import org.example.minsubooking.entity.Order;

import java.time.LocalDate;
import java.util.List;

public interface RoomInventoryService {

    boolean reserve(Order order);

    void release(Order order);

    List<LocalDate> bookingDates(LocalDate checkInDate, LocalDate checkOutDate);
}
