package util;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.stream.Stream;

import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import util.ExecutionContext;

public final class ExcelUtils {

    private static final String DEFAULT_TESTDATA_DIR = "src/test/resources/testdata";

    private ExcelUtils() {
    }

    public static Path resolveUploadFilePath(String fileName, String configuredPath) {
        Path path = resolveConfiguredPath(configuredPath, fileName);

        if (Files.exists(path)) {
            return copyToCache(path, fileName);
        }

        // Fail fast: the file must exist in the env-specific upload folder.
        // No cross-env fallback search — each environment runs only when its
        // Excel is present in that environment's testdata folder.
        throw new RuntimeException("Upload file not found in env folder: " + path
                + " (configured upload.file.path=" + configuredPath + ")");
    }

    public static String resolveValidationExcelPath(String configuredPath, String uploadName, String uiDisplay) {
        String cachedUploadPath = ExecutionContext.getUploadFilePath();
        if (cachedUploadPath != null && !cachedUploadPath.isBlank() && Files.exists(Paths.get(cachedUploadPath))) {
            return cachedUploadPath;
        }

        Path baseDir = resolveBaseDirectory(configuredPath);

        try (Stream<Path> files = Files.walk(baseDir, 2)) {
            Optional<Path> match = files
                    .filter(candidate -> candidate.toString().toLowerCase().endsWith(".xlsx"))
                    .filter(candidate -> matchesExcelCandidate(candidate, uploadName, uiDisplay))
                    .findFirst();

            if (match.isPresent()) {
                return match.get().toAbsolutePath().toString();
            }
        } catch (Exception e) {
            System.out.println("[VALIDATION] WARN — Excel file search failed: " + e.getMessage());
        }

        if (configuredPath != null && uploadName != null) {
            return Paths.get(configuredPath, uploadName).toString();
        }

        return Paths.get(System.getProperty("user.dir"), DEFAULT_TESTDATA_DIR,
                uploadName == null ? "" : uploadName).toString();
    }

    public static Optional<String> readFirstSheetName(Path path) {
        try (InputStream is = new FileInputStream(path.toFile()); Workbook workbook = WorkbookFactory.create(is)) {
            if (workbook.getNumberOfSheets() > 0) {
                return Optional.ofNullable(workbook.getSheetName(0));
            }
        } catch (Exception ignored) {
        }

        return Optional.empty();
    }

    private static Path resolveConfiguredPath(String configuredPath, String fileName) {
        if (configuredPath == null || configuredPath.isEmpty()) {
            return Paths.get(System.getProperty("user.dir"), DEFAULT_TESTDATA_DIR, fileName);
        }

        Path cfg = Paths.get(configuredPath);
        if (cfg.isAbsolute()) {
            return cfg.resolve(fileName);
        }

        return Paths.get(System.getProperty("user.dir")).resolve(cfg).resolve(fileName);
    }

    private static Path copyToCache(Path source, String fileName) {
        try {
            Path cacheDir = Paths.get(System.getProperty("user.dir"), "target", "upload-cache");
            Files.createDirectories(cacheDir);
            Path target = cacheDir.resolve(fileName);
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return target.toAbsolutePath();
        } catch (IOException e) {
            throw new RuntimeException("Failed to copy upload file to cache: " + source, e);
        }
    }

    private static Path resolveBaseDirectory(String configuredPath) {
        if (configuredPath != null && !configuredPath.isBlank()) {
            Path cfg = Paths.get(configuredPath);
            return cfg.isAbsolute() ? cfg : Paths.get(System.getProperty("user.dir")).resolve(cfg);
        }

        return Paths.get(System.getProperty("user.dir"), DEFAULT_TESTDATA_DIR);
    }

    private static boolean matchesExcelCandidate(Path candidate, String uploadName, String uiDisplay) {
        String fileName = candidate.getFileName().toString();

        if (uploadName != null && !uploadName.isBlank() && fileName.equalsIgnoreCase(uploadName)) {
            return true;
        }
        if (uiDisplay != null && !uiDisplay.isBlank() && fileName.equalsIgnoreCase(uiDisplay)) {
            return true;
        }
        if (uploadName != null && !uploadName.isBlank() && fileName.toLowerCase().contains(uploadName.toLowerCase())) {
            return true;
        }
        if (uiDisplay != null && !uiDisplay.isBlank() && fileName.toLowerCase().contains(uiDisplay.toLowerCase())) {
            return true;
        }

        try (InputStream is = new FileInputStream(candidate.toFile()); Workbook workbook = WorkbookFactory.create(is)) {
            if (workbook.getNumberOfSheets() > 0) {
                String sheetName = workbook.getSheetName(0);
                if (sheetName != null && !sheetName.isBlank()) {
                    if (sheetName.equalsIgnoreCase(uploadName)) {
                        return true;
                    }
                    if (sheetName.equalsIgnoreCase(uiDisplay)) {
                        return true;
                    }
                }
            }
        } catch (Exception ignored) {
        }

        return false;
    }
}