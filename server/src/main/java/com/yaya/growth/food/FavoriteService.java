package com.yaya.growth.food;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yaya.growth.common.BizException;
import com.yaya.growth.food.mapper.UserFavoriteMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FavoriteService {

    private static final Set<String> TYPES = Set.of("RECIPE", "PRODUCT", "ARTICLE");

    private final UserFavoriteMapper favoriteMapper;

    public FavoriteService(UserFavoriteMapper favoriteMapper) {
        this.favoriteMapper = favoriteMapper;
    }

    public long add(long userId, String targetType, long targetId) {
        String type = normalizeType(targetType);
        UserFavorite existing = find(userId, type, targetId);
        if (existing != null) {
            return existing.getId();
        }
        UserFavorite favorite = new UserFavorite();
        favorite.setUserId(userId);
        favorite.setTargetType(type);
        favorite.setTargetId(targetId);
        try {
            favoriteMapper.insert(favorite);
        } catch (DuplicateKeyException ignored) {
            // 并发重复收藏保持幂等
            return find(userId, type, targetId).getId();
        }
        return favorite.getId();
    }

    public void remove(long userId, long favoriteId) {
        UserFavorite favorite = favoriteMapper.selectById(favoriteId);
        if (favorite == null) {
            throw BizException.notFound("收藏不存在");
        }
        if (!favorite.getUserId().equals(userId)) {
            throw BizException.forbidden("无权操作该收藏");
        }
        favoriteMapper.deleteById(favoriteId);
    }

    public Set<Long> favoritedIds(long userId, String targetType) {
        return favoriteMapper.selectList(Wrappers.<UserFavorite>lambdaQuery()
                        .eq(UserFavorite::getUserId, userId)
                        .eq(UserFavorite::getTargetType, normalizeType(targetType)))
                .stream().map(UserFavorite::getTargetId).collect(Collectors.toSet());
    }

    public List<FavoriteItem> list(long userId, String targetType) {
        return favoriteMapper.selectList(Wrappers.<UserFavorite>lambdaQuery()
                        .eq(UserFavorite::getUserId, userId)
                        .eq(UserFavorite::getTargetType, normalizeType(targetType))
                        .orderByDesc(UserFavorite::getId))
                .stream().map(f -> new FavoriteItem(f.getId(), f.getTargetId())).toList();
    }

    /** 按对象取消收藏，未收藏时直接返回，保持幂等。 */
    public void removeByTarget(long userId, String targetType, long targetId) {
        UserFavorite favorite = find(userId, normalizeType(targetType), targetId);
        if (favorite != null) {
            favoriteMapper.deleteById(favorite.getId());
        }
    }

    public boolean isFavorited(long userId, String targetType, long targetId) {
        return find(userId, normalizeType(targetType), targetId) != null;
    }

    private UserFavorite find(long userId, String type, long targetId) {
        return favoriteMapper.selectOne(Wrappers.<UserFavorite>lambdaQuery()
                .eq(UserFavorite::getUserId, userId)
                .eq(UserFavorite::getTargetType, type)
                .eq(UserFavorite::getTargetId, targetId));
    }

    private String normalizeType(String targetType) {
        String type = targetType == null ? "" : targetType.trim().toUpperCase();
        if (!TYPES.contains(type)) {
            throw BizException.badRequest("收藏类型仅支持 RECIPE/PRODUCT/ARTICLE");
        }
        return type;
    }

    public record FavoriteItem(Long favoriteId, Long targetId) {
    }
}
