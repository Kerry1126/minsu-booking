package org.example.minsubooking.controller;

import org.example.minsubooking.entity.Homestay;
import org.example.minsubooking.service.HomestayService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/homestay")
public class HomestayController {

    private final HomestayService homestayService;

    public HomestayController(HomestayService homestayService) {
        this.homestayService = homestayService;
    }

    @GetMapping("/list")
    public List<Homestay> list() {
        return homestayService.lambdaQuery()
                .eq(Homestay::getStatus, 1)
                .list();
    }

    @PostMapping("/add")
    public String add(@RequestBody Homestay homestay) {
        homestay.setStatus(1);

        if (homestay.getScore() == null) {
            homestay.setScore(new java.math.BigDecimal("5.00"));
        }

        homestayService.save(homestay);

        return "添加成功";
    }
}
