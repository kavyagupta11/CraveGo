package com.cravego.services;

import com.cravego.db.DatabaseConnection;
import com.cravego.db.DatabaseInitializer;
import com.cravego.db.FilePersistenceService;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// # ==============================================================================
// # Project Title: CraveGo – Smart & Quick Food Ordering System
// # Module: User Favorite Food Items Service
// # ==============================================================================

public class FavoriteService {
    private static final String FAVORITES_FILE = "favorites.dat";
    private final Map<Integer, Set<Integer>> favoritesByUser = new ConcurrentHashMap<>();

    public FavoriteService() {
        loadFavorites();
        loadFromDatabase();
    }

    @SuppressWarnings("unchecked")
    private void loadFavorites() {
        Map<Integer, Set<Integer>> saved = FilePersistenceService.loadObject(FAVORITES_FILE, Map.class);
        if (saved != null) {
            favoritesByUser.putAll(saved);
        }
    }

    private void persistFavorites() {
        Map<Integer, Set<Integer>> copy = new HashMap<>();
        for (Map.Entry<Integer, Set<Integer>> entry : favoritesByUser.entrySet()) {
            copy.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }
        FilePersistenceService.saveObject(FAVORITES_FILE, copy);
    }

    public void loadFromDatabase() {
        DatabaseInitializer.ensureSchemaUpgrades();
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) return;

        try (PreparedStatement ps = conn.prepareStatement("SELECT user_id, item_id FROM user_favorites");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int uid = rs.getInt("user_id");
                int iid = rs.getInt("item_id");
                favoritesByUser.computeIfAbsent(uid, k -> ConcurrentHashMap.newKeySet()).add(iid);
            }
            persistFavorites();
        } catch (SQLException ignored) {}
    }

    public boolean isFavorite(int userId, int itemId) {
        if (userId <= 0) return false;
        Set<Integer> favs = favoritesByUser.get(userId);
        return favs != null && favs.contains(itemId);
    }

    public Set<Integer> getFavoriteItemIds(int userId) {
        if (userId <= 0) return new HashSet<>();
        Set<Integer> favs = favoritesByUser.get(userId);
        return favs != null ? new HashSet<>(favs) : new HashSet<>();
    }

    public void addFavorite(int userId, int itemId) {
        if (userId <= 0) return;
        favoritesByUser.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(itemId);
        persistFavorites();

        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT IGNORE INTO user_favorites (user_id, item_id) VALUES (?, ?)")) {
                ps.setInt(1, userId);
                ps.setInt(2, itemId);
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        }
    }

    public boolean removeFavorite(int userId, int itemId) {
        if (userId <= 0) return false;
        Set<Integer> favs = favoritesByUser.get(userId);
        boolean removed = favs != null && favs.remove(itemId);
        if (removed) {
            persistFavorites();
            Connection conn = DatabaseConnection.getConnection();
            if (conn != null) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM user_favorites WHERE user_id = ? AND item_id = ?")) {
                    ps.setInt(1, userId);
                    ps.setInt(2, itemId);
                    ps.executeUpdate();
                } catch (SQLException ignored) {}
            }
        }
        return removed;
    }
}
