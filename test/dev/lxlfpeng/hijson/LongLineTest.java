package dev.lxlfpeng.hijson;

import org.fife.ui.rsyntaxtextarea.RSyntaxDocument;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rsyntaxtextarea.Token;

public final class LongLineTest {
    @org.junit.Test
    public void highlightsShortLinesAfterLongInput() throws Exception {
        RSyntaxDocument doc = new RSyntaxDocument(SyntaxConstants.SYNTAX_STYLE_JSON);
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
        check(line.getOffset() == 2 && longLine.equals(line.getLexeme()),
                "Dense line should render as one complete span at its original offset");
        check(line.getNextToken().getType() == Token.NULL, "Missing line terminator");
        check(doc.getTokenListForLine(2).getType() == Token.LITERAL_NUMBER_DECIMAL_INT,
                "The next line lost numeric highlighting");

        doc.replace(2, longLine.length(), "\"中文\",", null);
        Token edited = doc.getTokenListForLine(1);
        check(edited.getType() == Token.LITERAL_STRING_DOUBLE_QUOTE
                && "\"中文\"".equals(edited.getLexeme()), "Shortened line lost string highlighting");
        System.out.println("LongLineTest passed");
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
