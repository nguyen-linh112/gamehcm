package vn.daoduc.game.model;

import java.util.List;

public record Chapter(int id, String title, String intro, List<Question> questions) {
}
