// Backend source file for FileUtil.
package org.example.bookmanage.util;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.example.bookmanage.exception.ServiceException;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Component
public class FileUtil {
    private final static  Logger LOGGER = LoggerFactory.getLogger(FileUtil.class);

    

    public static String FILE_BASE_PATH = System.getProperty("user.dir") + "/files/";

    @Value("${file.base-path:}")
    private String configuredBasePath;

    @PostConstruct
    public void initBasePath() {
        if (configuredBasePath != null && !configuredBasePath.isBlank()) {
            FILE_BASE_PATH = configuredBasePath.endsWith("/") ? configuredBasePath : configuredBasePath + "/";
            LOGGER.info("文件存储根目录已从配置覆盖：{}", FILE_BASE_PATH);
        } else {
            LOGGER.info("文件存储根目录使用默认值：{}", FILE_BASE_PATH);
        }
    }
    
    public static Path getProjectRootPath() throws IOException {

        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath*:.");
        if (resources.length == 0) {
            throw new IOException("Cannot find project root path.");
        }
        
        File rootDir = resources[0].getFile();
        return rootDir.toPath();
    }

    
    public static String saveFile(MultipartFile file, String folderName, String baseDir) {
        String originalFilename = file.getOriginalFilename();
        assert originalFilename != null;
        long timestamp = System.currentTimeMillis();
        String extension = ""; 

        
        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex > 0) {
            extension = originalFilename.substring(dotIndex);
        }

        String dFileName = timestamp + extension;

        
        Path projectRootPath = null;
        try {
            projectRootPath = Paths.get(FILE_BASE_PATH);
            Path fileDirectory = projectRootPath.resolve(baseDir);

            
            if (folderName != null && !folderName.isEmpty()) {
                fileDirectory = fileDirectory.resolve(folderName);
            }

            if (!Files.exists(fileDirectory)) {
                Files.createDirectories(fileDirectory); 
            }
            Path uploadFilePath = fileDirectory.resolve(dFileName);

            if ("img".equals(baseDir)) {
                try (InputStream raw = file.getInputStream();
                     BufferedInputStream bis = new BufferedInputStream(raw)) {
                    bis.mark(64);
                    byte[] header = bis.readNBytes(32);
                    if (!ImageContentValidator.isAllowedRasterImage(header, header.length)) {
                        LOGGER.warn("拒绝保存：非允许的图片格式（按文件头校验），文件名={}", originalFilename);
                        throw new ServiceException("仅支持 JPG、PNG、GIF、WebP 格式的有效图片");
                    }
                    bis.reset();
                    Files.copy(bis, uploadFilePath, StandardCopyOption.REPLACE_EXISTING);
                }
            } else {
                File uploadFile = uploadFilePath.toFile();
                file.transferTo(uploadFile);
            }
            LOGGER.info("File saved at: {}", uploadFilePath.toAbsolutePath());
        } catch (IOException e) {
            LOGGER.error("文件保存失败: {}", e.getMessage(), e);
            return null;
        }

        
        String relativePath = "/" + baseDir + "/" + (folderName != null && !folderName.isEmpty() ? folderName + "/" : "") + dFileName;
        return relativePath;
    }

    
    public static String saveImage(MultipartFile file, String folderName) {
        return saveFile(file, folderName, "img");
    }

    
    public static String saveVideo(MultipartFile file, String folderName) {
        return saveFile(file, folderName, "videos");
    }
    

    public static boolean deleteFile(String filename) {
        try {
            
            Path filePath = Paths.get(FILE_BASE_PATH, filename);
            if (Files.exists(filePath)) {
                Files.delete(filePath);
                LOGGER.info("File deleted: {}", filePath);
                return true;
            } else {
                LOGGER.warn("File not found: {}", filePath);
                return false;
            }
        } catch (Exception e) {
            LOGGER.error("Error deleting file: {}", filename, e);
            return false;
        }
    }

    public static void writeToFile(String fileName, String content) throws IOException {
        
        File file = new File(fileName);

        
        LOGGER.info("Writing to file: {}", file.getAbsolutePath());

        
        try (FileWriter fileWriter = new FileWriter(file)) {
            fileWriter.write(content);
        }

    }
}
