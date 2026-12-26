import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.*;

/**
 * Dev tool, not part of the mod: writes wiki/reference/<package>.md, every class of a package with its Javadoc
 * (cleaned) and its public members, plus wiki/reference/README.md.
 * Usage (from the project root): {@code java tools/wiki/WikiGen.java .}
 */
public class WikiGen {
    static final String BASE = "net.alexthecreator.immersive_engines";
    static final Pattern TYPE = Pattern.compile("(?m)^(?:public |protected |private )?(?:abstract |final |sealed |non-sealed |static )*(class|interface|enum|record|@interface)\\s+(\\w+)([^{]*)\\{");
    static final Pattern MEMBER = Pattern.compile("(?m)^    (?:@\\w+(?:\\([^)]*\\))?\\s+)*public (?!class|interface|enum|record)((?:static |final |abstract |default |synchronized )*)([\\w<>\\[\\],.? @]+?)\\s+(\\w+)\\s*(\\([^)]*\\))?\\s*(?:throws [\\w., ]+)?[{;=]");

    public static void main(String[] args) throws IOException {
        Path root = Paths.get(args[0]);
        Path src = root.resolve("src/main/java/" + BASE.replace('.', '/'));
        Path test = root.resolve("src/test/java/" + BASE.replace('.', '/'));
        Path out = root.resolve("wiki/reference");
        Files.createDirectories(out);
        Map<String, List<Path>> byPkg = new TreeMap<>();
        try (Stream<Path> s = Files.walk(src)) {
            s.filter(p -> p.toString().endsWith(".java")).forEach(p -> {
                String rel = src.relativize(p.getParent()).toString().replace('\\', '/').replace('/', '.');
                byPkg.computeIfAbsent(rel.isEmpty() ? "(root)" : rel, k -> new ArrayList<>()).add(p);
            });
        }
        Map<String, List<Path>> tests = new TreeMap<>();
        if (Files.exists(test)) try (Stream<Path> s = Files.walk(test)) {
            s.filter(p -> p.toString().endsWith(".java")).forEach(p -> {
                String rel = test.relativize(p.getParent()).toString().replace('\\', '/').replace('/', '.');
                tests.computeIfAbsent(rel.isEmpty() ? "(root)" : rel, k -> new ArrayList<>()).add(p);
            });
        }
        StringBuilder index = new StringBuilder("# Class reference\n\nGenerated from the Javadoc of every class (`WikiGen`). Each page lists the classes of one package with their\nclass comment and public members. For how the parts work together, start with the guides in the wiki root.\n\n| Package | Classes |\n|---|---|\n");
        for (Map.Entry<String, List<Path>> e : byPkg.entrySet()) {
            String pkg = e.getKey();
            List<Path> files = e.getValue();
            files.sort(Comparator.comparing(p -> p.getFileName().toString()));
            String file = pkg.equals("(root)") ? "root.md" : pkg + ".md";
            StringBuilder md = new StringBuilder();
            String full = pkg.equals("(root)") ? BASE : BASE + "." + pkg;
            md.append("# `").append(full).append("`\n\n");
            Path info = files.stream().filter(p -> p.getFileName().toString().equals("package-info.java")).findFirst().orElse(null);
            if (info != null) {
                String doc = firstDoc(Files.readString(info, StandardCharsets.UTF_8), 0);
                if (doc != null) md.append(clean(doc)).append("\n\n");
            }
            List<String> names = new ArrayList<>();
            for (Path p : files) {
                if (p.getFileName().toString().equals("package-info.java")) continue;
                String text = Files.readString(p, StandardCharsets.UTF_8);
                Matcher t = TYPE.matcher(text);
                if (!t.find()) continue;
                String kind = t.group(1), name = t.group(2), rest = t.group(3).replaceAll("\\s+", " ").trim();
                names.add(name);
                md.append("## ").append(name).append("\n\n");
                md.append("*").append(kind).append("*");
                if (!rest.isEmpty()) md.append(" `").append(rest.length() > 160 ? rest.substring(0, 157) + "..." : rest).append("`");
                md.append(" · [source](../../src/main/java/").append(BASE.replace('.', '/')).append('/')
                        .append(pkg.equals("(root)") ? "" : pkg.replace('.', '/') + "/").append(p.getFileName()).append(")\n\n");
                String doc = docBefore(text, t.start());
                md.append(doc == null ? "_No class comment._" : clean(doc)).append("\n\n");
                List<String> members = new ArrayList<>();
                String body = text.substring(t.end());
                Matcher m = MEMBER.matcher(body);
                while (m.find()) {
                    String mods = m.group(1).trim(), type = m.group(2).trim(), mname = m.group(3), params = m.group(4);
                    if (type.equals("new") || type.equals("return")) continue;
                    String sig = params == null ? mname : mname + "(" + paramNames(params) + ")";
                    String d = docBefore(body, m.start());
                    String line = "- `" + sig + "`" + (mods.contains("static") ? " *(static)*" : "") + (params == null ? " — " + type : "");
                    if (d != null) {
                        String s = firstSentence(clean(d));
                        if (!s.isEmpty()) line += (params == null ? ": " : " — ") + s;
                    }
                    members.add(line);
                }
                if (!members.isEmpty()) {
                    md.append("<details><summary>Public members (").append(members.size()).append(")</summary>\n\n");
                    for (String s : members) md.append(s).append('\n');
                    md.append("\n</details>\n\n");
                }
            }
            List<Path> tp = tests.get(pkg);
            if (tp != null) {
                md.append("## Unit tests\n\n");
                tp.sort(Comparator.comparing(p -> p.getFileName().toString()));
                for (Path p : tp) {
                    String text = Files.readString(p, StandardCharsets.UTF_8);
                    Matcher t = TYPE.matcher(text);
                    String doc = t.find() ? docBefore(text, t.start()) : null;
                    md.append("- `").append(p.getFileName().toString().replace(".java", "")).append("`")
                            .append(doc == null ? "" : " — " + firstSentence(clean(doc))).append('\n');
                }
                md.append('\n');
            }
            Files.writeString(out.resolve(file), md.toString(), StandardCharsets.UTF_8);
            index.append("| [").append(full.substring(BASE.length()).isEmpty() ? "(root)" : full.substring(BASE.length() + 1))
                    .append("](").append(file).append(") | ").append(String.join(", ", names)).append(" |\n");
        }
        Files.writeString(out.resolve("README.md"), index.toString(), StandardCharsets.UTF_8);
        System.out.println("packages " + byPkg.size());
    }

    static String paramNames(String params) {
        String p = params.substring(1, params.length() - 1).trim();
        if (p.isEmpty()) return "";
        List<String> names = new ArrayList<>();
        int depth = 0;
        StringBuilder cur = new StringBuilder();
        for (char c : p.toCharArray()) {
            if (c == '<') depth++;
            if (c == '>') depth--;
            if (c == ',' && depth == 0) { names.add(last(cur.toString())); cur.setLength(0); } else cur.append(c);
        }
        names.add(last(cur.toString()));
        return String.join(", ", names);
    }

    static String last(String param) {
        String[] parts = param.trim().split("\\s+");
        return parts[parts.length - 1];
    }

    /** The Javadoc comment ending right before {@code pos} (only annotations/whitespace in between), or null. */
    static String docBefore(String text, int pos) {
        String before = text.substring(0, pos);
        // skip annotations and whitespace backwards
        String trimmed = before.replaceAll("(?s)(\\s*@\\w+(\\.\\w+)*(\\((?:[^()]|\\([^()]*\\))*\\))?\\s*)+$", "");
        trimmed = trimmed.replaceAll("\\s+$", "");
        if (!trimmed.endsWith("*/")) return null;
        int start = trimmed.lastIndexOf("/**");
        if (start < 0 || trimmed.lastIndexOf("/*", trimmed.length() - 3) > start && trimmed.lastIndexOf("/*", trimmed.length() - 3) != start) {
            if (start < 0) return null;
        }
        String between = trimmed.substring(start);
        return between.substring(3, between.length() - 2);
    }

    static String firstDoc(String text, int from) {
        int s = text.indexOf("/**", from);
        if (s < 0) return null;
        int e = text.indexOf("*/", s);
        return text.substring(s + 3, e);
    }

    static String clean(String doc) {
        String s = Arrays.stream(doc.split("\n")).map(l -> l.replaceFirst("^\\s*\\* ?", "")).collect(Collectors.joining("\n")).trim();
        s = s.replaceAll("(?s)<pre>\\{@code\\s*(.*?)\\}\\s*</pre>", "\n```\n$1\n```\n");
        s = s.replaceAll("\\{@(?:link|linkplain)\\s+([^}\\s]+)\\s+([^}]+)}", "$2");
        s = s.replaceAll("\\{@(?:link|linkplain)\\s+([^}]+)}", "`$1`");
        s = s.replaceAll("\\{@(?:code|literal)\\s+([^}]*)}", "`$1`");
        s = s.replaceAll("\\{@value\\s+([^}]*)}", "`$1`");
        s = s.replaceAll("`(?:net\\.alexthecreator\\.immersive_engines\\.)?(?:[a-z_]+\\.)+([A-Z][\\w#.()]*)`", "`$1`");
        s = s.replaceAll("`#(\\w+)", "`$1");
        s = s.replaceAll("(?i)</?p>", "\n\n").replaceAll("(?i)<li>", "\n- ").replaceAll("(?i)</?(ul|ol|li)>", "");
        s = s.replaceAll("(?i)</?b>", "**").replaceAll("(?i)</?i>", "*").replaceAll("(?i)</?(tt|code)>", "`");
        s = s.replaceAll("(?is)<pre>\\s*", "\n```\n").replaceAll("(?is)\\s*</pre>", "\n```\n");
        s = s.replaceAll("(?m)^@(param|return|throws)\\s+", "- **@$1** ");
        s = s.replaceAll("(?is)<h[1-6]>(.*?)</h[1-6]>", "\n\n### $1\n\n").replace("&gt;", ">").replace("&lt;", "<").replace("&amp;", "&");
        s = s.replaceAll("\n{3,}", "\n\n");
        return s.trim();
    }

    static String firstSentence(String s) {
        String flat = s.replaceAll("\\s+", " ").trim();
        Matcher m = Pattern.compile("^(.+?[.!?])(\\s|$)").matcher(flat);
        String r = m.find() ? m.group(1) : flat;
        return r.length() > 220 ? r.substring(0, 217) + "..." : r;
    }
}
