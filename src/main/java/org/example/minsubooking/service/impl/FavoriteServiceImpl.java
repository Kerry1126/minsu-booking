package org.example.minsubooking.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.minsubooking.entity.Favorite;
import org.example.minsubooking.mapper.FavoriteMapper;
import org.example.minsubooking.service.FavoriteService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FavoriteServiceImpl extends ServiceImpl<FavoriteMapper, Favorite>
        implements FavoriteService {

    @Override
    public boolean isFavorite(Long userId, Long homestayId) {
        return lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getHomestayId, homestayId)
                .exists();
    }

    @Override
    public boolean addFavorite(Long userId, Long homestayId) {
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setHomestayId(homestayId);
        return save(favorite);
    }

    @Override
    public boolean cancelFavorite(Long userId, Long homestayId) {
        return lambdaUpdate()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getHomestayId, homestayId)
                .remove();
    }

    @Override
    public List<Favorite> listByUserId(Long userId) {
        return lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .orderByDesc(Favorite::getCreateTime)
                .list();
    }
}
