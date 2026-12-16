package hi.chyl.json;

import javax.swing.text.Segment;
import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.modes.JavaScriptTokenMaker;

final class JsonTokenMaker extends JavaScriptTokenMaker {
    private static final int MAX_HIGHLIGHTED_LINE_LENGTH = 16 * 1024;

    @Override
    public Token getTokenList(Segment line, int initialTokenType, int startOffset) {
        if (line.count <= MAX_HIGHLIGHTED_LINE_LENGTH) {
            return super.getTokenList(line, initialTokenType, startOffset);
        }

        // The bundled editor grows its token pool by ten entries per array copy.
        // Render only this long line as plain text, without copying or editing it.
        resetTokenList();
        addToken(line, line.offset, line.offset + line.count - 1, Token.IDENTIFIER, startOffset);
        addNullToken();
        return firstToken;
    }
}
