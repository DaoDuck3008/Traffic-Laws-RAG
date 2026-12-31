import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Tạo tài khoản, hoặc đổi mật khẩu nếu tên đã có. Chạy từ gốc project, MySQL phải đang
 * chạy: java scripts/CreateUser.java minh
 */
public class CreateUser {

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("Cach dung: java scripts/CreateUser.java <ten-dang-nhap>");
            System.exit(2);
        }
        // tên được ghép vào dòng lệnh nên chặn ký tự lạ ngay từ đây
        if (!args[0].matches("[A-Za-z0-9._-]{3,50}")) {
            System.err.println("Ten dang nhap 3-50 ky tu: chu khong dau, so, . _ -");
            System.exit(2);
        }
        var console = System.console();
        if (console == null) {
            System.err.println("Can chay trong cua so lenh de nhap mat khau.");
            System.exit(2);
        }
        char[] password = console.readPassword("Mat khau (it nhat 8 ky tu, khong hien khi go): ");
        char[] again = console.readPassword("Nhap lai mat khau: ");
        if (password == null || !Arrays.equals(password, again)) {
            System.err.println("Hai lan nhap khong giong nhau.");
            System.exit(1);
        }
        System.exit(create(args[0], new String(password)));
    }

    static int create(String username, String password) throws Exception {
        System.out.println("Dang xu ly, doi khoang nua phut...");
        var windows = System.getProperty("os.name").startsWith("Windows");
        // cổng 0: chạy được cả khi app chính đang mở
        var arguments = "-Dspring-boot.run.arguments=--server.port=0 --app.create-user.username=" + username;
        var builder = windows
                ? new ProcessBuilder("cmd", "/c", ".\\mvnw.cmd", "-q", "spring-boot:run", arguments)
                : new ProcessBuilder("./mvnw", "-q", "spring-boot:run", arguments);
        builder.environment().put("APP_CREATE_USER_PASSWORD", password);
        var process = builder.redirectErrorStream(true).start();
        process.getOutputStream().close();
        var output = new StringBuilder();
        String result = null;
        try (var reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null;) {
                output.append(line).append('\n');
                if (line.startsWith("KET_QUA ")) {
                    result = line.substring("KET_QUA ".length());
                }
            }
        }
        process.waitFor();
        if ("CREATED".equals(result) || "RESET".equals(result)) {
            System.out.println(result.equals("CREATED") ? "Da tao tai khoan " + username
                    : "Da doi mat khau cua " + username + ", cac phien dang mo bi dang xuat");
            return 0;
        }
        System.err.println(result == null ? "Khong khoi dong duoc app:\n" + output
                : "Ten dang nhap 3-50 ky tu (chu khong dau, so, . _ -), mat khau tu 8 ky tu.");
        return 1;
    }
}
