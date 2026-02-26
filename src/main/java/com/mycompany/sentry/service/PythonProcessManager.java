package com.mycompany.sentry.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Service quản lý lifecycle của Python process.
 * Khởi động và dừng Python service khi Spring Boot start/stop.
 */
@Service
public class PythonProcessManager {

    private static final Logger log = LoggerFactory.getLogger(PythonProcessManager.class);
    
    private Process pythonProcess;
    private final String pythonScriptPath;
    private final String pythonExecutable;
    private final boolean autoStartEnabled;
    private final int port;
    private final String workingDirectory;

    public PythonProcessManager(
            @Value("${python.auto-start.enabled:true}") boolean autoStartEnabled,
            @Value("${python.script.path:}") String pythonScriptPath,
            @Value("${python.executable:python}") String pythonExecutable,
            @Value("${python.port:5001}") int port,
            @Value("${python.working-directory:}") String workingDirectory) {
        
        this.autoStartEnabled = autoStartEnabled;
        this.pythonScriptPath = pythonScriptPath;
        this.pythonExecutable = pythonExecutable;
        this.port = port;
        this.workingDirectory = workingDirectory.isEmpty() ? null : workingDirectory;
    }

    /**
     * Khởi động Python service.
     * @return true nếu khởi động thành công, false nếu không
     */
    public boolean startPythonService() {
        if (!autoStartEnabled) {
            log.info("Python auto-start đã bị tắt trong cấu hình");
            return false;
        }

        if (pythonScriptPath == null || pythonScriptPath.isEmpty()) {
            log.warn("Đường dẫn Python script không được cấu hình. Bỏ qua auto-start.");
            return false;
        }

        File scriptFile = new File(pythonScriptPath);
        if (!scriptFile.exists()) {
            log.error("Không tìm thấy file Python script tại: {}", pythonScriptPath);
            return false;
        }

        try {
            log.info("Đang khởi động Python service từ: {}", pythonScriptPath);
            
            List<String> command = new ArrayList<>();
            command.add(pythonExecutable);
            command.add(pythonScriptPath);

            ProcessBuilder processBuilder = new ProcessBuilder(command);
            
            // Thiết lập working directory nếu được cấu hình
            if (this.workingDirectory != null) {
                File workDir = new File(this.workingDirectory);
                if (workDir.exists() && workDir.isDirectory()) {
                    processBuilder.directory(workDir);
                    log.info("Working directory: {}", workDir.getAbsolutePath());
                }
            } else {
                // Mặc định dùng thư mục chứa script
                processBuilder.directory(scriptFile.getParentFile());
            }

            // Thiết lập environment variables
            processBuilder.environment().put("HANDWRITING_PORT", String.valueOf(port));
            
            // Redirect output để có thể xem logs
            processBuilder.redirectErrorStream(true);
            
            pythonProcess = processBuilder.start();
            
            // Đọc output trong thread riêng để tránh block
            new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(pythonProcess.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        log.info("[Python Service] {}", line);
                    }
                } catch (IOException e) {
                    log.error("Lỗi khi đọc output từ Python process", e);
                }
            }).start();

            // Đợi một chút để kiểm tra xem process có chạy được không
            Thread.sleep(1000);
            
            if (pythonProcess.isAlive()) {
                log.info("Python service đã khởi động thành công trên port {}", port);
                return true;
            } else {
                log.error("Python service không thể khởi động. Exit code: {}", 
                    pythonProcess.exitValue());
                return false;
            }
            
        } catch (IOException e) {
            log.error("Lỗi khi khởi động Python service", e);
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Thread bị gián đoạn khi khởi động Python service", e);
            return false;
        }
    }

    /**
     * Dừng Python service.
     */
    public void stopPythonService() {
        if (pythonProcess != null && pythonProcess.isAlive()) {
            log.info("Đang dừng Python service...");
            try {
                // Thử dừng gracefully trước
                pythonProcess.destroy();
                
                // Đợi tối đa 5 giây
                boolean terminated = pythonProcess.waitFor(5, java.util.concurrent.TimeUnit.SECONDS);
                
                if (!terminated) {
                    // Force kill nếu không dừng được
                    log.warn("Python service không dừng sau 5 giây, force kill...");
                    pythonProcess.destroyForcibly();
                    pythonProcess.waitFor();
                }
                
                log.info("Python service đã dừng");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Lỗi khi dừng Python service", e);
                if (pythonProcess.isAlive()) {
                    pythonProcess.destroyForcibly();
                }
            }
        }
    }

    /**
     * Kiểm tra xem Python service có đang chạy không.
     */
    public boolean isRunning() {
        return pythonProcess != null && pythonProcess.isAlive();
    }

    /**
     * Được gọi khi Spring Boot shutdown để dừng Python process.
     */
    @PreDestroy
    public void cleanup() {
        stopPythonService();
    }
}

