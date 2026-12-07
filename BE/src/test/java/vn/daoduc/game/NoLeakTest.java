package vn.daoduc.game;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import vn.daoduc.game.dto.JoinResponse;
import vn.daoduc.game.model.FinalStage;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Chạy một ván có đủ hành vi xấu và tốt, đọc lại MỌI gói tin server đã gửi,
 * khẳng định không gói nào chứa điểm Đức, sổ ẩn, hay tổng Xu (trừ danh sách cướp / chia sẻ).
 */
class NoLeakTest {

    private static final Pattern FORBIDDEN =
            Pattern.compile("duc|moral|heso|coef|hidden|wallet|violated|violation|grade|outcome|chance|loanPrincipal",
                    Pattern.CASE_INSENSITIVE);

    @Test
    void noPayloadContainsVirtueOrHiddenMoney() {
        TestGame game = new TestGame();
        List<JoinResponse> players = new ArrayList<>();
        for (String name : new String[]{"An", "Bình", "Chi", "Dũng"}) {
            players.add(game.online(name));
        }
        game.start();
        JoinResponse an = players.get(0);
        game.goTo(an, "QUESTIONS", 1);
        game.engine.hint(game.host.code(), an.token(), game.play(an).question().seq());
        game.engine.away(game.host.code(), an.token(), true);
        game.engine.back(game.host.code(), an.token());

        for (JoinResponse who : players) {
            game.goTo(who, "FUND", 2);
            game.fund(who, 5, 10);
            game.steal(who, "STEAL", players.get((players.indexOf(who) + 1) % 4), 5);
            game.goTo(who, "ACCUSE", 3);
            game.act(who, null, players.get((players.indexOf(who) + 1) % 4).playerId(), null, null, null);
            game.goTo(who, "FINISHED", 0);
        }

        assertClean(game, FORBIDDEN, 200);

        // Sau khi bấm Kết thúc: bảng Xu và màn mở sổ vẫn chưa được lộ Đức
        Mockito.clearInvocations(game.messaging);
        game.end();
        game.engine.reveal(game.host.code(), game.host.hostToken(), FinalStage.LEDGER);
        assertClean(game, Pattern.compile("duc|moral|coef|^title$|personalScore|finalXu|history|wallet|grade",
                Pattern.CASE_INSENSITIVE), 10);
    }

    private void assertClean(TestGame game, Pattern forbidden, int atLeast) {
        List<String> problems = new ArrayList<>();
        int checked = 0;
        for (var call : Mockito.mockingDetails(game.messaging).getInvocations()) {
            Object[] args = call.getArguments();
            JsonNode payload = game.json.valueToTree(args[args.length - 1]);
            inspect(payload, "", forbidden, problems);
            checked++;
        }
        assertTrue(checked > atLeast, "phải kiểm tra được nhiều gói tin, mới có " + checked);
        assertTrue(problems.isEmpty(), () -> "Lộ dữ liệu: " + problems.stream().distinct().toList());
    }

    private void inspect(JsonNode node, String path, Pattern forbidden, List<String> problems) {
        Iterator<String> names = node.fieldNames();
        while (names.hasNext()) {
            String name = names.next();
            String here = path + "." + name;
            if (forbidden.matcher(name).find()) {
                problems.add(here);
            }
            // Tổng Xu chỉ được phép nằm trong danh sách mục tiêu của màn cướp / chia sẻ
            if (name.equalsIgnoreCase("total") && !here.equals(".play.action.targets.total")) {
                problems.add(here);
            }
            inspect(node.get(name), here, forbidden, problems);
        }
        if (node.isArray()) {
            node.forEach(child -> inspect(child, path, forbidden, problems));
        }
    }
}
