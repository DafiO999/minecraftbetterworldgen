package bwg;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * A tiny line-based source preprocessor for building one source tree against several Minecraft versions.
 *
 * <pre>
 * //#if MC >= 1.21.5
 * int value = tag.getIntOr("Value", 0);
 * //#elif MC >= 1.21.2
 * //$$ int value = legacyLookup(tag);
 * //#else
 * //$$ int value = tag.getInt("Value");
 * //#endif
 * </pre>
 *
 * Lines inside an inactive branch are disabled with a {@code //$$ } prefix (after their indentation); lines inside the
 * active branch have that prefix removed. Running the preprocessor is idempotent and never changes the number of lines,
 * so compiler errors point at the same line in the original file.
 *
 * <p>Conditions compare the target Minecraft version with {@code ==, !=, <, <=, >, >=}, or the target mod loader with
 * {@code LOADER == fabric} / {@code LOADER != fabric} (loaders: {@code neoforge, forge, fabric}), and can be
 * combined with {@code &&} and {@code ||} ({@code &&} binds tighter). Versions compare numerically per component, so
 * {@code 26.1 > 1.21.11}.
 */
public final class Preprocessor {
    public static final String DISABLED = "//$$ ";

    public static final java.util.Set<String> LOADERS = java.util.Set.of("neoforge", "forge", "fabric");

    private final int[] version;
    private final String loader;

    public Preprocessor(String minecraftVersion) {
        this(minecraftVersion, "neoforge");
    }

    public Preprocessor(String minecraftVersion, String loader) {
        if (!LOADERS.contains(loader)) throw new IllegalArgumentException("Unknown loader " + loader);
        this.version = parseVersion(minecraftVersion);
        this.loader = loader;
    }

    public String process(String source, String fileName) {
        return this.process(source, fileName, false);
    }

    /**
     * Like {@link #process(String, String)}, but drops directive lines and disabled lines entirely. Used for resources
     * such as JSON files, which cannot contain comments.
     */
    public String processStripped(String source, String fileName) {
        return this.process(source, fileName, true);
    }

    private String process(String source, String fileName, boolean strip) {
        boolean crlf = source.contains("\r\n");
        String[] lines = source.split("\r?\n", -1);
        List<String> output = new ArrayList<>(lines.length);
        // Each frame: [parentActive, anyBranchTaken, currentBranchActive]
        Deque<boolean[]> stack = new ArrayDeque<>();
        boolean active = true;
        for (int index = 0; index < lines.length; index++) {
            String line = lines[index];
            String trimmed = line.strip();
            if (trimmed.startsWith("//#if ")) {
                boolean condition = this.evaluate(trimmed.substring(6), fileName, index + 1);
                stack.push(new boolean[] {active, condition, active && condition});
                active = active && condition;
                if (!strip) output.add(line);
            } else if (trimmed.startsWith("//#elif ")) {
                boolean[] frame = requireFrame(stack, fileName, index + 1, "//#elif");
                boolean condition = !frame[1] && this.evaluate(trimmed.substring(8), fileName, index + 1);
                frame[1] |= condition;
                frame[2] = frame[0] && condition;
                active = frame[2];
                if (!strip) output.add(line);
            } else if (trimmed.equals("//#else")) {
                boolean[] frame = requireFrame(stack, fileName, index + 1, "//#else");
                boolean condition = !frame[1];
                frame[1] = true;
                frame[2] = frame[0] && condition;
                active = frame[2];
                if (!strip) output.add(line);
            } else if (trimmed.equals("//#endif")) {
                boolean[] frame = requireFrame(stack, fileName, index + 1, "//#endif");
                stack.pop();
                active = frame[0];
                if (!strip) output.add(line);
            } else if (stack.isEmpty()) {
                output.add(line);
            } else if (strip) {
                if (active) output.add(enable(line));
            } else {
                output.add(active ? enable(line) : disable(line));
            }
        }
        if (!stack.isEmpty()) throw new IllegalStateException(fileName + ": unterminated //#if block");
        return String.join(crlf ? "\r\n" : "\n", output);
    }

    private static boolean[] requireFrame(Deque<boolean[]> stack, String fileName, int line, String directive) {
        if (stack.isEmpty()) throw new IllegalStateException(fileName + ":" + line + ": " + directive + " without //#if");
        return stack.peek();
    }

    private static String enable(String line) {
        int indent = indentation(line);
        return line.startsWith(DISABLED, indent) ? line.substring(0, indent) + line.substring(indent + DISABLED.length()) : line;
    }

    private static String disable(String line) {
        if (line.isBlank()) return line;
        int indent = indentation(line);
        return line.startsWith(DISABLED, indent) ? line : line.substring(0, indent) + DISABLED + line.substring(indent);
    }

    private static int indentation(String line) {
        int indent = 0;
        while (indent < line.length() && Character.isWhitespace(line.charAt(indent))) indent++;
        return indent;
    }

    boolean evaluate(String expression, String fileName, int line) {
        String clean = expression.strip();
        for (String alternative : clean.split("\\|\\|")) {
            boolean all = true;
            for (String term : alternative.split("&&")) {
                all &= this.evaluateComparison(term.strip(), fileName, line);
            }
            if (all) return true;
        }
        return false;
    }

    private boolean evaluateComparison(String term, String fileName, int line) {
        String[] parts = term.split("\\s+");
        if (parts.length == 3 && parts[0].equals("LOADER")) {
            if (!LOADERS.contains(parts[2])) throw new IllegalStateException(fileName + ":" + line + ": unknown loader " + parts[2]);
            return switch (parts[1]) {
                case "==" -> this.loader.equals(parts[2]);
                case "!=" -> !this.loader.equals(parts[2]);
                default -> throw new IllegalStateException(fileName + ":" + line + ": loaders only support == and !=");
            };
        }
        if (parts.length != 3 || !parts[0].equals("MC")) {
            throw new IllegalStateException(fileName + ":" + line + ": expected 'MC <op> <version>' or 'LOADER == <loader>' but found '" + term + "'");
        }
        int comparison = compare(this.version, parseVersion(parts[2]));
        return switch (parts[1]) {
            case "==" -> comparison == 0;
            case "!=" -> comparison != 0;
            case "<" -> comparison < 0;
            case "<=" -> comparison <= 0;
            case ">" -> comparison > 0;
            case ">=" -> comparison >= 0;
            default -> throw new IllegalStateException(fileName + ":" + line + ": unknown operator " + parts[1]);
        };
    }

    static int[] parseVersion(String version) {
        String[] parts = version.strip().split("\\.");
        int[] parsed = new int[parts.length];
        for (int i = 0; i < parts.length; i++) parsed[i] = Integer.parseInt(parts[i]);
        return parsed;
    }

    static int compare(int[] a, int[] b) {
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int left = i < a.length ? a[i] : 0;
            int right = i < b.length ? b[i] : 0;
            if (left != right) return Integer.compare(left, right);
        }
        return 0;
    }
}
