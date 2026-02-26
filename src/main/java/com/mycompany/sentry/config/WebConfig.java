package com.mycompany.sentry.config;

import com.mycompany.sentry.security.DictionaryRateLimitingInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

import java.nio.file.Paths;
import java.util.Locale;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private DictionaryRateLimitingInterceptor dictionaryRateLimitingInterceptor;

    @Bean
    public ResourceBundleMessageSource messageSource() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasenames("messages");
        source.setDefaultEncoding("UTF-8");
        source.setUseCodeAsDefaultMessage(true);
        return source;
    }

    /**
     * Sửa: Đổi sang CookieLocaleResolver
     * Nó sẽ lưu ngôn ngữ người dùng chọn vào một cookie.
     * Note: setCookieName và setCookieMaxAge đã deprecated nhưng vẫn là cách chính thức
     */
    @Bean
    @SuppressWarnings({"deprecation", "null"})
    public LocaleResolver localeResolver() {
        CookieLocaleResolver resolver = new CookieLocaleResolver();
        resolver.setDefaultLocale(Locale.forLanguageTag("vi")); // Mặc định tiếng Việt - sử dụng forLanguageTag thay vì constructor deprecated
        resolver.setCookieName("user-lang"); // Tên của cookie - method này vẫn hoạt động nhưng deprecated
        resolver.setCookieMaxAge(java.time.Duration.ofDays(30)); // 30 ngày - sử dụng Duration thay vì Integer
        return resolver;
    }

    /**
     * Mới: Thêm Interceptor để lắng nghe tham số URL
     * Ví dụ: ?lang=en hoặc ?lang=vi
     */
    @Bean
    public LocaleChangeInterceptor localeChangeInterceptor() {
        LocaleChangeInterceptor lci = new LocaleChangeInterceptor();
        lci.setParamName("lang"); // Tên tham số trên URL
        return lci;
    }

    /**
     * Mới: Đăng ký Interceptor với Spring
     */
    @Override
    @SuppressWarnings("null")
    public void addInterceptors(@NonNull InterceptorRegistry registry) {
        HandlerInterceptor interceptor = localeChangeInterceptor();
        registry.addInterceptor(interceptor);
        
        // Đăng ký rate limiting cho dictionary API
        registry.addInterceptor(dictionaryRateLimitingInterceptor)
                .addPathPatterns("/api/dictionary/search");
    }
    
    /**
     * Cấu hình để serve static files từ thư mục uploads/
     */
    @Override
    @SuppressWarnings("null")
    public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
        // Serve files từ /uploads/ URL path
        String uploadPath = Paths.get("uploads").toAbsolutePath().toString().replace("\\", "/");
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadPath + "/");
    }
    
    /**
     * Cấu hình UTF-8 cho message converters để xử lý đúng encoding
     */
    @Override
    public void configureMessageConverters(java.util.List<org.springframework.http.converter.HttpMessageConverter<?>> converters) {
        org.springframework.http.converter.StringHttpMessageConverter stringConverter = 
            new org.springframework.http.converter.StringHttpMessageConverter(java.nio.charset.StandardCharsets.UTF_8);
        stringConverter.setWriteAcceptCharset(false);
        converters.add(0, stringConverter);
    }
}