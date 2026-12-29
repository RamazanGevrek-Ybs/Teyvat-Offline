public class ProgressionTestLauncher {
    public static void main(String[] args) throws Exception {
        java.nio.file.Files.createDirectories(java.nio.file.Path.of("resources/BinOutput"));
        java.nio.file.Files.createDirectories(java.nio.file.Path.of("resources/ExcelBinOutput"));
        Class.forName("emu.grasscutter.Grasscutter");
        org.junit.platform.console.ConsoleLauncher.main(args);
    }
}
