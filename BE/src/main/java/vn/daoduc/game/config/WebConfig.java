package vn.daoduc.game.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.time.Duration;

/** Bản đóng gói: backend phát luôn giao diện React đã build (nằm trong thư mục static của jar). */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // File trong assets có mã băm trong tên, đổi nội dung là đổi tên, nên cho trình duyệt nhớ lâu
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/assets/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).immutable());

        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .setCacheControl(CacheControl.noCache())
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String path, Resource location) throws IOException {
                        Resource file = super.getResource(path, location);
                        if (file != null || !isPagePath(path)) {
                            return file;
                        }
                        // /host/ABCDE, /play/ABCDE là trang của React: trả index.html để React tự chọn màn
                        return super.getResource("index.html", location);
                    }
                });
    }

    /** Không phải API, không phải WebSocket, không phải tên file (có dấu chấm). */
    static boolean isPagePath(String path) {
        return !path.startsWith("api/") && !path.startsWith("ws/") && !path.contains(".");
    }
}
