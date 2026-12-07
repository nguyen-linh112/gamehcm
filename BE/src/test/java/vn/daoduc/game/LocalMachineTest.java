package vn.daoduc.game;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import vn.daoduc.game.security.LocalMachine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Chỉ laptop chạy game được tạo phòng, kể cả khi mở link công khai qua Cloudflare Tunnel. */
class LocalMachineTest {

    private final LocalMachine guard = new LocalMachine(true);

    private static MockHttpServletRequest from(String remoteAddress) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(remoteAddress);
        return request;
    }

    @Test
    void laptopOpeningLocalhostMayCreate() {
        assertTrue(guard.mayCreateRoom(from("127.0.0.1")));
        assertTrue(guard.mayCreateRoom(from("0:0:0:0:0:0:0:1")));
    }

    @Test
    void phoneOnSameWifiMayNot() {
        assertFalse(guard.mayCreateRoom(from("192.168.1.20")));
    }

    @Test
    void visitorThroughTunnelMayNot() {
        MockHttpServletRequest request = from("127.0.0.1"); // cloudflared chạy ngay trên laptop
        request.addHeader("Cf-Connecting-Ip", "203.0.113.7");
        request.addHeader("X-Forwarded-For", "203.0.113.7");
        assertFalse(guard.mayCreateRoom(request));
    }

    @Test
    void fakingLoopbackHeaderDoesNotHelp() {
        MockHttpServletRequest request = from("127.0.0.1");
        request.addHeader("X-Forwarded-For", "127.0.0.1, 203.0.113.7");
        assertFalse(guard.mayCreateRoom(request));

        MockHttpServletRequest twoLines = from("127.0.0.1");
        twoLines.addHeader("X-Forwarded-For", "127.0.0.1");
        twoLines.addHeader("X-Forwarded-For", "203.0.113.7");
        assertFalse(guard.mayCreateRoom(twoLines));

        MockHttpServletRequest fromOutside = from("192.168.1.20");
        fromOutside.addHeader("X-Forwarded-For", "127.0.0.1");
        assertFalse(guard.mayCreateRoom(fromOutside));
    }

    @Test
    void devProxyOnTheLaptopMayCreate() {
        MockHttpServletRequest request = from("127.0.0.1");
        request.addHeader("X-Forwarded-For", "::1");
        assertTrue(guard.mayCreateRoom(request));
    }

    @Test
    void limitCanBeSwitchedOff() {
        assertTrue(new LocalMachine(false).mayCreateRoom(from("192.168.1.20")));
    }
}
