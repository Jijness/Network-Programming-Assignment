package buckshot.common.protocol;

import java.io.Serializable;

/**
 * Mục đích: Định nghĩa các loại Item (vật phẩm) có trong game.
 * (Cần implements Serializable để gửi qua mạng).
 */
public enum ItemType implements Serializable {
    SAW,        // Cưa
    BEER,       // Bia
    HANDCUFFS,  // Còng tay
    CIGARETTE,  // Thuốc lá (Hồi máu)
    MAGNIFYING_GLASS // Kính lúp
}
