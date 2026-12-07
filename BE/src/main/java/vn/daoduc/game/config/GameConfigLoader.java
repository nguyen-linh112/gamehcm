package vn.daoduc.game.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.util.Random;

@Configuration
public class GameConfigLoader {

    @Bean
    public GameConfig gameConfig(ObjectMapper objectMapper) throws IOException {
        try (InputStream in = new ClassPathResource("game-config.json").getInputStream()) {
            return objectMapper.readValue(in, GameConfig.class);
        }
    }

    /** Nguồn ngẫu nhiên chung (trộn câu hỏi, vận may). Test truyền Random có hạt giống riêng. */
    @Bean
    public Random gameRandom() {
        return new Random();
    }
}
