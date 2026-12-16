package hi.chyl.json;

import org.fife.ui.rsyntaxtextarea.RSyntaxDocument;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rsyntaxtextarea.Token;

/** Run with just the editor library and the compiled app on the classpath. */
public final class LongLineTest {
    public static void main(String[] args) throws Exception {
        RSyntaxDocument doc = new RSyntaxDocument(SyntaxConstants.SYNTAX_STYLE_JAVASCRIPT);
        doc.setSyntaxStyle(new JsonTokenMaker());
        StringBuilder array = new StringBuilder("[");
        for (int i = 0; i < 5000; i++) {
            array.append("true,");
        }
        String longLine = array.append("false],").toString();
        String input = "[\n" + longLine + "\n42\n]";
        doc.insertString(0, input, null);
        check(input.equals(doc.getText(0, doc.getLength())), "Input changed");

        Token line = doc.getTokenListForLine(1);
        check(line.offset == 2 && longLine.equals(line.getLexeme()),
                "Dense line should render as one complete span at its original offset");
        check(line.getNextToken().type == Token.NULL, "Missing line terminator");
        check(doc.getTokenListForLine(2).type == Token.LITERAL_NUMBER_DECIMAL_INT,
                "The next line lost numeric highlighting");

        doc.replace(2, longLine.length(), "\"中文\",", null);
        Token edited = doc.getTokenListForLine(1);
        check(edited.type == Token.LITERAL_STRING_DOUBLE_QUOTE
                && "\"中文\"".equals(edited.getLexeme()), "Shortened line lost string highlighting");
        System.out.println("LongLineTest passed");
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
