package dev.lxlfpeng.hijson;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Walk the validated preview and its source in lockstep, including repeated names in different objects. */
final class JsonSearch {
    enum Scope { ALL, TEXT, NODE }
    record Hit(int start, int end, JsonTreeNode node) {}

    // A one-character query can have millions of matches. Only retain the requested page.
    private static final int PAGE_SIZE = 4096;
    record Results(int total, int first, List<Hit> page) {
        Hit hit(int index) {
            int pos = index - first;
            return pos < 0 || pos >= page.size() ? null : page.get(pos);
        }
    }

    private final String source;
    private final Scope scope;
    private final Matcher raw;
    private final Matcher decoded;
    private final int first;
    private final List<Hit> page = new ArrayList<>();
    private int total;
    private boolean pending;

    private JsonSearch(String source, String query, boolean matchCase, Scope scope, int index) {
        this.source = source;
        this.scope = scope;
        first = index / PAGE_SIZE * PAGE_SIZE;
        Pattern literal = Pattern.compile(query, Pattern.LITERAL |
                (matchCase ? 0 : Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        raw = literal.matcher(source);
        decoded = literal.matcher("");
    }

    static Results find(String source, JsonTreeNode root, String query, boolean matchCase,
                        Scope scope, int index) throws IOException {
        if (query.isEmpty()) return new Results(0, 0, List.of());
        JsonSearch search = new JsonSearch(source, query, matchCase, scope, index);
        search.pending = scope != Scope.NODE && search.raw.find();
        if (scope != Scope.TEXT && root != null && root.type != null) {
            try (JsonParser parser = JsonDocument.parserFor(source)) {
                parser.nextToken();
                search.visit(parser, root);
            }
        }
        search.consume(source.length(), null);
        return new Results(search.total, search.first, search.page);
    }

    private void visit(JsonParser parser, JsonTreeNode node) throws IOException {
        checkCancelled();
        boolean keyMatched = false;
        if (parser.currentToken() == JsonToken.FIELD_NAME) {
            int keyStart = (int) parser.currentTokenLocation().getCharOffset();
            parser.nextToken();
            int valueStart = (int) parser.currentTokenLocation().getCharOffset();
            // Jackson reads ahead past the colon. The last quote before the value closes the key.
            int keyEnd = source.lastIndexOf('"', valueStart - 1) + 1;
            keyMatched = token(keyStart, keyEnd, node, node.key());
            consume(valueStart, node);
        }
        int start = (int) parser.currentTokenLocation().getCharOffset();
        if (node.type.isScalarValue()) {
            parser.finishToken();
            if (scope != Scope.NODE || !keyMatched) {
                token(start, (int) parser.currentLocation().getCharOffset(), node, node.text);
            }
        } else {
            consume(start + 1, node);
            for (int i = 0; i < node.getChildCount(); i++) {
                parser.nextToken();
                visit(parser, (JsonTreeNode) node.getChildAt(i));
            }
            parser.nextToken();
            consume((int) parser.currentLocation().getCharOffset(), node);
        }
    }

    private boolean token(int start, int end, JsonTreeNode node, String value) {
        consume(start, null);
        int before = total;
        boolean quoted = source.charAt(start) == '"';
        boolean escaped = quoted && end - start > value.length() + 2;
        if (scope == Scope.NODE || escaped) {
            decoded.reset(value);
            int offset = quoted ? start + 1 : start;
            int previousEnd = 0;
            while (decoded.find()) {
                checkCancelled();
                int gap = decoded.start() - previousEnd;
                int length = decoded.end() - decoded.start();
                int left = escaped ? advance(offset, gap) : offset + gap;
                offset = escaped ? advance(left, length) : left + length;
                previousEnd = decoded.end();
                // Merge decoded matches with the original text in source order, counting overlaps once.
                consume(left, node);
                if (!pending || raw.start() >= offset) add(left, offset, node);
                if (scope == Scope.NODE) break;
            }
        }
        consume(end, node);
        return total != before;
    }

    // One JSON escape represents one UTF-16 code unit, including each half of a surrogate pair.
    private int advance(int offset, int units) {
        for (int i = 0; i < units; i++) {
            if (source.charAt(offset++) == '\\') offset += source.charAt(offset) == 'u' ? 5 : 1;
        }
        return offset;
    }

    private void consume(int end, JsonTreeNode node) {
        while (pending && raw.start() < end) {
            checkCancelled();
            add(raw.start(), raw.end(), node);
            pending = raw.find();
        }
    }

    private void add(int start, int end, JsonTreeNode node) {
        if (total >= first && page.size() < PAGE_SIZE) page.add(new Hit(start, end, node));
        total++;
    }

    private static void checkCancelled() {
        if (Thread.currentThread().isInterrupted()) throw new CancellationException();
    }
}
