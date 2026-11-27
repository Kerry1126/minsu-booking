package org.example.minsubooking.controller;

import org.example.minsubooking.entity.Favorite;
import org.example.minsubooking.entity.Homestay;
import org.example.minsubooking.security.JwtAuthenticationFilter;
import org.example.minsubooking.service.FavoriteService;
import org.example.minsubooking.service.HomestayService;
import org.example.minsubooking.service.UserBehaviorService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/favorite")
public class FavoriteController {

    private final FavoriteService favoriteService;
    private final HomestayService homestayService;
    private final UserBehaviorService userBehaviorService;

    public FavoriteController(FavoriteService favoriteService,
                              HomestayService homestayService,
                              UserBehaviorService userBehaviorService) {
        this.favoriteService = favoriteService;
        this.homestayService = homestayService;
        this.userBehaviorService = userBehaviorService;
    }

    @PostMapping("/add")
    public ResponseEntity<String> add(@RequestBody Favorite favorite) {
        Long currentUserId = getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.status(401).body("未认证");
        }
        if (favorite == null || favorite.getHomestayId() == null) {
            return ResponseEntity.badRequest().body("homestayId 不能为空");
        }
        favorite.setUserId(currentUserId);
        if (!homestayService.lambdaQuery().eq(Homestay::getId, favorite.getHomestayId()).exists()) {
            return ResponseEntity.badRequest().body("民宿不存在");
        }
        if (favoriteService.isFavorite(favorite.getUserId(), favorite.getHomestayId())) {
            return ResponseEntity.badRequest().body("已经收藏该民宿");
        }

        try {
            favoriteService.addFavorite(favorite.getUserId(), favorite.getHomestayId());
            userBehaviorService.record(currentUserId, favorite.getHomestayId(), "FAVORITE");
            return ResponseEntity.ok("收藏成功");
        } catch (DuplicateKeyException e) {
            return ResponseEntity.badRequest().body("已经收藏该民宿");
        }
    }

    @DeleteMapping("/delete")
    public ResponseEntity<String> delete(@RequestBody Favorite favorite) {
        Long currentUserId = getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.status(401).body("未认证");
        }
        if (favorite == null || favorite.getHomestayId() == null) {
            return ResponseEntity.badRequest().body("homestayId 不能为空");
        }
        favorite.setUserId(currentUserId);
        if (!favoriteService.isFavorite(currentUserId, favorite.getHomestayId())) {
            return ResponseEntity.badRequest().body("尚未收藏该民宿");
        }

        favoriteService.cancelFavorite(currentUserId, favorite.getHomestayId());
        return ResponseEntity.ok("取消收藏成功");
    }

    @GetMapping("/list")
    public ResponseEntity<?> list() {
        Long currentUserId = getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.status(401).body("未认证");
        }
        return ResponseEntity.ok(favoriteService.listByUserId(currentUserId));
    }

    @GetMapping("/check")
    public ResponseEntity<?> check(@RequestParam(required = false) Long homestayId) {
        Long currentUserId = getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.status(401).body("未认证");
        }
        if (homestayId == null) {
            return ResponseEntity.badRequest().body("homestayId 不能为空");
        }
        return ResponseEntity.ok(favoriteService.isFavorite(currentUserId, homestayId));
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
}
