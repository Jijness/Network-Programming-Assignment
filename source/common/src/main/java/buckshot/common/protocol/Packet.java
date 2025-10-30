package buckshot.common.protocol;
import java.io.Serializable;
/**
 * Mục đích: Định nghĩa một "phong bì" (wrapper) chung cho mọi giao tiếp mạng.
 * Chứa một PacketType (loại) và một payload (dữ liệu) Serializable.
 */
public class Packet implements Serializable {
    private final PacketType type;
    private final Serializable payload; // "payload" là dữ liệu bên trong, có thể là bất cứ thứ gì

    public Packet(PacketType type, Serializable payload) {
        this.type = type;
        this.payload = payload;
    }

    public PacketType getType() {
        return type;
    }

    public Serializable getPayload() {
        return payload;
    }
}
