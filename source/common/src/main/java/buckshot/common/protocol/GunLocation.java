package buckshot.common.protocol;

import java.io.Serializable;

/**
 * Mục đích: Định nghĩa vị trí của súng trên giao diện Client.
 */
public enum GunLocation implements Serializable {
    // Súng ở giữa bàn (trong pha PLAYER_TURN)
    CENTER,
    // Súng ở bên người chơi (trong pha AWAITING_SHOT của mình)
    PLAYER,
    // Súng ở bên đối thủ (khi đang xem đối thủ bắn)
    OPPONENT
}
