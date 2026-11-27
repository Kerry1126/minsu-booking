package org.example.minsubooking.controller;

import org.example.minsubooking.dto.LoginRequest;
import org.example.minsubooking.dto.LoginResponse;
import org.example.minsubooking.entity.User;
import org.example.minsubooking.security.JwtTokenProvider;
import org.example.minsubooking.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public UserController(UserService userService,
                          PasswordEncoder passwordEncoder,
                          JwtTokenProvider jwtTokenProvider) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @PostMapping("/register")
    public String register(@RequestBody User user) {

        boolean exists = userService.lambdaQuery()
                .eq(User::getUsername, user.getUsername())
                .exists();

        if (exists) {
            return "用户名已存在";
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole("USER");
        user.setStatus(1);

        userService.save(user);

        return "注册成功";
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {

        User dbUser = userService.lambdaQuery()
                .eq(User::getUsername, loginRequest.getUsername())
                .one();

        if (dbUser == null) {
            return ResponseEntity.badRequest().body("用户名不存在");
        }

        if (!Integer.valueOf(1).equals(dbUser.getStatus())) {
            return ResponseEntity.badRequest().body("用户已被禁用");
        }

        if (!passwordEncoder.matches(loginRequest.getPassword(), dbUser.getPassword())) {
            return ResponseEntity.badRequest().body("密码错误");
        }

        String token = jwtTokenProvider.generateToken(dbUser);
        LoginResponse response = new LoginResponse(token, dbUser.getId(), dbUser.getUsername(), dbUser.getRole(),
                dbUser.getNickname(), dbUser.getPhone());
        return ResponseEntity.ok(response);
    }
}
