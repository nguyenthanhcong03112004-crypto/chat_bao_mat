package backend.controller;

import backend.model.ShopItem;
import backend.repository.ShopRepository;
import java.sql.SQLException;
import java.util.List;

public class ShopController {
    private ShopRepository shopRepository;

    public ShopController() {
        this.shopRepository = new ShopRepository();
    }

    public List<ShopItem> getShopItems() {
        try {
            return shopRepository.findAll();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    public boolean addItem(ShopItem item) {
        try {
            return shopRepository.save(item);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateItem(ShopItem item) {
        try {
            return shopRepository.update(item);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteItem(int id) {
        try {
            return shopRepository.delete(id);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
