package backend.model;

import java.sql.Timestamp;

public class UserItem {
    private int userId;
    private int itemId;
    private boolean isEquipped;
    private Timestamp purchasedAt;
    
    // Joined data
    private String itemName;
    private String itemIcon;
    private String itemCategory;

    // Getters and Setters
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    
    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }
    
    public boolean isEquipped() { return isEquipped; }
    public void setEquipped(boolean equipped) { isEquipped = equipped; }
    
    public Timestamp getPurchasedAt() { return purchasedAt; }
    public void setPurchasedAt(Timestamp purchasedAt) { this.purchasedAt = purchasedAt; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getItemIcon() { return itemIcon; }
    public void setItemIcon(String itemIcon) { this.itemIcon = itemIcon; }

    public String getItemCategory() { return itemCategory; }
    public void setItemCategory(String itemCategory) { this.itemCategory = itemCategory; }
}
