package util;

public class TestContext {

    private static String uploadedFileName;

    public static void setUploadedFileName(String fileName) {
        uploadedFileName = fileName;
    }

    public static String getUploadedFileName() {
        return uploadedFileName;
    }
}