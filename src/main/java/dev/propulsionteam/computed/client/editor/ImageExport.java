package dev.propulsionteam.computed.client.editor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import dev.propulsionteam.computed.Computed;

/** Writes a PNG to disk and then tries to put it on the system clipboard using the platform's own tools. */
public final class ImageExport {
    private ImageExport() {}

    public record Result(Path file, boolean copied) {
    }

    public static Result save(byte[] png, Path directory, String name) throws IOException {
        Files.createDirectories(directory);
        Path tmp = directory.resolve(name + ".tmp");
        Path file = directory.resolve(name);
        Files.write(tmp, png);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        return new Result(file, copyToClipboard(file));
    }

    private static boolean copyToClipboard(Path file) {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String path = file.toAbsolutePath().toString();
        try {
            if (os.contains("win")) {
                String script = "Add-Type -AssemblyName System.Windows.Forms,System.Drawing; "
                        + "$i=[System.Drawing.Image]::FromFile('" + path.replace("'", "''") + "'); "
                        + "[System.Windows.Forms.Clipboard]::SetImage($i); $i.Dispose()";
                return run(new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-STA", "-Command", script));
            }
            if (os.contains("mac")) {
                String script = "set the clipboard to (read (POSIX file \"" + path.replace("\"", "") + "\") as \u00abclass PNGf\u00bb)";
                return run(new ProcessBuilder("osascript", "-e", script));
            }
            if (run(new ProcessBuilder("wl-copy", "--type", "image/png").redirectInput(file.toFile()))) {
                return true;
            }
            return run(new ProcessBuilder("xclip", "-selection", "clipboard", "-t", "image/png", "-i", path));
        } catch (RuntimeException e) {
            Computed.LOGGER.warn("Clipboard copy failed", e);
            return false;
        }
    }

    private static boolean run(ProcessBuilder builder) {
        try {
            Process process = builder.redirectErrorStream(true).start();
            process.getInputStream().transferTo(java.io.OutputStream.nullOutputStream());
            if (!process.waitFor(20, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return false;
            }
            return process.exitValue() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
