package vn.daoduc.game.dto;

import java.util.List;

/**
 * Người chơi gửi lựa chọn ở một màn đặc biệt. stepIndex + step để server biết đúng màn nào
 * (bấm đúp hoặc gửi trễ sẽ bị bỏ qua). Mỗi màn chỉ dùng vài trường trong số này.
 */
public record ActionRequest(int stepIndex, String step, String choice, String targetId,
                            Integer amount, Integer withdraw, List<String> items) {
}
