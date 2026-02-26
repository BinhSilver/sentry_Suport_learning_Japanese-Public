package com.mycompany.sentry.config;

import com.mycompany.sentry.service.PythonProcessManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Component tự động khởi động Python service khi Spring Boot application start.
 */
@Component
public class PythonAutoStartup implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PythonAutoStartup.class);

    @Autowired
    private PythonProcessManager pythonProcessManager;

    @Override
    public void run(String... args) throws Exception {
        log.info("=== Khởi động Python Service ===");
        
        // Đợi một chút để Spring Boot hoàn tất khởi động
        Thread.sleep(2000);
        
        boolean started = pythonProcessManager.startPythonService();
        
        if (started) {
            log.info("Python service đã được khởi động tự động");
        } else {
            log.warn("Không thể khởi động Python service tự động. " +
                    "Vui lòng kiểm tra cấu hình trong application.properties");
        }
        
        log.info("Hoàn tất khởi động Python Service");
    }
}

