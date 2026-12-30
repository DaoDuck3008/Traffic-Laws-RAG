import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

/**
 * Sinh JWT để thử API ở máy local, chạy từ thư mục gốc project: java
 * scripts/DevToken.java
 */
public class DevToken {

    private static final Path CONFIG = Path.of("src/main/resources/application-local.yml");

    public static void main(String[] args) throws Exception {
        String secret = Files.readAllLines(CONFIG).stream()
                .map(String::strip)
                .filter(line -> line.startsWith("secret:"))
                .map(line -> line.substring("secret:".length()).strip())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Không thấy app.security.jwt.secret trong " + CONFIG));
        long exp = System.currentTimeMillis() / 1000 + 3600;
        String data = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}") + "."
                + encode("{\"sub\":\"dev-user\",\"workspace_id\":\"dev\",\"exp\":" + exp + "}");
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        System.out.print(data + "." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8))) + "\n");
    }

    private static String encode(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
