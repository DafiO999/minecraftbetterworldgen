package bwg;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PreprocessorTest {
    private static final String SOURCE = String.join("\n",
        "class A {",
        "    //#if MC >= 1.21.5",
        "    int a = 2;",
        "    //#elif MC >= 1.21.2",
        "    //$$ int a = 1;",
        "    //#else",
        "    //$$ int a = 0;",
        "    //#endif",
        "}");

    @Test
    void selectsTheMatchingBranch() {
        assertEquals(SOURCE, new Preprocessor("1.21.5").process(SOURCE, "A.java"));
        String old = new Preprocessor("1.21.1").process(SOURCE, "A.java");
        assertEquals(String.join("\n", "class A {", "    //#if MC >= 1.21.5", "    //$$ int a = 2;", "    //#elif MC >= 1.21.2",
            "    //$$ int a = 1;", "    //#else", "    int a = 0;", "    //#endif", "}"), old);
    }

    @Test
    void isIdempotentAndReversible() {
        Preprocessor middle = new Preprocessor("1.21.3");
        String once = middle.process(SOURCE, "A.java");
        assertEquals(once, middle.process(once, "A.java"));
        assertEquals(SOURCE, new Preprocessor("26.1").process(once, "A.java"));
    }

    @Test
    void comparesVersionsNumerically() {
        assertEquals(1, Preprocessor.compare(Preprocessor.parseVersion("26.1"), Preprocessor.parseVersion("1.21.11")));
        assertEquals(0, Preprocessor.compare(Preprocessor.parseVersion("1.21"), Preprocessor.parseVersion("1.21.0")));
        Preprocessor p = new Preprocessor("1.21.10");
        assertEquals(true, p.evaluate("MC >= 1.21.5 && MC < 26.1", "A", 1));
        assertEquals(true, p.evaluate("MC == 1.21.1 || MC > 1.21.9", "A", 1));
        assertEquals(false, p.evaluate("MC != 1.21.10", "A", 1));
    }

    @Test
    void selectsLoaderBranches() {
        String source = String.join("\n", "//#if LOADER == fabric", "fabric();", "//#elif LOADER == neoforge || LOADER == forge",
            "//$$ forgeLike();", "//#else", "//$$ other();", "//#endif");
        assertEquals(source, new Preprocessor("26.3", "fabric").process(source, "A.java"));
        assertEquals(String.join("\n", "//#if LOADER == fabric", "//$$ fabric();", "//#elif LOADER == neoforge || LOADER == forge",
            "forgeLike();", "//#else", "//$$ other();", "//#endif"), new Preprocessor("1.21.1", "forge").process(source, "A.java"));
        Preprocessor forge = new Preprocessor("1.20.1", "forge");
        assertEquals(true, forge.evaluate("LOADER != fabric && MC < 1.20.5", "A", 1));
        assertThrows(IllegalStateException.class, () -> forge.evaluate("LOADER == quilt", "A", 1));
        assertThrows(IllegalArgumentException.class, () -> new Preprocessor("1.21.1", "quilt"));
    }

    @Test
    void strippedOutputDropsDisabledLines() {
        String json = String.join("\n", "[", "//#if MC >= 26.3", "  \"New\",", "//#else", "  \"Old\",", "//#endif", "  \"Both\"", "]");
        assertEquals(String.join("\n", "[", "  \"Old\",", "  \"Both\"", "]"), new Preprocessor("1.21.1").processStripped(json, "a.json"));
    }

    @Test
    void reportsUnbalancedBlocks() {
        assertThrows(IllegalStateException.class, () -> new Preprocessor("1.21.1").process("//#if MC > 1.0\nx", "A.java"));
        assertThrows(IllegalStateException.class, () -> new Preprocessor("1.21.1").process("//#endif", "A.java"));
    }
}
