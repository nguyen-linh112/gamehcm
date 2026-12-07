package vn.daoduc.game.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Xác định yêu cầu có đến từ chính laptop chạy game không, để người ngoài không tạo được phòng.
 *
 * Khi chơi qua Cloudflare Tunnel, kết nối tới server cũng đến từ 127.0.0.1 (chương trình cloudflared),
 * nên phải xét thêm địa chỉ thật mà nó ghi trong header.
 */
@Component
public class LocalMachine {

    private static final Set<String> LOOPBACK = Set.of("127.0.0.1", "::1", "0:0:0:0:0:0:0:1", "::ffff:127.0.0.1");
    private static final List<String> FORWARDED_HEADERS = List.of("X-Forwarded-For", "Cf-Connecting-Ip");

    private final boolean localOnly;

    public LocalMachine(@Value("${game.create-room-local-only:true}") boolean localOnly) {
        this.localOnly = localOnly;
    }

    /** Có được tạo phòng không. */
    public boolean mayCreateRoom(HttpServletRequest request) {
        return !localOnly || isThisMachine(request);
    }

    public boolean isThisMachine(HttpServletRequest request) {
        if (!LOOPBACK.contains(request.getRemoteAddr())) {
            return false;
        }
        // Mọi địa chỉ được chuyển tiếp cũng phải là máy này. Kẻ giả header "127.0.0.1" vẫn bị lộ,
        // vì Cloudflare ghi nối thêm địa chỉ thật của họ vào sau.
        for (String header : FORWARDED_HEADERS) {
            for (String line : Collections.list(request.getHeaders(header))) {
                for (String address : line.split(",")) {
                    if (!LOOPBACK.contains(address.strip())) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
