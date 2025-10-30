package buckshot.common.protocol;
import java.io.Serializable;
/**
 * Mục đích: Định nghĩa các hằng số (Enum) cho tất cả các hành động mà Client có thể thực hiện (Bắn, Dùng Item).
 */
public enum UserAction implements Serializable {
    SHOOT_SELF,
    SHOOT_OPPONENT
}
