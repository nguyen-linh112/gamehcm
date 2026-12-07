package vn.daoduc.game.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.daoduc.game.dto.ServerInfoResponse;
import vn.daoduc.game.security.LocalMachine;

import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Cho màn chiếu biết nên tạo mã QR bằng địa chỉ nào. */
@RestController
public class ServerInfoController {

    private final String publicUrl;

    private final LocalMachine localMachine;

    public ServerInfoController(@Value("${game.public-url:}") String publicUrl, LocalMachine localMachine) {
        this.publicUrl = publicUrl;
        this.localMachine = localMachine;
    }

    @GetMapping("/api/server-info")
    public ServerInfoResponse info(HttpServletRequest request) throws SocketException {
        boolean canCreateRoom = localMachine.mayCreateRoom(request);
        List<String> addresses = new ArrayList<>();
        // Địa chỉ mạng nội bộ chỉ màn chiếu cần, không đưa cho người truy cập từ ngoài
        if (!canCreateRoom) {
            return new ServerInfoResponse(publicUrl.strip(), addresses, false);
        }
        for (NetworkInterface card : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!card.isUp() || card.isLoopback() || card.isVirtual()) {
                continue;
            }
            for (InetAddress address : Collections.list(card.getInetAddresses())) {
                if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                    addresses.add(address.getHostAddress());
                }
            }
        }
        // Máy có card mạng ảo (VMware, Hyper-V...) nên đưa địa chỉ của mạng đang dùng thật lên đầu
        String main = primaryAddress();
        if (addresses.remove(main)) {
            addresses.add(0, main);
        }
        return new ServerInfoResponse(publicUrl.strip(), addresses, true);
    }

    /** Hỏi hệ điều hành sẽ đi ra ngoài bằng địa chỉ nào. UDP connect không gửi gói tin nào. */
    private String primaryAddress() {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.connect(new InetSocketAddress("192.0.2.1", 9)); // địa chỉ dành riêng cho ví dụ
            return socket.getLocalAddress().getHostAddress();
        } catch (SocketException | RuntimeException e) {
            return null;
        }
    }
}
