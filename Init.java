import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.lang.model.SourceVersion;

/**
 * Chạy một lần sau khi clone: chọn công nghệ, xóa phần không dùng, đổi tên
 * package.
 *
 * <pre>
 * java Init.java
 * java Init.java --package=com.mycompany.order --name=order --db=jpa --cache=redis --keep=kafka,elasticsearch --yes
 * </pre>
 *
 * Quy ước để thêm công nghệ mới: khai báo thư mục, file trong PATHS và bọc phần
 * dùng chung (pom, yml, compose, README, test) trong cặp đánh dấu tech:ten.
 * Phần in ra chỉ dùng ký tự ASCII để không bị lỗi font trên terminal Windows.
 */
public class Init {

    private static final String OLD_PACKAGE = "com.example.app";
    private static final String OUTBOUND = "infrastructure/adapter/outbound/";

    /** Đường dẫn tính từ package gốc, có ở main hay test thì xóa ở đó. */
    private static final Map<String, List<String>> PATHS = Map.of(
            "jpa", List.of(OUTBOUND + "mysql/jpa", "ProductApiJpaTest.java"),
            "jdbc", List.of(OUTBOUND + "mysql/jdbc", "ProductApiJdbcTest.java"),
            "caffeine", List.of(OUTBOUND + "cache/caffeine", "ProductCaffeineCacheTest.java"),
            "redis", List.of(OUTBOUND + "cache/redis", "ProductRedisCacheTest.java"),
            "cache", List.of(OUTBOUND + "cache"),
            "kafka", List.of(OUTBOUND + "kafka", "infrastructure/adapter/inbound/kafka", "ProductKafkaTest.java",
                    "application/event", "application/service/ProductEventService.java",
                    "application/port/inbound/ProductEventUseCase.java",
                    "application/port/outbound/ProductEventPublisherPort.java"),
            "elasticsearch", List.of(OUTBOUND + "elasticsearch", "ProductElasticsearchTest.java",
                    "application/port/outbound/ProductSearchPort.java"),
            // phần chỉ có nghĩa khi template còn đủ mọi lựa chọn
            "choice", List.of());

    /** Công nghệ hỏi giữ hay không, mặc định là không. */
    private static final List<String> OPTIONAL = List.of("kafka", "elasticsearch");

    private static final Pattern MARKER = Pattern.compile("\\s*(?:#|//|<!--)\\s*<(/?)tech:(\\w+)>\\s*(?:-->)?\\s*");
    private static final Pattern CHOICE_ANNOTATION = Pattern.compile(
            "\\s*@(ConditionalOnProperty|TestPropertySource)\\(.*\"app\\.(persistence|cache)\\.type.*\\)\\s*");
    private static final Set<String> TEXT_FILES = Set.of("java", "xml", "yml", "example", "md");
    private static final Set<String> SKIPPED_DIRS = Set.of(".git", ".idea", ".vscode", ".mvn", "target", "config");

    private static final BufferedReader INPUT = new BufferedReader(new InputStreamReader(System.in));

    private static final String BOLD = "1";
    private static final String DIM = "2";
    private static final String RED = "31";
    private static final String GREEN = "32";
    private static final String YELLOW = "33";
    private static final String CYAN = "36";
    private static final boolean WINDOWS = System.getProperty("os.name").startsWith("Windows");
    private static final boolean COLOR = supportsColor();

    public static void main(String[] args) throws Exception {
        try {
            run(parse(args));
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.err.println("\n" + color(RED, "[ERROR] ") + e.getMessage());
            System.exit(1);
        }
    }

    private static void run(Map<String, String> options) throws Exception {
        Path root = Path.of("").toAbsolutePath();
        if (!Files.exists(root.resolve("Init.java")) || !Files.exists(root.resolve("pom.xml"))) {
            throw new IllegalStateException("Run this command from the project root");
        }
        boolean autoYes = options.containsKey("yes");
        banner();
        checkGit(root, autoYes);

        String newPackage = option(options, "package", "Package name", "com.example.demo");
        if (!SourceVersion.isName(newPackage) || !newPackage.contains(".")) {
            throw new IllegalArgumentException("Invalid package name (example: com.mycompany.order): " + newPackage);
        }
        String name = option(options, "name", "Project name",
                newPackage.substring(newPackage.lastIndexOf('.') + 1));
        if (!name.matches("[a-z][a-z0-9-]*")) {
            throw new IllegalArgumentException(
                    "Project name may only contain lowercase letters, digits and hyphens: " + name);
        }
        String db = choose(options, "db", "Database access", List.of("jpa", "jdbc"));
        String cache = choose(options, "cache", "Cache", List.of("caffeine", "redis", "none"));
        Set<String> kept = keep(options);

        Set<String> removed = new TreeSet<>(Set.of("jpa", "jdbc", "caffeine", "redis", "choice"));
        removed.addAll(OPTIONAL);
        removed.removeAll(kept);
        removed.remove(db);
        removed.remove(cache);
        if (cache.equals("none")) {
            removed.add("cache");
        }

        Set<String> shown = new TreeSet<>(removed);
        shown.removeAll(Set.of("choice", "cache"));
        section("Summary");
        row("Package", newPackage);
        row("Project", name);
        row("Database", db);
        row("Cache", cache);
        row("Extras", kept.isEmpty() ? "none" : String.join(", ", kept));
        row("Remove", color(YELLOW, String.join(", ", shown)));
        System.out.println();
        if (!autoYes && !confirm("Apply these changes?")) {
            System.out.println("\n" + color(YELLOW, "Cancelled.") + " Nothing was changed.");
            return;
        }

        apply(root, removed, newPackage, name);
        System.out.println("\n" + color(GREEN, "[DONE]") + " " + color(BOLD, name) + " is ready.");
        section("Next steps");
        row("Review", "git status");
        row("Start DB", "docker compose up -d --wait");
        row("Run app", WINDOWS ? ".\\mvnw.cmd spring-boot:run" : "./mvnw spring-boot:run");
    }

    /**
     * Tính hết nội dung mới trước rồi mới ghi, để file đánh dấu sai không làm
     * project dở dang.
     */
    private static void apply(Path root, Set<String> removed, String newPackage, String name) throws IOException {
        Set<Path> deleted = new TreeSet<>();
        for (String source : List.of("src/main/java/", "src/test/java/")) {
            Path base = root.resolve(source + OLD_PACKAGE.replace('.', '/'));
            for (String tech : removed) {
                PATHS.get(tech).stream().map(base::resolve).filter(Files::exists).forEach(deleted::add);
            }
        }

        // bản local không nằm trong git, nên tạo từ file mẫu nếu người dùng chưa có
        Path example = root.resolve("src/main/resources/application-local.yml.example");
        Path local = root.resolve("src/main/resources/application-local.yml");
        Map<Path, String> contents = new LinkedHashMap<>();
        for (Path file : textFiles(root)) {
            if (deleted.stream().noneMatch(file::startsWith)) {
                contents.put(file, transform(file, Files.readString(file), removed, newPackage, name));
            }
        }
        if (!Files.exists(local)) {
            contents.put(local, contents.get(example).replaceFirst("#.*\\R", ""));
        }

        for (Path path : deleted) {
            deleteTree(path);
        }
        for (var entry : contents.entrySet()) {
            Files.writeString(entry.getKey(), entry.getValue());
        }
        for (String source : List.of("src/main/java", "src/test/java")) {
            movePackage(root.resolve(source), newPackage);
        }
        Files.delete(root.resolve("Init.java"));
        try {
            deleteTree(root.resolve("target"));
        } catch (IOException e) {
            System.out.println(color(YELLOW, "[WARN] ")
                    + "Could not delete the target folder (is an IDE using it?). Run: mvnw clean");
        }
    }

    private static List<Path> textFiles(Path root) throws IOException {
        List<Path> result = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : (Iterable<Path>) paths::iterator) {
                Path relative = root.relativize(path);
                String fileName = path.getFileName().toString();
                if (Files.isRegularFile(path)
                        && !SKIPPED_DIRS.contains(relative.getName(0).toString())
                        && !relative.toString().equals("Init.java")
                        && TEXT_FILES.contains(fileName.substring(fileName.lastIndexOf('.') + 1))) {
                    result.add(path);
                }
            }
        }
        return result;
    }

    private static String transform(Path file, String original, Set<String> removed, String newPackage, String name) {
        boolean crlf = original.contains("\r\n");
        String text = original.replace("\r\n", "\n");
        String result = removeBlocks(file, text, removed);
        if (file.toString().endsWith(".java")) {
            result = removeUnusedImport(removeUnusedImport(result, "ConditionalOnProperty"), "TestPropertySource");
        }
        if (!result.equals(text)) {
            // dọn dòng trống thừa và khóa yml rỗng sau khi xóa
            result = result.replaceAll("\n{3,}", "\n\n")
                    .replaceAll("(?m)(^ *#.*\n)?^( *)(app|health):\n(?!\\2 )", "")
                    .replaceAll("\n{3,}", "\n\n").replaceAll("\n\n}\n\\z", "\n}\n");
        }
        result = result.replace(OLD_PACKAGE, newPackage);
        String fileName = file.getFileName().toString();
        if (fileName.equals("pom.xml")) {
            result = result
                    .replace("<groupId>com.example</groupId>",
                            "<groupId>" + newPackage.substring(0, newPackage.lastIndexOf('.')) + "</groupId>")
                    .replace("<artifactId>app</artifactId>", "<artifactId>" + name + "</artifactId>");
        } else if (fileName.startsWith("application")) {
            result = result.replaceFirst("(application:\n    name: )app\n", "$1" + name + "\n");
        } else if (fileName.equals("README.md")) {
            result = result.replaceFirst("# spring-hexagonal-starter", "# " + name);
        }
        return crlf ? result.replace("\n", "\r\n") : result;
    }

    private static String removeBlocks(Path file, String text, Set<String> removed) {
        StringBuilder out = new StringBuilder();
        Deque<String> open = new ArrayDeque<>();
        for (String line : text.split("\n", -1)) {
            Matcher marker = MARKER.matcher(line);
            if (marker.matches()) {
                String tech = marker.group(2);
                if (!PATHS.containsKey(tech)) {
                    throw new IllegalStateException("Unknown marker 'tech:" + tech + "' in " + file);
                }
                if (marker.group(1).isEmpty()) {
                    open.push(tech);
                } else if (open.isEmpty() || !open.pop().equals(tech)) {
                    throw new IllegalStateException("Mismatched marker 'tech:" + tech + "' in " + file);
                }
            } else if (open.stream().noneMatch(removed::contains) && !CHOICE_ANNOTATION.matcher(line).matches()) {
                out.append(line).append('\n');
            }
        }
        if (!open.isEmpty()) {
            throw new IllegalStateException("Missing closing marker for 'tech:" + open.peek() + "' in " + file);
        }
        out.setLength(out.length() - 1);
        return out.toString();
    }

    private static String removeUnusedImport(String text, String type) {
        String withoutImport = text.replaceFirst("(?m)^import [\\w.]+\\." + type + ";\n", "");
        return withoutImport.contains(type) ? text : withoutImport;
    }

    private static void movePackage(Path sourceRoot, String newPackage) throws IOException {
        Path from = sourceRoot.resolve(OLD_PACKAGE.replace('.', '/'));
        Path to = sourceRoot.resolve(newPackage.replace('.', '/'));
        if (from.equals(to)) {
            return;
        }
        // qua thư mục tạm, vì package mới có thể nằm trong package cũ
        Path temp = sourceRoot.resolve("__init__");
        Files.move(from, temp);
        for (Path dir = from.getParent(); !dir.equals(sourceRoot) && isEmpty(dir); dir = dir.getParent()) {
            Files.delete(dir);
        }
        Files.createDirectories(to.getParent());
        Files.move(temp, to);
    }

    private static boolean isEmpty(Path dir) throws IOException {
        try (Stream<Path> children = Files.list(dir)) {
            return children.findAny().isEmpty();
        }
    }

    private static void deleteTree(Path path) throws IOException {
        if (!Files.exists(path)) {
            return;
        }
        List<Path> paths;
        try (Stream<Path> walk = Files.walk(path)) {
            paths = walk.sorted(Comparator.reverseOrder()).toList();
        }
        for (Path each : paths) {
            Files.deleteIfExists(each);
        }
    }

    private static void checkGit(Path root, boolean autoYes) throws IOException, InterruptedException {
        String status = null;
        if (Files.exists(root.resolve(".git"))) {
            Process git = new ProcessBuilder("git", "status", "--porcelain").directory(root.toFile())
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            String output = new String(git.getInputStream().readAllBytes());
            status = git.waitFor() == 0 ? output : null;
        }
        if (status == null) {
            System.out.println(color(YELLOW, "[WARN] ")
                    + "This is not a git repository, so the changes cannot be undone.");
            if (!autoYes && !confirm("Continue anyway?")) {
                throw new IllegalStateException("Stopped. Run 'git init' and commit first.");
            }
        } else if (!status.isBlank()) {
            throw new IllegalStateException("You have uncommitted changes. Commit them first so this can be undone.");
        }
    }

    private static Map<String, String> parse(String[] args) {
        Map<String, String> options = new HashMap<>();
        for (String arg : args) {
            String[] parts = arg.split("=", 2);
            String key = parts[0].replaceFirst("^--", "");
            boolean valid = key.equals("yes") ? parts.length == 1
                    : Set.of("package", "name", "db", "cache", "keep").contains(key) && parts.length == 2;
            if (!arg.startsWith("--") || !valid) {
                throw new IllegalArgumentException("Invalid option: " + arg
                        + "\nUsage: java Init.java --package= --name= --db=jpa|jdbc --cache=caffeine|redis|none --keep=kafka,elasticsearch --yes");
            }
            options.put(key, parts.length == 2 ? parts[1] : "");
        }
        return options;
    }

    private static String option(Map<String, String> options, String key, String question, String defaultValue)
            throws IOException {
        if (options.containsKey(key)) {
            return options.get(key);
        }
        return options.containsKey("yes") ? defaultValue : ask(question, defaultValue);
    }

    private static String choose(Map<String, String> options, String key, String question, List<String> values)
            throws IOException {
        String answer;
        if (options.containsKey(key) || options.containsKey("yes")) {
            answer = options.getOrDefault(key, values.get(0));
        } else {
            section(question);
            for (int i = 0; i < values.size(); i++) {
                System.out.println("    " + color(CYAN, (i + 1) + ")") + " " + values.get(i)
                        + (i == 0 ? color(DIM, "  (default)") : ""));
            }
            answer = ask("Choose", "1");
        }
        if (answer.matches("[1-9]") && Integer.parseInt(answer) <= values.size()) {
            return values.get(Integer.parseInt(answer) - 1);
        }
        if (!values.contains(answer)) {
            throw new IllegalArgumentException("Invalid choice for " + key + ": " + answer);
        }
        return answer;
    }

    private static Set<String> keep(Map<String, String> options) throws IOException {
        Set<String> kept = new TreeSet<>();
        if (options.containsKey("keep") || options.containsKey("yes")) {
            for (String tech : options.getOrDefault("keep", "").split(",")) {
                if (!tech.isBlank() && !OPTIONAL.contains(tech.strip())) {
                    throw new IllegalArgumentException("Unknown technology: " + tech + ". Available: " + OPTIONAL);
                }
                if (!tech.isBlank()) {
                    kept.add(tech.strip());
                }
            }
            return kept;
        }
        section("Optional technologies");
        for (String tech : OPTIONAL) {
            if (confirm("Keep " + color(CYAN, tech) + "?")) {
                kept.add(tech);
            }
        }
        return kept;
    }

    private static boolean confirm(String question) throws IOException {
        return Set.of("y", "yes").contains(read(question + color(DIM, " [y/N]")).toLowerCase());
    }

    private static String ask(String question, String defaultValue) throws IOException {
        String answer = read(question + color(DIM, " [" + defaultValue + "]"));
        return answer.isEmpty() ? defaultValue : answer;
    }

    private static String read(String prompt) throws IOException {
        System.out.print("  " + prompt + color(GREEN, " > "));
        System.out.flush();
        String line = INPUT.readLine();
        return line == null ? "" : line.strip();
    }

    private static void banner() {
        String line = "=".repeat(52);
        System.out.println("\n" + color(CYAN, line));
        System.out.println("  " + color(BOLD, "Spring Hexagonal Starter"));
        System.out.println("  " + color(DIM, "Keep what you need, remove the rest."));
        System.out.println(color(CYAN, line) + "\n");
    }

    private static void section(String title) {
        System.out.println("\n  " + color(BOLD, title));
    }

    private static void row(String label, String value) {
        System.out.println("    " + color(DIM, String.format("%-10s", label)) + value);
    }

    private static String color(String code, String text) {
        return COLOR ? "\u001B[" + code + "m" + text + "\u001B[0m" : text;
    }

    /**
     * Tắt màu khi ghi ra file, trên CI, hoặc terminal Windows cũ. FORCE_COLOR và
     * NO_COLOR để ép bật, tắt.
     */
    private static boolean supportsColor() {
        Map<String, String> env = System.getenv();
        if (env.containsKey("NO_COLOR") || env.containsKey("FORCE_COLOR")) {
            return !env.containsKey("NO_COLOR");
        }
        return System.console() != null && (!WINDOWS
                || Stream.of("WT_SESSION", "TERM_PROGRAM", "TERM", "ConEmuANSI").anyMatch(env::containsKey));
    }
}
