package org.example.minsubooking.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.example.minsubooking.entity.Favorite;

import java.util.List;

public interface FavoriteService extends IService<Favorite> {

    boolean isFavorite(Long userId, Long homestayId);

    boolean addFavorite(Long userId, Long homestayId);

    boolean cancelFavorite(Long userId, Long homestayId);

    List<Favorite> listByUserId(Long userId);
}
